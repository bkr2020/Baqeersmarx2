package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    SUPER_ADMIN("Super Admin"),
    ADMIN("Admin"),
    AGENT("Agent");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AGENT
    }
}

enum class AccountStatus(val label: String) {
    ACTIVE("Active"),
    PENDING("Pending"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): AccountStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class VoucherStatus(val label: String) {
    AVAILABLE("Available"),
    ASSIGNED("Assigned"),
    WORKING("Working"),
    NOT_WORKING("Not Working");

    companion object {
        fun fromRaw(raw: String?): VoucherStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AVAILABLE
    }
}

enum class RequestStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): RequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ReportPeriod(val label: String, val days: Int) {
    DAILY("Daily", 1),
    WEEKLY("Weekly", 7),
    MONTHLY("Monthly", 30)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String = "",
    val branch: String = "",
    val role: String = UserRole.AGENT.name,
    val status: String = AccountStatus.PENDING.name,
    val totalAssigned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedStatus: AccountStatus get() = AccountStatus.fromRaw(status)
    val isAdminTier: Boolean get() = parsedRole == UserRole.SUPER_ADMIN || parsedRole == UserRole.ADMIN
    val isSuperAdmin: Boolean get() = parsedRole == UserRole.SUPER_ADMIN
}

@Keep
@IgnoreExtraProperties
data class AgentInvite(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String = "",
    val branch: String = "",
    val role: String = UserRole.AGENT.name,
    val status: String = "INVITED",
    val invitedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoucherPlan(
    @DocumentId val id: String = "",
    val planCode: String = "",
    val name: String = "",
    val durationHours: Long = 24L,
    val unitPrice: Double = 0.0,
    val currency: String = "USD",
    val description: String = "",
    val active: Boolean = true,
    val availableCount: Long = 0L,
    val assignedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Voucher(
    @DocumentId val id: String = "",
    val code: String = "",
    val planId: String = "",
    val planName: String = "",
    val durationHours: Long = 24L,
    val uploadBatchId: String = "",
    val status: String = VoucherStatus.AVAILABLE.name,
    val assignedToAgentId: String = "",
    val assignedToAgentName: String = "",
    val assignedRequestId: String = "",
    val assignedDateKey: String = "",
    val issueNote: String = "",
    @ServerTimestamp val assignedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: VoucherStatus get() = VoucherStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class VoucherRequest(
    @DocumentId val id: String = "",
    val agentId: String = "",
    val agentName: String = "",
    val agentEmail: String = "",
    val planId: String = "",
    val planName: String = "",
    val durationHours: Long = 24L,
    val quantityRequested: Long = 1L,
    val quantityAssigned: Long = 0L,
    val status: String = RequestStatus.PENDING.name,
    val note: String = "",
    val adminNote: String = "",
    val reviewedByUid: String = "",
    val reviewedByName: String = "",
    @ServerTimestamp val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: RequestStatus get() = RequestStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class VoucherEvent(
    @DocumentId val id: String = "",
    val voucherId: String = "",
    val voucherCode: String = "",
    val planId: String = "",
    val planName: String = "",
    val eventType: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val agentId: String = "",
    val agentName: String = "",
    val requestId: String = "",
    val quantity: Long = 0L,
    val dateKey: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UploadBatch(
    @DocumentId val id: String = "",
    val fileName: String = "",
    val planId: String = "",
    val planName: String = "",
    val totalExtracted: Long = 0L,
    val uniqueInserted: Long = 0L,
    val duplicatesSkipped: Long = 0L,
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "REQUEST_SUBMITTED",
    val read: Boolean = false,
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class UploadResultSummary(
    val fileName: String,
    val planName: String,
    val totalExtracted: Int,
    val uniqueInserted: Int,
    val duplicatesSkipped: Int
)

enum class MobileNetwork(
    val displayName: String,
    val shortCode: String,
    val prefixes: List<String>
) {
    MTN(
        displayName = "MTN",
        shortCode = "MTN",
        prefixes = listOf("0803", "0806", "0703", "0706", "0813", "0816", "0810", "0814", "0903", "0906", "0913", "0916", "0704", "07025", "07026")
    ),
    AIRTEL(
        displayName = "Airtel",
        shortCode = "AIRTEL",
        prefixes = listOf("0802", "0808", "0708", "0812", "0701", "0902", "0901", "0904", "0907", "0912", "0911")
    ),
    GLO(
        displayName = "Glo",
        shortCode = "GLO",
        prefixes = listOf("0805", "0807", "0705", "0815", "0811", "0905", "0915")
    ),
    NINE_MOBILE(
        displayName = "9mobile",
        shortCode = "9MOBILE",
        prefixes = listOf("0809", "0818", "0817", "0909", "0908")
    );

    companion object {
        fun fromRaw(raw: String?): MobileNetwork =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.shortCode.equals(raw, ignoreCase = true) ||
                    it.displayName.equals(raw, ignoreCase = true)
            } ?: MTN

        fun detectFromPhone(phone: String): MobileNetwork? {
            val cleaned = phone.filter { it.isDigit() }
            val normalized = when {
                cleaned.startsWith("234") && cleaned.length >= 7 -> "0" + cleaned.drop(3)
                else -> cleaned
            }
            if (normalized.length < 4) return null
            val p5 = normalized.take(5)
            val p4 = normalized.take(4)
            return entries.firstOrNull { net -> p5 in net.prefixes || p4 in net.prefixes }
        }
    }
}

enum class DataOrderStatus(val label: String) {
    PENDING("Pending"),
    COMPLETED("Completed"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): DataOrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

data class DataBundle(
    val id: String,
    val network: MobileNetwork,
    val label: String,
    val dataSize: String,
    val validity: String,
    val planType: String,
    val priceNgn: Long
)

object DataBundleCatalog {
    val all: List<DataBundle> = listOf(
        // MTN
        DataBundle("mtn_500mb", MobileNetwork.MTN, "MTN 500MB SME", "500MB", "30 Days", "SME", 180L),
        DataBundle("mtn_1gb", MobileNetwork.MTN, "MTN 1GB SME", "1GB", "30 Days", "SME", 350L),
        DataBundle("mtn_2gb", MobileNetwork.MTN, "MTN 2GB SME", "2GB", "30 Days", "SME", 700L),
        DataBundle("mtn_3gb", MobileNetwork.MTN, "MTN 3GB SME", "3GB", "30 Days", "SME", 1050L),
        DataBundle("mtn_5gb", MobileNetwork.MTN, "MTN 5GB SME", "5GB", "30 Days", "SME", 1700L),
        DataBundle("mtn_10gb", MobileNetwork.MTN, "MTN 10GB Corporate", "10GB", "30 Days", "Corporate", 3300L),
        // Airtel
        DataBundle("air_500mb", MobileNetwork.AIRTEL, "Airtel 500MB CG", "500MB", "30 Days", "Corporate", 200L),
        DataBundle("air_1gb", MobileNetwork.AIRTEL, "Airtel 1GB CG", "1GB", "30 Days", "Corporate", 380L),
        DataBundle("air_2gb", MobileNetwork.AIRTEL, "Airtel 2GB CG", "2GB", "30 Days", "Corporate", 760L),
        DataBundle("air_5gb", MobileNetwork.AIRTEL, "Airtel 5GB CG", "5GB", "30 Days", "Corporate", 1850L),
        DataBundle("air_10gb", MobileNetwork.AIRTEL, "Airtel 10GB CG", "10GB", "30 Days", "Corporate", 3600L),
        // Glo
        DataBundle("glo_500mb", MobileNetwork.GLO, "Glo 500MB CG", "500MB", "30 Days", "Corporate", 190L),
        DataBundle("glo_1gb", MobileNetwork.GLO, "Glo 1GB CG", "1GB", "30 Days", "Corporate", 360L),
        DataBundle("glo_2gb", MobileNetwork.GLO, "Glo 2GB CG", "2GB", "30 Days", "Corporate", 720L),
        DataBundle("glo_5gb", MobileNetwork.GLO, "Glo 5GB CG", "5GB", "30 Days", "Corporate", 1750L),
        DataBundle("glo_10gb", MobileNetwork.GLO, "Glo 10GB CG", "10GB", "30 Days", "Corporate", 3400L),
        // 9mobile
        DataBundle("9mob_500mb", MobileNetwork.NINE_MOBILE, "9mobile 500MB CG", "500MB", "30 Days", "Corporate", 170L),
        DataBundle("9mob_1gb", MobileNetwork.NINE_MOBILE, "9mobile 1GB CG", "1GB", "30 Days", "Corporate", 320L),
        DataBundle("9mob_2gb", MobileNetwork.NINE_MOBILE, "9mobile 2GB CG", "2GB", "30 Days", "Corporate", 640L),
        DataBundle("9mob_5gb", MobileNetwork.NINE_MOBILE, "9mobile 5GB CG", "5GB", "30 Days", "Corporate", 1550L),
        DataBundle("9mob_10gb", MobileNetwork.NINE_MOBILE, "9mobile 10GB CG", "10GB", "30 Days", "Corporate", 3000L)
    )

    fun forNetwork(network: MobileNetwork): List<DataBundle> = all.filter { it.network == network }
}

enum class OrderType(val label: String) {
    DATA("Data"),
    AIRTIME("Airtime");

    companion object {
        fun fromRaw(raw: String?): OrderType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DATA
    }
}

enum class PaymentMethod(val label: String) {
    WALLET("Wallet"),
    MANUAL("Pending Pay");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

enum class VirtualAccountStatus(val label: String) {
    NONE("Not Assigned"),
    REQUESTED("Requested"),
    ACTIVE("Active");

    companion object {
        fun fromRaw(raw: String?): VirtualAccountStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class WalletTxType(val label: String) {
    DEPOSIT("Wallet Funding"),
    DATA_PURCHASE("Data Purchase"),
    AIRTIME_PURCHASE("Airtime Purchase"),
    VOUCHER_PURCHASE("WiFi Voucher Purchase"),
    REFUND("Refund");

    companion object {
        fun fromRaw(raw: String?): WalletTxType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEPOSIT
    }
}

enum class WalletTxDirection {
    CREDIT,
    DEBIT;

    companion object {
        fun fromRaw(raw: String?): WalletTxDirection =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CREDIT
    }
}

@Keep
@IgnoreExtraProperties
data class DataOrder(
    @DocumentId val id: String = "",
    val buyerUid: String = "",
    val buyerName: String = "",
    val buyerEmail: String = "",
    val network: String = MobileNetwork.MTN.shortCode,
    val phoneNumber: String = "",
    val bundleId: String = "",
    val bundleLabel: String = "",
    val dataSize: String = "",
    val validity: String = "30 Days",
    val priceNgn: Long = 0L,
    val orderType: String = OrderType.DATA.name,
    val paymentMethod: String = PaymentMethod.MANUAL.name,
    val gatewayReference: String = "",
    val status: String = DataOrderStatus.PENDING.name,
    val adminNote: String = "",
    val processedByUid: String = "",
    val processedByName: String = "",
    @ServerTimestamp val processedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedNetwork: MobileNetwork get() = MobileNetwork.fromRaw(network)
    val parsedStatus: DataOrderStatus get() = DataOrderStatus.fromRaw(status)
    val parsedOrderType: OrderType get() = OrderType.fromRaw(orderType)
    val parsedPaymentMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
}

@Keep
@IgnoreExtraProperties
data class WalletAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val balanceNgn: Long = 0L,
    val totalFundedNgn: Long = 0L,
    val totalSpentNgn: Long = 0L,
    val currency: String = "NGN",
    val vaStatus: String = VirtualAccountStatus.NONE.name,
    val vaBankName: String = "",
    val vaAccountNumber: String = "",
    val vaAccountName: String = "",
    val vaReference: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedVaStatus: VirtualAccountStatus get() = VirtualAccountStatus.fromRaw(vaStatus)
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val type: String = WalletTxType.DEPOSIT.name,
    val direction: String = WalletTxDirection.CREDIT.name,
    val amountNgn: Long = 0L,
    val balanceBeforeNgn: Long = 0L,
    val balanceAfterNgn: Long = 0L,
    val reference: String = "",
    val description: String = "",
    val status: String = "COMPLETED",
    val actorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedType: WalletTxType get() = WalletTxType.fromRaw(type)
    val parsedDirection: WalletTxDirection get() = WalletTxDirection.fromRaw(direction)
}

class InsufficientStockException(message: String) : IllegalStateException(message)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

