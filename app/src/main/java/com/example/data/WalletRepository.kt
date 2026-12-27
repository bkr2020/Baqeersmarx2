package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class WalletRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun newDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun observeOwnWallet(userId: String): Flow<WalletAccount?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("wallets").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(WalletAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.GET, "wallets/$userId", uid)
        )
    }

    fun observeAllWallets(): Flow<List<WalletAccount>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("wallets")
                .snapshots()
                .map { qs ->
                    qs.toObjects(WalletAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending {
                            val reqRank = if (it.parsedVaStatus == VirtualAccountStatus.REQUESTED) 1 else 0
                            reqRank * 1_000_000_000L + (it.updatedAt?.seconds ?: 0L)
                        }
                }
                .logAndRethrow(OperationType.LIST, "wallets", uid)
        )
    }

    fun observeUserTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("wallet_transactions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { qs ->
                    qs.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "wallet_transactions", uid)
        )
    }

    fun observeAllTransactions(): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("wallet_transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { qs ->
                    qs.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.LIST, "wallet_transactions", uid)
        )
    }

    suspend fun ensureWalletExists(profile: UserProfile): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (profile.parsedStatus != AccountStatus.ACTIVE) {
            return Result.success(Unit)
        }
        return try {
            val ref = db.collection("wallets").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "userName" to profile.displayName.take(80),
                        "userEmail" to profile.email.take(160),
                        "balanceNgn" to 0L,
                        "totalFundedNgn" to 0L,
                        "totalSpentNgn" to 0L,
                        "currency" to "NGN",
                        "vaStatus" to VirtualAccountStatus.NONE.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "wallets/$uid")
            Result.failure(e)
        }
    }

    /**
     * Automatically provisions a dedicated QuivoNg virtual account on login when the live
     * payments backend is configured, eliminating manual Admin account assignment.
     */
    suspend fun autoProvisionVirtualAccountIfNeeded(profile: UserProfile) {
        val uid = auth.currentUser?.uid ?: return
        if (profile.parsedStatus != AccountStatus.ACTIVE) return
        ensureWalletExists(profile)
        if (!QuivongBackendClient.isConfigured()) return
        try {
            val snap = db.collection("wallets").document(uid).get().await()
            val vaStatus = snap.getString("vaStatus") ?: VirtualAccountStatus.NONE.name
            val vaNumber = snap.getString("vaAccountNumber").orEmpty()
            if (vaStatus != VirtualAccountStatus.ACTIVE.name || vaNumber.isBlank()) {
                requestVirtualAccount(profile)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Silent retry on next open or manual tap
        }
    }

    /**
     * Atomically purchases WiFi voucher(s) using wallet balance via the live backend server.
     */
    suspend fun purchaseVoucherInstant(
        profile: UserProfile,
        plan: VoucherPlan,
        quantity: Int
    ): Result<VoucherPurchaseResponse> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (profile.parsedStatus != AccountStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Your account must be active to purchase vouchers."))
        }
        if (quantity !in 1..50) {
            return Result.failure(IllegalArgumentException("Enter a quantity between 1 and 50."))
        }
        if (!QuivongBackendClient.isConfigured()) {
            return Result.failure(
                IllegalStateException("Instant wallet voucher checkout activates automatically once PAYMENTS_BACKEND_URL is configured. You can still submit a PENDING request for Admin approval.")
            )
        }
        return try {
            val idToken = auth.currentUser?.getIdToken(false)?.await()?.token
                ?: return Result.failure(IllegalStateException("Unable to verify login token."))
            QuivongBackendClient.purchaseVoucherWithWallet(
                firebaseIdToken = idToken,
                planId = plan.id,
                quantity = quantity
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Requests a dedicated QuivoNg virtual account.
     * - If PAYMENTS_BACKEND_URL is configured, calls the merchant's HTTPS proxy with Firebase ID token.
     * - Otherwise submits a real REQUESTED status in Firestore for the Admin to assign a real virtual account.
     */
    suspend fun requestVirtualAccount(profile: UserProfile): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (profile.parsedStatus != AccountStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Your account must be active to request a virtual account."))
        }
        return try {
            ensureWalletExists(profile).getOrThrow()

            if (QuivongBackendClient.isConfigured()) {
                val idToken = auth.currentUser?.getIdToken(false)?.await()?.token
                    ?: return Result.failure(IllegalStateException("Unable to verify login token."))
                val backendRes = QuivongBackendClient.requestVirtualAccount(
                    firebaseIdToken = idToken,
                    email = profile.email,
                    displayName = profile.displayName,
                    phone = profile.phone
                )
                if (backendRes.isSuccess) {
                    val va = backendRes.getOrThrow()
                    if (profile.isAdminTier) {
                        db.collection("wallets").document(uid).update(
                            mapOf(
                                "vaStatus" to VirtualAccountStatus.ACTIVE.name,
                                "vaBankName" to va.bankName,
                                "vaAccountNumber" to va.accountNumber,
                                "vaAccountName" to va.accountName,
                                "vaReference" to va.reference,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    return Result.success("Virtual account ready: ${va.bankName} — ${va.accountNumber}")
                }
                return Result.failure(backendRes.exceptionOrNull() ?: IllegalStateException("Virtual account request failed."))
            }

            // No backend proxy configured yet -> queue real Admin assignment request
            val walletRef = db.collection("wallets").document(uid)
            val snap = walletRef.get().await()
            val currentStatus = snap.getString("vaStatus") ?: VirtualAccountStatus.NONE.name
            if (currentStatus == VirtualAccountStatus.ACTIVE.name) {
                return Result.success("Your virtual account is already active.")
            }
            if (currentStatus == VirtualAccountStatus.REQUESTED.name) {
                return Result.success("Waiting for PAYMENTS_BACKEND_URL to be connected in AI Studio Secrets to auto-generate your QuivoNg account.")
            }

            val wb = db.batch()
            wb.update(
                walletRef,
                mapOf(
                    "vaStatus" to VirtualAccountStatus.REQUESTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("notifications").document(newDocId("ntf")),
                mapOf(
                    "recipientUid" to VoucherRepository.ADMIN_TEAM_RECIPIENT,
                    "title" to "Virtual Account Request".take(100),
                    "message" to "${profile.displayName} requested a dedicated virtual account number.".take(300),
                    "type" to "VIRTUAL_ACCOUNT_ASSIGNED",
                    "read" to false,
                    "referenceId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("audit_logs").document(newDocId("log")),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to profile.displayName.take(80),
                    "actorRole" to profile.role,
                    "action" to "REQUEST_VIRTUAL_ACCOUNT",
                    "targetType" to "WALLET",
                    "targetId" to uid,
                    "details" to "Requested dedicated virtual bank account for wallet funding".take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.commit().await()
            Result.success("Request saved. Connect PAYMENTS_BACKEND_URL in AI Studio Secrets so QuivoNg issues your account number automatically.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "wallets/$uid")
            Result.failure(e)
        }
    }

    suspend fun assignVirtualAccount(
        adminProfile: UserProfile,
        wallet: WalletAccount,
        bankName: String,
        accountNumber: String,
        accountName: String,
        reference: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!adminProfile.isAdminTier) {
            return Result.failure(SecurityException("Only Admins can assign virtual accounts."))
        }
        val cleanBank = bankName.trim().take(80)
        val cleanNumber = accountNumber.filter { it.isDigit() }.take(20)
        val cleanName = accountName.trim().take(120).ifBlank { wallet.userName }
        val cleanRef = reference.trim().take(128).ifBlank { "QV_$cleanNumber" }
        if (cleanBank.length < 2) return Result.failure(IllegalArgumentException("Enter the bank name."))
        if (cleanNumber.length !in 8..20) return Result.failure(IllegalArgumentException("Enter a valid virtual account number (8–20 digits)."))

        return try {
            val wb = db.batch()
            wb.update(
                db.collection("wallets").document(wallet.userId),
                mapOf(
                    "vaStatus" to VirtualAccountStatus.ACTIVE.name,
                    "vaBankName" to cleanBank,
                    "vaAccountNumber" to cleanNumber,
                    "vaAccountName" to cleanName,
                    "vaReference" to cleanRef,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("notifications").document(newDocId("ntf")),
                mapOf(
                    "recipientUid" to wallet.userId,
                    "title" to "Virtual Account Ready".take(100),
                    "message" to "Transfer to $cleanBank — $cleanNumber ($cleanName) to fund your wallet.".take(300),
                    "type" to "VIRTUAL_ACCOUNT_ASSIGNED",
                    "read" to false,
                    "referenceId" to wallet.userId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("audit_logs").document(newDocId("log")),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to adminProfile.displayName.take(80),
                    "actorRole" to adminProfile.role,
                    "action" to "ASSIGN_VIRTUAL_ACCOUNT",
                    "targetType" to "WALLET",
                    "targetId" to wallet.userId,
                    "details" to "Assigned $cleanBank $cleanNumber to ${wallet.userName}".take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "wallets/${wallet.userId}")
            Result.failure(e)
        }
    }

    suspend fun creditWalletDepositAtomic(
        adminProfile: UserProfile,
        wallet: WalletAccount,
        amountNgn: Long,
        reference: String,
        description: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!adminProfile.isAdminTier) {
            return Result.failure(SecurityException("Only Admins can credit confirmed wallet deposits."))
        }
        if (amountNgn !in 50L..10_000_000L) {
            return Result.failure(IllegalArgumentException("Deposit amount must be between ₦50 and ₦10,000,000."))
        }
        val cleanRef = reference.trim().take(128).ifBlank { newDocId("dep") }
        val cleanDesc = description.trim().take(300).ifBlank { "Confirmed bank transfer deposit ($cleanRef)" }

        return try {
            val walletRef = db.collection("wallets").document(wallet.userId)
            val txRef = db.collection("wallet_transactions").document(newDocId("tx"))
            val notifRef = db.collection("notifications").document(newDocId("ntf"))
            val auditRef = db.collection("audit_logs").document(newDocId("log"))

            db.runTransaction { tx ->
                val snap = tx.get(walletRef)
                if (!snap.exists()) {
                    throw IllegalStateException("User wallet does not exist.")
                }
                val before = snap.getLong("balanceNgn") ?: 0L
                val funded = snap.getLong("totalFundedNgn") ?: 0L
                val after = before + amountNgn

                tx.update(
                    walletRef,
                    mapOf(
                        "balanceNgn" to after,
                        "totalFundedNgn" to funded + amountNgn,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to wallet.userId,
                        "userName" to wallet.userName.take(80),
                        "type" to WalletTxType.DEPOSIT.name,
                        "direction" to WalletTxDirection.CREDIT.name,
                        "amountNgn" to amountNgn,
                        "balanceBeforeNgn" to before,
                        "balanceAfterNgn" to after,
                        "reference" to cleanRef,
                        "description" to cleanDesc,
                        "status" to "COMPLETED",
                        "actorUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to wallet.userId,
                        "title" to "Wallet Credited (₦$amountNgn)".take(100),
                        "message" to "Your wallet balance is now ₦$after. Ref: $cleanRef".take(300),
                        "type" to "WALLET_FUNDED",
                        "read" to false,
                        "referenceId" to cleanRef,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    auditRef,
                    mapOf(
                        "actorUid" to uid,
                        "actorName" to adminProfile.displayName.take(80),
                        "actorRole" to adminProfile.role,
                        "action" to "CREDIT_WALLET",
                        "targetType" to "WALLET",
                        "targetId" to wallet.userId,
                        "details" to "Credited ₦$amountNgn to ${wallet.userName} (Ref: $cleanRef)".take(400),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "wallets/${wallet.userId}")
            Result.failure(e)
        }
    }

    suspend fun purchaseDataOrAirtime(
        buyerProfile: UserProfile,
        orderType: OrderType,
        network: MobileNetwork,
        rawPhone: String,
        bundleId: String,
        bundleLabel: String,
        dataSize: String,
        validity: String,
        amountNgn: Long,
        payWithWallet: Boolean
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (buyerProfile.parsedStatus != AccountStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Your account must be active to make purchases."))
        }
        val cleanPhone = rawPhone.filter { it.isDigit() || it == '+' }.take(16)
        if (cleanPhone.count { it.isDigit() } !in 10..15) {
            return Result.failure(IllegalArgumentException("Enter a valid Nigerian phone number (e.g. 08031234567)."))
        }
        if (amountNgn !in 50L..1_000_000L) {
            return Result.failure(IllegalArgumentException("Amount must be between ₦50 and ₦1,000,000."))
        }

        val orderId = newDocId(if (orderType == OrderType.AIRTIME) "air" else "data")
        val paymentMethod = if (payWithWallet) PaymentMethod.WALLET else PaymentMethod.MANUAL
        val notifType = if (orderType == OrderType.AIRTIME) "AIRTIME_ORDER_SUBMITTED" else "DATA_ORDER_SUBMITTED"
        val txType = if (orderType == OrderType.AIRTIME) WalletTxType.AIRTIME_PURCHASE else WalletTxType.DATA_PURCHASE

        return try {
            if (payWithWallet) {
                ensureWalletExists(buyerProfile).getOrThrow()
                val walletRef = db.collection("wallets").document(uid)
                val orderRef = db.collection("data_orders").document(orderId)
                val txRef = db.collection("wallet_transactions").document(newDocId("tx"))
                val notifRef = db.collection("notifications").document(newDocId("ntf"))
                val auditRef = db.collection("audit_logs").document(newDocId("log"))

                db.runTransaction { tx ->
                    val wSnap = tx.get(walletRef)
                    val balance = wSnap.getLong("balanceNgn") ?: 0L
                    val spent = wSnap.getLong("totalSpentNgn") ?: 0L
                    if (!wSnap.exists() || balance < amountNgn) {
                        throw IllegalStateException("Insufficient wallet balance (₦$balance available, ₦$amountNgn needed). Fund your wallet first.")
                    }
                    val after = balance - amountNgn

                    tx.update(
                        walletRef,
                        mapOf(
                            "balanceNgn" to after,
                            "totalSpentNgn" to spent + amountNgn,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        orderRef,
                        mapOf(
                            "buyerUid" to uid,
                            "buyerName" to buyerProfile.displayName.take(80),
                            "buyerEmail" to buyerProfile.email.take(160),
                            "network" to network.shortCode,
                            "phoneNumber" to cleanPhone,
                            "bundleId" to bundleId.take(64),
                            "bundleLabel" to bundleLabel.take(80),
                            "dataSize" to dataSize.take(24),
                            "validity" to validity.take(32),
                            "priceNgn" to amountNgn,
                            "orderType" to orderType.name,
                            "paymentMethod" to paymentMethod.name,
                            "status" to DataOrderStatus.PENDING.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "userName" to buyerProfile.displayName.take(80),
                            "type" to txType.name,
                            "direction" to WalletTxDirection.DEBIT.name,
                            "amountNgn" to amountNgn,
                            "balanceBeforeNgn" to balance,
                            "balanceAfterNgn" to after,
                            "reference" to orderId,
                            "description" to "$bundleLabel to $cleanPhone".take(300),
                            "status" to "COMPLETED",
                            "actorUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        notifRef,
                        mapOf(
                            "recipientUid" to VoucherRepository.ADMIN_TEAM_RECIPIENT,
                            "title" to "Paid ${network.displayName} ${orderType.label} Order".take(100),
                            "message" to "${buyerProfile.displayName} paid ₦$amountNgn from wallet for $bundleLabel ($cleanPhone)".take(300),
                            "type" to notifType,
                            "read" to false,
                            "referenceId" to orderId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        auditRef,
                        mapOf(
                            "actorUid" to uid,
                            "actorName" to buyerProfile.displayName.take(80),
                            "actorRole" to buyerProfile.role,
                            "action" to "PURCHASE_${orderType.name}_WALLET",
                            "targetType" to "DATA_ORDER",
                            "targetId" to orderId,
                            "details" to "Debited ₦$amountNgn from wallet for $bundleLabel ($cleanPhone)".take(400),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()

                // Trigger live VTU backend delivery if configured
                var resultMessage = "Paid ₦$amountNgn from wallet! $bundleLabel for $cleanPhone is now queued for fulfillment."
                if (QuivongBackendClient.isConfigured()) {
                    val token = auth.currentUser?.getIdToken(false)?.await()?.token
                    if (!token.isNullOrBlank()) {
                        val vendRes = if (orderType == OrderType.AIRTIME) {
                            QuivongBackendClient.vendAirtime(token, orderId, network.shortCode, cleanPhone, amountNgn)
                        } else {
                            QuivongBackendClient.vendData(token, orderId, network.shortCode, cleanPhone, bundleId, amountNgn)
                        }
                        vendRes.onSuccess { resp ->
                            resultMessage = if (resp.success) {
                                "Paid from wallet & delivered! ${resp.message}"
                            } else {
                                "Paid from wallet. Server reported: ${resp.message}"
                            }
                        }.onFailure { err ->
                            resultMessage = "Paid from wallet (₦$amountNgn). Live delivery retry queued: ${err.message}"
                        }
                    }
                }
                Result.success(resultMessage)
            } else {
                val wb = db.batch()
                wb.set(
                    db.collection("data_orders").document(orderId),
                    mapOf(
                        "buyerUid" to uid,
                        "buyerName" to buyerProfile.displayName.take(80),
                        "buyerEmail" to buyerProfile.email.take(160),
                        "network" to network.shortCode,
                        "phoneNumber" to cleanPhone,
                        "bundleId" to bundleId.take(64),
                        "bundleLabel" to bundleLabel.take(80),
                        "dataSize" to dataSize.take(24),
                        "validity" to validity.take(32),
                        "priceNgn" to amountNgn,
                        "orderType" to orderType.name,
                        "paymentMethod" to paymentMethod.name,
                        "status" to DataOrderStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                wb.set(
                    db.collection("notifications").document(newDocId("ntf")),
                    mapOf(
                        "recipientUid" to VoucherRepository.ADMIN_TEAM_RECIPIENT,
                        "title" to "New ${network.displayName} ${orderType.label} Order".take(100),
                        "message" to "${buyerProfile.displayName} requested $bundleLabel for $cleanPhone (₦$amountNgn)".take(300),
                        "type" to notifType,
                        "read" to false,
                        "referenceId" to orderId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                wb.set(
                    db.collection("audit_logs").document(newDocId("log")),
                    mapOf(
                        "actorUid" to uid,
                        "actorName" to buyerProfile.displayName.take(80),
                        "actorRole" to buyerProfile.role,
                        "action" to "SUBMIT_${orderType.name}_ORDER",
                        "targetType" to "DATA_ORDER",
                        "targetId" to orderId,
                        "details" to "Submitted PENDING $bundleLabel for $cleanPhone (₦$amountNgn)".take(400),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                wb.commit().await()
                Result.success("Order submitted: $bundleLabel for $cleanPhone (Pending payment & fulfillment).")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "data_orders/$orderId")
            Result.failure(e)
        }
    }

    /**
     * Atomically rejects a pending order and refunds the buyer's wallet if they paid via Wallet.
     */
    suspend fun rejectAndRefundOrderAtomic(
        adminProfile: UserProfile,
        order: DataOrder,
        reason: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!adminProfile.isAdminTier) {
            return Result.failure(SecurityException("Only Admins can reject orders."))
        }
        val cleanReason = reason.trim().take(300).ifBlank { "Rejected by Admin" }
        val shouldRefund = order.parsedPaymentMethod == PaymentMethod.WALLET && order.priceNgn > 0L

        return try {
            val orderRef = db.collection("data_orders").document(order.id)
            val walletRef = db.collection("wallets").document(order.buyerUid)
            val txRef = db.collection("wallet_transactions").document(newDocId("tx"))
            val notifRef = db.collection("notifications").document(newDocId("ntf"))
            val auditRef = db.collection("audit_logs").document(newDocId("log"))

            db.runTransaction { tx ->
                val txOrder = tx.get(orderRef)
                if (!txOrder.exists() || txOrder.getString("status") != DataOrderStatus.PENDING.name) {
                    throw IllegalStateException("This order has already been processed.")
                }
                val walletSnap = if (shouldRefund) tx.get(walletRef) else null

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to DataOrderStatus.REJECTED.name,
                        "adminNote" to cleanReason,
                        "processedByUid" to uid,
                        "processedByName" to adminProfile.displayName.take(80),
                        "processedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                var refundedMsg = ""
                if (shouldRefund && walletSnap != null && walletSnap.exists()) {
                    val before = walletSnap.getLong("balanceNgn") ?: 0L
                    val after = before + order.priceNgn
                    tx.update(
                        walletRef,
                        mapOf(
                            "balanceNgn" to after,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to order.buyerUid,
                            "userName" to order.buyerName.take(80),
                            "type" to WalletTxType.REFUND.name,
                            "direction" to WalletTxDirection.CREDIT.name,
                            "amountNgn" to order.priceNgn,
                            "balanceBeforeNgn" to before,
                            "balanceAfterNgn" to after,
                            "reference" to order.id,
                            "description" to "Refund for rejected order ${order.bundleLabel} ($cleanReason)".take(300),
                            "status" to "COMPLETED",
                            "actorUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    refundedMsg = " ₦${order.priceNgn} has been refunded to your wallet."
                }

                tx.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to order.buyerUid,
                        "title" to "Order Rejected".take(100),
                        "message" to "${order.bundleLabel} (${order.phoneNumber}) rejected: $cleanReason.$refundedMsg".take(300),
                        "type" to "DATA_ORDER_UPDATED",
                        "read" to false,
                        "referenceId" to order.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    auditRef,
                    mapOf(
                        "actorUid" to uid,
                        "actorName" to adminProfile.displayName.take(80),
                        "actorRole" to adminProfile.role,
                        "action" to if (shouldRefund) "REJECT_AND_REFUND_ORDER" else "REJECT_ORDER",
                        "targetType" to "DATA_ORDER",
                        "targetId" to order.id,
                        "details" to "Rejected ${order.bundleLabel} (${order.phoneNumber}): $cleanReason$refundedMsg".take(400),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "data_orders/${order.id}")
            Result.failure(e)
        }
    }
}
