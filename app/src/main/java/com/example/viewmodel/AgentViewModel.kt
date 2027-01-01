package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.DataBundle
import com.example.data.DataOrder
import com.example.data.DeliveredVoucherItem
import com.example.data.MobileNetwork
import com.example.data.OrderType
import com.example.data.UserProfile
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
import java.util.Locale
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AgentActionState(
    val isBusy: Boolean = false,
    val message: AdminUiMessage? = null
)

class AgentViewModel(
    private val repository: VoucherRepository,
    private val agentProfile: UserProfile,
    private val walletRepository: WalletRepository
) : ViewModel() {

    private val _actionState = MutableStateFlow(AgentActionState())
    val actionState: StateFlow<AgentActionState> = _actionState.asStateFlow()

    private val _deliveredVouchers = MutableStateFlow<List<DeliveredVoucherItem>>(emptyList())
    val deliveredVouchers: StateFlow<List<DeliveredVoucherItem>> = _deliveredVouchers.asStateFlow()

    init {
        viewModelScope.launch {
            walletRepository.autoProvisionVirtualAccountIfNeeded(agentProfile)
        }
    }

    fun clearDeliveredVouchers() {
        _deliveredVouchers.value = emptyList()
    }

    fun showSecurityNotice(text: String) {
        _actionState.update { it.copy(message = AdminUiMessage(text)) }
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
                        friendlyErrorMessage(fsError ?: error, "Unable to sync your records."),
                        isError = true
                    )
                )
            }
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val plans: StateFlow<List<VoucherPlan>> = repository.observePlans().asSafeStateFlow()
    val myVouchers: StateFlow<List<Voucher>> = repository.observeAgentVouchers(agentProfile.userId).asSafeStateFlow()
    val myRequests: StateFlow<List<VoucherRequest>> = repository.observeAgentRequests(agentProfile.userId).asSafeStateFlow()
    val myEvents: StateFlow<List<VoucherEvent>> = repository.observeAgentEvents(agentProfile.userId).asSafeStateFlow()
    val myDataOrders: StateFlow<List<DataOrder>> = repository.observeUserDataOrders(agentProfile.userId).asSafeStateFlow()
    val myWallet: StateFlow<WalletAccount?> = walletRepository.observeOwnWallet(agentProfile.userId)
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    val myWalletTransactions: StateFlow<List<WalletTransaction>> =
        walletRepository.observeUserTransactions(agentProfile.userId).asSafeStateFlow()
    val notifications: StateFlow<List<AppNotification>> = repository.observeNotifications(agentProfile.userId).asSafeStateFlow()

    fun clearMessage() {
        _actionState.update { it.copy(message = null) }
    }

    fun submitRequest(plan: VoucherPlan, quantity: Long, note: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true) }
            val res = repository.submitVoucherRequest(agentProfile, plan, quantity, note)
            res.onSuccess {
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage("Request submitted as PENDING ($quantity × ${plan.name}). Awaiting Admin approval.")
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Request failed."), isError = true)
                    )
                }
            }
        }
    }

    fun purchaseVoucherInstant(plan: VoucherPlan, quantity: Int) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true) }
            val res = walletRepository.purchaseVoucherInstant(agentProfile, plan, quantity)
            res.onSuccess { response ->
                _deliveredVouchers.value = response.vouchers
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(response.message)
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Instant voucher purchase failed."), isError = true)
                    )
                }
            }
        }
    }

    fun markVoucherStatus(voucher: Voucher, status: VoucherStatus, issueNote: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true) }
            val res = repository.markVoucherStatus(agentProfile, voucher, status, issueNote)
            res.onSuccess {
                _actionState.update {
                    val msg = if (status == VoucherStatus.WORKING) {
                        "Voucher ${voucher.code} marked Working and cleared from your list."
                    } else {
                        "Voucher ${voucher.code} marked as ${status.label}."
                    }
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(msg)
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        message = AdminUiMessage(friendlyErrorMessage(err, "Status update failed."), isError = true)
                    )
                }
            }
        }
    }

    fun updateProfile(displayName: String, phone: String, branch: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true) }
            val res = repository.updateOwnProfile(displayName, phone, branch)
            res.onSuccess {
                _actionState.update {
                    it.copy(isBusy = false, message = AdminUiMessage("Account information updated."))
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(isBusy = false, message = AdminUiMessage(friendlyErrorMessage(err, "Profile update failed."), isError = true))
                }
            }
        }
    }

    fun submitDataOrder(bundle: DataBundle, phoneNumber: String, payWithWallet: Boolean = false) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true) }
            val res = walletRepository.purchaseDataOrAirtime(
                buyerProfile = agentProfile,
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
            _actionState.update { it.copy(isBusy = true) }
            val res = walletRepository.purchaseDataOrAirtime(
                buyerProfile = agentProfile,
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
            _actionState.update { it.copy(isBusy = true) }
            val res = walletRepository.requestVirtualAccount(agentProfile)
            res.onSuccess { msg ->
                _actionState.update { it.copy(isBusy = false, message = AdminUiMessage(msg)) }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(isBusy = false, message = AdminUiMessage(friendlyErrorMessage(err, "Virtual account request failed."), isError = true))
                }
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }
}
