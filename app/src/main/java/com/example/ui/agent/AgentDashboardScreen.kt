package com.example.ui.agent

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeliveredVoucherItem
import com.example.data.QuivongBackendClient
import com.example.data.RequestStatus
import com.example.data.SecurityLockStore
import com.example.data.UserProfile
import com.example.data.Voucher
import com.example.data.VoucherPlan
import com.example.data.VoucherRepository
import com.example.data.VoucherRequest
import com.example.data.VoucherStatus
import com.example.ui.auth.TransactionPinDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.data.formatNgnAmount
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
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
import kotlin.math.roundToLong

@Composable
fun AgentDashboardScreen(
    agentProfile: UserProfile,
    plans: List<VoucherPlan>,
    myVouchers: List<Voucher>,
    myRequests: List<VoucherRequest>,
    walletBalanceNgn: Long,
    lockStore: SecurityLockStore,
    deliveredVouchers: List<DeliveredVoucherItem>,
    onDismissDeliveredVouchers: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenCommerce: () -> Unit = {},
    onInstantPurchaseVoucher: (VoucherPlan, Int) -> Unit,
    onSubmitRequest: (VoucherPlan, Long, String) -> Unit
) {
    val context = LocalContext.current
    val instantReady = remember { QuivongBackendClient.isConfigured() }
    var requestingPlan by remember { mutableStateOf<VoucherPlan?>(null) }
    var instantBuyPlan by remember { mutableStateOf<VoucherPlan?>(null) }
    var pendingPinAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val pendingCount = myRequests.count { it.parsedStatus == RequestStatus.PENDING }
    val activeVoucherCount = myVouchers.count { it.parsedStatus != VoucherStatus.WORKING }
    val workingCount = myVouchers.count { it.parsedStatus == VoucherStatus.WORKING }
    val defectiveCount = myVouchers.count { it.parsedStatus == VoucherStatus.NOT_WORKING }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            VaultCard(highlightGold = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Welcome back,", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                        Text(agentProfile.displayName, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (instantReady) "Auto Voucher Checkout Active" else "Wallet Balance • Pay-for-Voucher Ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        color = VoidNavy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                        onClick = onOpenWallet,
                        modifier = Modifier.testTag("dashboard_wallet_badge")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(14.dp))
                                Text("Wallet", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            }
                            Text(
                                text = formatNgnAmount(walletBalanceNgn),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            VaultCard(
                highlightGold = true,
                onClick = onOpenCommerce,
                modifier = Modifier.testTag("agent_open_commerce")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Outlined.Storefront,
                            contentDescription = "SmartX Market",
                            tint = ChampagneGold,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text("SmartX Market • Kasuwa", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                            Text("Jewelry, cosmetics, perfumes & multi-vendor shop", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    StatusPill("SHOP", VoidNavy, RoyalGold)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("Active Vouchers", activeVoucherCount.toString(), Icons.Outlined.ConfirmationNumber, ChampagneGold, Modifier.weight(1f))
                    KpiTile("Pending Requests", pendingCount.toString(), Icons.Outlined.PendingActions, WarningAmber, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("Verified Working", workingCount.toString(), Icons.Outlined.CheckCircle, SuccessEmerald, Modifier.weight(1f))
                    KpiTile("Reported Issues", defectiveCount.toString(), Icons.Outlined.ErrorOutline, ErrorCrimson, Modifier.weight(1f))
                }
            }
        }

        item {
            Text(
                text = "Available Voucher Plans",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        val activePlans = plans.filter { it.active }
        if (activePlans.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Active Plans",
                    subtitle = "Administrators will publish WiFi voucher plans shortly."
                )
            }
        } else {
            items(activePlans, key = { it.id }) { plan ->
                val unitNgn = plan.unitPrice.roundToLong().coerceAtLeast(0L)
                VaultCard(highlightGold = plan.durationHours == 168L) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(plan.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                StatusPill(plan.planCode, ChampagneGold, GoldContainer)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${formatNgnAmount(unitNgn)} / voucher • ${plan.durationHours} hours",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        StatusPill(
                            label = if (plan.availableCount > 0) "${plan.availableCount} In Stock" else "Restocking",
                            textColor = if (plan.availableCount > 0) SuccessEmerald else InfoSky,
                            containerColor = if (plan.availableCount > 0) SuccessContainer else SurfaceNavy
                        )
                    }
                    if (plan.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(plan.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { instantBuyPlan = plan },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("instant_buy_${plan.planCode}")
                    ) {
                        Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buy Instantly with Wallet", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { requestingPlan = plan },
                        border = BorderStroke(1.dp, BorderNavy),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("request_plan_${plan.planCode}")
                    ) {
                        Icon(Icons.Outlined.AddShoppingCart, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Request (Admin Approval)", color = TextPrimary)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    // Instant Wallet Purchase Dialog (auto-assigns voucher immediately after PIN)
    instantBuyPlan?.let { plan ->
        var qtyText by remember { mutableStateOf("1") }
        var error by remember { mutableStateOf<String?>(null) }
        val unitNgn = plan.unitPrice.roundToLong().coerceAtLeast(0L)
        val qty = qtyText.toIntOrNull() ?: 0
        val totalNgn = unitNgn * qty.coerceAtLeast(0)
        val lacksFunds = totalNgn > walletBalanceNgn

        AlertDialog(
            onDismissRequest = { instantBuyPlan = null },
            containerColor = SurfaceNavy,
            title = { Text("Instant Buy • ${plan.name}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (instantReady)
                            "Vouchers are delivered automatically the moment your Transaction PIN is verified — no waiting for Admin."
                        else
                            "Instant checkout activates automatically once your live backend URL (PAYMENTS_BACKEND_URL) is connected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (instantReady) SuccessEmerald else WarningAmber
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter(Char::isDigit).take(2); error = null },
                        label = { Text("Quantity (1 – 50)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("instant_voucher_qty_input")
                    )
                    Text("Total: ${formatNgnAmount(totalNgn)}", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    Text(
                        "Wallet Balance: ${formatNgnAmount(walletBalanceNgn)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lacksFunds) ErrorCrimson else TextSecondary
                    )
                    error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorCrimson) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            qty !in 1..50 -> error = "Enter a quantity between 1 and 50."
                            lacksFunds -> {
                                instantBuyPlan = null
                                onOpenWallet()
                            }
                            else -> {
                                instantBuyPlan = null
                                pendingPinAction = "Authorize ${formatNgnAmount(totalNgn)} for $qty × ${plan.name}" to {
                                    onInstantPurchaseVoucher(plan, qty)
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.testTag("confirm_instant_buy_button")
                ) {
                    Text(if (lacksFunds) "Fund Wallet" else "Enter PIN & Buy", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { instantBuyPlan = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Legacy Admin-Approval Request Dialog
    requestingPlan?.let { plan ->
        var qtyText by remember { mutableStateOf("10") }
        var note by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { requestingPlan = null },
            containerColor = SurfaceNavy,
            title = { Text("Request ${plan.name}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Saved as PENDING for Admin stock review & approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter(Char::isDigit); error = null },
                        label = { Text("Quantity (1 – ${VoucherRepository.MAX_REQUEST_QTY})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("request_qty_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(250) },
                        label = { Text("Note for Admin (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorCrimson) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = qtyText.toLongOrNull() ?: 0L
                        if (qty !in 1..VoucherRepository.MAX_REQUEST_QTY) {
                            error = "Enter a quantity between 1 and ${VoucherRepository.MAX_REQUEST_QTY}."
                        } else {
                            requestingPlan = null
                            onSubmitRequest(plan, qty, note)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.testTag("submit_voucher_request_button")
                ) {
                    Text("Submit PENDING", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { requestingPlan = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Transaction PIN Verification Dialog
    pendingPinAction?.let { (summary, action) ->
        TransactionPinDialog(
            uid = agentProfile.userId,
            lockStore = lockStore,
            title = "Authorize Voucher Purchase",
            summary = summary,
            onConfirmed = {
                pendingPinAction = null
                action()
            },
            onDismiss = { pendingPinAction = null }
        )
    }

    // Instant Delivered Vouchers Modal
    if (deliveredVouchers.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = onDismissDeliveredVouchers,
            containerColor = SurfaceNavy,
            title = { Text("Voucher(s) Delivered!", color = SuccessEmerald, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tap copy to share or use your code(s) immediately:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    deliveredVouchers.take(10).forEach { v ->
                        Surface(
                            color = VoidNavy,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.code, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = ChampagneGold, fontSize = 16.sp)
                                    Text("${v.planName} • ${v.durationHours}h", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("WiFi Voucher", v.code))
                                    }
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy voucher code", tint = RoyalGold)
                                }
                            }
                        }
                    }
                    if (deliveredVouchers.size > 10) {
                        Text("+${deliveredVouchers.size - 10} more available in your Vouchers tab.", style = MaterialTheme.typography.bodySmall, color = InfoSky)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismissDeliveredVouchers,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
