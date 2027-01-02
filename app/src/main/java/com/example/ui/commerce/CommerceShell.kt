package com.example.ui.commerce

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.commerce.CommerceSubScreen
import com.example.data.commerce.CommerceTab
import com.example.data.commerce.SellerStatus
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.ShopStrings
import com.example.data.commerce.TicketStatus
import com.example.data.commerce.formatNgn
import com.example.ui.components.FeedbackBanner
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.viewmodel.CommerceViewModel

@Composable
fun CommerceShell(
    viewModel: CommerceViewModel,
    walletBalanceNgn: Long,
    onExitMarket: () -> Unit,
    onOpenVoucherData: () -> Unit = onExitMarket
) {
    val context = LocalContext.current
    val isAdmin = viewModel.isAdmin
    var currentTab by remember { mutableStateOf(CommerceTab.SHOP) }
    var subScreen by remember { mutableStateOf(CommerceSubScreen.NONE) }
    var showCartDialog by remember { mutableStateOf(false) }
    var detailProduct by remember { mutableStateOf<ShopProduct?>(null) }
    var visitingStore by remember { mutableStateOf<Pair<String, String>?>(null) }

    val products by viewModel.products.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val sellers by viewModel.sellers.collectAsStateWithLifecycle()
    val approvedSellers by viewModel.approvedSellers.collectAsStateWithLifecycle()
    val mySeller by viewModel.mySeller.collectAsStateWithLifecycle()
    val isApprovedSeller by viewModel.isApprovedSeller.collectAsStateWithLifecycle()
    val sellerOrders by viewModel.sellerOrders.collectAsStateWithLifecycle()
    val myKyc by viewModel.myKyc.collectAsStateWithLifecycle()
    val allKyc by viewModel.allKyc.collectAsStateWithLifecycle()
    val verifiedBadges by viewModel.verifiedBadges.collectAsStateWithLifecycle()
    val pendingKycCount by viewModel.pendingKycCount.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val isMyKycVerified = verifiedBadges.containsKey(viewModel.profile.userId)
    val myBadgeIsCompany = verifiedBadges[viewModel.profile.userId]?.isCompany == true
    val tickets by viewModel.tickets.collectAsStateWithLifecycle()
    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val transfers by viewModel.transfers.collectAsStateWithLifecycle()
    val deliveries by viewModel.deliveries.collectAsStateWithLifecycle()
    val imports by viewModel.imports.collectAsStateWithLifecycle()
    val promotions by viewModel.promotions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val journal by viewModel.journal.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val debts by viewModel.debts.collectAsStateWithLifecycle()
    val debtPayments by viewModel.debtPayments.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val posCart by viewModel.posCart.collectAsStateWithLifecycle()
    val wishlistIds by viewModel.wishlistIds.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val chatThreads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val activeChatThread by viewModel.activeChatThread.collectAsStateWithLifecycle()
    val lastReceipt by viewModel.lastReceiptOrder.collectAsStateWithLifecycle()

    val visibleTabs = remember(isAdmin, isApprovedSeller) {
        when {
            isAdmin -> listOf(CommerceTab.SHOP, CommerceTab.POS, CommerceTab.INVENTORY, CommerceTab.ORDERS, CommerceTab.HUB)
            isApprovedSeller -> listOf(CommerceTab.SHOP, CommerceTab.INVENTORY, CommerceTab.ORDERS, CommerceTab.HUB)
            else -> listOf(CommerceTab.SHOP, CommerceTab.ORDERS, CommerceTab.HUB)
        }
    }

    val cartQty = cart.sumOf { it.quantity }
    val isFullScreenOverlay = detailProduct != null || visitingStore != null

    BackHandler {
        when {
            visitingStore != null -> visitingStore = null
            detailProduct != null -> detailProduct = null
            subScreen == CommerceSubScreen.CHAT && activeChatThread != null -> viewModel.selectChatThread(null)
            subScreen != CommerceSubScreen.NONE -> subScreen = CommerceSubScreen.NONE
            currentTab != CommerceTab.SHOP -> currentTab = CommerceTab.SHOP
            else -> onExitMarket()
        }
    }

    val navColors = NavigationBarItemDefaults.colors(
        selectedIconColor = ChampagneGold,
        selectedTextColor = ChampagneGold,
        indicatorColor = GoldContainer,
        unselectedIconColor = TextSecondary,
        unselectedTextColor = TextSecondary
    )
    val railColors = NavigationRailItemDefaults.colors(
        selectedIconColor = ChampagneGold,
        selectedTextColor = ChampagneGold,
        indicatorColor = GoldContainer,
        unselectedIconColor = TextSecondary,
        unselectedTextColor = TextSecondary
    )

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(VoidNavy)) {
            val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = VoidNavy,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && !isFullScreenOverlay) {
                    NavigationBar(containerColor = SurfaceNavy) {
                        visibleTabs.forEach { tab ->
                            val (label, selIcon, unselIcon) = tabMeta(tab, language, isAdmin)
                            NavigationBarItem(
                                selected = currentTab == tab && subScreen == CommerceSubScreen.NONE,
                                onClick = { subScreen = CommerceSubScreen.NONE; currentTab = tab },
                                icon = { Icon(if (currentTab == tab && subScreen == CommerceSubScreen.NONE) selIcon else unselIcon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) },
                                colors = navColors,
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail && !isFullScreenOverlay) {
                    NavigationRail(containerColor = SurfaceNavy, modifier = Modifier.fillMaxHeight()) {
                        visibleTabs.forEach { tab ->
                            val (label, selIcon, unselIcon) = tabMeta(tab, language, isAdmin)
                            NavigationRailItem(
                                selected = currentTab == tab && subScreen == CommerceSubScreen.NONE,
                                onClick = { subScreen = CommerceSubScreen.NONE; currentTab = tab },
                                icon = { Icon(if (currentTab == tab && subScreen == CommerceSubScreen.NONE) selIcon else unselIcon, contentDescription = label) },
                                label = { Text(label) },
                                colors = railColors,
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Market Header Bar (hidden during 1688 full-screen product/store views)
                    if (!isFullScreenOverlay) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = {
                                    when {
                                        subScreen == CommerceSubScreen.CHAT && activeChatThread != null -> viewModel.selectChatThread(null)
                                        subScreen != CommerceSubScreen.NONE -> subScreen = CommerceSubScreen.NONE
                                        else -> onExitMarket()
                                    }
                                },
                                modifier = Modifier.testTag("commerce_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                            }
                            if (subScreen == CommerceSubScreen.NONE && settings.hasLogo) {
                                ShopLogoAvatar(
                                    logoUrl = settings.logoUrl,
                                    fallbackName = settings.businessName,
                                    size = 32.dp,
                                    isCircle = true,
                                    isVerified = true,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = if (subScreen == CommerceSubScreen.NONE) "SmartX Market" else subScreen.name.replace("_", " "),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isMyKycVerified && subScreen == CommerceSubScreen.NONE) {
                                        VerifiedBlueBadge(isCompany = myBadgeIsCompany, size = 15.dp)
                                    }
                                }
                                Text(
                                    text = if (subScreen == CommerceSubScreen.NONE) "Baqeer SmartX Limited • ${language.code}" else "Tap back to return to Hub",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onOpenVoucherData,
                                modifier = Modifier.testTag("commerce_header_voucher_data_btn")
                            ) {
                                Icon(Icons.Outlined.Wifi, contentDescription = ShopStrings.buyVoucherData(language), tint = ChampagneGold)
                            }
                            IconButton(onClick = viewModel::toggleLanguage, modifier = Modifier.testTag("commerce_lang_toggle")) {
                                Icon(Icons.Outlined.Translate, contentDescription = "Switch English/Hausa", tint = TextSecondary)
                            }
                            IconButton(onClick = { showCartDialog = true }, modifier = Modifier.testTag("commerce_cart_button")) {
                                BadgedBox(badge = {
                                    if (cartQty > 0) {
                                        Badge(containerColor = RoyalGold, contentColor = OnGold) {
                                            Text(cartQty.coerceAtMost(99).toString())
                                        }
                                    }
                                }) {
                                    Icon(Icons.Outlined.ShoppingCart, contentDescription = "Shopping cart", tint = ChampagneGold)
                                }
                            }
                        }
                    }
                    }

                    feedback?.let { fb ->
                        FeedbackBanner(text = fb.text, isError = fb.isError, onDismiss = viewModel::clearFeedback)
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val activeStore = visitingStore
                        val activeDetail = detailProduct?.let { dp -> products.firstOrNull { it.id == dp.id } ?: dp }
                        if (activeStore != null) {
                            val (storeUid, storeName) = activeStore
                            val matchedSeller = approvedSellers.firstOrNull { it.ownerUid == storeUid || it.id == storeUid }
                            SellerStorefrontPage(
                                sellerUid = storeUid,
                                sellerName = storeName,
                                seller = matchedSeller,
                                products = products,
                                reviews = reviews,
                                verifiedBadges = verifiedBadges,
                                language = language,
                                onBack = { visitingStore = null },
                                onChatShop = { uid, name ->
                                    viewModel.openChatWithShop(uid, name) {
                                        visitingStore = null
                                        detailProduct = null
                                        subScreen = CommerceSubScreen.CHAT
                                    }
                                },
                                onSelectProduct = { prod ->
                                    visitingStore = null
                                    detailProduct = prod
                                },
                                companyLogoUrl = settings.logoUrl
                            )
                        } else if (activeDetail != null) {
                            val sellerUid = activeDetail.sellerUid.ifBlank { "BAQEER" }
                            val matchedSeller = approvedSellers.firstOrNull { it.ownerUid == sellerUid || it.id == sellerUid }
                            ProductDetailScreen(
                                product = activeDetail,
                                allProducts = products,
                                reviews = reviews,
                                seller = matchedSeller,
                                verifiedBadges = verifiedBadges,
                                isWishlisted = activeDetail.id in wishlistIds,
                                language = language,
                                onBack = { detailProduct = null },
                                onToggleWishlist = { viewModel.toggleWishlist(activeDetail.id) },
                                onAddToCart = { p -> viewModel.addToCart(p, false) },
                                onOrderNow = { p ->
                                    viewModel.addToCart(p, false)
                                    detailProduct = null
                                    visitingStore = null
                                    subScreen = CommerceSubScreen.NONE
                                    currentTab = CommerceTab.SHOP
                                    showCartDialog = true
                                },
                                onChatSeller = { p ->
                                    viewModel.openChatForProduct(p) {
                                        detailProduct = null
                                        visitingStore = null
                                        subScreen = CommerceSubScreen.CHAT
                                    }
                                },
                                onVisitStore = { uid, name -> visitingStore = uid to name },
                                onSelectProduct = { nextProd -> detailProduct = nextProd },
                                onSubmitReview = viewModel::submitReview,
                                companyLogoUrl = settings.logoUrl
                            )
                        } else if (subScreen != CommerceSubScreen.NONE) {
                            when (subScreen) {
                                CommerceSubScreen.OWNER_CONTROL -> OwnerControlCenterScreen(products, orders, expenses, debts, sellers, imports)
                                CommerceSubScreen.FINANCE -> CommerceFinanceScreen(orders, expenses, journal, viewModel::recordExpense)
                                CommerceSubScreen.DEBTS -> CommerceDebtsScreen(debts, debtPayments, viewModel::createDebt, viewModel::recordDebtPayment)
                                CommerceSubScreen.CHINA_IMPORTS -> ChinaImportsScreen(imports, viewModel::saveChinaImport, viewModel::updateImportStatus)
                                CommerceSubScreen.SELLERS -> SellersMarketplaceScreen(
                                    isAdmin = isAdmin,
                                    profile = viewModel.profile,
                                    sellers = sellers,
                                    mySeller = mySeller,
                                    myProductCount = products.count { it.sellerUid == viewModel.profile.userId },
                                    onApply = viewModel::applyAsSeller,
                                    onUpdateProfile = viewModel::updateSellerProfile,
                                    onUpdateStatus = viewModel::updateSellerStatus,
                                    onOpenMyProducts = {
                                        subScreen = CommerceSubScreen.NONE
                                        currentTab = CommerceTab.INVENTORY
                                    },
                                    verifiedBadges = verifiedBadges
                                )
                                CommerceSubScreen.KYC -> CommerceKycScreen(
                                    profile = viewModel.profile,
                                    isAdmin = isAdmin,
                                    myKyc = myKyc,
                                    allKyc = allKyc,
                                    verifiedBadges = verifiedBadges,
                                    language = language,
                                    onSubmitKyc = viewModel::submitKyc,
                                    onReviewKyc = viewModel::reviewKyc
                                )
                                CommerceSubScreen.BRANCHES -> BranchesAndDeliveriesScreen(false, branches, transfers, deliveries, isAdmin, viewModel::saveBranch, viewModel::updateDelivery)
                                CommerceSubScreen.DELIVERIES -> BranchesAndDeliveriesScreen(true, branches, transfers, deliveries, isAdmin, viewModel::saveBranch, viewModel::updateDelivery)
                                CommerceSubScreen.CHAT -> CommerceChatScreen(
                                    profile = viewModel.profile,
                                    isAdmin = isAdmin,
                                    threads = chatThreads,
                                    activeThread = activeChatThread,
                                    observeMessages = viewModel::observeMessagesFor,
                                    onSelectThread = viewModel::selectChatThread,
                                    onStartGeneralChat = { viewModel.openChatForProduct(null) },
                                    onSendMessage = viewModel::sendChatMessage,
                                    approvedSellers = approvedSellers,
                                    verifiedBadges = verifiedBadges,
                                    onStartShopChat = { shop ->
                                        viewModel.openChatWithShop(shop.ownerUid.ifBlank { shop.id }, shop.businessName)
                                    },
                                    language = language,
                                    companyLogoUrl = settings.logoUrl
                                )
                                CommerceSubScreen.HIKIMA_AI -> HikimaAiScreen(
                                    isAdmin = isAdmin,
                                    language = language,
                                    products = products,
                                    orders = orders,
                                    expenses = expenses,
                                    debts = debts,
                                    sellers = sellers,
                                    imports = imports
                                )
                                else -> CrmSupportPromosSettingsView(
                                    subScreen = subScreen,
                                    isAdmin = isAdmin,
                                    customers = customers,
                                    tickets = tickets,
                                    promotions = promotions,
                                    products = products,
                                    wishlistIds = wishlistIds,
                                    settings = settings,
                                    language = language,
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onCreateTicket = viewModel::createTicket,
                                    onReplyTicket = viewModel::replyTicket,
                                    onSavePromo = viewModel::savePromotion,
                                    onTogglePromo = viewModel::togglePromotion,
                                    onSaveSettings = viewModel::saveSettings,
                                    onAddToCart = { viewModel.addToCart(it, false) }
                                )
                            }
                        } else {
                            when (currentTab) {
                                CommerceTab.SHOP -> CommerceStorefrontScreen(
                                    profile = viewModel.profile,
                                    products = products,
                                    cart = cart,
                                    wishlistIds = wishlistIds,
                                    promotions = promotions,
                                    settings = settings,
                                    language = language,
                                    walletBalanceNgn = walletBalanceNgn,
                                    showCartDialog = showCartDialog,
                                    onDismissCartDialog = { showCartDialog = false },
                                    onAddToCart = { viewModel.addToCart(it, false) },
                                    onUpdateCartQty = { id, d -> viewModel.updateCartQty(id, d, false) },
                                    onToggleWishlist = viewModel::toggleWishlist,
                                    onCheckout = { viewModel.checkout(it, false) },
                                    onFindCoupon = viewModel::findActiveCoupon,
                                    approvedSellers = approvedSellers,
                                    verifiedBadges = verifiedBadges,
                                    onOpenVoucherData = onOpenVoucherData,
                                    onOpenSellerCenter = { subScreen = CommerceSubScreen.SELLERS },
                                    onOpenChatInbox = {
                                        viewModel.selectChatThread(null)
                                        subScreen = CommerceSubScreen.CHAT
                                    },
                                    onChatSeller = { prod ->
                                        viewModel.openChatForProduct(prod) {
                                            subScreen = CommerceSubScreen.CHAT
                                        }
                                    },
                                    onOpenProductDetail = { prod ->
                                        detailProduct = prod
                                    }
                                )
                                CommerceTab.POS -> CommercePosScreen(
                                    profile = viewModel.profile,
                                    products = products,
                                    posCart = posCart,
                                    orders = orders,
                                    onAddToPos = { viewModel.addToCart(it, true) },
                                    onUpdateQty = { id, d -> viewModel.updateCartQty(id, d, true) },
                                    onClearPos = { viewModel.clearCart(true) },
                                    onCompleteSale = { viewModel.checkout(it, true) }
                                )
                                CommerceTab.INVENTORY -> CommerceInventoryScreen(
                                    products = products,
                                    branches = branches,
                                    isAdmin = isAdmin,
                                    currentSellerUid = if (isAdmin) "BAQEER" else viewModel.profile.userId,
                                    shopTitle = if (isAdmin) "Baqeer SmartX" else (mySeller?.businessName?.ifBlank { "My Shop" } ?: "My Shop"),
                                    onSaveProduct = viewModel::saveProduct,
                                    onDeleteProduct = viewModel::deleteProduct
                                )
                                CommerceTab.ORDERS -> CommerceOrdersScreen(
                                    orders = orders,
                                    isAdmin = isAdmin,
                                    isApprovedSeller = isApprovedSeller,
                                    sellerOrders = sellerOrders,
                                    currentUserId = viewModel.profile.userId,
                                    onUpdateStatus = viewModel::updateOrderStatus
                                )
                                CommerceTab.HUB -> CommerceHubMenuScreen(
                                    isAdmin = isAdmin,
                                    ordersCount = orders.size,
                                    lowStockCount = products.count { it.isLowStock || it.isOutOfStock },
                                    openTicketsCount = tickets.count { it.parsedStatus == TicketStatus.OPEN },
                                    pendingSellersCount = sellers.count { it.parsedStatus == SellerStatus.PENDING },
                                    pendingKycCount = pendingKycCount,
                                    isMyKycVerified = isMyKycVerified,
                                    onOpenSubScreen = { subScreen = it }
                                )
                            }
                        }

                        if (isBusy) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(VoidNavy.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(40.dp))
                            }
                        }
                    }
                }
            }
        }
        }

        // Global Draggable Circular "Hikima AI" Button (visible across all Market screens)
        FloatingHikimaAiOverlay(
            isAdmin = isAdmin,
            language = language,
            products = products,
            orders = orders,
            expenses = expenses,
            debts = debts,
            sellers = sellers,
            imports = imports
        )
    }

    // Instant Receipt Modal after Checkout / POS Sale
    lastReceipt?.let { order ->
        var copied by remember(order.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = viewModel::clearReceipt,
            containerColor = SurfaceNavy,
            title = { Text("Receipt • ${order.orderNumber}", color = SuccessEmerald, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(settings.businessName, style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                    Text("Customer: ${order.buyerName}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("Items: ${order.itemsSummary}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("Method: ${order.parsedPayment.label} • Status: ${order.parsedStatus.label}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    if (order.transferTrackingId.isNotBlank()) {
                        Surface(
                            color = GoldContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("TRANSFER REFERENCE ID", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(order.transferTrackingId, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    if (copied) Text("Copied!", style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
                                }
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Transfer Reference", order.transferTrackingId))
                                    copied = true
                                }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Tracking ID", tint = ChampagneGold)
                                }
                            }
                        }
                        Text(
                            text = ShopStrings.transferRefNotice(language, order.transferTrackingId),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                    SummaryLine("Subtotal", formatNgn(order.subtotalNgn))
                    if (order.discountNgn > 0L) SummaryLine("Discount", "-${formatNgn(order.discountNgn)}", SuccessEmerald)
                    if (order.deliveryFeeNgn > 0L) SummaryLine("Delivery", formatNgn(order.deliveryFeeNgn))
                    SummaryLine("TOTAL PAID", formatNgn(order.totalNgn), ChampagneGold, bold = true)
                    Text(settings.receiptFooter, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            },
            confirmButton = {
                Button(onClick = viewModel::clearReceipt, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

private fun tabMeta(tab: CommerceTab, language: com.example.data.commerce.ShopLanguage, isAdmin: Boolean = true) = when (tab) {
    CommerceTab.SHOP -> Triple(ShopStrings.tabShop(language), Icons.Filled.Storefront, Icons.Outlined.Storefront)
    CommerceTab.POS -> Triple(ShopStrings.tabPos(language), Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale)
    CommerceTab.INVENTORY -> Triple(
        if (isAdmin) ShopStrings.tabStock(language) else ShopStrings.tabMyShop(language),
        Icons.Filled.Inventory2,
        Icons.Outlined.Inventory2
    )
    CommerceTab.ORDERS -> Triple(ShopStrings.tabOrders(language), Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong)
    CommerceTab.HUB -> Triple(ShopStrings.tabHub(language), Icons.Filled.GridView, Icons.Outlined.GridView)
}
