package com.example.ui.commerce

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UserProfile
import com.example.data.commerce.ChinaImportShipment
import com.example.data.commerce.CommerceSubScreen
import com.example.data.commerce.DeliveryStatus
import com.example.data.commerce.ImportStatus
import com.example.data.commerce.SellerStatus
import com.example.data.commerce.ShopBranch
import com.example.data.commerce.ShopCustomer
import com.example.data.commerce.ShopDebt
import com.example.data.commerce.ShopDelivery
import com.example.data.commerce.ShopExpense
import com.example.data.commerce.ShopLanguage
import com.example.data.commerce.ShopOrder
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.ShopPromotion
import com.example.data.commerce.ShopSeller
import com.example.data.commerce.ShopSettings
import com.example.data.commerce.ShopStockTransfer
import com.example.data.commerce.ShopTicket
import com.example.data.commerce.TicketStatus
import com.example.data.commerce.VerifiedBadge
import com.example.data.commerce.computeChinaLandedCost
import com.example.data.commerce.formatNgn
import com.example.data.commerce.formatRmb
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InfoSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

private data class HubModuleItem(
    val screen: CommerceSubScreen,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val adminOnly: Boolean = false
)

@Composable
fun CommerceHubMenuScreen(
    isAdmin: Boolean,
    ordersCount: Int,
    lowStockCount: Int,
    openTicketsCount: Int,
    pendingSellersCount: Int,
    pendingKycCount: Int = 0,
    isMyKycVerified: Boolean = false,
    onOpenSubScreen: (CommerceSubScreen) -> Unit
) {
    val modules = remember(isAdmin, isMyKycVerified, pendingKycCount) {
        listOf(
            HubModuleItem(CommerceSubScreen.OWNER_CONTROL, "Owner Control Center", "Live KPIs, revenue, margin & ecosystem overview", Icons.Outlined.Dashboard, adminOnly = true),
            HubModuleItem(
                CommerceSubScreen.KYC,
                if (isAdmin) "KYC Verification ($pendingKycCount)" else "KYC Verification",
                when {
                    isAdmin -> "Verify Users & Companies (CAC) • Grant Blue Badge"
                    isMyKycVerified -> "Verified Blue Badge Active across Market & Chat"
                    else -> "Verify User or Company (CAC) for Blue Badge"
                },
                Icons.Outlined.VerifiedUser
            ),
            HubModuleItem(CommerceSubScreen.FINANCE, "Finance & Accounting", "P&L, COGS, expenses & double-entry ledger", Icons.Outlined.AccountBalance, adminOnly = true),
            HubModuleItem(CommerceSubScreen.DEBTS, "Debt Management", "Customer receivables, supplier payables & history", Icons.Outlined.MoneyOff, adminOnly = true),
            HubModuleItem(CommerceSubScreen.CHINA_IMPORTS, "China Imports", "RMB landed cost calculator, freight & customs", Icons.Outlined.FlightTakeoff, adminOnly = true),
            HubModuleItem(CommerceSubScreen.SELLERS, if (isAdmin) "Multi-Vendor Sellers" else "Sell on SmartX", "Applications, approvals, commissions & payouts", Icons.Outlined.Storefront),
            HubModuleItem(CommerceSubScreen.BRANCHES, "Branches & Transfers", "Retail branches & inter-branch stock logs", Icons.Outlined.Store, adminOnly = true),
            HubModuleItem(CommerceSubScreen.DELIVERIES, "Delivery & Logistics", "Zones, dispatch riders & live shipment status", Icons.Outlined.LocalShipping),
            HubModuleItem(CommerceSubScreen.CRM, "CRM & Customers", "Customer LTV, VIP segments & notes", Icons.Outlined.Group, adminOnly = true),
            HubModuleItem(CommerceSubScreen.PROMOTIONS, "Promotions & Coupons", "Discounts & flash sales", Icons.Outlined.LocalOffer, adminOnly = true),
            HubModuleItem(CommerceSubScreen.WISHLIST, "Saved Wishlist", "Items saved for later", Icons.Outlined.FavoriteBorder),
            HubModuleItem(CommerceSubScreen.CHAT, "Direct Messages / Chat", "Real-time buyer & seller messaging", Icons.Outlined.ChatBubbleOutline),
            HubModuleItem(CommerceSubScreen.SUPPORT, "Support Messages", "Open inquiries & threaded replies", Icons.Outlined.SupportAgent),
            HubModuleItem(CommerceSubScreen.HIKIMA_AI, "HIKIMA AI Assistant", "Live Gemini business coach (English & Hausa)", Icons.Outlined.AutoAwesome),
            HubModuleItem(CommerceSubScreen.SETTINGS, "Ecosystem Settings", "Bank transfer account, delivery fee & EN/HA language", Icons.Outlined.Settings, adminOnly = true)
        ).filter { !it.adminOnly || isAdmin }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isAdmin) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("Orders", ordersCount.toString(), Icons.Outlined.Dashboard, ChampagneGold, Modifier.weight(1f))
                    KpiTile("Low Stock", lowStockCount.toString(), Icons.Outlined.Store, if (lowStockCount > 0) WarningAmber else SuccessEmerald, Modifier.weight(1f))
                }
            }
            if (openTicketsCount > 0 || pendingSellersCount > 0 || pendingKycCount > 0) {
                item {
                    VaultCard(highlightGold = true) {
                        Text("Attention Queue", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                        Text(
                            "$pendingKycCount pending KYC • $pendingSellersCount pending seller(s) • $openTicketsCount open ticket(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
        items(modules, key = { it.screen.name }) { mod ->
            VaultCard(
                highlightGold = mod.screen == CommerceSubScreen.OWNER_CONTROL ||
                    mod.screen == CommerceSubScreen.KYC ||
                    mod.screen == CommerceSubScreen.CHINA_IMPORTS ||
                    mod.screen == CommerceSubScreen.HIKIMA_AI,
                onClick = { onOpenSubScreen(mod.screen) },
                modifier = Modifier.testTag("hub_${mod.screen.name.lowercase()}")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(GoldContainer, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(mod.icon, contentDescription = mod.title, tint = ChampagneGold, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mod.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(mod.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun OwnerControlCenterScreen(
    products: List<ShopProduct>,
    orders: List<ShopOrder>,
    expenses: List<ShopExpense>,
    debts: List<ShopDebt>,
    sellers: List<ShopSeller>,
    imports: List<ChinaImportShipment>
) {
    val totalSales = orders.sumOf { it.totalNgn }
    val grossProfit = orders.sumOf { it.grossProfitNgn }
    val totalExpenses = expenses.sumOf { it.amountNgn }
    val netProfit = grossProfit - totalExpenses
    val outstandingReceivables = debts.sumOf { it.remainingNgn }
    val stockAtRetail = products.sumOf { it.effectivePriceNgn * it.stockQty.coerceAtLeast(0L) }
    val activeSellers = sellers.count { it.parsedStatus == SellerStatus.APPROVED }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            VaultCard(highlightGold = true) {
                Text("BAQEER SMARTX LIMITED", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                Text("Owner Control Center", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Live consolidated metrics across Storefront, POS, Marketplace & Imports", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Total Revenue", formatNgn(totalSales), Icons.Outlined.AccountBalance, ChampagneGold, Modifier.weight(1f))
                KpiTile("Net Profit", formatNgn(netProfit), Icons.Outlined.Dashboard, if (netProfit >= 0) SuccessEmerald else ErrorCrimson, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Stock Value", formatNgn(stockAtRetail), Icons.Outlined.Store, InfoSky, Modifier.weight(1f))
                KpiTile("Open Debts", formatNgn(outstandingReceivables), Icons.Outlined.MoneyOff, WarningAmber, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Approved Sellers", activeSellers.toString(), Icons.Outlined.Storefront, SuccessEmerald, Modifier.weight(1f))
                KpiTile("China Shipments", imports.size.toString(), Icons.Outlined.FlightTakeoff, ChampagneGold, Modifier.weight(1f))
            }
        }
        item {
            VaultCard {
                Text("Executive Summary", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                SummaryLine("Total Orders", orders.size.toString())
                SummaryLine("Gross Profit", formatNgn(grossProfit), SuccessEmerald)
                SummaryLine("Operating Expenses", formatNgn(totalExpenses), WarningAmber)
                SummaryLine("Catalog SKUs", products.size.toString())
                SummaryLine("Out of Stock SKUs", products.count { it.isOutOfStock }.toString(), ErrorCrimson)
            }
        }
    }
}

@Composable
fun ChinaImportsScreen(
    imports: List<ChinaImportShipment>,
    onSaveImport: (String, String, Long, String, Long, Long, Long, Long, Long, Long, Long) -> Unit,
    onUpdateStatus: (String, ImportStatus) -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_china_imports_1798828295916) else null

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = MaterialTheme.shapes.large, border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)), color = SurfaceNavy) {
                Box(modifier = Modifier.fillMaxWidth().height(146.dp)) {
                    AsyncImage(
                        model = R.drawable.img_china_imports_1798828295916,
                        contentDescription = "China Imports & Landed Cost",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(modifier = Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(VoidNavy.copy(alpha = 0.94f), VoidNavy.copy(alpha = 0.3f)))))
                    Column(modifier = Modifier.align(Alignment.CenterStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill("INTERNATIONAL PROCUREMENT", ChampagneGold, GoldContainer)
                        Text("China Imports & Landed Cost", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("RMB → NGN + Freight + Customs + Local", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
        item {
            Button(
                onClick = { showForm = true },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("New Shipment / Cost Calculator", fontWeight = FontWeight.Bold)
            }
        }
        if (imports.isEmpty()) {
            item { EmptyStateCard("No Shipments Yet", "Record China purchases to calculate exact landed cost per unit & margin.") }
        } else {
            items(imports.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { imp ->
                VaultCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${imp.reference} • ${imp.shippingMode}", fontFamily = JetBrainsMonoFontFamily, color = ChampagneGold, fontWeight = FontWeight.Bold)
                        StatusPill(imp.parsedStatus.label, InfoSky, SurfaceNavy)
                    }
                    Text("${imp.productName} (${imp.quantity} units)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Supplier: ${imp.supplierName} • ${formatRmb(imp.rmbCostTotal)} @ ₦${imp.ngnPerRmb}/¥", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    SummaryLine("Total Landed Cost", formatNgn(imp.totalLandedCostNgn), ChampagneGold, bold = true)
                    SummaryLine("Unit Landed Cost", formatNgn(imp.unitLandedCostNgn))
                    SummaryLine("Expected Profit (${imp.profitMarginPercent}%)", formatNgn(imp.expectedTotalProfitNgn), if (imp.expectedTotalProfitNgn >= 0) SuccessEmerald else ErrorCrimson)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ImportStatus.entries) { st ->
                            FilterChip(selected = imp.parsedStatus == st, onClick = { onUpdateStatus(imp.id, st) }, label = { Text(st.label) }, modifier = Modifier.height(48.dp))
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        var supplier by remember { mutableStateOf("") }
        var product by remember { mutableStateOf("") }
        var qtyText by remember { mutableStateOf("100") }
        var mode by remember { mutableStateOf("AIR") }
        var rmbText by remember { mutableStateOf("") }
        var rateText by remember { mutableStateOf("220") }
        var freightText by remember { mutableStateOf("") }
        var customsText by remember { mutableStateOf("") }
        var localText by remember { mutableStateOf("") }
        var otherText by remember { mutableStateOf("") }
        var sellUnitText by remember { mutableStateOf("") }

        val breakdown = computeChinaLandedCost(
            qtyText.toLongOrNull() ?: 1L,
            rmbText.toLongOrNull() ?: 0L,
            rateText.toLongOrNull() ?: 220L,
            freightText.toLongOrNull() ?: 0L,
            customsText.toLongOrNull() ?: 0L,
            localText.toLongOrNull() ?: 0L,
            otherText.toLongOrNull() ?: 0L,
            sellUnitText.toLongOrNull() ?: 0L
        )

        AlertDialog(
            onDismissRequest = { showForm = false },
            containerColor = SurfaceNavy,
            title = { Text("China Import Landed Cost", color = TextPrimary) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(value = product, onValueChange = { product = it.take(80) }, label = { Text("Product / Batch Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = supplier, onValueChange = { supplier = it.take(60) }, label = { Text("Supplier / Factory") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = qtyText, onValueChange = { qtyText = it.filter(Char::isDigit) }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            FilterChip(selected = mode == "AIR", onClick = { mode = "AIR" }, label = { Text("Air") }, modifier = Modifier.height(48.dp))
                            FilterChip(selected = mode == "SEA", onClick = { mode = "SEA" }, label = { Text("Sea") }, modifier = Modifier.height(48.dp))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = rmbText, onValueChange = { rmbText = it.filter(Char::isDigit) }, label = { Text("RMB Total (¥)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = rateText, onValueChange = { rateText = it.filter(Char::isDigit) }, label = { Text("₦ / RMB") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.8f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = freightText, onValueChange = { freightText = it.filter(Char::isDigit) }, label = { Text("Freight ₦") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = customsText, onValueChange = { customsText = it.filter(Char::isDigit) }, label = { Text("Customs ₦") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = localText, onValueChange = { localText = it.filter(Char::isDigit) }, label = { Text("Local ₦") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = otherText, onValueChange = { otherText = it.filter(Char::isDigit) }, label = { Text("Other ₦") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                    item { OutlinedTextField(value = sellUnitText, onValueChange = { sellUnitText = it.filter(Char::isDigit) }, label = { Text("Target Selling Price / Unit (₦)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Surface(color = VoidNavy, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SummaryLine("Product Cost", formatNgn(breakdown.productCostNgn))
                                SummaryLine("TOTAL LANDED COST", formatNgn(breakdown.totalLandedCostNgn), ChampagneGold, bold = true)
                                SummaryLine("Unit Cost", formatNgn(breakdown.unitLandedCostNgn))
                                SummaryLine("Profit (${breakdown.marginPercent}%)", formatNgn(breakdown.expectedTotalProfitNgn), if (breakdown.expectedTotalProfitNgn >= 0) SuccessEmerald else ErrorCrimson)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (product.trim().length >= 2) {
                            onSaveImport(
                                supplier.ifBlank { "China Supplier" }, product,
                                qtyText.toLongOrNull() ?: 1L, mode,
                                rmbText.toLongOrNull() ?: 0L, rateText.toLongOrNull() ?: 220L,
                                freightText.toLongOrNull() ?: 0L, customsText.toLongOrNull() ?: 0L,
                                localText.toLongOrNull() ?: 0L, otherText.toLongOrNull() ?: 0L,
                                sellUnitText.toLongOrNull() ?: 0L
                            )
                            showForm = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
                ) { Text("Save Shipment", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }
}

@Composable
fun SellersMarketplaceScreen(
    isAdmin: Boolean,
    profile: UserProfile,
    sellers: List<ShopSeller>,
    mySeller: ShopSeller? = null,
    myProductCount: Int = 0,
    onApply: (String, String, String, String, String, String, String) -> Unit,
    onUpdateProfile: (String, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onUpdateStatus: (String, SellerStatus, Long) -> Unit,
    onOpenMyProducts: () -> Unit = {},
    verifiedBadges: Map<String, VerifiedBadge> = emptyMap()
) {
    val currentSeller = mySeller ?: sellers.firstOrNull { it.ownerUid == profile.userId }
    var bizName by remember(currentSeller) { mutableStateOf(currentSeller?.businessName.orEmpty()) }
    var phone by remember(currentSeller) { mutableStateOf(currentSeller?.phone?.ifBlank { profile.phone } ?: profile.phone) }
    var category by remember(currentSeller) { mutableStateOf(currentSeller?.categoryFocus?.ifBlank { "Jewelry & Beauty" } ?: "Jewelry & Beauty") }
    var bankName by remember(currentSeller) { mutableStateOf(currentSeller?.bankName.orEmpty()) }
    var accountNumber by remember(currentSeller) { mutableStateOf(currentSeller?.accountNumber.orEmpty()) }
    var accountName by remember(currentSeller) { mutableStateOf(currentSeller?.accountName.orEmpty()) }
    var logoUrl by remember(currentSeller) { mutableStateOf(currentSeller?.logoUrl.orEmpty()) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Non-Admin Seller Onboarding / My Shop Dashboard
        if (!isAdmin) {
            if (currentSeller == null) {
                item {
                    VaultCard(highlightGold = true) {
                        Text("Open Your Shop on SmartX", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                        Text(
                            "Sell like Pinduoduo, 1688 & Alibaba: list your products with up to 5 photos & video, chat directly with buyers, and receive bank transfers straight to your account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        ShopLogoPickerRow(
                            title = "Shop / Company Logo",
                            subtitle = "Pick a photo from your gallery to brand your shop across SmartX Market.",
                            logoUrl = logoUrl,
                            fallbackName = bizName.ifBlank { profile.displayName },
                            onLogoPicked = { logoUrl = it },
                            onRemoveLogo = { logoUrl = "" },
                            testTagPrefix = "apply_seller_logo"
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = bizName, onValueChange = { bizName = it.take(80) }, label = { Text("Shop / Business Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = phone, onValueChange = { phone = it.take(24) }, label = { Text("Business Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = category, onValueChange = { category = it.take(60) }, label = { Text("What do you sell?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Text("Your Bank Account (shown to buyers choosing Transfer)", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = bankName, onValueChange = { bankName = it.take(60) }, label = { Text("Bank Name (e.g. OPay / Moniepoint / GTBank)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it.filter(Char::isDigit).take(15) }, label = { Text("Account Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = accountName, onValueChange = { accountName = it.take(80) }, label = { Text("Account Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (bizName.trim().length >= 2) {
                                    onApply(bizName, phone, category, bankName, accountName, accountNumber, logoUrl)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_seller_application_btn")
                        ) { Text("Submit Shop Application", fontWeight = FontWeight.Bold) }
                    }
                }
            } else {
                val (fg, bg) = when (currentSeller.parsedStatus) {
                    SellerStatus.APPROVED -> SuccessEmerald to SuccessContainer
                    SellerStatus.PENDING -> WarningAmber to WarningContainer
                    SellerStatus.SUSPENDED -> ErrorCrimson to ErrorContainer
                }
                item {
                    VaultCard(highlightGold = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val myBadge = verifiedBadges[currentSeller.ownerUid] ?: verifiedBadges[currentSeller.id]
                            ShopLogoAvatar(
                                logoUrl = currentSeller.logoUrl,
                                fallbackName = currentSeller.businessName,
                                size = 48.dp,
                                isVerified = myBadge != null
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(currentSeller.businessName, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    if (myBadge != null) VerifiedBlueBadge(isCompany = myBadge.isCompany, size = 18.dp)
                                }
                                Text("${currentSeller.categoryFocus} • ${currentSeller.commissionPercent}% marketplace fee", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            StatusPill(currentSeller.parsedStatus.label, fg, bg)
                        }
                        if (currentSeller.parsedStatus == SellerStatus.APPROVED) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiTile("My Products", myProductCount.toString(), Icons.Outlined.Store, ChampagneGold, Modifier.weight(1f))
                                KpiTile("Total Sales", formatNgn(currentSeller.totalSalesNgn), Icons.Outlined.AccountBalance, SuccessEmerald, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onOpenMyProducts,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("seller_manage_products_btn")
                            ) {
                                Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Manage My Products & Media", fontWeight = FontWeight.Bold)
                            }
                        } else if (currentSeller.parsedStatus == SellerStatus.PENDING) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Your shop application is awaiting Admin approval. Once approved, your My Shop tab will unlock so you can post products.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber
                            )
                        }
                    }
                }
                item {
                    VaultCard {
                        Text("Edit Shop Logo & Bank Account Details", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                        Spacer(Modifier.height(8.dp))
                        ShopLogoPickerRow(
                            title = "Shop / Company Logo",
                            subtitle = "Shown on your products, storefront banner, and chats.",
                            logoUrl = logoUrl,
                            fallbackName = bizName.ifBlank { currentSeller.businessName },
                            onLogoPicked = { logoUrl = it },
                            onRemoveLogo = { logoUrl = "" },
                            testTagPrefix = "edit_seller_logo"
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = bizName, onValueChange = { bizName = it.take(80) }, label = { Text("Shop / Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = phone, onValueChange = { phone = it.take(24) }, label = { Text("Business Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = category, onValueChange = { category = it.take(60) }, label = { Text("Category Focus") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = bankName, onValueChange = { bankName = it.take(60) }, label = { Text("Bank Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it.filter(Char::isDigit).take(15) }, label = { Text("Account Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = accountName, onValueChange = { accountName = it.take(80) }, label = { Text("Account Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (bizName.trim().length >= 2) {
                                    onUpdateProfile(bizName, phone, category, bankName, accountName, accountNumber, logoUrl)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("seller_save_profile_btn")
                        ) { Text("Save Shop & Logo", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        // Admin View: Manage All Sellers & Grant Selling Permission
        if (isAdmin) {
            item {
                VaultCard(highlightGold = true) {
                    Text("Multi-Vendor Marketplace (Pinduoduo / 1688 Style)", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    Text(
                        "Approve any user here so they can open their own shop, post products (up to 5 photos & video), chat with customers, and receive direct transfers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            if (sellers.isEmpty()) {
                item { EmptyStateCard("No Seller Applications", "Users who tap Open Shop in SmartX Market will appear here for approval.") }
            }
            items(sellers, key = { it.id }) { s ->
                var commText by remember(s.id, s.commissionPercent) { mutableStateOf(s.commissionPercent.toString()) }
                val (fg, bg) = when (s.parsedStatus) {
                    SellerStatus.APPROVED -> SuccessEmerald to SuccessContainer
                    SellerStatus.PENDING -> WarningAmber to WarningContainer
                    SellerStatus.SUSPENDED -> ErrorCrimson to ErrorContainer
                }
                VaultCard(highlightGold = s.parsedStatus == SellerStatus.PENDING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val b = verifiedBadges[s.ownerUid] ?: verifiedBadges[s.id]
                        ShopLogoAvatar(
                            logoUrl = s.logoUrl,
                            fallbackName = s.businessName,
                            size = 44.dp,
                            isVerified = b != null
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(s.businessName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                if (b != null) VerifiedBlueBadge(isCompany = b.isCompany, size = 16.dp)
                            }
                            Text("${s.ownerName} • ${s.phone.ifBlank { "No phone" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("${s.categoryFocus} • ${s.commissionPercent}% fee", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                        StatusPill(s.parsedStatus.label, fg, bg)
                    }
                    if (s.hasBankAccount) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Bank: ${s.bankName} • ${s.accountNumber} (${s.accountName})",
                            style = MaterialTheme.typography.bodySmall,
                            color = InfoSky,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    SummaryLine("Total Sales", formatNgn(s.totalSalesNgn))
                    SummaryLine("Pending Payout", formatNgn(s.pendingPayoutNgn), ChampagneGold)
                    SummaryLine("Paid Out", formatNgn(s.paidOutNgn), SuccessEmerald)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = commText,
                        onValueChange = { commText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Commission % (0-50)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val fee = (commText.toLongOrNull() ?: s.commissionPercent).coerceIn(0L, 50L)
                                onUpdateStatus(s.id, SellerStatus.APPROVED, fee)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = VoidNavy),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text(if (s.parsedStatus == SellerStatus.APPROVED) "Save Fee" else "Approve") }
                        OutlinedButton(
                            onClick = {
                                val fee = (commText.toLongOrNull() ?: s.commissionPercent).coerceIn(0L, 50L)
                                onUpdateStatus(s.id, SellerStatus.SUSPENDED, fee)
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Suspend", color = ErrorCrimson) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
fun BranchesAndDeliveriesScreen(
    isDeliveryMode: Boolean,
    branches: List<ShopBranch>,
    transfers: List<ShopStockTransfer>,
    deliveries: List<ShopDelivery>,
    isAdmin: Boolean,
    onSaveBranch: (String, String, String, String, String, String) -> Unit,
    onUpdateDelivery: (String, String, String, DeliveryStatus) -> Unit
) {
    var showBranchForm by remember { mutableStateOf(false) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!isDeliveryMode) {
            item {
                Button(onClick = { showBranchForm = true }, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Retail Branch", fontWeight = FontWeight.Bold)
                }
            }
            if (branches.isEmpty()) item { EmptyStateCard("No Branches Added", "Create store branches (e.g. Kano HQ, Abuja, Lagos).") }
            items(branches, key = { it.id }) { b ->
                VaultCard {
                    Text("${b.name} (${b.code})", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    Text("${b.city} • ${b.address}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("Manager: ${b.managerName} • ${b.phone}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
            if (transfers.isNotEmpty()) {
                item { Text("Recent Stock Transfers", style = MaterialTheme.typography.titleMedium, color = TextPrimary) }
                items(transfers.take(15), key = { it.id }) { t ->
                    VaultCard {
                        Text("${t.quantity}× ${t.productName}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Text("${t.fromBranch} → ${t.toBranch} • ${formatTimestamp(t.createdAt)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        } else {
            if (deliveries.isEmpty()) item { EmptyStateCard("No Deliveries", "Online storefront orders automatically create delivery tracking records.") }
            items(deliveries.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { d ->
                VaultCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(d.orderNumber, fontFamily = JetBrainsMonoFontFamily, color = ChampagneGold, fontWeight = FontWeight.Bold)
                        StatusPill(d.parsedStatus.label, InfoSky, SurfaceNavy)
                    }
                    Text("${d.customerName} • ${d.address}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("Fee: ${formatNgn(d.feeNgn)} • Rider: ${d.riderName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    if (isAdmin) {
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(DeliveryStatus.entries) { st ->
                                FilterChip(selected = d.parsedStatus == st, onClick = { onUpdateDelivery(d.id, d.riderName, d.riderPhone, st) }, label = { Text(st.label) }, modifier = Modifier.height(48.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBranchForm) {
        var code by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("Kano") }
        var addr by remember { mutableStateOf("") }
        var mgr by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showBranchForm = false },
            containerColor = SurfaceNavy,
            title = { Text("Add Branch", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase().take(20) }, label = { Text("Code (e.g. KANO_HQ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = name, onValueChange = { name = it.take(60) }, label = { Text("Branch Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = city, onValueChange = { city = it.take(40) }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = addr, onValueChange = { addr = it.take(150) }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mgr, onValueChange = { mgr = it.take(60) }, label = { Text("Manager Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it.take(24) }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { if (name.trim().length >= 2) { onSaveBranch(code, name, city, addr, mgr, phone); showBranchForm = false } }, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showBranchForm = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }
}

@Composable
fun CrmSupportPromosSettingsView(
    subScreen: CommerceSubScreen,
    isAdmin: Boolean,
    customers: List<ShopCustomer>,
    tickets: List<ShopTicket>,
    promotions: List<ShopPromotion>,
    products: List<ShopProduct>,
    wishlistIds: Set<String>,
    settings: ShopSettings,
    language: ShopLanguage,
    onToggleLanguage: () -> Unit,
    onCreateTicket: (String, String) -> Unit,
    onReplyTicket: (String, String, TicketStatus) -> Unit,
    onSavePromo: (String, String, String, Long, Long, Boolean) -> Unit,
    onTogglePromo: (String, Boolean) -> Unit,
    onSaveSettings: (ShopSettings) -> Unit,
    onAddToCart: (ShopProduct) -> Unit
) {
    when (subScreen) {
        CommerceSubScreen.CRM -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (customers.isEmpty()) item { EmptyStateCard("No CRM Records Yet", "Customer records build automatically on every completed order.") }
            items(customers.sortedByDescending { it.totalSpendNgn }, key = { it.id }) { c ->
                VaultCard(highlightGold = c.segment == "VIP") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        StatusPill(c.segment, if (c.segment == "VIP") ChampagneGold else InfoSky, GoldContainer)
                    }
                    Text("${c.email} • ${c.phone}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("LTV: ${formatNgn(c.totalSpendNgn)} • ${c.orderCount} order(s)", fontFamily = JetBrainsMonoFontFamily, color = SuccessEmerald)
                }
            }
        }

        CommerceSubScreen.SUPPORT -> {
            var subject by remember { mutableStateOf("") }
            var msg by remember { mutableStateOf("") }
            var replyingTo by remember { mutableStateOf<ShopTicket?>(null) }
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    VaultCard(highlightGold = true) {
                        Text("Send Support Message", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = subject, onValueChange = { subject = it.take(80) }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = msg, onValueChange = { msg = it.take(500) }, label = { Text("How can we help?") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { if (subject.trim().length >= 2 && msg.trim().length >= 2) { onCreateTicket(subject, msg); subject = ""; msg = "" } }, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold), modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Send Message") }
                    }
                }
                items(tickets.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { t ->
                    VaultCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.subject, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            StatusPill(t.parsedStatus.label, ChampagneGold, GoldContainer)
                        }
                        Text("${t.userName}: ${t.message}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        if (t.reply.isNotBlank()) Text("Reply: ${t.reply}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                        if (isAdmin) {
                            OutlinedButton(onClick = { replyingTo = t }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Reply", color = ChampagneGold) }
                        }
                    }
                }
            }
            replyingTo?.let { tk ->
                var replyText by remember { mutableStateOf(tk.reply) }
                AlertDialog(
                    onDismissRequest = { replyingTo = null },
                    containerColor = SurfaceNavy,
                    title = { Text("Reply to ${tk.userName}", color = TextPrimary) },
                    text = { OutlinedTextField(value = replyText, onValueChange = { replyText = it.take(500) }, label = { Text("Reply") }, modifier = Modifier.fillMaxWidth()) },
                    confirmButton = { Button(onClick = { onReplyTicket(tk.id, replyText, TicketStatus.ANSWERED); replyingTo = null }, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)) { Text("Send") } },
                    dismissButton = { TextButton(onClick = { replyingTo = null }) { Text("Cancel", color = TextSecondary) } }
                )
            }
        }

        CommerceSubScreen.PROMOTIONS -> {
            var code by remember { mutableStateOf("") }
            var title by remember { mutableStateOf("") }
            var type by remember { mutableStateOf("PERCENT") }
            var valueText by remember { mutableStateOf("10") }
            var flash by remember { mutableStateOf(true) }
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    VaultCard(highlightGold = true) {
                        Text("Create Coupon / Flash Sale", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = code, onValueChange = { code = it.uppercase().take(24) }, label = { Text("Coupon Code (e.g. SMARTX10)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = title, onValueChange = { title = it.take(60) }, label = { Text("Banner Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = type == "PERCENT", onClick = { type = "PERCENT" }, label = { Text("% Off") }, modifier = Modifier.height(48.dp))
                            FilterChip(selected = type == "FIXED", onClick = { type = "FIXED" }, label = { Text("₦ Off") }, modifier = Modifier.height(48.dp))
                            OutlinedTextField(value = valueText, onValueChange = { valueText = it.filter(Char::isDigit) }, label = { Text("Value") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Show as Flash Sale banner", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = flash, onCheckedChange = { flash = it })
                        }
                        Button(onClick = { val v = valueText.toLongOrNull() ?: 0L; if (code.length >= 2 && v > 0) { onSavePromo(code, title.ifBlank { "$code Promo" }, type, v, 0L, flash); code = ""; title = "" } }, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold), modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Save Promotion") }
                    }
                }
                items(promotions, key = { it.id }) { p ->
                    VaultCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.code} • ${p.title}", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                                val label = if (p.discountType == "PERCENT") "${p.discountValue}% off" else "${formatNgn(p.discountValue)} off"
                                Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Switch(checked = p.active, onCheckedChange = { onTogglePromo(p.id, it) })
                        }
                    }
                }
            }
        }

        CommerceSubScreen.WISHLIST -> {
            val saved = products.filter { it.id in wishlistIds }
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (saved.isEmpty()) item { EmptyStateCard("Wishlist Empty", "Tap the heart icon on any product in SmartX Market to save it.") }
                items(saved, key = { it.id }) { p ->
                    VaultCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(formatNgn(p.effectivePriceNgn), fontFamily = JetBrainsMonoFontFamily, color = ChampagneGold)
                            }
                            Button(onClick = { onAddToCart(p) }, enabled = !p.isOutOfStock, colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold), modifier = Modifier.height(48.dp)) { Text("Add") }
                        }
                    }
                }
            }
        }

        CommerceSubScreen.SETTINGS -> {
            var bizName by remember(settings) { mutableStateOf(settings.businessName) }
            var logoUrl by remember(settings) { mutableStateOf(settings.logoUrl) }
            var phone by remember(settings) { mutableStateOf(settings.supportPhone) }
            var address by remember(settings) { mutableStateOf(settings.storeAddress) }
            var bankName by remember(settings) { mutableStateOf(settings.bankName) }
            var accountName by remember(settings) { mutableStateOf(settings.accountName) }
            var accountNumber by remember(settings) { mutableStateOf(settings.accountNumber) }
            var feeText by remember(settings) { mutableStateOf(settings.defaultDeliveryFeeNgn.toString()) }
            var footer by remember(settings) { mutableStateOf(settings.receiptFooter) }

            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    VaultCard(highlightGold = true) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("App Shop Language", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            OutlinedButton(onClick = onToggleLanguage, modifier = Modifier.height(48.dp)) {
                                Text(language.label, color = ChampagneGold)
                            }
                        }
                    }
                }
                item {
                    VaultCard(highlightGold = true) {
                        Text("Official Company / Store Logo", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                        Spacer(Modifier.height(8.dp))
                        ShopLogoPickerRow(
                            title = "Company Logo",
                            subtitle = "Displayed on Baqeer SmartX header, products, storefront & chat.",
                            logoUrl = logoUrl,
                            fallbackName = bizName.ifBlank { "Baqeer SmartX" },
                            onLogoPicked = { logoUrl = it },
                            onRemoveLogo = { logoUrl = "" },
                            testTagPrefix = "company_logo"
                        )
                    }
                }
                item {
                    VaultCard(highlightGold = true) {
                        Text("Bank Transfer Account Details", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                        Text("Shown to buyers when they select Transfer at checkout alongside their Tracking ID.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = bankName, onValueChange = { bankName = it.take(60) }, label = { Text("Bank Name (e.g. Moniepoint / GTBank / OPay)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it.filter(Char::isDigit).take(15) }, label = { Text("Account Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = accountName, onValueChange = { accountName = it.take(80) }, label = { Text("Account Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
                item {
                    VaultCard {
                        OutlinedTextField(value = bizName, onValueChange = { bizName = it.take(100) }, label = { Text("Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = phone, onValueChange = { phone = it.take(24) }, label = { Text("Support Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = address, onValueChange = { address = it.take(180) }, label = { Text("Store Address") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = feeText, onValueChange = { feeText = it.filter(Char::isDigit) }, label = { Text("Default Delivery Fee (₦)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = footer, onValueChange = { footer = it.take(180) }, label = { Text("Receipt Footer") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                onSaveSettings(
                                    settings.copy(
                                        businessName = bizName,
                                        logoUrl = logoUrl,
                                        supportPhone = phone,
                                        storeAddress = address,
                                        bankName = bankName.trim(),
                                        accountName = accountName.trim(),
                                        accountNumber = accountNumber.trim(),
                                        defaultDeliveryFeeNgn = feeText.toLongOrNull() ?: 1500L,
                                        defaultLanguage = language.code,
                                        receiptFooter = footer
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Save Settings", fontWeight = FontWeight.Bold) }
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }

        else -> {}
    }
}
