package com.example.ui.admin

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AccountStatus
import com.example.data.RequestStatus
import com.example.data.UserProfile
import com.example.data.Voucher
import com.example.data.VoucherEvent
import com.example.data.VoucherPlan
import com.example.data.VoucherRequest
import com.example.data.VoucherStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiTile
import com.example.ui.components.PlanStockMeter
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InfoSky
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

@Composable
fun AdminDashboardScreen(
    plans: List<VoucherPlan>,
    vouchers: List<Voucher>,
    requests: List<VoucherRequest>,
    users: List<UserProfile>,
    events: List<VoucherEvent>,
    pendingDataOrders: Int = 0,
    onNavigateToStock: () -> Unit,
    onNavigateToRequests: () -> Unit,
    onNavigateToReports: () -> Unit,
    onOpenDataStore: () -> Unit = {},
    onOpenCommerce: () -> Unit = {},
    onSavePlan: (planId: String, price: Double, currency: String, description: String, active: Boolean) -> Unit
) {
    val availableCount = vouchers.count { it.parsedStatus == VoucherStatus.AVAILABLE }
    val assignedCount = vouchers.count { it.parsedStatus != VoucherStatus.AVAILABLE }
    val workingCount = vouchers.count { it.parsedStatus == VoucherStatus.WORKING }
    val defectiveCount = vouchers.count { it.parsedStatus == VoucherStatus.NOT_WORKING }
    val pendingRequests = requests.count { it.parsedStatus == RequestStatus.PENDING }
    val activeAgents = users.count { !it.isAdminTier && it.parsedStatus == AccountStatus.ACTIVE }
    val pendingAgents = users.count { !it.isAdminTier && it.parsedStatus == AccountStatus.PENDING }

    var editingPlan by remember { mutableStateOf<VoucherPlan?>(null) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_vault_1798317046240)
    } else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Executive Summary Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                color = SurfaceNavy
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(152.dp)) {
                    AsyncImage(
                        model = R.drawable.img_hero_vault_1798317046240,
                        contentDescription = null,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(VoidNavy.copy(alpha = 0.94f), VoidNavy.copy(alpha = 0.45f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "LIVE INVENTORY OVERVIEW",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold
                        )
                        Text(
                            text = "$availableCount Ready",
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${vouchers.size} total vouchers • $assignedCount distributed",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Quick Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onNavigateToStock,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("quick_upload_pdf")
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import PDF", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onNavigateToReports,
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("quick_reports")
                ) {
                    Icon(Icons.Outlined.Assessment, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reports", color = ChampagneGold, maxLines = 1)
                }
            }
        }

        // Mobile Data Store Quick Access (MTN, Airtel, Glo, 9mobile)
        item {
            VaultCard(
                highlightGold = pendingDataOrders > 0,
                onClick = onOpenDataStore,
                modifier = Modifier.testTag("quick_data_store")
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
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(GoldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.SignalCellularAlt,
                                contentDescription = "Mobile Data Store",
                                tint = ChampagneGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Data, Airtime & Wallet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "MTN • Airtel • Glo • 9mobile • Virtual Acct",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    StatusPill(
                        label = if (pendingDataOrders > 0) "$pendingDataOrders Pending" else "Open",
                        textColor = if (pendingDataOrders > 0) WarningAmber else ChampagneGold,
                        containerColor = if (pendingDataOrders > 0) WarningContainer else GoldContainer
                    )
                }
            }
        }

        // Baqeer SmartX Commerce Ecosystem (Side Marketplace)
        item {
            VaultCard(
                highlightGold = true,
                onClick = onOpenCommerce,
                modifier = Modifier.testTag("quick_open_commerce")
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
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(GoldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Storefront,
                                contentDescription = "SmartX Market",
                                tint = ChampagneGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "SmartX Market • Kasuwa",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneGold
                            )
                            Text(
                                text = "Shop • POS • Inventory • Debts • China Imports",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    StatusPill(
                        label = "NEW",
                        textColor = VoidNavy,
                        containerColor = RoyalGold
                    )
                }
            }
        }

        // Pending Action Alert Card
        if (pendingRequests > 0 || pendingAgents > 0) {
            item {
                VaultCard(
                    highlightGold = true,
                    onClick = onNavigateToRequests,
                    modifier = Modifier.testTag("pending_alert_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Action Required", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildList {
                                    if (pendingRequests > 0) add("$pendingRequests voucher request(s)")
                                    if (pendingAgents > 0) add("$pendingAgents pending agent(s)")
                                }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        StatusPill(label = "Review", textColor = WarningAmber, containerColor = WarningContainer)
                    }
                }
            }
        }

        // Live KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("Available Stock", availableCount.toString(), Icons.Outlined.Inventory2, InfoSky, Modifier.weight(1f))
                    KpiTile("Pending Requests", pendingRequests.toString(), Icons.Outlined.PendingActions, WarningAmber, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("Assigned Vouchers", assignedCount.toString(), Icons.Outlined.ConfirmationNumber, ChampagneGold, Modifier.weight(1f))
                    KpiTile("Active Agents", activeAgents.toString(), Icons.Outlined.Group, SuccessEmerald, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("Verified Working", workingCount.toString(), Icons.Outlined.CheckCircle, SuccessEmerald, Modifier.weight(1f))
                    KpiTile("Reported Issues", defectiveCount.toString(), Icons.Outlined.ErrorOutline, ErrorCrimson, Modifier.weight(1f))
                }
            }
        }

        // Voucher Plans Stock Section
        item {
            Text(
                text = "Voucher Plans",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (plans.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Initializing Plans",
                    subtitle = "14 Hours, 24 Hours, and Weekly (168 Hours) plans will appear automatically."
                )
            }
        } else {
            items(plans, key = { it.id }) { plan ->
                val pv = vouchers.filter { it.planId == plan.id }
                val avail = pv.count { it.parsedStatus == VoucherStatus.AVAILABLE }
                val asgn = pv.count { it.parsedStatus != VoucherStatus.AVAILABLE }
                val bad = pv.count { it.parsedStatus == VoucherStatus.NOT_WORKING }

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
                                StatusPill(
                                    label = plan.planCode,
                                    textColor = ChampagneGold,
                                    containerColor = GoldContainer
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${plan.currency} %.2f / voucher • ${plan.durationHours}h".format(plan.unitPrice),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = { editingPlan = plan },
                            modifier = Modifier.testTag("edit_plan_${plan.planCode}")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit plan", tint = RoyalGold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PlanStockMeter(available = avail, assigned = asgn)
                    if (bad > 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "$bad reported not working",
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorCrimson
                        )
                    }
                }
            }
        }

        // Recent Activity Feed
        item {
            Text(
                text = "Recent Assignments & Events",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (events.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Activity Yet",
                    subtitle = "Upload a PDF voucher batch to get started."
                )
            }
        } else {
            items(events.take(8), key = { it.id }) { event ->
                VaultCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = event.eventType.replace("_", " "),
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampagneGold
                            )
                            Text(
                                text = event.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "By ${event.actorName} • ${formatTimestamp(event.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (event.quantity > 0) {
                            StatusPill(
                                label = "×${event.quantity}",
                                textColor = SuccessEmerald,
                                containerColor = SuccessContainer
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    editingPlan?.let { plan ->
        EditPlanDialog(
            plan = plan,
            onDismiss = { editingPlan = null },
            onSave = { price, currency, desc, active ->
                onSavePlan(plan.id, price, currency, desc, active)
                editingPlan = null
            }
        )
    }
}

@Composable
private fun EditPlanDialog(
    plan: VoucherPlan,
    onDismiss: () -> Unit,
    onSave: (Double, String, String, Boolean) -> Unit
) {
    var priceText by remember { mutableStateOf(plan.unitPrice.toString()) }
    var currency by remember { mutableStateOf(plan.currency) }
    var description by remember { mutableStateOf(plan.description) }
    var active by remember { mutableStateOf(plan.active) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNavy,
        title = { Text("Edit ${plan.name}", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Unit Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it.take(6) },
                    label = { Text("Currency (e.g. USD, NGN)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(180) },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Plan active for Agents", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: plan.unitPrice
                    onSave(price.coerceAtLeast(0.0), currency.ifBlank { "USD" }, description, active)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
