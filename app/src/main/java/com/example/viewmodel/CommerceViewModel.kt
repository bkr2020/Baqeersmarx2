package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.UserProfile
import com.example.data.commerce.CartItem
import com.example.data.commerce.CheckoutPayload
import com.example.data.commerce.ChinaImportShipment
import com.example.data.commerce.CommerceRepository
import com.example.data.commerce.DebtPartyType
import com.example.data.commerce.DeliveryStatus
import com.example.data.commerce.ImportStatus
import com.example.data.commerce.JournalEntry
import com.example.data.commerce.KycIdType
import com.example.data.commerce.KycRecord
import com.example.data.commerce.KycStatus
import com.example.data.commerce.KycType
import com.example.data.commerce.ProductCategory
import com.example.data.commerce.SellerStatus
import com.example.data.commerce.VerifiedBadge
import com.example.data.commerce.ShopBranch
import com.example.data.commerce.ShopChatMessage
import com.example.data.commerce.ShopChatThread
import com.example.data.commerce.ShopCustomer
import com.example.data.commerce.ShopDebt
import com.example.data.commerce.ShopDebtPayment
import com.example.data.commerce.ShopDelivery
import com.example.data.commerce.ShopExpense
import com.example.data.commerce.ShopLanguage
import com.example.data.commerce.ShopOrder
import com.example.data.commerce.ShopOrderStatus
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.ShopPromotion
import com.example.data.commerce.ShopReview
import com.example.data.commerce.ShopSeller
import com.example.data.commerce.ShopSettings
import com.example.data.commerce.ShopStockTransfer
import com.example.data.commerce.ShopTicket
import com.example.data.commerce.TicketStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CommerceFeedback(
    val text: String,
    val isError: Boolean = false
)

class CommerceViewModel(
    private val repo: CommerceRepository,
    val profile: UserProfile
) : ViewModel() {

    val isAdmin: Boolean = profile.isAdminTier

    // Real-time Firestore streams
    val products: StateFlow<List<ShopProduct>> = repo.observeProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<ShopOrder>> = repo.observeOrders(isAdmin, profile.userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sellers: StateFlow<List<ShopSeller>> = repo.observeSellers(isAdmin, profile.userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val approvedSellers: StateFlow<List<ShopSeller>> = repo.observeApprovedSellers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mySeller: StateFlow<ShopSeller?> = repo.observeMySeller(profile.userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isApprovedSeller: StateFlow<Boolean> = mySeller
        .map { it?.parsedStatus == SellerStatus.APPROVED }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val sellerOrders: StateFlow<List<ShopOrder>> = if (isAdmin) {
        orders
    } else {
        repo.observeSellerOrders(profile.userId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val myKyc: StateFlow<KycRecord?> = repo.observeMyKyc(profile.userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allKyc: StateFlow<List<KycRecord>> = if (isAdmin) {
        repo.observeAllKyc().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val verifiedBadges: StateFlow<Map<String, VerifiedBadge>> = repo.observeVerifiedBadges()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val pendingKycCount: StateFlow<Int> = allKyc
        .map { list -> list.count { it.parsedStatus == KycStatus.PENDING } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val reviews: StateFlow<List<ShopReview>> = repo.observeReviews()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tickets: StateFlow<List<ShopTicket>> = repo.observeTickets(isAdmin, profile.userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val branches: StateFlow<List<ShopBranch>> = repo.observeBranches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deliveries: StateFlow<List<ShopDelivery>> = repo.observeDeliveries(isAdmin, profile.userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val promotions: StateFlow<List<ShopPromotion>> = repo.observePromotions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<ShopSettings> = repo.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettings())

    // Admin-only streams (gated cleanly so non-admin queries never fail rules)
    val customers: StateFlow<List<ShopCustomer>> = if (isAdmin) {
        repo.observeCustomers().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val journal: StateFlow<List<JournalEntry>> = if (isAdmin) {
        repo.observeJournal().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val expenses: StateFlow<List<ShopExpense>> = if (isAdmin) {
        repo.observeExpenses().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val debts: StateFlow<List<ShopDebt>> = if (isAdmin) {
        repo.observeDebts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val debtPayments: StateFlow<List<ShopDebtPayment>> = if (isAdmin) {
        repo.observeDebtPayments().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val transfers: StateFlow<List<ShopStockTransfer>> = if (isAdmin) {
        repo.observeTransfers().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val imports: StateFlow<List<ChinaImportShipment>> = if (isAdmin) {
        repo.observeImports().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else MutableStateFlow(emptyList())

    val chatThreads: StateFlow<List<ShopChatThread>> = repo.observeChatThreads(isAdmin, profile.userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeChatThread = MutableStateFlow<ShopChatThread?>(null)
    val activeChatThread: StateFlow<ShopChatThread?> = _activeChatThread.asStateFlow()

    fun observeMessagesFor(chatId: String) = repo.observeChatMessages(chatId)

    // Local interactive shopping & POS state
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _posCart = MutableStateFlow<List<CartItem>>(emptyList())
    val posCart: StateFlow<List<CartItem>> = _posCart.asStateFlow()

    private val _wishlistIds = MutableStateFlow<Set<String>>(emptySet())
    val wishlistIds: StateFlow<Set<String>> = _wishlistIds.asStateFlow()

    private val _language = MutableStateFlow(ShopLanguage.ENGLISH)
    val language: StateFlow<ShopLanguage> = _language.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<CommerceFeedback?>(null)
    val feedback: StateFlow<CommerceFeedback?> = _feedback.asStateFlow()

    private val _lastReceiptOrder = MutableStateFlow<ShopOrder?>(null)
    val lastReceiptOrder: StateFlow<ShopOrder?> = _lastReceiptOrder.asStateFlow()

    fun toggleLanguage() {
        _language.update { if (it == ShopLanguage.ENGLISH) ShopLanguage.HAUSA else ShopLanguage.ENGLISH }
    }

    fun clearFeedback() { _feedback.value = null }
    fun clearReceipt() { _lastReceiptOrder.value = null }

    fun toggleWishlist(productId: String) {
        _wishlistIds.update { if (productId in it) it - productId else it + productId }
    }

    fun addToCart(product: ShopProduct, isPos: Boolean = false) {
        if (product.isOutOfStock) {
            _feedback.value = CommerceFeedback("${product.name} is out of stock.", isError = true)
            return
        }
        val target = if (isPos) _posCart else _cart
        target.update { current ->
            val existing = current.firstOrNull { it.product.id == product.id }
            if (existing != null) {
                val nextQty = (existing.quantity + 1).coerceAtMost(product.stockQty.toInt().coerceAtLeast(1))
                current.map { if (it.product.id == product.id) it.copy(quantity = nextQty) else it }
            } else {
                current + CartItem(product, 1)
            }
        }
        if (!isPos) {
            _feedback.value = CommerceFeedback("Added ${product.name} to cart.")
        }
    }

    fun updateCartQty(productId: String, delta: Int, isPos: Boolean = false) {
        val target = if (isPos) _posCart else _cart
        target.update { current ->
            current.mapNotNull { item ->
                if (item.product.id != productId) item
                else {
                    val next = item.quantity + delta
                    when {
                        next <= 0 -> null
                        next > item.product.stockQty.toInt() -> item
                        else -> item.copy(quantity = next)
                    }
                }
            }
        }
    }

    fun clearCart(isPos: Boolean = false) {
        if (isPos) _posCart.value = emptyList() else _cart.value = emptyList()
    }

    fun findActiveCoupon(code: String): ShopPromotion? {
        val clean = code.trim().uppercase()
        if (clean.isBlank()) return null
        return promotions.value.firstOrNull { it.active && it.code.equals(clean, ignoreCase = true) }
    }

    private fun runAction(onSuccess: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess {
                if (!onSuccess.isNullOrBlank()) {
                    _feedback.value = CommerceFeedback(onSuccess, isError = false)
                }
            }.onFailure { err ->
                _feedback.value = CommerceFeedback(err.message ?: "Action failed.", isError = true)
            }
        }
    }

    fun checkout(payload: CheckoutPayload, isPos: Boolean = false) {
        val items = if (isPos) _posCart.value else _cart.value
        val subtotal = items.sumOf { it.lineTotalNgn }
        val couponDiscount = findActiveCoupon(payload.couponCode)?.calculateDiscount(subtotal) ?: 0L
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.placeOrder(profile, items, payload, couponDiscount)
            _isBusy.value = false
            res.onSuccess { order ->
                clearCart(isPos)
                _lastReceiptOrder.value = order
                _feedback.value = CommerceFeedback("Order ${order.orderNumber} completed!")
            }.onFailure { err ->
                _feedback.value = CommerceFeedback(err.message ?: "Checkout failed.", isError = true)
            }
        }
    }

    fun saveProduct(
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
        imageUrls: List<String>,
        videoUrl: String,
        featured: Boolean,
        active: Boolean
    ) = runAction(if (existingId == null) "Product added to inventory." else "Product updated.") {
        repo.saveProduct(
            existingId = existingId,
            sku = sku,
            name = name,
            description = description,
            category = category,
            variantLabel = variantLabel,
            costPriceNgn = costPriceNgn,
            wholesalePriceNgn = wholesalePriceNgn,
            retailPriceNgn = retailPriceNgn,
            discountPriceNgn = discountPriceNgn,
            stockQty = stockQty,
            lowStockThreshold = lowStockThreshold,
            branchId = branchId,
            sellerUid = if (isAdmin) "BAQEER" else profile.userId,
            sellerName = if (isAdmin) "Baqeer SmartX" else (mySeller.value?.businessName?.ifBlank { profile.displayName } ?: profile.displayName),
            imageUrls = imageUrls,
            videoUrl = videoUrl,
            featured = if (isAdmin) featured else false,
            active = active
        )
    }

    fun selectChatThread(thread: ShopChatThread?) {
        _activeChatThread.value = thread
    }

    fun openChatForProduct(product: ShopProduct?, onOpened: (ShopChatThread) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.startOrGetChatThread(profile, product)
            _isBusy.value = false
            res.onSuccess { thread ->
                _activeChatThread.value = thread
                onOpened(thread)
            }.onFailure { err ->
                _feedback.value = CommerceFeedback(err.message ?: "Unable to start chat.", isError = true)
            }
        }
    }

    fun openChatWithShop(sellerUid: String, sellerName: String, onOpened: (ShopChatThread) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.startOrGetShopChat(profile, sellerUid, sellerName)
            _isBusy.value = false
            res.onSuccess { thread ->
                _activeChatThread.value = thread
                onOpened(thread)
            }.onFailure { err ->
                _feedback.value = CommerceFeedback(err.message ?: "Unable to start chat.", isError = true)
            }
        }
    }

    fun sendChatMessage(chatId: String, text: String) {
        viewModelScope.launch {
            val res = repo.sendChatMessage(chatId, profile, text)
            res.onFailure { err ->
                _feedback.value = CommerceFeedback(err.message ?: "Message failed.", isError = true)
            }
        }
    }

    fun deleteProduct(productId: String) = runAction("Product removed.") {
        repo.deleteProduct(productId)
    }

    fun updateOrderStatus(orderId: String, status: ShopOrderStatus, note: String) =
        runAction("Order updated to ${status.label}.") {
            repo.updateOrderStatus(orderId, status, note, profile)
        }

    fun submitKyc(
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
    ) = runAction("KYC submitted for Admin review!") {
        repo.submitKyc(
            profile = profile,
            kycType = kycType,
            fullName = fullName,
            idType = idType,
            idNumber = idNumber,
            companyName = companyName,
            rcNumber = rcNumber,
            tinNumber = tinNumber,
            businessAddress = businessAddress,
            documentImageUrl = documentImageUrl,
            cacDocImageUrl = cacDocImageUrl
        )
    }

    fun reviewKyc(record: KycRecord, approve: Boolean, adminNote: String) =
        runAction(if (approve) "KYC approved — Blue Badge activated!" else "KYC status updated.") {
            repo.reviewKyc(record, approve, adminNote, profile)
        }

    fun submitReview(product: ShopProduct, rating: Int, comment: String) =
        runAction("Thank you! Your review is live.") {
            repo.submitReview(profile, product, rating, comment)
        }

    fun applyAsSeller(
        businessName: String,
        phone: String,
        categoryFocus: String,
        bankName: String = "",
        accountName: String = "",
        accountNumber: String = "",
        logoUrl: String = ""
    ) = runAction("Seller application submitted for Admin review.") {
        repo.applyAsSeller(profile, businessName, phone, categoryFocus, bankName, accountName, accountNumber, logoUrl)
    }

    fun updateSellerProfile(
        businessName: String,
        phone: String,
        categoryFocus: String,
        bankName: String,
        accountName: String,
        accountNumber: String,
        logoUrl: String = ""
    ) = runAction("Shop profile & logo saved.") {
        repo.updateSellerProfile(profile.userId, businessName, phone, categoryFocus, bankName, accountName, accountNumber, logoUrl)
    }

    fun updateSellerStatus(sellerId: String, status: SellerStatus, commissionPercent: Long) =
        runAction("Seller set to ${status.label}.") {
            repo.updateSellerStatus(sellerId, status, commissionPercent)
        }

    fun createTicket(subject: String, message: String) =
        runAction("Support message sent.") {
            repo.createTicket(profile, subject, message)
        }

    fun replyTicket(ticketId: String, reply: String, status: TicketStatus) =
        runAction("Reply saved.") {
            repo.replyTicket(ticketId, reply, status)
        }

    fun recordExpense(title: String, category: String, amountNgn: Long, paidFrom: String, note: String) =
        runAction("Expense recorded & posted to ledger.") {
            repo.recordExpense(profile, title, category, amountNgn, paidFrom, note)
        }

    fun createDebt(
        partyType: DebtPartyType,
        partyName: String,
        partyPhone: String,
        description: String,
        totalAmountNgn: Long,
        dueDateKey: String
    ) = runAction("Debt record saved.") {
        repo.createDebt(partyType, partyName, partyPhone, description, totalAmountNgn, dueDateKey)
    }

    fun recordDebtPayment(debt: ShopDebt, amountNgn: Long, method: String, note: String) =
        runAction("Debt payment posted.") {
            repo.recordDebtPayment(profile, debt, amountNgn, method, note)
        }

    fun saveBranch(code: String, name: String, city: String, address: String, managerName: String, phone: String) =
        runAction("Branch saved.") {
            repo.saveBranch(code, name, city, address, managerName, phone)
        }

    fun logStockTransfer(product: ShopProduct, fromBranch: String, toBranch: String, qty: Long, note: String) =
        runAction("Stock transfer recorded.") {
            repo.logStockTransfer(profile, product, fromBranch, toBranch, qty, note)
        }

    fun updateDelivery(deliveryId: String, riderName: String, riderPhone: String, status: DeliveryStatus) =
        runAction("Delivery status updated.") {
            repo.updateDelivery(deliveryId, riderName, riderPhone, status)
        }

    fun saveChinaImport(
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
    ) = runAction("China import shipment saved with landed cost.") {
        repo.saveChinaImport(
            supplierName, productName, quantity, shippingMode,
            rmbCostTotal, ngnPerRmb, freightCostNgn, customsCostNgn,
            localTransportNgn, otherCostNgn, targetSellingUnitNgn
        )
    }

    fun updateImportStatus(importId: String, status: ImportStatus) =
        runAction("Shipment updated to ${status.label}.") {
            repo.updateImportStatus(importId, status)
        }

    fun savePromotion(code: String, title: String, discountType: String, discountValue: Long, minOrderNgn: Long, flashSale: Boolean) =
        runAction("Promotion saved.") {
            repo.savePromotion(code, title, discountType, discountValue, minOrderNgn, flashSale)
        }

    fun togglePromotion(promoId: String, active: Boolean) =
        runAction(if (active) "Promotion enabled." else "Promotion paused.") {
            repo.togglePromotion(promoId, active)
        }

    fun saveSettings(settings: ShopSettings) =
        runAction("Store settings saved.") {
            repo.saveSettings(settings)
        }

    fun saveCustomerNote(customerId: String, note: String) =
        runAction("Customer note updated.") {
            repo.saveCustomerNote(customerId, note)
        }
}
