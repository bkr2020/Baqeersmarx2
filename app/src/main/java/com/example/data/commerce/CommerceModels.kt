package com.example.data.commerce

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

// ---- Currency & Arithmetic Helpers (Integer NGN Only) ----

fun formatNgn(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.US)
    val prefix = if (amount < 0) "-₦" else "₦"
    return "$prefix${nf.format(kotlin.math.abs(amount))}"
}

fun formatRmb(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.US)
    return "¥${nf.format(kotlin.math.max(0L, amount))}"
}

// ---- Language Support (English & Hausa) ----

enum class ShopLanguage(val code: String, val label: String) {
    ENGLISH("EN", "English"),
    HAUSA("HA", "Hausa");

    companion object {
        fun fromCode(code: String?): ShopLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

object ShopStrings {
    fun tabShop(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Kasuwa" else "Shop"
    fun tabPos(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "POS" else "POS"
    fun tabStock(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Kaya" else "Stock"
    fun tabOrders(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Oda" else "Orders"
    fun tabHub(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Cibiya" else "Hub"
    fun searchHint(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Nemo kaya, turare, kayan ado..." else "Search jewelry, perfume, beauty..."
    fun addToCart(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Saka a Kwando" else "Add to Cart"
    fun checkout(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Biya Yanzu" else "Checkout"
    fun outOfStock(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Ya Kare" else "Out of Stock"
    fun lowStock(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Kadan ya rage" else "Low Stock"
    fun emptyCart(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Kwandonka yana fanko" else "Your cart is empty"
    fun featuredTitle(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Kaya na Musamman" else "Featured Collection"
    fun heroHeadline(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Kasuwar SmartX" else "SmartX Market"
    fun heroSubtitle(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Kayan ado, kayan kwalliya da turare masu inganci" else "Luxury jewelry, cosmetics & authentic fragrances"
    fun totalLabel(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Jimilla" else "Total"
    fun discountLabel(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Ragi" else "Discount"
    fun myOrders(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Oda na" else "My Orders"
    fun wishList(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Abubuwan da na so" else "Wishlist"
    fun sellerApp(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Kasance Mai Siyarwa" else "Sell on SmartX"
    fun support(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Taimako" else "Support"
    fun buyVoucherData(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Sayi Bocha / Data" else "Voucher & Data"
    fun chatSeller(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Yi Chat da Mai Kaya" else "Chat Seller"
    fun transferRefNotice(lang: ShopLanguage, trackingId: String) = if (lang == ShopLanguage.HAUSA) {
        "MUHIMMI: Saka wannan Tracking ID ($trackingId) a cikin Reference/Narration yayin tura kudin banki domin shaida ce ta biyanka."
    } else {
        "IMPORTANT: Enter this Tracking ID ($trackingId) in your bank transfer Reference/Narration so we can confirm your payment immediately."
    }
    fun tabMyShop(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Shagona" else "My Shop"
    fun shopsTitle(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Shagunan Kasuwa" else "Verified Shops"
    fun sellHere(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Bude Shago" else "Open Shop"
    fun kycTitle(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "Tantancewa (KYC)" else "KYC Verification"
    fun kycVerified(lang: ShopLanguage) = if (lang == ShopLanguage.HAUSA) "An Tantance (Blue Tick)" else "Verified (Blue Badge)"
}

fun generateTransferTrackingId(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val suffix = (1..6).map { chars.random() }.joinToString("")
    return "BSX-TRK-$suffix"
}

// ---- Categories ----

enum class ProductCategory(val key: String, val label: String, val hausaLabel: String) {
    ALL("ALL", "All", "Duka"),
    WOMENS_JEWELRY("WOMENS_JEWELRY", "Jewelry", "Kayan Ado"),
    EARRINGS("EARRINGS", "Earrings", "'Yan Kunne"),
    NECKLACES("NECKLACES", "Necklaces", "Sarka"),
    RINGS("RINGS", "Rings", "Zobe"),
    BRACELETS("BRACELETS", "Bracelets", "Warwaro"),
    COSMETICS("COSMETICS", "Cosmetics", "Kayan Kwalliya"),
    MAKEUP("MAKEUP", "Makeup", "Fenti"),
    POWDER_BRONZER("POWDER_BRONZER", "Powder", "Hoda"),
    TRADITIONAL_PERFUMES("TRADITIONAL_PERFUMES", "Turaren Wuta", "Turaren Gargajiya"),
    FRAGRANCES("FRAGRANCES", "Perfumes", "Turare"),
    FASHION_ACCESSORIES("FASHION_ACCESSORIES", "Accessories", "Kayan Kawa"),
    BEAUTY_PRODUCTS("BEAUTY_PRODUCTS", "Beauty", "Kula da Fata"),
    OTHER("OTHER", "Other", "Sauran");

    fun display(lang: ShopLanguage): String = if (lang == ShopLanguage.HAUSA) hausaLabel else label

    companion object {
        val purchasable: List<ProductCategory> = entries.filter { it != ALL }
        fun fromKey(raw: String?): ProductCategory =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

// ---- Order Lifecycle ----

enum class ShopOrderStatus(val label: String) {
    PENDING("Pending"),
    PAID("Paid"),
    PROCESSING("Processing"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): ShopOrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ShopPaymentMethod(val label: String) {
    WALLET("Wallet"),
    BANK_TRANSFER("Transfer"),
    CASH("Cash"),
    POS_CARD("POS Card"),
    COD("Pay on Delivery");

    companion object {
        fun fromRaw(raw: String?): ShopPaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WALLET
    }
}

enum class ShopOrderChannel(val label: String) {
    STOREFRONT("Online"),
    POS("Retail POS");

    companion object {
        fun fromRaw(raw: String?): ShopOrderChannel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STOREFRONT
    }
}

enum class SellerStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): SellerStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class CustomerSegment(val label: String) {
    NEW("New"),
    REGULAR("Regular"),
    VIP("VIP");

    companion object {
        fun fromSpend(totalSpendNgn: Long, orderCount: Long): CustomerSegment = when {
            totalSpendNgn >= 100_000L || orderCount >= 10L -> VIP
            orderCount >= 2L -> REGULAR
            else -> NEW
        }
    }
}

enum class DebtPartyType(val label: String) {
    CUSTOMER("Customer Owes Us"),
    SUPPLIER("We Owe Supplier");

    companion object {
        fun fromRaw(raw: String?): DebtPartyType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class DebtStatus(val label: String) {
    OPEN("Open"),
    PARTIAL("Partial"),
    PAID("Settled");

    companion object {
        fun fromRaw(raw: String?): DebtStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

enum class DeliveryStatus(val label: String) {
    PENDING("Pending"),
    ASSIGNED("Assigned"),
    IN_TRANSIT("In Transit"),
    DELIVERED("Delivered"),
    FAILED("Failed");

    companion object {
        fun fromRaw(raw: String?): DeliveryStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ImportStatus(val label: String) {
    ORDERED("Ordered"),
    IN_TRANSIT("In Transit"),
    CUSTOMS("In Customs"),
    CLEARED("Cleared"),
    RECEIVED("Received");

    companion object {
        fun fromRaw(raw: String?): ImportStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ORDERED
    }
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    ANSWERED("Answered"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String?): TicketStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

// ---- Firestore Entities ----

@Keep
@IgnoreExtraProperties
data class ShopProduct(
    @DocumentId val id: String = "",
    val sku: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = ProductCategory.WOMENS_JEWELRY.key,
    val variantLabel: String = "",
    val costPriceNgn: Long = 0L,
    val wholesalePriceNgn: Long = 0L,
    val retailPriceNgn: Long = 0L,
    val discountPriceNgn: Long = 0L,
    val stockQty: Long = 0L,
    val lowStockThreshold: Long = 5L,
    val branchId: String = "MAIN",
    val sellerUid: String = "BAQEER",
    val sellerName: String = "Baqeer SmartX",
    val imageUrl: String = "",
    val imageUrls: List<String> = emptyList(),
    val videoUrl: String = "",
    val featured: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: ProductCategory get() = ProductCategory.fromKey(category)
    val allImages: List<String>
        get() = buildList {
            imageUrls.filter { it.isNotBlank() }.forEach { add(it) }
            if (isEmpty() && imageUrl.isNotBlank()) add(imageUrl)
        }.take(5)
    val primaryImage: String get() = allImages.firstOrNull().orEmpty()
    val hasVideo: Boolean get() = videoUrl.isNotBlank()
    val effectivePriceNgn: Long
        get() = if (discountPriceNgn > 0L && discountPriceNgn < retailPriceNgn) discountPriceNgn else retailPriceNgn
    val isLowStock: Boolean get() = stockQty in 1..lowStockThreshold
    val isOutOfStock: Boolean get() = stockQty <= 0L
    val unitMarginNgn: Long get() = effectivePriceNgn - costPriceNgn
}

data class CartItem(
    val product: ShopProduct,
    val quantity: Int
) {
    val lineTotalNgn: Long get() = product.effectivePriceNgn * quantity.toLong()
    val lineCostNgn: Long get() = product.costPriceNgn * quantity.toLong()
}

@Keep
@IgnoreExtraProperties
data class ShopOrder(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val channel: String = ShopOrderChannel.STOREFRONT.name,
    val buyerUid: String = "",
    val buyerName: String = "",
    val buyerPhone: String = "",
    val deliveryAddress: String = "",
    val itemsSummary: String = "",
    val itemCount: Long = 0L,
    val subtotalNgn: Long = 0L,
    val discountNgn: Long = 0L,
    val deliveryFeeNgn: Long = 0L,
    val totalNgn: Long = 0L,
    val totalCostNgn: Long = 0L,
    val couponCode: String = "",
    val paymentMethod: String = ShopPaymentMethod.WALLET.name,
    val transferTrackingId: String = "",
    val branchId: String = "MAIN",
    val status: String = ShopOrderStatus.PENDING.name,
    val timelineNote: String = "",
    val sellerCommissionNgn: Long = 0L,
    val sellerUids: List<String> = emptyList(),
    val handledByUid: String = "",
    val handledByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ShopOrderStatus get() = ShopOrderStatus.fromRaw(status)
    val parsedPayment: ShopPaymentMethod get() = ShopPaymentMethod.fromRaw(paymentMethod)
    val parsedChannel: ShopOrderChannel get() = ShopOrderChannel.fromRaw(channel)
    val grossProfitNgn: Long get() = (subtotalNgn - discountNgn) - totalCostNgn
}

@Keep
@IgnoreExtraProperties
data class ShopSeller(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val businessName: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val categoryFocus: String = "",
    val status: String = SellerStatus.PENDING.name,
    val commissionPercent: Long = 10L,
    val totalSalesNgn: Long = 0L,
    val pendingPayoutNgn: Long = 0L,
    val paidOutNgn: Long = 0L,
    val bankName: String = "",
    val accountName: String = "",
    val accountNumber: String = "",
    val logoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: SellerStatus get() = SellerStatus.fromRaw(status)
    val hasBankAccount: Boolean get() = bankName.isNotBlank() && accountNumber.isNotBlank()
    val hasLogo: Boolean get() = logoUrl.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class ShopCustomer(
    @DocumentId val id: String = "",
    val customerUid: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val segment: String = CustomerSegment.NEW.name,
    val totalSpendNgn: Long = 0L,
    val orderCount: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopTicket(
    @DocumentId val id: String = "",
    val userUid: String = "",
    val userName: String = "",
    val subject: String = "",
    val message: String = "",
    val reply: String = "",
    val status: String = TicketStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: TicketStatus get() = TicketStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val reference: String = "",
    val description: String = "",
    val debitAccount: String = "",
    val creditAccount: String = "",
    val amountNgn: Long = 0L,
    val category: String = "SALES",
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopExpense(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "OPERATIONS",
    val amountNgn: Long = 0L,
    val paidFrom: String = "CASH",
    val note: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopDebt(
    @DocumentId val id: String = "",
    val partyType: String = DebtPartyType.CUSTOMER.name,
    val partyName: String = "",
    val partyPhone: String = "",
    val description: String = "",
    val totalAmountNgn: Long = 0L,
    val paidAmountNgn: Long = 0L,
    val remainingNgn: Long = 0L,
    val dueDateKey: String = "",
    val status: String = DebtStatus.OPEN.name,
    val actorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPartyType: DebtPartyType get() = DebtPartyType.fromRaw(partyType)
    val parsedStatus: DebtStatus get() = DebtStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ShopDebtPayment(
    @DocumentId val id: String = "",
    val debtId: String = "",
    val partyName: String = "",
    val amountNgn: Long = 0L,
    val method: String = "CASH",
    val note: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopBranch(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val city: String = "",
    val address: String = "",
    val managerName: String = "",
    val phone: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopStockTransfer(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val fromBranch: String = "",
    val toBranch: String = "",
    val quantity: Long = 0L,
    val note: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopDelivery(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val buyerUid: String = "",
    val customerName: String = "",
    val zone: String = "",
    val address: String = "",
    val feeNgn: Long = 0L,
    val riderName: String = "",
    val riderPhone: String = "",
    val status: String = DeliveryStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: DeliveryStatus get() = DeliveryStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ChinaImportShipment(
    @DocumentId val id: String = "",
    val reference: String = "",
    val supplierName: String = "",
    val productName: String = "",
    val quantity: Long = 1L,
    val shippingMode: String = "AIR",
    val rmbCostTotal: Long = 0L,
    val ngnPerRmb: Long = 220L,
    val productCostNgn: Long = 0L,
    val freightCostNgn: Long = 0L,
    val customsCostNgn: Long = 0L,
    val localTransportNgn: Long = 0L,
    val otherCostNgn: Long = 0L,
    val totalLandedCostNgn: Long = 0L,
    val unitLandedCostNgn: Long = 0L,
    val targetSellingUnitNgn: Long = 0L,
    val expectedTotalProfitNgn: Long = 0L,
    val status: String = ImportStatus.ORDERED.name,
    val actorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ImportStatus get() = ImportStatus.fromRaw(status)
    val profitMarginPercent: Long
        get() = if (targetSellingUnitNgn > 0L) {
            ((targetSellingUnitNgn - unitLandedCostNgn) * 100L) / targetSellingUnitNgn
        } else 0L
}

data class LandedCostBreakdown(
    val productCostNgn: Long,
    val totalLandedCostNgn: Long,
    val unitLandedCostNgn: Long,
    val expectedRevenueNgn: Long,
    val expectedTotalProfitNgn: Long,
    val unitProfitNgn: Long,
    val marginPercent: Long
)

fun computeChinaLandedCost(
    quantity: Long,
    rmbCostTotal: Long,
    ngnPerRmb: Long,
    freightCostNgn: Long,
    customsCostNgn: Long,
    localTransportNgn: Long,
    otherCostNgn: Long,
    targetSellingUnitNgn: Long
): LandedCostBreakdown {
    val safeQty = quantity.coerceAtLeast(1L)
    val productCostNgn = rmbCostTotal.coerceAtLeast(0L) * ngnPerRmb.coerceAtLeast(0L)
    val totalLandedCostNgn = productCostNgn +
        freightCostNgn.coerceAtLeast(0L) +
        customsCostNgn.coerceAtLeast(0L) +
        localTransportNgn.coerceAtLeast(0L) +
        otherCostNgn.coerceAtLeast(0L)
    val unitLandedCostNgn = totalLandedCostNgn / safeQty
    val expectedRevenueNgn = targetSellingUnitNgn.coerceAtLeast(0L) * safeQty
    val expectedTotalProfitNgn = expectedRevenueNgn - totalLandedCostNgn
    val unitProfitNgn = targetSellingUnitNgn.coerceAtLeast(0L) - unitLandedCostNgn
    val marginPercent = if (targetSellingUnitNgn > 0L) (unitProfitNgn * 100L) / targetSellingUnitNgn else 0L
    return LandedCostBreakdown(
        productCostNgn = productCostNgn,
        totalLandedCostNgn = totalLandedCostNgn,
        unitLandedCostNgn = unitLandedCostNgn,
        expectedRevenueNgn = expectedRevenueNgn,
        expectedTotalProfitNgn = expectedTotalProfitNgn,
        unitProfitNgn = unitProfitNgn,
        marginPercent = marginPercent
    )
}

@Keep
@IgnoreExtraProperties
data class ShopPromotion(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val discountType: String = "PERCENT", // PERCENT or FIXED
    val discountValue: Long = 0L,
    val minOrderNgn: Long = 0L,
    val flashSale: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun calculateDiscount(subtotalNgn: Long): Long {
        if (!active || subtotalNgn < minOrderNgn || subtotalNgn <= 0L) return 0L
        return if (discountType.equals("PERCENT", ignoreCase = true)) {
            ((subtotalNgn * discountValue.coerceIn(0L, 90L)) / 100L).coerceAtMost(subtotalNgn)
        } else {
            discountValue.coerceAtLeast(0L).coerceAtMost(subtotalNgn)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ShopSettings(
    @DocumentId val id: String = "",
    val businessName: String = "BAQEER SMARTX LIMITED",
    val tagline: String = "Ultimate Commerce Ecosystem",
    val currencyCode: String = "NGN",
    val defaultLanguage: String = ShopLanguage.ENGLISH.code,
    val supportPhone: String = "",
    val storeAddress: String = "Kano, Nigeria",
    val defaultDeliveryFeeNgn: Long = 1500L,
    val bankName: String = "",
    val accountName: String = "",
    val accountNumber: String = "",
    val logoUrl: String = "",
    val receiptFooter: String = "Thank you for shopping with Baqeer SmartX!",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasBankAccount: Boolean
        get() = bankName.isNotBlank() && accountNumber.isNotBlank()
    val hasLogo: Boolean
        get() = logoUrl.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class ShopChatThread(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val buyerUid: String = "",
    val buyerName: String = "",
    val sellerUid: String = "BAQEER",
    val sellerName: String = "Baqeer SmartX",
    val lastMessage: String = "",
    val lastSenderUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopReview(
    @DocumentId val id: String = "",
    val productId: String = "",
    val sellerUid: String = "BAQEER",
    val buyerUid: String = "",
    val buyerName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val variantLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// Navigation destinations inside the Commerce Ecosystem side module
enum class CommerceTab(val tag: String) {
    SHOP("nav_commerce_shop"),
    POS("nav_commerce_pos"),
    INVENTORY("nav_commerce_inventory"),
    ORDERS("nav_commerce_orders"),
    HUB("nav_commerce_hub")
}

enum class CommerceSubScreen {
    NONE,
    FINANCE,
    DEBTS,
    SELLERS,
    CHINA_IMPORTS,
    BRANCHES,
    DELIVERIES,
    CRM,
    SUPPORT,
    CHAT,
    PROMOTIONS,
    SETTINGS,
    OWNER_CONTROL,
    HIKIMA_AI,
    WISHLIST,
    KYC
}

enum class KycType(val label: String, val labelHa: String) {
    USER("Personal User KYC", "KYC na Mutum"),
    COMPANY("Company / Shop KYC", "KYC na Kamfani")
}

enum class KycStatus(val label: String, val labelHa: String) {
    PENDING("Under Review", "Yana Jiran Amincewa"),
    APPROVED("Verified", "An Tantance"),
    REJECTED("Rejected", "An Ki Amincewa")
}

enum class KycIdType(val label: String) {
    NIN("NIN Slip / Card"),
    VOTER_CARD("Voter's Card"),
    PASSPORT("International Passport"),
    DRIVERS_LICENSE("Driver's License")
}

@Keep
@IgnoreExtraProperties
data class KycRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val kycType: String = KycType.USER.name,
    val fullName: String = "",
    val idType: String = KycIdType.NIN.name,
    val idNumber: String = "",
    val companyName: String = "",
    val rcNumber: String = "",
    val tinNumber: String = "",
    val businessAddress: String = "",
    val documentImageUrl: String = "",
    val cacDocImageUrl: String = "",
    val status: String = KycStatus.PENDING.name,
    val adminNote: String = "",
    val reviewedByUid: String = "",
    @ServerTimestamp val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: KycType
        get() = KycType.entries.firstOrNull { it.name == kycType } ?: KycType.USER
    val parsedStatus: KycStatus
        get() = KycStatus.entries.firstOrNull { it.name == status } ?: KycStatus.PENDING
    val parsedIdType: KycIdType
        get() = KycIdType.entries.firstOrNull { it.name == idType } ?: KycIdType.NIN
}

@Keep
@IgnoreExtraProperties
data class VerifiedBadge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badgeType: String = KycType.USER.name,
    val label: String = "",
    val verified: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isCompany: Boolean get() = badgeType == KycType.COMPANY.name
}

// Cart checkout request
data class CheckoutPayload(
    val buyerName: String,
    val buyerPhone: String,
    val deliveryAddress: String,
    val paymentMethod: ShopPaymentMethod,
    val channel: ShopOrderChannel,
    val couponCode: String = "",
    val manualDiscountNgn: Long = 0L,
    val deliveryFeeNgn: Long = 0L,
    val branchId: String = "MAIN",
    val note: String = "",
    val transferTrackingId: String = ""
)
