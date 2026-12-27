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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class VoucherRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_SUPER_ADMIN_EMAIL = "bkrlawal4@gmail.com"
        const val ADMIN_TEAM_RECIPIENT = "ADMIN_TEAM"
        const val MAX_REQUEST_QTY = 250L
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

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

    // --- BOOTSTRAP & PROFILE ---

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated."))
        val uid = currentUser.uid
        val email = (currentUser.email ?: "").trim().lowercase(Locale.ROOT)
        val path = "users/$uid"

        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: error("Failed to parse profile.")
            } else {
                val isSuperAdminEmail = email == BOOTSTRAPPED_SUPER_ADMIN_EMAIL && currentUser.isEmailVerified
                val role = if (isSuperAdminEmail) UserRole.SUPER_ADMIN.name else UserRole.AGENT.name
                val status = if (isSuperAdminEmail) AccountStatus.ACTIVE.name else AccountStatus.PENDING.name
                val displayName = (currentUser.displayName?.takeIf { it.isNotBlank() }
                    ?: email.substringBefore("@").ifBlank { "SmartX User" }).take(80)

                val payload = mapOf(
                    "userId" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "role" to role,
                    "status" to status,
                    "totalAssigned" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()

                // Claim any matching pending invite safely
                try {
                    val invites = db.collection("agent_invites")
                        .whereEqualTo("email", email)
                        .get()
                        .await()
                    invites.documents.firstOrNull()?.let { inv ->
                        if (inv.getString("status") == "INVITED") {
                            inv.reference.update(
                                mapOf(
                                    "status" to "CLAIMED",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                } catch (_: Exception) {
                    // Non-blocking invite claim
                }

                // Append audit entry
                writeAuditLogInternal(
                    actorUid = uid,
                    actorName = displayName,
                    actorRole = role,
                    action = "USER_REGISTERED",
                    targetType = "USER",
                    targetId = uid,
                    details = "Registered $email with role $role ($status)"
                )

                UserProfile(
                    id = uid,
                    userId = uid,
                    email = email,
                    displayName = displayName,
                    role = role,
                    status = status,
                    totalAssigned = 0L
                )
            }

            if (profile.isAdminTier && profile.parsedStatus == AccountStatus.ACTIVE) {
                seedDefaultPlansIfMissing()
            }

            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedDefaultPlansIfMissing() {
        val defaultPlans = listOf(
            Triple("plan_14h", "14H", Triple("14 Hours", 14L, 2.0)),
            Triple("plan_24h", "24H", Triple("24 Hours", 24L, 3.5)),
            Triple("plan_168h", "168H", Triple("Weekly (168 Hours)", 168L, 15.0))
        )
        defaultPlans.forEach { (id, code, info) ->
            val (name, hours, price) = info
            val ref = db.collection("voucher_plans").document(id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "planCode" to code,
                        "name" to name,
                        "durationHours" to hours,
                        "unitPrice" to price,
                        "currency" to "USD",
                        "description" to "High-speed hotspot access valid for $name.",
                        "active" to true,
                        "availableCount" to 0L,
                        "assignedCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    // --- OBSERVATION FLOWS ---

    fun observeOwnProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(OperationType.GET, "users/$userId", uid)
        )
    }

    fun observePlans(): Flow<List<VoucherPlan>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("voucher_plans")
                .snapshots()
                .map { qs ->
                    qs.toObjects(VoucherPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.durationHours }
                }
                .logAndRethrow(OperationType.LIST, "voucher_plans", uid)
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { qs ->
                    qs.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase(Locale.ROOT) }
                }
                .logAndRethrow(OperationType.LIST, "users", uid)
        )
    }

    fun observeAgentInvites(): Flow<List<AgentInvite>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("agent_invites")
                .snapshots()
                .map { qs ->
                    qs.toObjects(AgentInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "agent_invites", uid)
        )
    }

    fun observeAllVouchers(): Flow<List<Voucher>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("vouchers")
                .snapshots()
                .map { qs ->
                    qs.toObjects(Voucher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "vouchers", uid)
        )
    }

    fun observeAgentVouchers(agentUid: String): Flow<List<Voucher>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("vouchers")
                .whereEqualTo("assignedToAgentId", agentUid)
                .snapshots()
                .map { qs ->
                    qs.toObjects(Voucher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.assignedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "vouchers", uid)
        )
    }

    fun observeAllRequests(): Flow<List<VoucherRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("voucher_requests")
                .snapshots()
                .map { qs ->
                    qs.toObjects(VoucherRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "voucher_requests", uid)
        )
    }

    fun observeAgentRequests(agentUid: String): Flow<List<VoucherRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("voucher_requests")
                .whereEqualTo("agentId", agentUid)
                .snapshots()
                .map { qs ->
                    qs.toObjects(VoucherRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "voucher_requests", uid)
        )
    }

    fun observeAllEvents(): Flow<List<VoucherEvent>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("voucher_events")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { qs ->
                    qs.toObjects(VoucherEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.LIST, "voucher_events", uid)
        )
    }

    fun observeAgentEvents(agentUid: String): Flow<List<VoucherEvent>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("voucher_events")
                .whereEqualTo("agentId", agentUid)
                .snapshots()
                .map { qs ->
                    qs.toObjects(VoucherEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "voucher_events", uid)
        )
    }

    fun observeUploads(): Flow<List<UploadBatch>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("uploads")
                .snapshots()
                .map { qs ->
                    qs.toObjects(UploadBatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "uploads", uid)
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("audit_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { qs ->
                    qs.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.LIST, "audit_logs", uid)
        )
    }

    fun observeNotifications(recipientUid: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientUid", recipientUid)
                .snapshots()
                .map { qs ->
                    qs.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "notifications", uid)
        )
    }

    fun observeAllDataOrders(): Flow<List<DataOrder>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("data_orders")
                .snapshots()
                .map { qs ->
                    qs.toObjects(DataOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "data_orders", uid)
        )
    }

    fun observeUserDataOrders(buyerUid: String): Flow<List<DataOrder>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("data_orders")
                .whereEqualTo("buyerUid", buyerUid)
                .snapshots()
                .map { qs ->
                    qs.toObjects(DataOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "data_orders", uid)
        )
    }

    // --- ADMIN MUTATIONS ---

    suspend fun updatePlan(planId: String, unitPrice: Double, currency: String, description: String, active: Boolean): Result<Unit> =
        try {
            requireUserId()
            require(unitPrice >= 0.0) { "Price cannot be negative." }
            require(currency.isNotBlank() && currency.length <= 10) { "Invalid currency code." }
            db.collection("voucher_plans").document(planId).update(
                mapOf(
                    "unitPrice" to unitPrice,
                    "currency" to currency.trim().uppercase(Locale.ROOT),
                    "description" to description.trim().take(200),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "voucher_plans/$planId")
            Result.failure(e)
        }

    suspend fun uploadVoucherCodes(
        adminProfile: UserProfile,
        plan: VoucherPlan,
        fileName: String,
        extractedCodes: List<String>,
        inFileDuplicates: Int,
        onProgress: (String) -> Unit = {}
    ): Result<UploadResultSummary> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!adminProfile.isAdminTier) {
            return Result.failure(SecurityException("Only Admins can upload voucher stock."))
        }
        return try {
            val batchId = newDocId("batch")
            val normalizedCodes = extractedCodes
                .map { it.trim().uppercase(Locale.ROOT) }
                .filter { it.length in 4..64 }
                .distinct()

            // Single bulk query to detect existing deterministic voucher IDs instead of N sequential reads
            onProgress("Checking existing stock for duplicates...")
            val existingIds = db.collection("vouchers")
                .get()
                .await()
                .documents
                .mapTo(HashSet()) { it.id }

            val newCodes = mutableListOf<Pair<String, String>>() // docId to code
            var dbDuplicates = 0
            for (code in normalizedCodes) {
                val docId = PdfVoucherExtractor.deterministicVoucherDocId(code)
                if (docId in existingIds) {
                    dbDuplicates++
                } else {
                    newCodes.add(docId to code)
                }
            }

            // Insert unique vouchers in atomic Firestore write batches (<= 250 writes each)
            val chunks = newCodes.chunked(250)
            var savedSoFar = 0
            for (chunk in chunks) {
                val nextCount = savedSoFar + chunk.size
                onProgress("Saving vouchers $nextCount / ${newCodes.size}...")
                val wb = db.batch()
                for ((docId, code) in chunk) {
                    val vRef = db.collection("vouchers").document(docId)
                    wb.set(
                        vRef,
                        mapOf(
                            "code" to code,
                            "planId" to plan.id,
                            "planName" to plan.name,
                            "durationHours" to plan.durationHours,
                            "uploadBatchId" to batchId,
                            "status" to VoucherStatus.AVAILABLE.name,
                            "assignedToAgentId" to "",
                            "assignedToAgentName" to "",
                            "assignedRequestId" to "",
                            "assignedDateKey" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                wb.commit().await()
                savedSoFar = nextCount
            }

            onProgress("Updating plan stock & audit log...")
            val totalDupes = inFileDuplicates + dbDuplicates
            val status = when {
                newCodes.isEmpty() -> "EMPTY"
                totalDupes > 0 -> "PARTIAL"
                else -> "COMPLETED"
            }

            val finalBatch = db.batch()
            if (newCodes.isNotEmpty()) {
                finalBatch.update(
                    db.collection("voucher_plans").document(plan.id),
                    mapOf(
                        "availableCount" to FieldValue.increment(newCodes.size.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            finalBatch.set(
                db.collection("uploads").document(batchId),
                mapOf(
                    "fileName" to fileName.trim().take(150).ifBlank { "upload.pdf" },
                    "planId" to plan.id,
                    "planName" to plan.name,
                    "totalExtracted" to (extractedCodes.size + inFileDuplicates).toLong(),
                    "uniqueInserted" to newCodes.size.toLong(),
                    "duplicatesSkipped" to totalDupes.toLong(),
                    "uploadedByUid" to uid,
                    "uploadedByName" to adminProfile.displayName.take(80),
                    "status" to status,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            finalBatch.set(
                db.collection("voucher_events").document(newDocId("evt")),
                mapOf(
                    "planId" to plan.id,
                    "planName" to plan.name,
                    "eventType" to "UPLOADED",
                    "actorUid" to uid,
                    "actorName" to adminProfile.displayName.take(80),
                    "actorRole" to adminProfile.role,
                    "agentId" to "",
                    "agentName" to "",
                    "quantity" to newCodes.size.toLong(),
                    "dateKey" to todayDateKey(),
                    "details" to "Imported ${newCodes.size} unique codes from $fileName ($totalDupes duplicates skipped)".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            finalBatch.set(
                db.collection("audit_logs").document(newDocId("log")),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to adminProfile.displayName.take(80),
                    "actorRole" to adminProfile.role,
                    "action" to "UPLOAD_VOUCHERS",
                    "targetType" to "UPLOAD",
                    "targetId" to batchId,
                    "details" to "Uploaded ${newCodes.size} unique codes to ${plan.name} from $fileName ($totalDupes duplicates blocked)".take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            finalBatch.commit().await()

            Result.success(
                UploadResultSummary(
                    fileName = fileName,
                    planName = plan.name,
                    totalExtracted = extractedCodes.size + inFileDuplicates,
                    uniqueInserted = newCodes.size,
                    duplicatesSkipped = totalDupes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "vouchers")
            Result.failure(e)
        }
    }

    /**
     * STRICT ATOMIC APPROVAL TRANSACTION:
     * 1. Queries candidate AVAILABLE vouchers for the requested plan.
     * 2. Inside a single Firestore runTransaction (optimistic row-level locking):
     *    - Re-reads request (must be PENDING).
     *    - Re-reads plan (must have sufficient availableCount).
     *    - Re-reads agent (must be ACTIVE).
     *    - Re-reads EVERY candidate voucher (must still be AVAILABLE).
     * 3. Fails atomically with InsufficientStockException if fewer than requested exist (ZERO partial assignment).
     * 4. Assigns exact requested quantity, updates plan & agent counters, logs event, notification, and audit entry.
     */
    suspend fun approveVoucherRequestAtomic(
        adminProfile: UserProfile,
        request: VoucherRequest,
        adminNote: String = ""
    ): Result<Int> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!adminProfile.isAdminTier) {
            return Result.failure(SecurityException("Only Admins can approve requests."))
        }
        return try {
            val qty = request.quantityRequested.toInt()
            require(qty in 1..MAX_REQUEST_QTY.toInt()) { "Invalid request quantity." }

            // Gather candidate voucher refs outside transaction (verified strictly inside tx!)
            val candidatesSnapshot = db.collection("vouchers")
                .whereEqualTo("planId", request.planId)
                .whereEqualTo("status", VoucherStatus.AVAILABLE.name)
                .limit(qty.toLong())
                .get()
                .await()

            val candidateRefs = candidatesSnapshot.documents.map { it.reference }
            if (candidateRefs.size < qty) {
                throw InsufficientStockException(
                    "Insufficient stock for ${request.planName}. Requested: $qty, Available: ${candidateRefs.size}. No vouchers assigned."
                )
            }

            val reqRef = db.collection("voucher_requests").document(request.id)
            val planRef = db.collection("voucher_plans").document(request.planId)
            val agentRef = db.collection("users").document(request.agentId)
            val dateKey = todayDateKey()
            val eventRef = db.collection("voucher_events").document(newDocId("evt"))
            val notifRef = db.collection("notifications").document(newDocId("ntf"))
            val auditRef = db.collection("audit_logs").document(newDocId("log"))

            db.runTransaction { tx ->
                // 1. All reads MUST happen before any writes in a Firestore transaction
                val txReq = tx.get(reqRef)
                val txPlan = tx.get(planRef)
                val txAgent = tx.get(agentRef)
                val txVouchers = candidateRefs.map { tx.get(it) }

                if (!txReq.exists() || txReq.getString("status") != RequestStatus.PENDING.name) {
                    throw IllegalStateException("This request has already been processed.")
                }
                if (!txPlan.exists()) {
                    throw IllegalStateException("Voucher plan no longer exists.")
                }
                if (!txAgent.exists() || txAgent.getString("status") != AccountStatus.ACTIVE.name) {
                    throw IllegalStateException("Cannot approve: Agent account is not active.")
                }

                val availableNow = txPlan.getLong("availableCount") ?: 0L
                val assignedNow = txPlan.getLong("assignedCount") ?: 0L
                val agentTotal = txAgent.getLong("totalAssigned") ?: 0L

                val stillAvailable = txVouchers.filter {
                    it.exists() && it.getString("status") == VoucherStatus.AVAILABLE.name
                }
                if (stillAvailable.size < qty || availableNow < qty.toLong()) {
                    throw InsufficientStockException(
                        "Stock changed concurrently. Requested: $qty, Available: ${minOf(stillAvailable.size.toLong(), availableNow)}. Transaction aborted with zero partial assignment."
                    )
                }

                // 2. All writes execute atomically in a single commit
                for (vSnap in stillAvailable) {
                    tx.update(
                        vSnap.reference,
                        mapOf(
                            "status" to VoucherStatus.ASSIGNED.name,
                            "assignedToAgentId" to request.agentId,
                            "assignedToAgentName" to request.agentName.take(80),
                            "assignedRequestId" to request.id,
                            "assignedDateKey" to dateKey,
                            "assignedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val reqUpdate = mutableMapOf<String, Any>(
                    "status" to RequestStatus.APPROVED.name,
                    "quantityAssigned" to qty.toLong(),
                    "reviewedByUid" to uid,
                    "reviewedByName" to adminProfile.displayName.take(80),
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (adminNote.isNotBlank()) {
                    reqUpdate["adminNote"] = adminNote.trim().take(300)
                }
                tx.update(reqRef, reqUpdate)

                tx.update(
                    planRef,
                    mapOf(
                        "availableCount" to (availableNow - qty.toLong()).coerceAtLeast(0L),
                        "assignedCount" to assignedNow + qty.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    agentRef,
                    mapOf(
                        "totalAssigned" to agentTotal + qty.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    eventRef,
                    mapOf(
                        "planId" to request.planId,
                        "planName" to request.planName,
                        "eventType" to "REQUEST_APPROVED",
                        "actorUid" to uid,
                        "actorName" to adminProfile.displayName.take(80),
                        "actorRole" to adminProfile.role,
                        "agentId" to request.agentId,
                        "agentName" to request.agentName.take(80),
                        "requestId" to request.id,
                        "quantity" to qty.toLong(),
                        "dateKey" to dateKey,
                        "details" to "Atomically assigned $qty × ${request.planName} vouchers to ${request.agentName}".take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to request.agentId,
                        "title" to "Request Approved ($qty × ${request.planName})".take(100),
                        "message" to "Your request has been approved and $qty vouchers are ready in your dashboard.".take(300),
                        "type" to "REQUEST_APPROVED",
                        "read" to false,
                        "referenceId" to request.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    auditRef,
                    mapOf(
                        "actorUid" to uid,
                        "actorName" to adminProfile.displayName.take(80),
                        "actorRole" to adminProfile.role,
                        "action" to "APPROVE_REQUEST",
                        "targetType" to "REQUEST",
                        "targetId" to request.id,
                        "details" to "Approved request for ${request.agentName}: assigned $qty × ${request.planName}".take(400),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                qty
            }.await()

            Result.success(qty)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "voucher_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun rejectVoucherRequest(
        adminProfile: UserProfile,
        request: VoucherRequest,
        reason: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!adminProfile.isAdminTier) {
            return Result.failure(SecurityException("Only Admins can reject requests."))
        }
        return try {
            val reqRef = db.collection("voucher_requests").document(request.id)
            val eventRef = db.collection("voucher_events").document(newDocId("evt"))
            val notifRef = db.collection("notifications").document(newDocId("ntf"))
            val auditRef = db.collection("audit_logs").document(newDocId("log"))
            val cleanReason = reason.trim().ifBlank { "Rejected by Administrator" }.take(300)

            db.runTransaction { tx ->
                val txReq = tx.get(reqRef)
                if (!txReq.exists() || txReq.getString("status") != RequestStatus.PENDING.name) {
                    throw IllegalStateException("This request has already been processed.")
                }
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to RequestStatus.REJECTED.name,
                        "quantityAssigned" to 0L,
                        "adminNote" to cleanReason,
                        "reviewedByUid" to uid,
                        "reviewedByName" to adminProfile.displayName.take(80),
                        "reviewedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    eventRef,
                    mapOf(
                        "planId" to request.planId,
                        "planName" to request.planName,
                        "eventType" to "REQUEST_REJECTED",
                        "actorUid" to uid,
                        "actorName" to adminProfile.displayName.take(80),
                        "actorRole" to adminProfile.role,
                        "agentId" to request.agentId,
                        "agentName" to request.agentName.take(80),
                        "requestId" to request.id,
                        "quantity" to 0L,
                        "dateKey" to todayDateKey(),
                        "details" to "Rejected request for ${request.quantityRequested} × ${request.planName}: $cleanReason".take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to request.agentId,
                        "title" to "Request Rejected (${request.planName})".take(100),
                        "message" to "Reason: $cleanReason".take(300),
                        "type" to "REQUEST_REJECTED",
                        "read" to false,
                        "referenceId" to request.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    auditRef,
                    mapOf(
                        "actorUid" to uid,
                        "actorName" to adminProfile.displayName.take(80),
                        "actorRole" to adminProfile.role,
                        "action" to "REJECT_REQUEST",
                        "targetType" to "REQUEST",
                        "targetId" to request.id,
                        "details" to "Rejected request ${request.id} for ${request.agentName}: $cleanReason".take(400),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "voucher_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun createAgentInvite(
        adminProfile: UserProfile,
        email: String,
        displayName: String,
        phone: String,
        branch: String,
        role: UserRole
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)
        if (!normalizedEmail.contains("@") || normalizedEmail.length > 160) {
            return Result.failure(IllegalArgumentException("Enter a valid Google email address."))
        }
        if (displayName.isBlank()) {
            return Result.failure(IllegalArgumentException("Display name is required."))
        }
        val assignedRole = if (role == UserRole.ADMIN && adminProfile.isSuperAdmin) UserRole.ADMIN else UserRole.AGENT
        return try {
            val inviteId = newDocId("inv")
            val wb = db.batch()
            val payload = mutableMapOf<String, Any>(
                "email" to normalizedEmail,
                "displayName" to displayName.trim().take(80),
                "role" to assignedRole.name,
                "status" to "INVITED",
                "invitedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank()) payload["phone"] = phone.trim().take(30)
            if (branch.isNotBlank()) payload["branch"] = branch.trim().take(60)
            wb.set(db.collection("agent_invites").document(inviteId), payload)
            wb.set(
                db.collection("audit_logs").document(newDocId("log")),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to adminProfile.displayName.take(80),
                    "actorRole" to adminProfile.role,
                    "action" to "CREATE_AGENT_INVITE",
                    "targetType" to "INVITE",
                    "targetId" to inviteId,
                    "details" to "Pre-authorized $normalizedEmail as ${assignedRole.label}".take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "agent_invites")
            Result.failure(e)
        }
    }

    suspend fun updateAgentStatus(
        adminProfile: UserProfile,
        targetUser: UserProfile,
        newStatus: AccountStatus
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val wb = db.batch()
            wb.update(
                db.collection("users").document(targetUser.userId),
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("notifications").document(newDocId("ntf")),
                mapOf(
                    "recipientUid" to targetUser.userId,
                    "title" to "Account Status Updated",
                    "message" to "Your account status is now ${newStatus.label}.".take(300),
                    "type" to "ACCOUNT_STATUS",
                    "read" to false,
                    "referenceId" to targetUser.userId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("audit_logs").document(newDocId("log")),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to adminProfile.displayName.take(80),
                    "actorRole" to adminProfile.role,
                    "action" to "UPDATE_USER_STATUS",
                    "targetType" to "USER",
                    "targetId" to targetUser.userId,
                    "details" to "Changed ${targetUser.email} status to ${newStatus.name}".take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${targetUser.userId}")
            Result.failure(e)
        }
    }

    suspend fun updateUserRole(
        superAdmin: UserProfile,
        targetUser: UserProfile,
        newRole: UserRole
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!superAdmin.isSuperAdmin) {
            return Result.failure(SecurityException("Only Super Admin can change user roles."))
        }
        return try {
            val wb = db.batch()
            wb.update(
                db.collection("users").document(targetUser.userId),
                mapOf(
                    "role" to newRole.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("audit_logs").document(newDocId("log")),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to superAdmin.displayName.take(80),
                    "actorRole" to superAdmin.role,
                    "action" to "UPDATE_USER_ROLE",
                    "targetType" to "USER",
                    "targetId" to targetUser.userId,
                    "details" to "Changed ${targetUser.email} role to ${newRole.name}".take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${targetUser.userId}")
            Result.failure(e)
        }
    }

    // --- AGENT MUTATIONS ---

    suspend fun submitVoucherRequest(
        agentProfile: UserProfile,
        plan: VoucherPlan,
        quantity: Long,
        note: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (agentProfile.parsedStatus != AccountStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Your account must be active to request vouchers."))
        }
        if (quantity !in 1..MAX_REQUEST_QTY) {
            return Result.failure(IllegalArgumentException("Quantity must be between 1 and $MAX_REQUEST_QTY."))
        }
        return try {
            val reqId = newDocId("req")
            val payload = mutableMapOf<String, Any>(
                "agentId" to uid,
                "agentName" to agentProfile.displayName.take(80),
                "agentEmail" to agentProfile.email.take(160),
                "planId" to plan.id,
                "planName" to plan.name,
                "durationHours" to plan.durationHours,
                "quantityRequested" to quantity,
                "quantityAssigned" to 0L,
                "status" to RequestStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (note.isNotBlank()) payload["note"] = note.trim().take(300)

            val wb = db.batch()
            wb.set(db.collection("voucher_requests").document(reqId), payload)
            wb.set(
                db.collection("notifications").document(newDocId("ntf")),
                mapOf(
                    "recipientUid" to ADMIN_TEAM_RECIPIENT,
                    "title" to "New Voucher Request".take(100),
                    "message" to "${agentProfile.displayName} requested $quantity × ${plan.name}".take(300),
                    "type" to "REQUEST_SUBMITTED",
                    "read" to false,
                    "referenceId" to reqId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("audit_logs").document(newDocId("log")),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to agentProfile.displayName.take(80),
                    "actorRole" to agentProfile.role,
                    "action" to "SUBMIT_REQUEST",
                    "targetType" to "REQUEST",
                    "targetId" to reqId,
                    "details" to "Submitted PENDING request for $quantity × ${plan.name}".take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "voucher_requests")
            Result.failure(e)
        }
    }

    suspend fun markVoucherStatus(
        agentProfile: UserProfile,
        voucher: Voucher,
        newStatus: VoucherStatus,
        issueNote: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        require(newStatus == VoucherStatus.WORKING || newStatus == VoucherStatus.NOT_WORKING) {
            "Invalid voucher status selection."
        }
        return try {
            val update = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (issueNote.isNotBlank()) update["issueNote"] = issueNote.trim().take(240)
            else if (newStatus == VoucherStatus.WORKING) update["issueNote"] = ""

            val eventType = if (newStatus == VoucherStatus.WORKING) "MARKED_WORKING" else "MARKED_NOT_WORKING"
            val wb = db.batch()
            wb.update(db.collection("vouchers").document(voucher.id), update)
            wb.set(
                db.collection("voucher_events").document(newDocId("evt")),
                mapOf(
                    "voucherId" to voucher.id,
                    "voucherCode" to voucher.code,
                    "planId" to voucher.planId,
                    "planName" to voucher.planName,
                    "eventType" to eventType,
                    "actorUid" to uid,
                    "actorName" to agentProfile.displayName.take(80),
                    "actorRole" to agentProfile.role,
                    "agentId" to uid,
                    "agentName" to agentProfile.displayName.take(80),
                    "requestId" to voucher.assignedRequestId,
                    "quantity" to 1L,
                    "dateKey" to todayDateKey(),
                    "details" to if (newStatus == VoucherStatus.WORKING)
                        "Verified voucher ${voucher.code} as WORKING"
                    else
                        "Reported voucher ${voucher.code} NOT WORKING: ${issueNote.ifBlank { "No details" }}".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("audit_logs").document(newDocId("log")),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to agentProfile.displayName.take(80),
                    "actorRole" to agentProfile.role,
                    "action" to eventType,
                    "targetType" to "VOUCHER",
                    "targetId" to voucher.id,
                    "details" to "Voucher ${voucher.code} marked ${newStatus.name}".take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "vouchers/${voucher.id}")
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(displayName: String, phone: String, branch: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (displayName.isBlank()) return Result.failure(IllegalArgumentException("Name cannot be empty."))
        return try {
            val map = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank()) map["phone"] = phone.trim().take(30)
            if (branch.isNotBlank()) map["branch"] = branch.trim().take(60)
            db.collection("users").document(uid).update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- MOBILE DATA ORDERS (MTN, AIRTEL, GLO, 9MOBILE) ---

    suspend fun submitDataOrder(
        buyerProfile: UserProfile,
        bundle: DataBundle,
        rawPhone: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (buyerProfile.parsedStatus != AccountStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Your account must be active to place data orders."))
        }
        val cleanPhone = rawPhone.filter { it.isDigit() || it == '+' }.take(16)
        if (cleanPhone.count { it.isDigit() } !in 10..15) {
            return Result.failure(IllegalArgumentException("Enter a valid Nigerian phone number (e.g. 08031234567)."))
        }
        return try {
            val orderId = newDocId("data")
            val wb = db.batch()
            wb.set(
                db.collection("data_orders").document(orderId),
                mapOf(
                    "buyerUid" to uid,
                    "buyerName" to buyerProfile.displayName.take(80),
                    "buyerEmail" to buyerProfile.email.take(160),
                    "network" to bundle.network.shortCode,
                    "phoneNumber" to cleanPhone,
                    "bundleId" to bundle.id,
                    "bundleLabel" to bundle.label.take(80),
                    "dataSize" to bundle.dataSize.take(24),
                    "validity" to bundle.validity.take(32),
                    "priceNgn" to bundle.priceNgn,
                    "status" to DataOrderStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            wb.set(
                db.collection("notifications").document(newDocId("ntf")),
                mapOf(
                    "recipientUid" to ADMIN_TEAM_RECIPIENT,
                    "title" to "New ${bundle.network.displayName} Data Order".take(100),
                    "message" to "${buyerProfile.displayName} ordered ${bundle.label} for $cleanPhone (₦${bundle.priceNgn})".take(300),
                    "type" to "DATA_ORDER_SUBMITTED",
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
                    "action" to "SUBMIT_DATA_ORDER",
                    "targetType" to "DATA_ORDER",
                    "targetId" to orderId,
                    "details" to "Submitted PENDING ${bundle.network.displayName} ${bundle.dataSize} order for $cleanPhone (₦${bundle.priceNgn})".take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            wb.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "data_orders")
            Result.failure(e)
        }
    }

    suspend fun processDataOrder(
        adminProfile: UserProfile,
        order: DataOrder,
        targetStatus: DataOrderStatus,
        adminNote: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!adminProfile.isAdminTier) {
            return Result.failure(SecurityException("Only Admins can process mobile data orders."))
        }
        require(targetStatus == DataOrderStatus.COMPLETED || targetStatus == DataOrderStatus.REJECTED) {
            "Order can only be marked Completed or Rejected."
        }
        return try {
            val orderRef = db.collection("data_orders").document(order.id)
            val notifRef = db.collection("notifications").document(newDocId("ntf"))
            val auditRef = db.collection("audit_logs").document(newDocId("log"))
            val cleanNote = adminNote.trim().take(300)

            db.runTransaction { tx ->
                val txOrder = tx.get(orderRef)
                if (!txOrder.exists() || txOrder.getString("status") != DataOrderStatus.PENDING.name) {
                    throw IllegalStateException("This data order has already been processed.")
                }
                val update = mutableMapOf<String, Any>(
                    "status" to targetStatus.name,
                    "processedByUid" to uid,
                    "processedByName" to adminProfile.displayName.take(80),
                    "processedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote.isNotEmpty()) {
                    update["adminNote"] = cleanNote
                }
                tx.update(orderRef, update)

                val statusLabel = if (targetStatus == DataOrderStatus.COMPLETED) "Completed" else "Rejected"
                val notifMessage = buildString {
                    append("${order.bundleLabel} for ${order.phoneNumber} is now $statusLabel.")
                    if (cleanNote.isNotEmpty()) append(" Note: $cleanNote")
                }.take(300)

                tx.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to order.buyerUid,
                        "title" to "Data Order $statusLabel".take(100),
                        "message" to notifMessage,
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
                        "action" to "PROCESS_DATA_ORDER_${targetStatus.name}",
                        "targetType" to "DATA_ORDER",
                        "targetId" to order.id,
                        "details" to "Marked ${order.bundleLabel} for ${order.phoneNumber} as $statusLabel".take(400),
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

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }

    private suspend fun writeAuditLogInternal(
        actorUid: String,
        actorName: String,
        actorRole: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        try {
            db.collection("audit_logs").document(newDocId("log")).set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to actorName.take(80),
                    "actorRole" to actorRole.take(20),
                    "action" to action.take(80),
                    "targetType" to targetType.take(40),
                    "targetId" to targetId.take(128),
                    "details" to details.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "audit_logs")
        }
    }
}
