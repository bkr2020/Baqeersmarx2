package com.example.ui.data

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DataBundle
import com.example.data.DataBundleCatalog
import com.example.data.DataOrder
import com.example.data.DataOrderStatus
import com.example.data.MobileNetwork
import com.example.data.OrderType
import com.example.data.PaymentMethod
import com.example.data.SecurityLockStore
import com.example.data.VirtualAccountStatus
import com.example.data.WalletAccount
import com.example.data.WalletTransaction
import com.example.ui.auth.TransactionPinDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InfoContainer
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
import java.util.Locale

private val AIRTIME_PRESETS = listOf(100L, 200L, 500L, 1000L, 2000L, 5000L)

private fun MobileNetwork.accentColor(): Color = when (this) {
    MobileNetwork.MTN -> Color(0xFFFFCC00)
    MobileNetwork.AIRTEL -> Color(0xFFE60000)
    MobileNetwork.GLO -> Color(0xFF00A859)
    MobileNetwork.NINE_MOBILE -> Color(0xFF62C42E)
}

private fun MobileNetwork.monogram(): String = when (this) {
    MobileNetwork.MTN -> "MTN"
    MobileNetwork.AIRTEL -> "AIR"
    MobileNetwork.GLO -> "GLO"
    MobileNetwork.NINE_MOBILE -> "9M"
}

@Composable
fun DataStoreScreen(
    orders: List<DataOrder>,
    ownWallet: WalletAccount?,
    walletTransactions: List<WalletTransaction>,
    allWallets: List<WalletAccount> = emptyList(),
    isAdmin: Boolean,
    currentUserId: String,
    lockStore: SecurityLockStore,
    onSubmitDataOrder: (bundle: DataBundle, phoneNumber: String, payWithWallet: Boolean) -> Unit,
    onSubmitAirtimeOrder: (network: MobileNetwork, phoneNumber: String, amountNgn: Long, payWithWallet: Boolean) -> Unit,
    onRequestVirtualAccount: () -> Unit,
    onAssignVirtualAccount: ((WalletAccount, String, String, String, String) -> Unit)? = null,
    onCreditWallet: ((WalletAccount, Long, String, String) -> Unit)? = null,
    onCompleteOrder: ((order: DataOrder, note: String) -> Unit)? = null,
    onRejectOrder: ((order: DataOrder, reason: String) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    initialTab: Int = 0
) {
    // 0 = Data, 1 = Airtime, 2 = Wallet, 3 = Orders
    var activeTab by remember { mutableIntStateOf(initialTab) }
    var selectedNetwork by remember { mutableStateOf(MobileNetwork.MTN) }
    var phoneInput by remember { mutableStateOf("") }
    var detectedNetwork by remember { mutableStateOf<MobileNetwork?>(null) }
    var airtimeAmountText by remember { mutableStateOf("500") }
    var payWithWallet by remember { mutableStateOf(true) }

    var confirmDataBundle by remember { mutableStateOf<DataBundle?>(null) }
    var confirmAirtime by remember { mutableStateOf(false) }
    var pendingPinSummary by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var processingOrder by remember { mutableStateOf<Pair<DataOrder, DataOrderStatus>?>(null) }
    var statusFilter by remember { mutableStateOf<DataOrderStatus?>(null) }

    val balanceNgn = ownWallet?.balanceNgn ?: 0L
    val vaPendingRequests = allWallets.count { it.parsedVaStatus == VirtualAccountStatus.REQUESTED }
    val pendingOrderCount = orders.count { it.parsedStatus == DataOrderStatus.PENDING }
    val networkBundles = remember(selectedNetwork) { DataBundleCatalog.forNetwork(selectedNetwork) }
    val filteredOrders = remember(orders, statusFilter) {
        if (statusFilter == null) orders else orders.filter { it.parsedStatus == statusFilter }
    }
    val phoneDigitsCount = phoneInput.count { it.isDigit() }
    val isPhoneValid = phoneDigitsCount in 10..15
    val airtimeAmount = airtimeAmountText.toLongOrNull() ?: 0L
    val isAirtimeValid = airtimeAmount in 50L..100_000L

    Column(modifier = Modifier.fillMaxSize()) {
        if (onBack != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("data_store_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                }
                Text(
                    text = "Data, Airtime & Wallet",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Top Compact Wallet Balance & Fund Strip
        Surface(
            color = SurfaceNavy,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clickable { activeTab = 2 }
                .testTag("top_wallet_strip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = formatNgnAmount(balanceNgn),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = if (!ownWallet?.vaAccountNumber.isNullOrBlank())
                                "${ownWallet?.vaBankName} • ${ownWallet?.vaAccountNumber}"
                            else
                                "Tap to view virtual account & fund",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusPill(
                    label = if (isAdmin && vaPendingRequests > 0) "$vaPendingRequests VA Req" else "Fund",
                    textColor = if (isAdmin && vaPendingRequests > 0) WarningAmber else ChampagneGold,
                    containerColor = if (isAdmin && vaPendingRequests > 0) WarningContainer else GoldContainer
                )
            }
        }

        // 4-Tab Pill Row: Data | Airtime | Wallet | Orders
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StoreTabPill("Data", Icons.Outlined.SignalCellularAlt, activeTab == 0, "store_tab_data") { activeTab = 0 }
            StoreTabPill("Airtime", Icons.Outlined.Call, activeTab == 1, "store_tab_airtime") { activeTab = 1 }
            StoreTabPill(
                label = if (isAdmin && vaPendingRequests > 0) "Wallet ($vaPendingRequests)" else "Wallet",
                icon = Icons.Outlined.AccountBalanceWallet,
                selected = activeTab == 2,
                tag = "store_tab_wallet"
            ) { activeTab = 2 }
            StoreTabPill(
                label = if (pendingOrderCount > 0) "Orders ($pendingOrderCount)" else "Orders",
                icon = Icons.Outlined.ReceiptLong,
                selected = activeTab == 3,
                tag = "store_tab_orders"
            ) { activeTab = 3 }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                0 -> {
                    // DATA TAB
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item { NetworkPickerGrid(selectedNetwork) { selectedNetwork = it } }
                        item {
                            RecipientPhoneCard(
                                phoneInput = phoneInput,
                                detectedNetwork = detectedNetwork,
                                selectedNetwork = selectedNetwork,
                                isPhoneValid = isPhoneValid,
                                phoneDigitsCount = phoneDigitsCount,
                                onPhoneChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() || it == '+' }.take(15)
                                    phoneInput = filtered
                                    val det = MobileNetwork.detectFromPhone(filtered)
                                    detectedNetwork = det
                                    if (det != null) selectedNetwork = det
                                }
                            )
                        }
                        item {
                            PaymentMethodToggleCard(
                                payWithWallet = payWithWallet,
                                balanceNgn = balanceNgn,
                                onToggle = { payWithWallet = it },
                                onFundClick = { activeTab = 2 }
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${selectedNetwork.displayName} Data Plans", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                StatusPill("${networkBundles.size} plans", ChampagneGold, GoldContainer)
                            }
                        }
                        items(networkBundles, key = { it.id }) { bundle ->
                            val accent = bundle.network.accentColor()
                            VaultCard(
                                onClick = { if (isPhoneValid) confirmDataBundle = bundle },
                                modifier = Modifier.testTag("data_bundle_${bundle.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(accent.copy(alpha = 0.16f))
                                                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(bundle.dataSize, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                        Column {
                                            Text(bundle.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${bundle.planType} • Valid ${bundle.validity}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(formatNgnAmount(bundle.priceNgn), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ChampagneGold)
                                        Spacer(Modifier.height(4.dp))
                                        Button(
                                            onClick = { confirmDataBundle = bundle },
                                            enabled = isPhoneValid,
                                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold, disabledContainerColor = ElevatedNavy, disabledContentColor = TextSecondary),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.testTag("buy_bundle_${bundle.id}")
                                        ) {
                                            Text("Buy", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }

                1 -> {
                    // AIRTIME TAB
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item { NetworkPickerGrid(selectedNetwork) { selectedNetwork = it } }
                        item {
                            RecipientPhoneCard(
                                phoneInput = phoneInput,
                                detectedNetwork = detectedNetwork,
                                selectedNetwork = selectedNetwork,
                                isPhoneValid = isPhoneValid,
                                phoneDigitsCount = phoneDigitsCount,
                                onPhoneChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() || it == '+' }.take(15)
                                    phoneInput = filtered
                                    val det = MobileNetwork.detectFromPhone(filtered)
                                    detectedNetwork = det
                                    if (det != null) selectedNetwork = det
                                }
                            )
                        }
                        item {
                            VaultCard {
                                Text("Select Airtime Amount", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AIRTIME_PRESETS.forEach { preset ->
                                        FilterChip(
                                            selected = airtimeAmount == preset,
                                            onClick = { airtimeAmountText = preset.toString() },
                                            label = { Text(formatNgnAmount(preset)) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = GoldContainer,
                                                selectedLabelColor = ChampagneGold,
                                                containerColor = VoidNavy,
                                                labelColor = TextSecondary
                                            ),
                                            modifier = Modifier.testTag("airtime_preset_$preset")
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = airtimeAmountText,
                                    onValueChange = { airtimeAmountText = it.filter { ch -> ch.isDigit() }.take(6) },
                                    label = { Text("Custom Amount (₦50 – ₦100,000)") },
                                    isError = airtimeAmountText.isNotEmpty() && !isAirtimeValid,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = RoyalGold,
                                        unfocusedBorderColor = BorderNavy,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("airtime_amount_input")
                                )
                            }
                        }
                        item {
                            PaymentMethodToggleCard(
                                payWithWallet = payWithWallet,
                                balanceNgn = balanceNgn,
                                onToggle = { payWithWallet = it },
                                onFundClick = { activeTab = 2 }
                            )
                        }
                        item {
                            Button(
                                onClick = { confirmAirtime = true },
                                enabled = isPhoneValid && isAirtimeValid,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold, disabledContainerColor = ElevatedNavy, disabledContentColor = TextSecondary),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("buy_airtime_button")
                            ) {
                                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Buy ${selectedNetwork.displayName} ${if (airtimeAmount > 0) formatNgnAmount(airtimeAmount) else ""} Airtime",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }

                2 -> {
                    // WALLET & VIRTUAL ACCOUNT TAB
                    WalletSectionContent(
                        ownWallet = ownWallet,
                        transactions = walletTransactions,
                        allWallets = allWallets,
                        isAdmin = isAdmin,
                        onRequestVirtualAccount = onRequestVirtualAccount,
                        onAssignVirtualAccount = onAssignVirtualAccount,
                        onCreditWallet = onCreditWallet
                    )
                }

                3 -> {
                    // ORDERS TAB (Data & Airtime)
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val chipColors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = ChampagneGold,
                                containerColor = SurfaceNavy,
                                labelColor = TextSecondary
                            )
                            FilterChip(
                                selected = statusFilter == null,
                                onClick = { statusFilter = null },
                                label = { Text("All (${orders.size})") },
                                colors = chipColors
                            )
                            DataOrderStatus.entries.forEach { st ->
                                val cnt = orders.count { it.parsedStatus == st }
                                FilterChip(
                                    selected = statusFilter == st,
                                    onClick = { statusFilter = st },
                                    label = { Text("${st.label} ($cnt)") },
                                    colors = chipColors
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (filteredOrders.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "No Orders Yet",
                                        subtitle = "Buy Data or Airtime for MTN, Airtel, Glo, or 9mobile.",
                                        icon = Icons.Outlined.SimCard
                                    )
                                }
                            } else {
                                items(filteredOrders, key = { it.id }) { order ->
                                    val net = order.parsedNetwork
                                    val accent = net.accentColor()
                                    val (stFg, stBg) = when (order.parsedStatus) {
                                        DataOrderStatus.PENDING -> WarningAmber to WarningContainer
                                        DataOrderStatus.COMPLETED -> SuccessEmerald to SuccessContainer
                                        DataOrderStatus.REJECTED -> ErrorCrimson to ErrorContainer
                                    }
                                    val isWalletPaid = order.parsedPaymentMethod == PaymentMethod.WALLET
                                    VaultCard(highlightGold = order.parsedStatus == DataOrderStatus.PENDING) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(accent.copy(alpha = 0.2f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(net.monogram(), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = accent)
                                                }
                                                Text(order.bundleLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            StatusPill(order.parsedStatus.label, stFg, stBg)
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(order.phoneNumber, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = ChampagneGold, fontSize = 14.sp)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                StatusPill(
                                                    label = order.parsedOrderType.label,
                                                    textColor = InfoSky,
                                                    containerColor = InfoContainer
                                                )
                                                StatusPill(
                                                    label = if (isWalletPaid) "Paid" else "Pending Pay",
                                                    textColor = if (isWalletPaid) SuccessEmerald else WarningAmber,
                                                    containerColor = if (isWalletPaid) SuccessContainer else WarningContainer
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = "${if (isAdmin) "${order.buyerName} • " else ""}${formatTimestamp(order.createdAt)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                            Text(formatNgnAmount(order.priceNgn), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        }
                                        if (order.adminNote.isNotBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text("Note: ${order.adminNote}", style = MaterialTheme.typography.bodySmall, color = InfoSky)
                                        }
                                        if (isAdmin && order.parsedStatus == DataOrderStatus.PENDING && onCompleteOrder != null && onRejectOrder != null) {
                                            Spacer(Modifier.height(12.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                OutlinedButton(
                                                    onClick = { processingOrder = order to DataOrderStatus.REJECTED },
                                                    border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.65f)),
                                                    shape = MaterialTheme.shapes.small,
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Icon(Icons.Outlined.Close, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (isWalletPaid) "Reject & Refund" else "Reject", color = ErrorCrimson, maxLines = 1)
                                                }
                                                Button(
                                                    onClick = { processingOrder = order to DataOrderStatus.COMPLETED },
                                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = VoidNavy),
                                                    shape = MaterialTheme.shapes.small,
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Complete", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(16.dp)) }
                        }
                    }
                }
            }
        }
    }

    // Confirm Data Purchase Dialog
    confirmDataBundle?.let { bundle ->
        val cleanPhone = phoneInput.filter { it.isDigit() || it == '+' }
        val lacksFunds = payWithWallet && balanceNgn < bundle.priceNgn
        AlertDialog(
            onDismissRequest = { confirmDataBundle = null },
            containerColor = SurfaceNavy,
            title = { Text("Confirm Data Purchase", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${bundle.network.displayName} • ${bundle.label}", color = bundle.network.accentColor(), fontWeight = FontWeight.Bold)
                    Text("Recipient: $cleanPhone", fontFamily = JetBrainsMonoFontFamily, color = ChampagneGold)
                    Text("Price: ${formatNgnAmount(bundle.priceNgn)}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = if (payWithWallet) "Payment: Wallet Balance (${formatNgnAmount(balanceNgn)})" else "Payment: Pending Pay (manual approval)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lacksFunds) ErrorCrimson else SuccessEmerald
                    )
                    if (lacksFunds) {
                        Text("Wallet balance is too low. Fund your wallet using your virtual account or switch off Wallet payment.", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (lacksFunds) {
                            confirmDataBundle = null
                            activeTab = 2
                        } else if (payWithWallet) {
                            confirmDataBundle = null
                            pendingPinSummary = "Authorize ${formatNgnAmount(bundle.priceNgn)} for ${bundle.label} ($cleanPhone)" to {
                                onSubmitDataOrder(bundle, cleanPhone, true)
                                activeTab = 3
                            }
                        } else {
                            onSubmitDataOrder(bundle, cleanPhone, false)
                            confirmDataBundle = null
                            activeTab = 3
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.testTag("confirm_data_order_button")
                ) {
                    Text(if (lacksFunds) "Fund Wallet" else "Confirm Buy", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDataBundle = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Confirm Airtime Purchase Dialog
    if (confirmAirtime) {
        val cleanPhone = phoneInput.filter { it.isDigit() || it == '+' }
        val lacksFunds = payWithWallet && balanceNgn < airtimeAmount
        AlertDialog(
            onDismissRequest = { confirmAirtime = false },
            containerColor = SurfaceNavy,
            title = { Text("Confirm Airtime Purchase", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${selectedNetwork.displayName} Airtime", color = selectedNetwork.accentColor(), fontWeight = FontWeight.Bold)
                    Text("Recipient: $cleanPhone", fontFamily = JetBrainsMonoFontFamily, color = ChampagneGold)
                    Text("Amount: ${formatNgnAmount(airtimeAmount)}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = if (payWithWallet) "Payment: Wallet Balance (${formatNgnAmount(balanceNgn)})" else "Payment: Pending Pay (manual approval)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lacksFunds) ErrorCrimson else SuccessEmerald
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (lacksFunds) {
                            confirmAirtime = false
                            activeTab = 2
                        } else if (payWithWallet) {
                            confirmAirtime = false
                            pendingPinSummary = "Authorize ${formatNgnAmount(airtimeAmount)} ${selectedNetwork.displayName} Airtime ($cleanPhone)" to {
                                onSubmitAirtimeOrder(selectedNetwork, cleanPhone, airtimeAmount, true)
                                activeTab = 3
                            }
                        } else {
                            onSubmitAirtimeOrder(selectedNetwork, cleanPhone, airtimeAmount, false)
                            confirmAirtime = false
                            activeTab = 3
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.testTag("confirm_airtime_order_button")
                ) {
                    Text(if (lacksFunds) "Fund Wallet" else "Confirm Buy", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAirtime = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Admin Complete / Reject & Refund Dialog
    processingOrder?.let { (order, targetStatus) ->
        var note by remember { mutableStateOf("") }
        val isComplete = targetStatus == DataOrderStatus.COMPLETED
        val willRefund = !isComplete && order.parsedPaymentMethod == PaymentMethod.WALLET
        AlertDialog(
            onDismissRequest = { processingOrder = null },
            containerColor = SurfaceNavy,
            title = { Text(if (isComplete) "Mark Order Completed" else if (willRefund) "Reject & Refund Wallet" else "Reject Order", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${order.bundleLabel} • ${order.phoneNumber} (${formatNgnAmount(order.priceNgn)})", style = MaterialTheme.typography.bodyMedium, color = ChampagneGold)
                    if (willRefund) {
                        Text("${formatNgnAmount(order.priceNgn)} will be automatically refunded to ${order.buyerName}'s wallet.", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(240) },
                        label = { Text(if (isComplete) "VTU Ref / note (optional)" else "Reason for rejection") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isComplete) onCompleteOrder?.invoke(order, note)
                        else onRejectOrder?.invoke(order, note.ifBlank { "Rejected by Admin" })
                        processingOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isComplete) SuccessEmerald else ErrorCrimson, contentColor = if (isComplete) VoidNavy else TextPrimary)
                ) {
                    Text(if (isComplete) "Mark Completed" else if (willRefund) "Reject & Refund" else "Reject", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { processingOrder = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Transaction PIN verification before wallet-paid Data or Airtime purchases
    pendingPinSummary?.let { (summary, action) ->
        TransactionPinDialog(
            uid = currentUserId,
            lockStore = lockStore,
            title = "Enter Transaction PIN",
            summary = summary,
            onConfirmed = {
                pendingPinSummary = null
                action()
            },
            onDismiss = { pendingPinSummary = null }
        )
    }
}

@Composable
private fun StoreTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) GoldContainer else SurfaceNavy,
        border = BorderStroke(1.dp, if (selected) RoyalGold else BorderNavy),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) ChampagneGold else TextSecondary, modifier = Modifier.size(17.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) ChampagneGold else TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun NetworkPickerGrid(
    selectedNetwork: MobileNetwork,
    onSelect: (MobileNetwork) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Select Network", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NetworkCard(MobileNetwork.MTN, selectedNetwork == MobileNetwork.MTN, { onSelect(MobileNetwork.MTN) }, Modifier.weight(1f))
            NetworkCard(MobileNetwork.AIRTEL, selectedNetwork == MobileNetwork.AIRTEL, { onSelect(MobileNetwork.AIRTEL) }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NetworkCard(MobileNetwork.GLO, selectedNetwork == MobileNetwork.GLO, { onSelect(MobileNetwork.GLO) }, Modifier.weight(1f))
            NetworkCard(MobileNetwork.NINE_MOBILE, selectedNetwork == MobileNetwork.NINE_MOBILE, { onSelect(MobileNetwork.NINE_MOBILE) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun RecipientPhoneCard(
    phoneInput: String,
    detectedNetwork: MobileNetwork?,
    selectedNetwork: MobileNetwork,
    isPhoneValid: Boolean,
    phoneDigitsCount: Int,
    onPhoneChange: (String) -> Unit
) {
    VaultCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Recipient Phone Number", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            detectedNetwork?.let { net ->
                StatusPill("Detected ${net.displayName}", net.accentColor(), net.accentColor().copy(alpha = 0.14f))
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = phoneInput,
            onValueChange = onPhoneChange,
            placeholder = { Text("e.g. 08031234567") },
            leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = RoyalGold) },
            supportingText = {
                Text(
                    text = when {
                        phoneInput.isEmpty() -> "Enter an 11-digit Nigerian number to auto-detect network"
                        !isPhoneValid -> "Enter 10 to 15 digits (currently $phoneDigitsCount)"
                        else -> "Ready for ${selectedNetwork.displayName}"
                    },
                    color = if (phoneInput.isNotEmpty() && !isPhoneValid) ErrorCrimson else TextSecondary
                )
            },
            isError = phoneInput.isNotEmpty() && !isPhoneValid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoyalGold,
                unfocusedBorderColor = BorderNavy,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = RoyalGold
            ),
            modifier = Modifier.fillMaxWidth().testTag("data_phone_input")
        )
    }
}

@Composable
private fun PaymentMethodToggleCard(
    payWithWallet: Boolean,
    balanceNgn: Long,
    onToggle: (Boolean) -> Unit,
    onFundClick: () -> Unit
) {
    VaultCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pay from Wallet Balance", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    text = if (payWithWallet) "Available: ${formatNgnAmount(balanceNgn)} (instant atomic debit)" else "Submit order as Pending Pay",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (payWithWallet) ChampagneGold else TextSecondary
                )
            }
            Switch(checked = payWithWallet, onCheckedChange = onToggle)
        }
        if (payWithWallet && balanceNgn == 0L) {
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onFundClick, contentPadding = PaddingValues(0.dp)) {
                Text("Fund Wallet via Virtual Account →", color = InfoSky, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun NetworkCard(
    network: MobileNetwork,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = network.accentColor()
    Surface(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("network_card_${network.shortCode.lowercase(Locale.ROOT)}"),
        color = if (selected) accent.copy(alpha = 0.16f) else SurfaceNavy,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else BorderNavy)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.dp, accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(network.monogram(), style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(network.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                Text("Data & Airtime", style = MaterialTheme.typography.bodySmall, color = if (selected) accent else TextSecondary, maxLines = 1)
            }
        }
    }
}
