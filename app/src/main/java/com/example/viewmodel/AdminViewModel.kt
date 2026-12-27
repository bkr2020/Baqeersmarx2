package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountStatus
import com.example.data.AgentInvite
import com.example.data.AppNotification
import com.example.data.AssignmentReportRow
import com.example.data.AuditLog
import com.example.data.DataBundle
import com.example.data.DataOrder
import com.example.data.DataOrderStatus
import com.example.data.ExtractedCodesResult
import com.example.data.MobileNetwork
import com.example.data.OrderType
import com.example.data.PdfVoucherExtractor
import com.example.data.PlanReportRow
import com.example.data.ReportExporter
import com.example.data.ReportPeriod
import com.example.data.ReportSnapshot
import com.example.data.RequestStatus
import com.example.data.UploadBatch
import com.example.data.UploadResultSummary
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.Voucher
import com.example.data.VoucherEvent
import com.example.data.VoucherPlan
import com.example.data.VoucherRepository
import com.example.data.VoucherRequest
import com.example.data.VoucherStatus
import com.example.data.WalletAccount
import com.example.data.WalletRepository
import com.example.data.WalletTransaction
import com.example.data.friendlyErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AdminUiMessage(
    val text: String,
    val isError: Boolean = false
)

data class AdminActionState(
    val isBusy: Boolean = false,
    val busyLabel: String = "",
    val message: AdminUiMessage? = null,
    val pendingUploadPreview: ExtractedCodesResult? = null,
    val pendingUploadPlanId: String? = null,
    val lastUploadSummary: UploadResultSummary? = null
)

class AdminViewModel(
    private val repository: VoucherRepository,
    private val adminProfile: UserProfile,
    private val walletRepository: WalletRepository
) : ViewModel() {

    private val _actionState = MutableStateFlow(AdminActionState())
    val actionState: StateFlow<AdminActionState> = _actionState.asStateFlow()

    init {
        viewModelScope.launch {
            walletRepository.autoProvisionVirtualAccountIfNeeded(adminProfile)
        }
    }

    private fun <T> Flow<List<T>>.asSafeStateFlow(): StateFlow<List<T>> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            _actionState.update {
                it.copy(
                    message = AdminUiMessage(
                        friendlyErrorMessage(fsError ?: error, "Unable to sync live records."),
                        isError = true
                    )
                )
            }
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val plans: StateFlow<List<VoucherPlan>> = repository.observePlans().asSafeStateFlow()
    val users: StateFlow<List<UserProfile>> = repository.observeAllUsers().asSafeStateFlow()
    val invites: StateFlow<List<AgentInvite>> = repository.observeAgentInvites().asSafeStateFlow()
    val vouchers: StateFlow<List<Voucher>> = repository.observeAllVouchers().asSafeStateFlow()
    val requests: StateFlow<List<VoucherRequest>> = repository.observeAllRequests().asSafeStateFlow()
    val events: StateFlow<List<VoucherEvent>> = repository.observeAllEvents().asSafeStateFlow()
    val uploads: StateFlow<List<UploadBatch>> = repository.observeUploads().asSafeStateFlow()
    val auditLogs: StateFlow<List<AuditLog>> = repository.observeAuditLogs().asSafeStateFlow()
    val dataOrders: StateFlow<List<DataOrder>> = repository.observeAllDataOrders().asSafeStateFlow()
    val ownWallet: StateFlow<WalletAccount?> = walletRepository.observeOwnWallet(adminProfile.userId)
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    val allWallets: StateFlow<List<WalletAccount>> = walletRepository.observeAllWallets().asSafeStateFlow()
    val walletTransactions: StateFlow<List<WalletTransaction>> = walletRepository.observeAllTransactions().asSafeStateFlow()
    val notifications: StateFlow<List<AppNotification>> =
        repository.observeNotifications(VoucherRepository.ADMIN_TEAM_RECIPIENT).asSafeStateFlow()

    fun clearMessage() {
        _actionState.update { it.copy(message = null) }
    }

    fun clearUploadPreview() {
        _actionState.update { it.copy(pendingUploadPreview = null, pendingUploadPlanId = null) }
    }

    fun extractCodesFromUri(context: Context, uri: Uri, planId: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Extracting voucher codes from document...") }
            val result = withContext(Dispatchers.IO) {
                PdfVoucherExtractor.extractFromUri(context.applicationContext, uri) { progress ->
                    _actionState.update { it.copy(busyLabel = progress) }
                }
            }
            result.onSuccess { extracted ->
                if (extracted.uniqueCodes.isEmpty()) {
                    _actionState.update {
                        it.copy(
                            isBusy = false,
                            message = AdminUiMessage(
                                "No valid voucher codes were detected in ${extracted.fileName}. Try a text-based PDF or paste codes manually.",
                                isError = true
                            )
                        )
                    }
                } else {
                    _actionState.update {
                        it.copy(
                            isBusy = false,
                            pendingUploadPreview = extracted,
                            pendingUploadPlanId = planId
                        )
                    }
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Failed to read PDF file."), isError = true)
                    )
                }
            }
        }
    }

    fun previewManualCodes(rawText: String, planId: String) {
        val extracted = PdfVoucherExtractor.extractFromRawText(rawText, "manual_entry.txt")
        if (extracted.uniqueCodes.isEmpty()) {
            _actionState.update {
                it.copy(
                    message = AdminUiMessage(
                        "No valid voucher codes found. Enter codes like SX14-8829A (6–24 characters).",
                        isError = true
                    )
                )
            }
            return
        }
        _actionState.update {
            it.copy(pendingUploadPreview = extracted, pendingUploadPlanId = planId)
        }
    }

    fun confirmUpload(plan: VoucherPlan) {
        val preview = _actionState.value.pendingUploadPreview ?: return
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Checking duplicates & saving to ${plan.name}...") }
            val res = repository.uploadVoucherCodes(
                adminProfile = adminProfile,
                plan = plan,
                fileName = preview.fileName,
                extractedCodes = preview.uniqueCodes,
                inFileDuplicates = preview.inFileDuplicates,
                onProgress = { progress ->
                    _actionState.update { it.copy(busyLabel = progress) }
                }
            )
            res.onSuccess { summary ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        pendingUploadPreview = null,
                        pendingUploadPlanId = null,
                        lastUploadSummary = summary,
                        message = AdminUiMessage(
                            "Imported ${summary.uniqueInserted} unique codes to ${summary.planName} (${summary.duplicatesSkipped} duplicates skipped)."
                        )
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Failed to upload vouchers."), isError = true)
                    )
                }
            }
        }
    }

    fun approveRequest(request: VoucherRequest, note: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Running atomic approval transaction...") }
            val res = repository.approveVoucherRequestAtomic(adminProfile, request, note)
            res.onSuccess { assigned ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage("Approved! Atomically assigned $assigned × ${request.planName} to ${request.agentName}.")
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Approval failed."), isError = true)
                    )
                }
            }
        }
    }

    fun rejectRequest(request: VoucherRequest, reason: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Rejecting request...") }
            val res = repository.rejectVoucherRequest(adminProfile, request, reason)
            res.onSuccess {
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage("Request rejected and recorded in audit log.")
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Rejection failed."), isError = true)
                    )
                }
            }
        }
    }

    fun inviteAgent(email: String, displayName: String, phone: String, branch: String, role: UserRole) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Creating authorized invite...") }
            val res = repository.createAgentInvite(adminProfile, email, displayName, phone, branch, role)
            res.onSuccess {
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage("Created invite for $displayName ($email).")
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Could not create invite."), isError = true)
                    )
                }
            }
        }
    }

    fun updateUserStatus(target: UserProfile, status: AccountStatus) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Updating account status...") }
            val res = repository.updateAgentStatus(adminProfile, target, status)
            res.onSuccess {
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage("${target.displayName} is now ${status.label}.")
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Could not update status."), isError = true)
                    )
                }
            }
        }
    }

    fun updateUserRole(target: UserProfile, role: UserRole) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Updating user role...") }
            val res = repository.updateUserRole(adminProfile, target, role)
            res.onSuccess {
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage("${target.displayName} role changed to ${role.label}.")
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Role update failed."), isError = true)
                    )
                }
            }
        }
    }

    fun updatePlanPricing(planId: String, price: Double, currency: String, description: String, active: Boolean) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Saving plan settings...") }
            val res = repository.updatePlan(planId, price, currency, description, active)
            res.onSuccess {
                _actionState.update {
                    it.copy(isBusy = false, message = AdminUiMessage("Voucher plan updated."))
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(isBusy = false, message = AdminUiMessage(friendlyErrorMessage(err, "Plan update failed."), isError = true))
                }
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun submitDataOrder(bundle: DataBundle, phoneNumber: String, payWithWallet: Boolean = false) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Submitting ${bundle.network.displayName} data order...") }
            val res = walletRepository.purchaseDataOrAirtime(
                buyerProfile = adminProfile,
                orderType = OrderType.DATA,
                network = bundle.network,
                rawPhone = phoneNumber,
                bundleId = bundle.id,
                bundleLabel = bundle.label,
                dataSize = bundle.dataSize,
                validity = bundle.validity,
                amountNgn = bundle.priceNgn,
                payWithWallet = payWithWallet
            )
            res.onSuccess { msg ->
                _actionState.update { it.copy(isBusy = false, message = AdminUiMessage(msg)) }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Data order failed."), isError = true)
                    )
                }
            }
        }
    }

    fun submitAirtimeOrder(network: MobileNetwork, phoneNumber: String, amountNgn: Long, payWithWallet: Boolean) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Submitting ${network.displayName} airtime order...") }
            val res = walletRepository.purchaseDataOrAirtime(
                buyerProfile = adminProfile,
                orderType = OrderType.AIRTIME,
                network = network,
                rawPhone = phoneNumber,
                bundleId = "airtime_${network.shortCode.lowercase(Locale.ROOT)}_$amountNgn",
                bundleLabel = "${network.displayName} ₦$amountNgn Airtime",
                dataSize = "₦$amountNgn",
                validity = "Instant",
                amountNgn = amountNgn,
                payWithWallet = payWithWallet
            )
            res.onSuccess { msg ->
                _actionState.update { it.copy(isBusy = false, message = AdminUiMessage(msg)) }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Airtime order failed."), isError = true)
                    )
                }
            }
        }
    }

    fun requestVirtualAccount() {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Requesting virtual account...") }
            val res = walletRepository.requestVirtualAccount(adminProfile)
            res.onSuccess { msg ->
                _actionState.update { it.copy(isBusy = false, message = AdminUiMessage(msg)) }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(isBusy = false, message = AdminUiMessage(friendlyErrorMessage(err, "Virtual account request failed."), isError = true))
                }
            }
        }
    }

    fun assignVirtualAccount(wallet: WalletAccount, bankName: String, accountNumber: String, accountName: String, reference: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Assigning virtual account...") }
            val res = walletRepository.assignVirtualAccount(adminProfile, wallet, bankName, accountNumber, accountName, reference)
            res.onSuccess {
                _actionState.update { it.copy(isBusy = false, message = AdminUiMessage("Virtual account assigned to ${wallet.userName}.")) }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(isBusy = false, message = AdminUiMessage(friendlyErrorMessage(err, "Failed to assign virtual account."), isError = true))
                }
            }
        }
    }

    fun creditWalletDeposit(wallet: WalletAccount, amountNgn: Long, reference: String, description: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Crediting wallet deposit...") }
            val res = walletRepository.creditWalletDepositAtomic(adminProfile, wallet, amountNgn, reference, description)
            res.onSuccess {
                _actionState.update { it.copy(isBusy = false, message = AdminUiMessage("Credited ₦$amountNgn to ${wallet.userName}.")) }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(isBusy = false, message = AdminUiMessage(friendlyErrorMessage(err, "Wallet credit failed."), isError = true))
                }
            }
        }
    }

    fun completeDataOrder(order: DataOrder, adminNote: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Marking order completed...") }
            val res = repository.processDataOrder(adminProfile, order, DataOrderStatus.COMPLETED, adminNote)
            res.onSuccess {
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage("${order.bundleLabel} for ${order.phoneNumber} marked Completed.")
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Could not update order."), isError = true)
                    )
                }
            }
        }
    }

    fun rejectDataOrder(order: DataOrder, reason: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Rejecting order...") }
            val res = walletRepository.rejectAndRefundOrderAtomic(adminProfile, order, reason)
            res.onSuccess {
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(
                            if (order.parsedPaymentMethod == com.example.data.PaymentMethod.WALLET)
                                "Order rejected & ₦${order.priceNgn} refunded to ${order.buyerName}'s wallet."
                            else "Order rejected and logged."
                        )
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Could not reject order."), isError = true)
                    )
                }
            }
        }
    }

    fun buildReportSnapshot(period: ReportPeriod): ReportSnapshot {
        val nowMs = System.currentTimeMillis()
        val cutoffSeconds = (nowMs - period.days * 86_400_000L) / 1000L
        val allVouchers = vouchers.value
        val allPlans = plans.value
        val periodRequests = requests.value.filter { (it.createdAt?.seconds ?: 0L) >= cutoffSeconds }
        val periodEvents = events.value.filter { (it.createdAt?.seconds ?: 0L) >= cutoffSeconds }

        val planRows = allPlans.map { plan ->
            val pv = allVouchers.filter { it.planId == plan.id }
            PlanReportRow(
                planName = plan.name,
                available = pv.count { it.parsedStatus == VoucherStatus.AVAILABLE },
                assigned = pv.count { it.parsedStatus != VoucherStatus.AVAILABLE },
                working = pv.count { it.parsedStatus == VoucherStatus.WORKING },
                defective = pv.count { it.parsedStatus == VoucherStatus.NOT_WORKING },
                unitPrice = plan.unitPrice,
                currency = plan.currency
            )
        }

        val eventRows = periodEvents.map { ev ->
            AssignmentReportRow(
                dateKey = ev.dateKey,
                agentName = ev.agentName,
                planName = ev.planName,
                quantity = ev.quantity,
                eventType = ev.eventType,
                details = ev.details
            )
        }

        return ReportSnapshot(
            period = period,
            generatedAtLabel = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US).format(Date()),
            totalStock = allVouchers.size,
            availableStock = allVouchers.count { it.parsedStatus == VoucherStatus.AVAILABLE },
            assignedStock = allVouchers.count { it.parsedStatus != VoucherStatus.AVAILABLE },
            workingCount = allVouchers.count { it.parsedStatus == VoucherStatus.WORKING },
            defectiveCount = allVouchers.count { it.parsedStatus == VoucherStatus.NOT_WORKING },
            approvedRequests = periodRequests.count { it.parsedStatus == RequestStatus.APPROVED },
            rejectedRequests = periodRequests.count { it.parsedStatus == RequestStatus.REJECTED },
            pendingRequests = periodRequests.count { it.parsedStatus == RequestStatus.PENDING },
            planBreakdown = planRows,
            recentAssignments = eventRows
        )
    }

    fun exportReportPdf(context: Context, period: ReportPeriod) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Generating ${period.label} PDF report...") }
            val snapshot = buildReportSnapshot(period)
            val result = withContext(Dispatchers.IO) {
                ReportExporter.exportPdf(context.applicationContext, snapshot)
            }
            result.onSuccess { file ->
                _actionState.update { it.copy(isBusy = false, message = AdminUiMessage("${period.label} PDF report ready to share.")) }
                ReportExporter.shareFile(context, file, "application/pdf", "Baqeer SmartX ${period.label} Report")
            }.onFailure { err ->
                _actionState.update { it.copy(isBusy = false, message = AdminUiMessage(friendlyErrorMessage(err, "PDF export failed."), isError = true)) }
            }
        }
    }

    fun exportReportExcel(context: Context, period: ReportPeriod) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, busyLabel = "Generating ${period.label} Excel (.xlsx) workbook...") }
            val snapshot = buildReportSnapshot(period)
            val result = withContext(Dispatchers.IO) {
                ReportExporter.exportExcelXlsx(context.applicationContext, snapshot)
            }
            result.onSuccess { file ->
                _actionState.update { it.copy(isBusy = false, message = AdminUiMessage("${period.label} Excel workbook ready to share.")) }
                ReportExporter.shareFile(
                    context,
                    file,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "Baqeer SmartX ${period.label} Excel Report"
                )
            }.onFailure { err ->
                _actionState.update { it.copy(isBusy = false, message = AdminUiMessage(friendlyErrorMessage(err, "Excel export failed."), isError = true)) }
            }
        }
    }
}
