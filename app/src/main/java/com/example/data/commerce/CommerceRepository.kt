package com.example.data.commerce

import com.example.data.InsufficientStockException
import com.example.data.OperationType
import com.example.data.UserProfile
import com.example.data.friendlyErrorMessage
import com.example.data.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class CommerceRepository(private val db: FirebaseFirestore) {

    companion object {
        const val COL_PRODUCTS = "shop_products"
        const val COL_ORDERS = "shop_orders"
        const val COL_SELLERS = "shop_sellers"
        const val COL_CUSTOMERS = "shop_customers"
        const val COL_TICKETS = "shop_tickets"
        const val COL_JOURNAL = "shop_journal"
        const val COL_EXPENSES = "shop_expenses"
        const val COL_DEBTS = "shop_debts"
        const val COL_DEBT_PAYMENTS = "shop_debt_payments"
        const val COL_BRANCHES = "shop_branches"
        const val COL_TRANSFERS = "shop_transfers"
        const val COL_DELIVERIES = "shop_deliveries"
        const val COL_IMPORTS = "shop_imports"
        const val COL_PROMOTIONS = "shop_promotions"
        const val COL_SETTINGS = "shop_settings"
        const val COL_CHATS = "shop_chats"
        const val COL_CHAT_MESSAGES = "messages"
        const val COL_WALLETS = "wallets"
        const val COL_WALLET_TX = "wallet_transactions"
        const val COL_NOTIFICATIONS = "notifications"
        const val COL_KYC = "shop_kyc"
        const val COL_VERIFIED_BADGES = "verified_badges"
        const val COL_REVIEWS = "shop_reviews"
        const val SETTINGS_DOC_ID = "store_config"
    }

    private fun requireUserId(): String =
        FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in to continue.")

    private fun newDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun newOrderNumber(): String {
        val date = SimpleDateFormat("yyMMdd", Locale.US).format(Date())
        val suffix = UUID.randomUUID().toString().take(5).uppercase(Locale.US)
        return "BSX-$date-$suffix"
    }

    private inline fun <reified T> observeQuery(
        query: Query,
        path: String
    ): Flow<List<T>> = callbackFlow {
        val reg = query.addSnapshotListener { snap, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents.orEmpty().mapNotNull { doc ->
                try {
                    doc.toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } catch (_: Exception) {
                    null
                }
            }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    // ---- Real-Time Observers ----

    fun observeProducts(): Flow<List<ShopProduct>> =
        observeQuery(db.collection(COL_PRODUCTS), COL_PRODUCTS)

    fun observeOrders(isAdmin: Boolean, uid: String): Flow<List<ShopOrder>> {
        val q = if (isAdmin) {
            db.collection(COL_ORDERS)
        } else {
            db.collection(COL_ORDERS).whereEqualTo("buyerUid", uid)
        }
        return observeQuery(q, COL_ORDERS)
    }

    fun observeSellers(isAdmin: Boolean, uid: String): Flow<List<ShopSeller>> {
        val q = if (isAdmin) {
            db.collection(COL_SELLERS)
        } else {
            db.collection(COL_SELLERS).whereEqualTo("ownerUid", uid)
        }
        return observeQuery(q, COL_SELLERS)
    }

    fun observeApprovedSellers(): Flow<List<ShopSeller>> =
        observeQuery(
            db.collection(COL_SELLERS).whereEqualTo("status", SellerStatus.APPROVED.name),
            COL_SELLERS
        )

    fun observeMySeller(uid: String): Flow<ShopSeller?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection(COL_SELLERS).document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "$COL_SELLERS/$uid")
                    trySend(null)
                    return@addSnapshotListener
                }
                val seller = try {
                    if (snap?.exists() == true) {
                        snap.toObject(ShopSeller::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                } catch (_: Exception) {
                    null
                }
                trySend(seller)
            }
        awaitClose { reg.remove() }
    }

    fun observeSellerOrders(uid: String): Flow<List<ShopOrder>> =
        observeQuery(
            db.collection(COL_ORDERS).whereArrayContains("sellerUids", uid),
            COL_ORDERS
        )

    fun observeCustomers(): Flow<List<ShopCustomer>> =
        observeQuery(db.collection(COL_CUSTOMERS), COL_CUSTOMERS)

    fun observeTickets(isAdmin: Boolean, uid: String): Flow<List<ShopTicket>> {
        val q = if (isAdmin) {
            db.collection(COL_TICKETS)
        } else {
            db.collection(COL_TICKETS).whereEqualTo("userUid", uid)
        }
        return observeQuery(q, COL_TICKETS)
    }

    fun observeJournal(): Flow<List<JournalEntry>> =
        observeQuery(db.collection(COL_JOURNAL), COL_JOURNAL)

    fun observeExpenses(): Flow<List<ShopExpense>> =
        observeQuery(db.collection(COL_EXPENSES), COL_EXPENSES)

    fun observeDebts(): Flow<List<ShopDebt>> =
        observeQuery(db.collection(COL_DEBTS), COL_DEBTS)

    fun observeDebtPayments(): Flow<List<ShopDebtPayment>> =
        observeQuery(db.collection(COL_DEBT_PAYMENTS), COL_DEBT_PAYMENTS)

    fun observeBranches(): Flow<List<ShopBranch>> =
        observeQuery(db.collection(COL_BRANCHES), COL_BRANCHES)

    fun observeTransfers(): Flow<List<ShopStockTransfer>> =
        observeQuery(db.collection(COL_TRANSFERS), COL_TRANSFERS)

    fun observeDeliveries(isAdmin: Boolean, uid: String): Flow<List<ShopDelivery>> {
        val q = if (isAdmin) {
            db.collection(COL_DELIVERIES)
        } else {
            db.collection(COL_DELIVERIES).whereEqualTo("buyerUid", uid)
        }
        return observeQuery(q, COL_DELIVERIES)
    }

    fun observeImports(): Flow<List<ChinaImportShipment>> =
        observeQuery(db.collection(COL_IMPORTS), COL_IMPORTS)

    fun observePromotions(): Flow<List<ShopPromotion>> =
        observeQuery(db.collection(COL_PROMOTIONS), COL_PROMOTIONS)

    fun observeSettings(): Flow<ShopSettings> = callbackFlow {
        val reg = db.collection(COL_SETTINGS).document(SETTINGS_DOC_ID)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "$COL_SETTINGS/$SETTINGS_DOC_ID")
                    trySend(ShopSettings())
                    return@addSnapshotListener
                }
                val s = try {
                    snap?.toObject(ShopSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } catch (_: Exception) {
                    null
                }
                trySend(s ?: ShopSettings())
            }
        awaitClose { reg.remove() }
    }

    // ---- Helper Wrapper ----

    private suspend fun <T> safeCall(op: OperationType, path: String, block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(Exception(friendlyErrorMessage(e, "Operation failed. Please try again.")))
        }
    }

    // ---- Inventory / Products ----

    suspend fun saveProduct(
        existingId: String?,
        sku: String,
        name: String,
        description: String,
        category: ProductCategory,
        variantLabel: String,
        costPriceNgn: Long,
        wholesalePriceNgn: Long,
        retailPriceNgn: Long,
        discountPriceNgn: Long,
        stockQty: Long,
        lowStockThreshold: Long,
        branchId: String,
        sellerUid: String,
        sellerName: String,
        imageUrls: List<String>,
        videoUrl: String,
        featured: Boolean,
        active: Boolean
    ): Result<String> = safeCall(
        if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
        COL_PRODUCTS
    ) {
        requireUserId()
        val id = if (existingId.isNullOrBlank()) newDocId("prd") else existingId
        val ref = db.collection(COL_PRODUCTS).document(id)
        val now = FieldValue.serverTimestamp()
        val cleanImages = imageUrls.map { it.trim() }.filter { it.isNotBlank() }.take(5)
        val coverUrl = cleanImages.firstOrNull().orEmpty().take(400).let {
            if (it.startsWith("data:image")) "" else it
        }
        val data = hashMapOf<String, Any?>(
            "sku" to sku.trim().uppercase(Locale.US).take(40).ifBlank { "SKU-${id.takeLast(6).uppercase(Locale.US)}" },
            "name" to name.trim().take(100),
            "description" to description.trim().take(600),
            "category" to category.key,
            "variantLabel" to variantLabel.trim().take(60),
            "costPriceNgn" to costPriceNgn.coerceAtLeast(0L),
            "wholesalePriceNgn" to wholesalePriceNgn.coerceAtLeast(0L),
            "retailPriceNgn" to retailPriceNgn.coerceAtLeast(0L),
            "discountPriceNgn" to discountPriceNgn.coerceAtLeast(0L),
            "stockQty" to stockQty.coerceAtLeast(0L),
            "lowStockThreshold" to lowStockThreshold.coerceAtLeast(0L),
            "branchId" to branchId.trim().take(64).ifBlank { "MAIN" },
            "sellerUid" to sellerUid.trim().take(128).ifBlank { "BAQEER" },
            "sellerName" to sellerName.trim().take(80).ifBlank { "Baqeer SmartX" },
            "imageUrl" to coverUrl,
            "imageUrls" to cleanImages,
            "videoUrl" to videoUrl.trim().take(600),
            "featured" to featured,
            "active" to active,
            "updatedAt" to now
        )
        if (existingId.isNullOrBlank()) {
            data["createdAt"] = now
            ref.set(data.filterValues { it != null }).await()
        } else {
            ref.update(data.filterValues { it != null }).await()
        }
        id
    }

    suspend fun deleteProduct(productId: String): Result<Unit> =
        safeCall(OperationType.DELETE, "$COL_PRODUCTS/$productId") {
            requireUserId()
            db.collection(COL_PRODUCTS).document(productId).delete().await()
        }

    // ---- Atomic Storefront & POS Checkout ----

    suspend fun placeOrder(
        profile: UserProfile,
        cart: List<CartItem>,
        payload: CheckoutPayload,
        couponDiscountNgn: Long
    ): Result<ShopOrder> = safeCall(OperationType.WRITE, COL_ORDERS) {
        val uid = requireUserId()
        if (cart.isEmpty()) throw IllegalArgumentException("Cart is empty.")

        val orderId = newDocId("ord")
        val orderNumber = newOrderNumber()
        val subtotal = cart.sumOf { it.lineTotalNgn }
        val totalCost = cart.sumOf { it.lineCostNgn }
        val discount = (couponDiscountNgn + payload.manualDiscountNgn.coerceAtLeast(0L)).coerceAtMost(subtotal)
        val deliveryFee = if (payload.channel == ShopOrderChannel.STOREFRONT) payload.deliveryFeeNgn.coerceAtLeast(0L) else 0L
        val grandTotal = (subtotal - discount + deliveryFee).coerceAtLeast(0L)
        val itemCount = cart.sumOf { it.quantity.toLong() }
        val itemsSummary = cart.joinToString(", ") { "${it.quantity}x ${it.product.name}" }.take(600)
        val payWithWallet = payload.paymentMethod == ShopPaymentMethod.WALLET

        val initialStatus = when {
            payload.channel == ShopOrderChannel.POS -> ShopOrderStatus.DELIVERED
            payWithWallet -> ShopOrderStatus.PAID
            else -> ShopOrderStatus.PENDING
        }

        val orderRef = db.collection(COL_ORDERS).document(orderId)
        val walletRef = db.collection(COL_WALLETS).document(uid)
        val customerRef = db.collection(COL_CUSTOMERS).document(uid)
        val journalSaleRef = db.collection(COL_JOURNAL).document(newDocId("jrn"))
        val journalCogsRef = db.collection(COL_JOURNAL).document(newDocId("jrn"))
        val walletTxRef = db.collection(COL_WALLET_TX).document(newDocId("wtx"))
        val deliveryRef = db.collection(COL_DELIVERIES).document(newDocId("dlv"))
        val notifRef = db.collection(COL_NOTIFICATIONS).document(newDocId("ntf"))
        val orderSellerUids = cart.map { it.product.sellerUid.trim().ifBlank { "BAQEER" } }.distinct().take(20)
        val thirdPartySellerNotifRefs = orderSellerUids
            .filter { it != "BAQEER" && it != uid }
            .map { it to db.collection(COL_NOTIFICATIONS).document(newDocId("ntf")) }

        db.runTransaction { tx ->
            // ---- PHASE 1: ALL READS FIRST ----
            val productSnaps = cart.map { item ->
                val ref = db.collection(COL_PRODUCTS).document(item.product.id)
                Triple(item, ref, tx.get(ref))
            }
            val walletSnap = if (payWithWallet) tx.get(walletRef) else null
            val customerSnap = tx.get(customerRef)

            // Validate stock atomically
            productSnaps.forEach { (item, _, snap) ->
                val currentStock = (snap.get("stockQty") as? Number)?.toLong() ?: 0L
                if (!snap.exists()) {
                    throw InsufficientStockException("${item.product.name} is no longer available.")
                }
                if (currentStock < item.quantity.toLong()) {
                    throw InsufficientStockException("Insufficient stock for ${item.product.name} ($currentStock left).")
                }
            }

            // Validate wallet balance if paying by Wallet
            val balanceBefore = (walletSnap?.get("balanceNgn") as? Number)?.toLong() ?: 0L
            if (payWithWallet) {
                if (walletSnap == null || !walletSnap.exists()) {
                    throw InsufficientStockException("Wallet not initialized. Fund your wallet first.")
                }
                if (balanceBefore < grandTotal) {
                    throw InsufficientStockException("Insufficient wallet balance (${formatNgn(balanceBefore)} available, need ${formatNgn(grandTotal)}).")
                }
            }

            val prevSpend = (customerSnap.get("totalSpendNgn") as? Number)?.toLong() ?: 0L
            val prevCount = (customerSnap.get("orderCount") as? Number)?.toLong() ?: 0L
            val newSpend = prevSpend + grandTotal
            val newCount = prevCount + 1L
            val newSegment = CustomerSegment.fromSpend(newSpend, newCount).name
            val now = FieldValue.serverTimestamp()

            // ---- PHASE 2: ALL WRITES ----
            productSnaps.forEach { (item, ref, snap) ->
                val currentStock = (snap.get("stockQty") as? Number)?.toLong() ?: 0L
                tx.update(
                    ref,
                    mapOf(
                        "stockQty" to (currentStock - item.quantity.toLong()).coerceAtLeast(0L),
                        "updatedAt" to now
                    )
                )
            }

            if (payWithWallet && walletSnap != null && walletSnap.exists()) {
                val balanceAfter = balanceBefore - grandTotal
                val prevSpentWallet = (walletSnap.get("totalSpentNgn") as? Number)?.toLong() ?: 0L
                tx.update(
                    walletRef,
                    mapOf(
                        "balanceNgn" to balanceAfter,
                        "totalSpentNgn" to prevSpentWallet + grandTotal,
                        "updatedAt" to now
                    )
                )
                tx.set(
                    walletTxRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to profile.displayName.take(80),
                        "type" to "SHOP_PURCHASE",
                        "direction" to "DEBIT",
                        "amountNgn" to grandTotal,
                        "balanceBeforeNgn" to balanceBefore,
                        "balanceAfterNgn" to balanceAfter,
                        "reference" to orderNumber,
                        "description" to "SmartX Market order $orderNumber ($itemCount items)".take(300),
                        "status" to "COMPLETED",
                        "actorUid" to uid,
                        "createdAt" to now
                    )
                )
            }

            val orderData = hashMapOf<String, Any?>(
                "orderNumber" to orderNumber,
                "channel" to payload.channel.name,
                "buyerUid" to uid,
                "buyerName" to payload.buyerName.trim().take(80).ifBlank { profile.displayName.take(80) },
                "buyerPhone" to payload.buyerPhone.trim().take(30),
                "deliveryAddress" to payload.deliveryAddress.trim().take(240),
                "itemsSummary" to itemsSummary,
                "itemCount" to itemCount,
                "subtotalNgn" to subtotal,
                "discountNgn" to discount,
                "deliveryFeeNgn" to deliveryFee,
                "totalNgn" to grandTotal,
                "totalCostNgn" to totalCost,
                "couponCode" to payload.couponCode.trim().uppercase(Locale.US).take(40),
                "paymentMethod" to payload.paymentMethod.name,
                "transferTrackingId" to if (payload.paymentMethod == ShopPaymentMethod.BANK_TRANSFER) {
                    payload.transferTrackingId.trim().uppercase(Locale.US).take(40).ifBlank { generateTransferTrackingId() }
                } else "",
                "branchId" to payload.branchId.ifBlank { "MAIN" },
                "status" to initialStatus.name,
                "timelineNote" to payload.note.ifBlank { "Order placed via ${payload.channel.label}" }.take(300),
                "sellerCommissionNgn" to 0L,
                "sellerUids" to orderSellerUids,
                "handledByUid" to uid,
                "handledByName" to profile.displayName.take(80),
                "createdAt" to now,
                "updatedAt" to now
            )
            tx.set(orderRef, orderData)

            // Balanced Double-Entry Accounting: Debit Cash/Wallet/Receivable, Credit Sales Revenue
            if (grandTotal > 0L) {
                val debitAcct = when (payload.paymentMethod) {
                    ShopPaymentMethod.CASH -> "Cash Drawer"
                    ShopPaymentMethod.POS_CARD -> "Bank / POS Terminal"
                    ShopPaymentMethod.BANK_TRANSFER -> "Bank Account"
                    ShopPaymentMethod.WALLET -> "Customer Wallet Liability"
                    ShopPaymentMethod.COD -> "Accounts Receivable"
                }
                tx.set(
                    journalSaleRef,
                    mapOf(
                        "reference" to orderNumber,
                        "description" to "Sale $orderNumber ($itemsSummary)".take(240),
                        "debitAccount" to debitAcct,
                        "creditAccount" to "Sales Revenue",
                        "amountNgn" to grandTotal,
                        "category" to "SALES",
                        "actorUid" to uid,
                        "actorName" to profile.displayName.take(80),
                        "createdAt" to now
                    )
                )
            }
            if (totalCost > 0L && profile.isAdminTier) {
                tx.set(
                    journalCogsRef,
                    mapOf(
                        "reference" to orderNumber,
                        "description" to "COGS for $orderNumber".take(240),
                        "debitAccount" to "Cost of Goods Sold",
                        "creditAccount" to "Inventory Asset",
                        "amountNgn" to totalCost,
                        "category" to "COGS",
                        "actorUid" to uid,
                        "actorName" to profile.displayName.take(80),
                        "createdAt" to now
                    )
                )
            }

            // Upsert CRM customer record
            if (customerSnap.exists()) {
                tx.update(
                    customerRef,
                    mapOf(
                        "name" to payload.buyerName.trim().take(80).ifBlank { profile.displayName.take(80) },
                        "phone" to payload.buyerPhone.trim().take(30),
                        "totalSpendNgn" to newSpend,
                        "orderCount" to newCount,
                        "segment" to newSegment,
                        "updatedAt" to now
                    )
                )
            } else {
                tx.set(
                    customerRef,
                    mapOf(
                        "customerUid" to uid,
                        "name" to payload.buyerName.trim().take(80).ifBlank { profile.displayName.take(80) },
                        "phone" to payload.buyerPhone.trim().take(30),
                        "email" to profile.email.take(160),
                        "segment" to newSegment,
                        "totalSpendNgn" to newSpend,
                        "orderCount" to newCount,
                        "notes" to "",
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            // Auto-create delivery record for online orders
            if (payload.channel == ShopOrderChannel.STOREFRONT) {
                tx.set(
                    deliveryRef,
                    mapOf(
                        "orderId" to orderId,
                        "orderNumber" to orderNumber,
                        "buyerUid" to uid,
                        "customerName" to payload.buyerName.trim().take(80).ifBlank { profile.displayName.take(80) },
                        "zone" to "Standard",
                        "address" to payload.deliveryAddress.trim().take(240).ifBlank { "Pickup / TBD" },
                        "feeNgn" to deliveryFee,
                        "riderName" to "",
                        "riderPhone" to "",
                        "status" to DeliveryStatus.PENDING.name,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            // Notify Admin team on storefront orders
            if (payload.channel == ShopOrderChannel.STOREFRONT && !profile.isAdminTier) {
                tx.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to "ADMIN_TEAM",
                        "title" to "New Shop Order $orderNumber".take(100),
                        "message" to "${profile.displayName} ordered $itemCount item(s) • ${formatNgn(grandTotal)}".take(300),
                        "type" to "SHOP_ORDER_SUBMITTED",
                        "read" to false,
                        "referenceId" to orderId,
                        "createdAt" to now
                    )
                )
            }
            // Notify each third-party seller whose product was bought
            thirdPartySellerNotifRefs.forEach { (sellerUid, sNotifRef) ->
                tx.set(
                    sNotifRef,
                    mapOf(
                        "recipientUid" to sellerUid,
                        "title" to "New Sale! $orderNumber".take(100),
                        "message" to "${profile.displayName} ordered your item(s) • ${formatNgn(grandTotal)}".take(300),
                        "type" to "SHOP_ORDER_SUBMITTED",
                        "read" to false,
                        "referenceId" to orderId,
                        "createdAt" to now
                    )
                )
            }
        }.await()

        ShopOrder(
            id = orderId,
            orderNumber = orderNumber,
            channel = payload.channel.name,
            buyerUid = uid,
            buyerName = payload.buyerName.ifBlank { profile.displayName },
            buyerPhone = payload.buyerPhone,
            deliveryAddress = payload.deliveryAddress,
            itemsSummary = itemsSummary,
            itemCount = itemCount,
            subtotalNgn = subtotal,
            discountNgn = discount,
            deliveryFeeNgn = deliveryFee,
            totalNgn = grandTotal,
            totalCostNgn = totalCost,
            couponCode = payload.couponCode,
            paymentMethod = payload.paymentMethod.name,
            transferTrackingId = if (payload.paymentMethod == ShopPaymentMethod.BANK_TRANSFER) {
                payload.transferTrackingId.trim().uppercase(Locale.US).take(40)
            } else "",
            branchId = payload.branchId,
            status = initialStatus.name,
            timelineNote = payload.note,
            sellerUids = orderSellerUids
        )
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: ShopOrderStatus,
        note: String,
        admin: UserProfile
    ): Result<Unit> = safeCall(OperationType.UPDATE, "$COL_ORDERS/$orderId") {
        requireUserId()
        db.collection(COL_ORDERS).document(orderId).update(
            mapOf(
                "status" to newStatus.name,
                "timelineNote" to note.trim().take(300),
                "handledByUid" to admin.userId,
                "handledByName" to admin.displayName.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // ---- Sellers / Multi-Vendor ----

    suspend fun applyAsSeller(
        profile: UserProfile,
        businessName: String,
        phone: String,
        categoryFocus: String,
        bankName: String = "",
        accountName: String = "",
        accountNumber: String = "",
        logoUrl: String = ""
    ): Result<Unit> = safeCall(OperationType.CREATE, "$COL_SELLERS/${profile.userId}") {
        val uid = requireUserId()
        val now = FieldValue.serverTimestamp()
        db.collection(COL_SELLERS).document(uid).set(
            mapOf(
                "ownerUid" to uid,
                "businessName" to businessName.trim().take(80),
                "ownerName" to profile.displayName.take(80),
                "phone" to phone.trim().take(30),
                "categoryFocus" to categoryFocus.trim().take(60),
                "bankName" to bankName.trim().take(80),
                "accountName" to accountName.trim().take(100),
                "accountNumber" to accountNumber.filter(Char::isDigit).take(20),
                "logoUrl" to logoUrl.trim(),
                "status" to SellerStatus.PENDING.name,
                "commissionPercent" to 10L,
                "totalSalesNgn" to 0L,
                "pendingPayoutNgn" to 0L,
                "paidOutNgn" to 0L,
                "createdAt" to now,
                "updatedAt" to now
            )
        ).await()
    }

    suspend fun updateSellerProfile(
        sellerId: String,
        businessName: String,
        phone: String,
        categoryFocus: String,
        bankName: String,
        accountName: String,
        accountNumber: String,
        logoUrl: String = ""
    ): Result<Unit> = safeCall(OperationType.UPDATE, "$COL_SELLERS/$sellerId") {
        requireUserId()
        db.collection(COL_SELLERS).document(sellerId).update(
            mapOf(
                "businessName" to businessName.trim().take(80),
                "phone" to phone.trim().take(30),
                "categoryFocus" to categoryFocus.trim().take(60),
                "bankName" to bankName.trim().take(80),
                "accountName" to accountName.trim().take(100),
                "accountNumber" to accountNumber.filter(Char::isDigit).take(20),
                "logoUrl" to logoUrl.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateSellerStatus(
        sellerId: String,
        status: SellerStatus,
        commissionPercent: Long
    ): Result<Unit> = safeCall(OperationType.UPDATE, "$COL_SELLERS/$sellerId") {
        requireUserId()
        val now = FieldValue.serverTimestamp()
        val batch = db.batch()
        batch.update(
            db.collection(COL_SELLERS).document(sellerId),
            mapOf(
                "status" to status.name,
                "commissionPercent" to commissionPercent.coerceIn(0L, 50L),
                "updatedAt" to now
            )
        )
        batch.set(
            db.collection(COL_NOTIFICATIONS).document(newDocId("ntf")),
            mapOf(
                "recipientUid" to sellerId,
                "title" to if (status == SellerStatus.APPROVED) "Your Shop is Approved!" else "Shop Status: ${status.label}",
                "message" to if (status == SellerStatus.APPROVED) {
                    "You can now list your products (up to 5 photos & video), chat buyers, and receive orders in SmartX Market."
                } else {
                    "Your seller account status is now ${status.label}."
                },
                "type" to "SELLER_STATUS_UPDATE",
                "read" to false,
                "referenceId" to sellerId,
                "createdAt" to now
            )
        )
        batch.commit().await()
    }

    // ---- Support Tickets ----

    suspend fun createTicket(profile: UserProfile, subject: String, message: String): Result<Unit> =
        safeCall(OperationType.CREATE, COL_TICKETS) {
            val uid = requireUserId()
            val now = FieldValue.serverTimestamp()
            db.collection(COL_TICKETS).document(newDocId("tkt")).set(
                mapOf(
                    "userUid" to uid,
                    "userName" to profile.displayName.take(80),
                    "subject" to subject.trim().take(100),
                    "message" to message.trim().take(600),
                    "reply" to "",
                    "status" to TicketStatus.OPEN.name,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            ).await()
        }

    suspend fun replyTicket(ticketId: String, reply: String, status: TicketStatus): Result<Unit> =
        safeCall(OperationType.UPDATE, "$COL_TICKETS/$ticketId") {
            requireUserId()
            db.collection(COL_TICKETS).document(ticketId).update(
                mapOf(
                    "reply" to reply.trim().take(600),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // ---- Accounting & Expenses ----

    suspend fun recordExpense(
        admin: UserProfile,
        title: String,
        category: String,
        amountNgn: Long,
        paidFrom: String,
        note: String
    ): Result<Unit> = safeCall(OperationType.CREATE, COL_EXPENSES) {
        val uid = requireUserId()
        if (amountNgn <= 0L) throw IllegalArgumentException("Amount must be greater than zero.")
        val expId = newDocId("exp")
        val jrnId = newDocId("jrn")
        val now = FieldValue.serverTimestamp()
        val batch = db.batch()
        batch.set(
            db.collection(COL_EXPENSES).document(expId),
            mapOf(
                "title" to title.trim().take(100),
                "category" to category.trim().take(40).ifBlank { "OPERATIONS" },
                "amountNgn" to amountNgn,
                "paidFrom" to paidFrom.ifBlank { "CASH" },
                "note" to note.trim().take(240),
                "actorUid" to uid,
                "actorName" to admin.displayName.take(80),
                "createdAt" to now
            )
        )
        batch.set(
            db.collection(COL_JOURNAL).document(jrnId),
            mapOf(
                "reference" to expId.uppercase(Locale.US),
                "description" to "Expense: ${title.trim()}".take(240),
                "debitAccount" to "$category Expense",
                "creditAccount" to paidFrom.ifBlank { "Cash Drawer" },
                "amountNgn" to amountNgn,
                "category" to "EXPENSE",
                "actorUid" to uid,
                "actorName" to admin.displayName.take(80),
                "createdAt" to now
            )
        )
        batch.commit().await()
    }

    // ---- Debt Management (Customer & Supplier + Immutable Payment History) ----

    suspend fun createDebt(
        partyType: DebtPartyType,
        partyName: String,
        partyPhone: String,
        description: String,
        totalAmountNgn: Long,
        dueDateKey: String
    ): Result<Unit> = safeCall(OperationType.CREATE, COL_DEBTS) {
        val uid = requireUserId()
        if (totalAmountNgn <= 0L) throw IllegalArgumentException("Amount must be positive.")
        val now = FieldValue.serverTimestamp()
        db.collection(COL_DEBTS).document(newDocId("dbt")).set(
            mapOf(
                "partyType" to partyType.name,
                "partyName" to partyName.trim().take(80),
                "partyPhone" to partyPhone.trim().take(30),
                "description" to description.trim().take(240),
                "totalAmountNgn" to totalAmountNgn,
                "paidAmountNgn" to 0L,
                "remainingNgn" to totalAmountNgn,
                "dueDateKey" to dueDateKey.trim().take(20),
                "status" to DebtStatus.OPEN.name,
                "actorUid" to uid,
                "createdAt" to now,
                "updatedAt" to now
            )
        ).await()
    }

    suspend fun recordDebtPayment(
        admin: UserProfile,
        debt: ShopDebt,
        amountNgn: Long,
        method: String,
        note: String
    ): Result<Unit> = safeCall(OperationType.WRITE, "$COL_DEBTS/${debt.id}") {
        val uid = requireUserId()
        if (amountNgn <= 0L) throw IllegalArgumentException("Payment must be greater than zero.")
        val debtRef = db.collection(COL_DEBTS).document(debt.id)
        val payRef = db.collection(COL_DEBT_PAYMENTS).document(newDocId("dpy"))
        val jrnRef = db.collection(COL_JOURNAL).document(newDocId("jrn"))

        db.runTransaction { tx ->
            val snap = tx.get(debtRef)
            val total = (snap.get("totalAmountNgn") as? Number)?.toLong() ?: debt.totalAmountNgn
            val paidSoFar = (snap.get("paidAmountNgn") as? Number)?.toLong() ?: debt.paidAmountNgn
            val remaining = (total - paidSoFar).coerceAtLeast(0L)
            if (amountNgn > remaining) {
                throw IllegalArgumentException("Payment exceeds remaining balance of ${formatNgn(remaining)}.")
            }
            val newPaid = paidSoFar + amountNgn
            val newRemaining = total - newPaid
            val newStatus = if (newRemaining == 0L) DebtStatus.PAID else DebtStatus.PARTIAL
            val now = FieldValue.serverTimestamp()

            tx.update(
                debtRef,
                mapOf(
                    "paidAmountNgn" to newPaid,
                    "remainingNgn" to newRemaining,
                    "status" to newStatus.name,
                    "updatedAt" to now
                )
            )
            tx.set(
                payRef,
                mapOf(
                    "debtId" to debt.id,
                    "partyName" to debt.partyName,
                    "amountNgn" to amountNgn,
                    "method" to method.ifBlank { "CASH" },
                    "note" to note.trim().take(240),
                    "actorUid" to uid,
                    "actorName" to admin.displayName.take(80),
                    "createdAt" to now
                )
            )
            val (debitAcct, creditAcct) = if (debt.parsedPartyType == DebtPartyType.CUSTOMER) {
                method.ifBlank { "Cash Drawer" } to "Accounts Receivable"
            } else {
                "Accounts Payable" to method.ifBlank { "Cash Drawer" }
            }
            tx.set(
                jrnRef,
                mapOf(
                    "reference" to debt.id.uppercase(Locale.US),
                    "description" to "Debt payment: ${debt.partyName}".take(240),
                    "debitAccount" to debitAcct,
                    "creditAccount" to creditAcct,
                    "amountNgn" to amountNgn,
                    "category" to "DEBT",
                    "actorUid" to uid,
                    "actorName" to admin.displayName.take(80),
                    "createdAt" to now
                )
            )
        }.await()
    }

    // ---- Branches & Stock Transfers ----

    suspend fun saveBranch(
        code: String,
        name: String,
        city: String,
        address: String,
        managerName: String,
        phone: String
    ): Result<Unit> = safeCall(OperationType.CREATE, COL_BRANCHES) {
        requireUserId()
        val id = code.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_]"), "_").take(32).ifBlank { newDocId("BR") }
        val now = FieldValue.serverTimestamp()
        db.collection(COL_BRANCHES).document(id).set(
            mapOf(
                "code" to id,
                "name" to name.trim().take(80),
                "city" to city.trim().take(50),
                "address" to address.trim().take(200),
                "managerName" to managerName.trim().take(80),
                "phone" to phone.trim().take(30),
                "active" to true,
                "createdAt" to now,
                "updatedAt" to now
            )
        ).await()
    }

    suspend fun logStockTransfer(
        admin: UserProfile,
        product: ShopProduct,
        fromBranch: String,
        toBranch: String,
        quantity: Long,
        note: String
    ): Result<Unit> = safeCall(OperationType.CREATE, COL_TRANSFERS) {
        val uid = requireUserId()
        if (quantity <= 0L) throw IllegalArgumentException("Quantity must be greater than zero.")
        db.collection(COL_TRANSFERS).document(newDocId("trf")).set(
            mapOf(
                "productId" to product.id,
                "productName" to product.name.take(100),
                "fromBranch" to fromBranch.trim().take(50),
                "toBranch" to toBranch.trim().take(50),
                "quantity" to quantity,
                "note" to note.trim().take(240),
                "actorUid" to uid,
                "actorName" to admin.displayName.take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // ---- Deliveries ----

    suspend fun updateDelivery(
        deliveryId: String,
        riderName: String,
        riderPhone: String,
        status: DeliveryStatus
    ): Result<Unit> = safeCall(OperationType.UPDATE, "$COL_DELIVERIES/$deliveryId") {
        requireUserId()
        db.collection(COL_DELIVERIES).document(deliveryId).update(
            mapOf(
                "riderName" to riderName.trim().take(80),
                "riderPhone" to riderPhone.trim().take(30),
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // ---- China Imports & International Procurement ----

    suspend fun saveChinaImport(
        supplierName: String,
        productName: String,
        quantity: Long,
        shippingMode: String,
        rmbCostTotal: Long,
        ngnPerRmb: Long,
        freightCostNgn: Long,
        customsCostNgn: Long,
        localTransportNgn: Long,
        otherCostNgn: Long,
        targetSellingUnitNgn: Long
    ): Result<Unit> = safeCall(OperationType.CREATE, COL_IMPORTS) {
        val uid = requireUserId()
        val breakdown = computeChinaLandedCost(
            quantity, rmbCostTotal, ngnPerRmb,
            freightCostNgn, customsCostNgn, localTransportNgn, otherCostNgn,
            targetSellingUnitNgn
        )
        val id = newDocId("imp")
        val ref = "CN-${id.takeLast(6).uppercase(Locale.US)}"
        val now = FieldValue.serverTimestamp()
        db.collection(COL_IMPORTS).document(id).set(
            mapOf(
                "reference" to ref,
                "supplierName" to supplierName.trim().take(80),
                "productName" to productName.trim().take(100),
                "quantity" to quantity.coerceAtLeast(1L),
                "shippingMode" to shippingMode.uppercase(Locale.US).take(16),
                "rmbCostTotal" to rmbCostTotal.coerceAtLeast(0L),
                "ngnPerRmb" to ngnPerRmb.coerceAtLeast(1L),
                "productCostNgn" to breakdown.productCostNgn,
                "freightCostNgn" to freightCostNgn.coerceAtLeast(0L),
                "customsCostNgn" to customsCostNgn.coerceAtLeast(0L),
                "localTransportNgn" to localTransportNgn.coerceAtLeast(0L),
                "otherCostNgn" to otherCostNgn.coerceAtLeast(0L),
                "totalLandedCostNgn" to breakdown.totalLandedCostNgn,
                "unitLandedCostNgn" to breakdown.unitLandedCostNgn,
                "targetSellingUnitNgn" to targetSellingUnitNgn.coerceAtLeast(0L),
                "expectedTotalProfitNgn" to breakdown.expectedTotalProfitNgn,
                "status" to ImportStatus.ORDERED.name,
                "actorUid" to uid,
                "createdAt" to now,
                "updatedAt" to now
            )
        ).await()
    }

    suspend fun updateImportStatus(importId: String, status: ImportStatus): Result<Unit> =
        safeCall(OperationType.UPDATE, "$COL_IMPORTS/$importId") {
            requireUserId()
            db.collection(COL_IMPORTS).document(importId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // ---- Promotions & Settings ----

    suspend fun savePromotion(
        code: String,
        title: String,
        discountType: String,
        discountValue: Long,
        minOrderNgn: Long,
        flashSale: Boolean
    ): Result<Unit> = safeCall(OperationType.CREATE, COL_PROMOTIONS) {
        requireUserId()
        val normalized = code.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_]"), "").take(32)
        if (normalized.length < 2) throw IllegalArgumentException("Coupon code must be at least 2 characters.")
        val now = FieldValue.serverTimestamp()
        db.collection(COL_PROMOTIONS).document(normalized).set(
            mapOf(
                "code" to normalized,
                "title" to title.trim().take(80),
                "discountType" to if (discountType.equals("FIXED", true)) "FIXED" else "PERCENT",
                "discountValue" to discountValue.coerceAtLeast(1L),
                "minOrderNgn" to minOrderNgn.coerceAtLeast(0L),
                "flashSale" to flashSale,
                "active" to true,
                "createdAt" to now,
                "updatedAt" to now
            )
        ).await()
    }

    suspend fun togglePromotion(promoId: String, active: Boolean): Result<Unit> =
        safeCall(OperationType.UPDATE, "$COL_PROMOTIONS/$promoId") {
            requireUserId()
            db.collection(COL_PROMOTIONS).document(promoId).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun saveSettings(settings: ShopSettings): Result<Unit> =
        safeCall(OperationType.WRITE, "$COL_SETTINGS/$SETTINGS_DOC_ID") {
            requireUserId()
            db.collection(COL_SETTINGS).document(SETTINGS_DOC_ID).set(
                mapOf(
                    "businessName" to settings.businessName.trim().take(100).ifBlank { "BAQEER SMARTX LIMITED" },
                    "tagline" to settings.tagline.trim().take(120),
                    "currencyCode" to settings.currencyCode.ifBlank { "NGN" },
                    "defaultLanguage" to settings.defaultLanguage.ifBlank { ShopLanguage.ENGLISH.code },
                    "supportPhone" to settings.supportPhone.trim().take(30),
                    "storeAddress" to settings.storeAddress.trim().take(200),
                    "defaultDeliveryFeeNgn" to settings.defaultDeliveryFeeNgn.coerceAtLeast(0L),
                    "bankName" to settings.bankName.trim().take(80),
                    "accountName" to settings.accountName.trim().take(100),
                    "accountNumber" to settings.accountNumber.filter(Char::isDigit).take(20),
                    "logoUrl" to settings.logoUrl.trim(),
                    "receiptFooter" to settings.receiptFooter.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun saveCustomerNote(customerId: String, note: String): Result<Unit> =
        safeCall(OperationType.UPDATE, "$COL_CUSTOMERS/$customerId") {
            requireUserId()
            db.collection(COL_CUSTOMERS).document(customerId).update(
                mapOf("notes" to note.trim().take(400), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    // ---- Direct Buyer <-> Seller/Admin Chat ----

    fun observeChatThreads(isAdmin: Boolean, uid: String): Flow<List<ShopChatThread>> {
        if (isAdmin) {
            return observeQuery(db.collection(COL_CHATS), COL_CHATS)
        }
        return callbackFlow {
            var buyerThreads: List<ShopChatThread> = emptyList()
            var sellerThreads: List<ShopChatThread> = emptyList()

            fun emitMerged() {
                val merged = (buyerThreads + sellerThreads)
                    .associateBy { it.id }
                    .values
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                trySend(merged)
            }

            val buyerReg = db.collection(COL_CHATS)
                .whereEqualTo("buyerUid", uid)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, COL_CHATS)
                        return@addSnapshotListener
                    }
                    buyerThreads = snap?.documents.orEmpty().mapNotNull { doc ->
                        try {
                            doc.toObject(ShopChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Exception) { null }
                    }
                    emitMerged()
                }

            val sellerReg = db.collection(COL_CHATS)
                .whereEqualTo("sellerUid", uid)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, COL_CHATS)
                        return@addSnapshotListener
                    }
                    sellerThreads = snap?.documents.orEmpty().mapNotNull { doc ->
                        try {
                            doc.toObject(ShopChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Exception) { null }
                    }
                    emitMerged()
                }

            awaitClose {
                buyerReg.remove()
                sellerReg.remove()
            }
        }
    }

    fun observeChatMessages(chatId: String): Flow<List<ShopChatMessage>> {
        if (chatId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return observeQuery(
            db.collection(COL_CHATS).document(chatId).collection(COL_CHAT_MESSAGES)
                .orderBy("createdAt", Query.Direction.ASCENDING),
            "$COL_CHATS/$chatId/$COL_CHAT_MESSAGES"
        )
    }

    suspend fun startOrGetChatThread(
        buyer: UserProfile,
        product: ShopProduct?
    ): Result<ShopChatThread> = safeCall(OperationType.WRITE, COL_CHATS) {
        val uid = requireUserId()
        val sellerUid = product?.sellerUid?.takeIf { it.isNotBlank() } ?: "BAQEER"
        val sellerName = product?.sellerName?.takeIf { it.isNotBlank() } ?: "Baqeer SmartX"
        val prodId = product?.id?.takeIf { it.isNotBlank() } ?: "general"
        val threadId = "cht_${uid.take(12)}_${prodId.take(16)}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val ref = db.collection(COL_CHATS).document(threadId)
        val snap = ref.get().await()
        if (snap.exists()) {
            val existing = snap.toObject(ShopChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (existing != null) return@safeCall existing
        }
        val now = FieldValue.serverTimestamp()
        val data = mapOf(
            "productId" to prodId.take(128),
            "productName" to (product?.name ?: "General Inquiry").take(100),
            "buyerUid" to uid,
            "buyerName" to buyer.displayName.take(80),
            "sellerUid" to sellerUid.take(128),
            "sellerName" to sellerName.take(80),
            "lastMessage" to "",
            "lastSenderUid" to uid,
            "createdAt" to now,
            "updatedAt" to now
        )
        ref.set(data).await()
        ShopChatThread(
            id = threadId,
            productId = prodId,
            productName = product?.name ?: "General Inquiry",
            buyerUid = uid,
            buyerName = buyer.displayName,
            sellerUid = sellerUid,
            sellerName = sellerName
        )
    }

    suspend fun startOrGetShopChat(
        buyer: UserProfile,
        sellerUid: String,
        sellerName: String
    ): Result<ShopChatThread> = safeCall(OperationType.WRITE, COL_CHATS) {
        val uid = requireUserId()
        val cleanSellerUid = sellerUid.ifBlank { "BAQEER" }
        val cleanSellerName = sellerName.ifBlank { "Baqeer SmartX" }
        val threadId = "cht_${uid.take(12)}_shop_${cleanSellerUid.take(12)}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val ref = db.collection(COL_CHATS).document(threadId)
        val snap = ref.get().await()
        if (snap.exists()) {
            val existing = snap.toObject(ShopChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (existing != null) return@safeCall existing
        }
        val now = FieldValue.serverTimestamp()
        val data = mapOf(
            "productId" to "shop_${cleanSellerUid.take(40)}",
            "productName" to "$cleanSellerName • Direct Chat".take(100),
            "buyerUid" to uid,
            "buyerName" to buyer.displayName.take(80),
            "sellerUid" to cleanSellerUid.take(128),
            "sellerName" to cleanSellerName.take(80),
            "lastMessage" to "",
            "lastSenderUid" to uid,
            "createdAt" to now,
            "updatedAt" to now
        )
        ref.set(data).await()
        ShopChatThread(
            id = threadId,
            productId = "shop_${cleanSellerUid.take(40)}",
            productName = "$cleanSellerName • Direct Chat".take(100),
            buyerUid = uid,
            buyerName = buyer.displayName,
            sellerUid = cleanSellerUid,
            sellerName = cleanSellerName
        )
    }

    suspend fun sendChatMessage(
        chatId: String,
        sender: UserProfile,
        text: String
    ): Result<Unit> = safeCall(OperationType.CREATE, "$COL_CHATS/$chatId/$COL_CHAT_MESSAGES") {
        val uid = requireUserId()
        val clean = text.trim().take(800)
        if (clean.isEmpty()) throw IllegalArgumentException("Message cannot be empty.")
        val now = FieldValue.serverTimestamp()
        val threadRef = db.collection(COL_CHATS).document(chatId)
        val msgRef = threadRef.collection(COL_CHAT_MESSAGES).document(newDocId("msg"))
        val batch = db.batch()
        batch.set(
            msgRef,
            mapOf(
                "senderUid" to uid,
                "senderName" to sender.displayName.take(80),
                "text" to clean,
                "createdAt" to now
            )
        )
        batch.update(
            threadRef,
            mapOf(
                "lastMessage" to clean.take(160),
                "lastSenderUid" to uid,
                "updatedAt" to now
            )
        )
        batch.commit().await()
    }

    // ---- User & Company KYC Verification + Public Blue Badges ----

    fun observeMyKyc(uid: String): Flow<KycRecord?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection(COL_KYC).document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "$COL_KYC/$uid")
                    trySend(null)
                    return@addSnapshotListener
                }
                val record = try {
                    if (snap?.exists() == true) {
                        snap.toObject(KycRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                } catch (_: Exception) {
                    null
                }
                trySend(record)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllKyc(): Flow<List<KycRecord>> =
        observeQuery(db.collection(COL_KYC), COL_KYC)

    fun observeVerifiedBadges(): Flow<Map<String, VerifiedBadge>> = callbackFlow {
        val reg = db.collection(COL_VERIFIED_BADGES)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, COL_VERIFIED_BADGES)
                    trySend(emptyMap())
                    return@addSnapshotListener
                }
                val map = buildMap {
                    snap?.documents.orEmpty().forEach { doc ->
                        val b = try {
                            doc.toObject(VerifiedBadge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        } catch (_: Exception) {
                            null
                        }
                        if (b != null && b.verified) {
                            put(b.userId.ifBlank { doc.id }, b)
                        }
                    }
                }
                trySend(map)
            }
        awaitClose { reg.remove() }
    }

    suspend fun submitKyc(
        profile: UserProfile,
        kycType: KycType,
        fullName: String,
        idType: KycIdType,
        idNumber: String,
        companyName: String,
        rcNumber: String,
        tinNumber: String,
        businessAddress: String,
        documentImageUrl: String,
        cacDocImageUrl: String
    ): Result<Unit> = safeCall(OperationType.WRITE, "$COL_KYC/${profile.userId}") {
        val uid = requireUserId()
        val cleanName = fullName.trim().take(100)
        val cleanId = idNumber.trim().take(40)
        val cleanCompany = companyName.trim().take(100)
        val cleanRc = rcNumber.trim().take(40)
        if (cleanName.length < 2) throw IllegalArgumentException("Enter your full legal name.")
        if (cleanId.length < 4) throw IllegalArgumentException("Enter a valid ID number (minimum 4 characters).")
        if (kycType == KycType.COMPANY && (cleanCompany.length < 2 || cleanRc.length < 3)) {
            throw IllegalArgumentException("Company Name and CAC RC/BN Number are required for Company KYC.")
        }

        val kycRef = db.collection(COL_KYC).document(uid)
        val existingSnap = kycRef.get().await()
        val now = FieldValue.serverTimestamp()
        val baseData = mutableMapOf<String, Any>(
            "userId" to uid,
            "userName" to profile.displayName.take(80),
            "userEmail" to profile.email.take(160),
            "kycType" to kycType.name,
            "fullName" to cleanName,
            "idType" to idType.name,
            "idNumber" to cleanId,
            "companyName" to (if (kycType == KycType.COMPANY) cleanCompany else ""),
            "rcNumber" to (if (kycType == KycType.COMPANY) cleanRc else ""),
            "tinNumber" to (if (kycType == KycType.COMPANY) tinNumber.trim().take(40) else ""),
            "businessAddress" to businessAddress.trim().take(200),
            "documentImageUrl" to documentImageUrl,
            "cacDocImageUrl" to (if (kycType == KycType.COMPANY) cacDocImageUrl else ""),
            "status" to KycStatus.PENDING.name,
            "adminNote" to "",
            "reviewedByUid" to "",
            "updatedAt" to now
        )
        val batch = db.batch()
        if (existingSnap.exists()) {
            batch.update(kycRef, baseData)
        } else {
            baseData["createdAt"] = now
            batch.set(kycRef, baseData)
        }
        val label = if (kycType == KycType.COMPANY) "$cleanCompany (Company KYC)" else "${profile.displayName} (User KYC)"
        batch.set(
            db.collection(COL_NOTIFICATIONS).document(newDocId("ntf")),
            mapOf(
                "recipientUid" to "ADMIN_TEAM",
                "title" to "New KYC Submission".take(100),
                "message" to "$label submitted verification documents for review.".take(300),
                "type" to "KYC_STATUS_UPDATE",
                "read" to false,
                "referenceId" to uid,
                "createdAt" to now
            )
        )
        batch.commit().await()
    }

    suspend fun reviewKyc(
        record: KycRecord,
        approve: Boolean,
        adminNote: String,
        admin: UserProfile
    ): Result<Unit> = safeCall(OperationType.UPDATE, "$COL_KYC/${record.userId}") {
        requireUserId()
        val now = FieldValue.serverTimestamp()
        val targetUid = record.userId.ifBlank { record.id }
        val kycRef = db.collection(COL_KYC).document(targetUid)
        val badgeRef = db.collection(COL_VERIFIED_BADGES).document(targetUid)
        val batch = db.batch()
        batch.update(
            kycRef,
            mapOf(
                "status" to if (approve) KycStatus.APPROVED.name else KycStatus.REJECTED.name,
                "adminNote" to adminNote.trim().take(300),
                "reviewedByUid" to admin.userId,
                "reviewedAt" to now,
                "updatedAt" to now
            )
        )
        val badgeLabel = if (record.parsedType == KycType.COMPANY && record.companyName.isNotBlank()) {
            record.companyName.take(100)
        } else {
            record.fullName.ifBlank { record.userName }.take(100)
        }
        if (approve) {
            batch.set(
                badgeRef,
                mapOf(
                    "userId" to targetUid,
                    "badgeType" to record.parsedType.name,
                    "label" to badgeLabel.ifBlank { "Verified" },
                    "verified" to true,
                    "updatedAt" to now
                )
            )
        } else {
            batch.delete(badgeRef)
        }
        batch.set(
            db.collection(COL_NOTIFICATIONS).document(newDocId("ntf")),
            mapOf(
                "recipientUid" to targetUid,
                "title" to if (approve) "KYC Verified! Blue Badge Active" else "KYC Review Update",
                "message" to if (approve) {
                    "Your ${record.parsedType.label} is approved. Your blue verified checkmark is now live across SmartX Market & Chat."
                } else {
                    "Your KYC submission was rejected: ${adminNote.ifBlank { "Please re-submit clear documents." }}"
                }.take(300),
                "type" to "KYC_STATUS_UPDATE",
                "read" to false,
                "referenceId" to targetUid,
                "createdAt" to now
            )
        )
        batch.commit().await()
    }

    // ---- Product Reviews & Ratings ----

    fun observeReviews(): Flow<List<ShopReview>> =
        observeQuery(db.collection(COL_REVIEWS), COL_REVIEWS)

    suspend fun submitReview(
        profile: UserProfile,
        product: ShopProduct,
        rating: Int,
        comment: String
    ): Result<Unit> = safeCall(OperationType.CREATE, COL_REVIEWS) {
        val uid = requireUserId()
        val cleanComment = comment.trim().take(500)
        if (cleanComment.length < 2) throw IllegalArgumentException("Please write a short review comment.")
        val safeRating = rating.coerceIn(1, 5)
        val reviewId = newDocId("rev")
        db.collection(COL_REVIEWS).document(reviewId).set(
            mapOf(
                "productId" to product.id,
                "sellerUid" to product.sellerUid.ifBlank { "BAQEER" },
                "buyerUid" to uid,
                "buyerName" to profile.displayName.take(80),
                "rating" to safeRating,
                "comment" to cleanComment,
                "variantLabel" to product.variantLabel.take(60),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
