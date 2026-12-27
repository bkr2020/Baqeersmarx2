package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog
import com.example.data.ReportPeriod
import com.example.data.ReportSnapshot
import com.example.data.VoucherEvent
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InfoSky
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SubtleBorderNavy
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminReportsScreen(
    events: List<VoucherEvent>,
    auditLogs: List<AuditLog>,
    buildSnapshot: (ReportPeriod) -> ReportSnapshot,
    onExportPdf: (ReportPeriod) -> Unit,
    onExportExcel: (ReportPeriod) -> Unit
) {
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.DAILY) }
    var activeTab by remember { mutableStateOf("REPORT") }
    val snapshot = remember(selectedPeriod, events, auditLogs) { buildSnapshot(selectedPeriod) }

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
                FilterChip(
                    selected = activeTab == "REPORT",
                    onClick = { activeTab = "REPORT" },
                    label = { Text("Reports & Export") },
                    modifier = Modifier.height(48.dp).testTag("tab_reports")
                )
                FilterChip(
                    selected = activeTab == "HISTORY",
                    onClick = { activeTab = "HISTORY" },
                    label = { Text("Assignments (${events.size})") },
                    modifier = Modifier.height(48.dp).testTag("tab_history")
                )
                FilterChip(
                    selected = activeTab == "AUDIT",
                    onClick = { activeTab = "AUDIT" },
                    label = { Text("Audit Logs (${auditLogs.size})") },
                    modifier = Modifier.height(48.dp).testTag("tab_audit")
                )
            }
        }

        when (activeTab) {
            "REPORT" -> {
                item {
                    VaultCard(highlightGold = true) {
                        Text("Reporting Window", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReportPeriod.entries.forEach { period ->
                                FilterChip(
                                    selected = selectedPeriod == period,
                                    onClick = { selectedPeriod = period },
                                    label = { Text(period.label) },
                                    modifier = Modifier.height(48.dp).testTag("period_${period.name}")
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onExportPdf(selectedPeriod) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export PDF", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onExportExcel(selectedPeriod) },
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("export_excel_button")
                            ) {
                                Icon(Icons.Outlined.TableChart, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export Excel", color = ChampagneGold)
                            }
                        }
                    }
                }

                // Visual Stock Distribution Bar Chart (Canvas)
                item {
                    VaultCard {
                        Text(
                            "${selectedPeriod.label} Stock Distribution",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(12.dp))
                        val avail = snapshot.availableStock.toFloat()
                        val asgn = snapshot.assignedStock.toFloat()
                        val work = snapshot.workingCount.toFloat()
                        val bad = snapshot.defectiveCount.toFloat()
                        val maxVal = maxOf(avail, asgn, work, bad, 1f)

                        val bars = listOf(
                            Triple("Available", avail, InfoSky),
                            Triple("Assigned", asgn, ChampagneGold),
                            Triple("Working", work, SuccessEmerald),
                            Triple("Defective", bad, ErrorCrimson)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            bars.forEach { (label, value, color) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(68.dp))
                                    Canvas(
                                        modifier = Modifier.weight(1f).height(12.dp)
                                    ) {
                                        drawRoundRect(
                                            color = SubtleBorderNavy,
                                            size = Size(size.width, size.height),
                                            cornerRadius = CornerRadius(6f, 6f)
                                        )
                                        val w = (value / maxVal) * size.width
                                        if (w > 0f) {
                                            drawRoundRect(
                                                color = color,
                                                topLeft = Offset.Zero,
                                                size = Size(w, size.height),
                                                cornerRadius = CornerRadius(6f, 6f)
                                            )
                                        }
                                    }
                                    Text(
                                        value.toInt().toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.width(36.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Requests (${selectedPeriod.label}): ${snapshot.approvedRequests} approved • ${snapshot.pendingRequests} pending • ${snapshot.rejectedRequests} rejected",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGold
                        )
                    }
                }

                // Plan Breakdown Rows
                items(snapshot.planBreakdown, key = { it.planName }) { row ->
                    VaultCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(row.planName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${row.currency} %.2f".format(row.unitPrice), style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Avail: ${row.available}", style = MaterialTheme.typography.bodySmall, color = InfoSky)
                            Text("Asgn: ${row.assigned}", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                            Text("OK: ${row.working}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                            Text("Bad: ${row.defective}", style = MaterialTheme.typography.bodySmall, color = ErrorCrimson)
                        }
                    }
                }
            }

            "HISTORY" -> {
                if (events.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Assignment History",
                            subtitle = "Every upload, approval, rejection, and status update is logged permanently.",
                            icon = Icons.Outlined.History
                        )
                    }
                } else {
                    items(events, key = { it.id }) { ev ->
                        VaultCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(ev.eventType.replace("_", " "), style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                                    Text(ev.details, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    Text(
                                        "${ev.dateKey} • Actor: ${ev.actorName} (${ev.actorRole})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                if (ev.quantity > 0) {
                                    StatusPill("×${ev.quantity}", SuccessEmerald, SuccessContainer)
                                }
                            }
                        }
                    }
                }
            }

            "AUDIT" -> {
                if (auditLogs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Audit Entries",
                            subtitle = "Immutable security and operational events appear here.",
                            icon = Icons.Outlined.Security
                        )
                    }
                } else {
                    items(auditLogs, key = { it.id }) { log ->
                        VaultCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(log.action.replace("_", " "), ChampagneGold, GoldContainer)
                                Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Actor: ${log.actorName} (${log.actorRole}) • Target: ${log.targetType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
