package com.example.ui.agent

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.RequestStatus
import com.example.data.VoucherRequest
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RequestStatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AgentRequestsScreen(
    requests: List<VoucherRequest>
) {
    var statusFilter by remember { mutableStateOf("ALL") }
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
                listOf("ALL", "PENDING", "APPROVED", "REJECTED").forEach { st ->
                    val count = if (st == "ALL") requests.size else requests.count { it.status == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text("$st ($count)") },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Requests Found",
                    subtitle = "Submit a voucher request from your Dashboard to see its live status here.",
                    icon = Icons.Outlined.PendingActions
                )
            }
        } else {
            items(filtered, key = { it.id }) { req ->
                VaultCard(highlightGold = req.parsedStatus == RequestStatus.PENDING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${req.quantityRequested} × ${req.planName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Submitted ${formatTimestamp(req.createdAt)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        RequestStatusPill(req.parsedStatus)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (req.parsedStatus) {
                            RequestStatus.PENDING -> "Awaiting Admin review & stock verification (0 assigned yet)"
                            RequestStatus.APPROVED -> "Assigned ${req.quantityAssigned} vouchers • Reviewed by ${req.reviewedByName.ifBlank { "Admin" }}"
                            RequestStatus.REJECTED -> "Rejected by ${req.reviewedByName.ifBlank { "Admin" }}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneGold
                    )
                    if (req.note.isNotBlank()) {
                        Text("Your note: ${req.note}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    if (req.adminNote.isNotBlank()) {
                        Text("Admin note: ${req.adminNote}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
