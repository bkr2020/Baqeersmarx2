package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RequestStatus
import com.example.data.Voucher
import com.example.data.VoucherRequest
import com.example.data.VoucherStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RequestStatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminRequestsScreen(
    requests: List<VoucherRequest>,
    vouchers: List<Voucher>,
    onApprove: (VoucherRequest, String) -> Unit,
    onReject: (VoucherRequest, String) -> Unit
) {
    var statusFilter by remember { mutableStateOf("PENDING") }
    var approvingRequest by remember { mutableStateOf<VoucherRequest?>(null) }
    var rejectingRequest by remember { mutableStateOf<VoucherRequest?>(null) }

    val availableByPlan = remember(vouchers) {
        vouchers.filter { it.parsedStatus == VoucherStatus.AVAILABLE }
            .groupingBy { it.planId }
            .eachCount()
    }

    val filtered = remember(requests, statusFilter) {
        requests.filter { statusFilter == "ALL" || it.status == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("PENDING", "APPROVED", "REJECTED", "ALL").forEach { st ->
                    val count = if (st == "ALL") requests.size else requests.count { it.status == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text("$st ($count)") },
                        modifier = Modifier.height(48.dp).testTag("req_filter_$st")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No $statusFilter Requests",
                    subtitle = "Agent voucher requests follow a strict approval workflow before stock is assigned.",
                    icon = Icons.Outlined.PendingActions
                )
            }
        } else {
            items(filtered, key = { it.id }) { req ->
                val liveStock = availableByPlan[req.planId] ?: 0
                val hasEnough = liveStock >= req.quantityRequested.toInt()
                VaultCard(highlightGold = req.parsedStatus == RequestStatus.PENDING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(req.agentName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(req.agentEmail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        RequestStatusPill(req.parsedStatus)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${req.quantityRequested} × ${req.planName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGold
                        )
                        Text(
                            text = formatTimestamp(req.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (req.note.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Agent note: ${req.note}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }

                    if (req.parsedStatus == RequestStatus.PENDING) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = if (hasEnough) SuccessContainer else ErrorContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                (if (hasEnough) SuccessEmerald else ErrorCrimson).copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (hasEnough) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (hasEnough) SuccessEmerald else ErrorCrimson,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (hasEnough)
                                        "Stock ready: $liveStock available (needs ${req.quantityRequested})"
                                    else
                                        "Insufficient stock: $liveStock available (needs ${req.quantityRequested}). Approval blocked.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { rejectingRequest = req },
                                border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.6f)),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("reject_req_${req.id}")
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reject", color = ErrorCrimson)
                            }
                            Button(
                                onClick = { approvingRequest = req },
                                enabled = hasEnough,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("approve_req_${req.id}")
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Approve", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Assigned: ${req.quantityAssigned} • Reviewed by ${req.reviewedByName.ifBlank { "Admin" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        if (req.adminNote.isNotBlank()) {
                            Text("Admin note: ${req.adminNote}", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    approvingRequest?.let { req ->
        var note by remember { mutableStateOf("") }
        val liveStock = availableByPlan[req.planId] ?: 0
        AlertDialog(
            onDismissRequest = { approvingRequest = null },
            containerColor = SurfaceNavy,
            title = { Text("Confirm Atomic Approval", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "This runs a single atomic transaction assigning exactly ${req.quantityRequested} × ${req.planName} vouchers to ${req.agentName}. If stock drops below ${req.quantityRequested}, zero vouchers will be assigned.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text("Live stock available: $liveStock", style = MaterialTheme.typography.labelMedium, color = SuccessEmerald)
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(250) },
                        label = { Text("Approval Note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        approvingRequest = null
                        onApprove(req, note)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.testTag("confirm_approve_button")
                ) {
                    Text("Assign ${req.quantityRequested} Vouchers", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { approvingRequest = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    rejectingRequest?.let { req ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectingRequest = null },
            containerColor = SurfaceNavy,
            title = { Text("Reject Request", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(250) },
                    label = { Text("Reason for rejection") },
                    placeholder = { Text("e.g. Awaiting stock replenishment") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        rejectingRequest = null
                        onReject(req, reason)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_reject_button")
                ) {
                    Text("Reject Request", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectingRequest = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
