package com.example.ui.agent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.RequestStatus
import com.example.data.UserProfile
import com.example.data.Voucher
import com.example.data.VoucherPlan
import com.example.data.VoucherRepository
import com.example.data.VoucherRequest
import com.example.data.VoucherStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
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
import com.example.ui.theme.WarningAmber

@Composable
fun AgentDashboardScreen(
    agentProfile: UserProfile,
    plans: List<VoucherPlan>,
    myVouchers: List<Voucher>,
    myRequests: List<VoucherRequest>,
    onSubmitRequest: (VoucherPlan, Long, String) -> Unit
) {
    var requestingPlan by remember { mutableStateOf<VoucherPlan?>(null) }

    val pendingCount = myRequests.count { it.parsedStatus == RequestStatus.PENDING }
    val workingCount = myVouchers.count { it.parsedStatus == VoucherStatus.WORKING }
    val defectiveCount = myVouchers.count { it.parsedStatus == VoucherStatus.NOT_WORKING }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            VaultCard(highlightGold = true) {
                Text("Welcome back,", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                Text(agentProfile.displayName, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Branch: ${agentProfile.branch.ifBlank { "Authorized Agent" }} • Strict Admin Approval Active",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile("Received Vouchers", myVouchers.size.toString(), Icons.Outlined.ConfirmationNumber, ChampagneGold, Modifier.weight(1f))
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
                                "${plan.currency} %.2f / voucher • ${plan.durationHours} hours".format(plan.unitPrice),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        StatusPill(
                            label = if (plan.availableCount > 0) "In Stock" else "Restocking",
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
                        onClick = { requestingPlan = plan },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("request_plan_${plan.planCode}")
                    ) {
                        Icon(Icons.Outlined.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Request ${plan.name} Vouchers", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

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
                        "Your request is saved as PENDING. No voucher is assigned until an Admin verifies stock and approves it atomically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = {
                            qtyText = it.filter { ch -> ch.isDigit() }
                            error = null
                        },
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
                    error?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorCrimson)
                    }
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
}
