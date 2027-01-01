package com.example.ui.agent

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Voucher
import com.example.data.VoucherStatus
import com.example.ui.components.CopyableVoucherCodeRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VaultCard
import com.example.ui.components.VoucherStatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.OnGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun AgentVouchersScreen(
    vouchers: List<Voucher>,
    onMarkStatus: (Voucher, VoucherStatus, String) -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("ACTIVE") }
    var flaggingVoucher by remember { mutableStateOf<Voucher?>(null) }

    // Vouchers marked Working are cleared from the agent's active list immediately
    // (they remain stored in Firestore for Admin reports and audit history).
    val activeVouchers = remember(vouchers) {
        vouchers.filter { it.parsedStatus != VoucherStatus.WORKING }
    }
    val filtered = remember(activeVouchers, filter) {
        when (filter) {
            "ACTIVE" -> activeVouchers
            else -> activeVouchers.filter { it.status == filter }
        }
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
                listOf("ACTIVE", "ASSIGNED", "NOT_WORKING").forEach { st ->
                    val count = if (st == "ACTIVE") activeVouchers.size else activeVouchers.count { it.status == st }
                    FilterChip(
                        selected = filter == st,
                        onClick = { filter = st },
                        label = { Text("${st.replace("_", " ")} ($count)") },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                val allCleared = filter == "ACTIVE" && vouchers.isNotEmpty()
                EmptyStateCard(
                    title = if (allCleared) "All Vouchers Cleared" else "No Vouchers Yet",
                    subtitle = if (allCleared)
                        "Every voucher marked Working has been removed from your active list."
                    else
                        "Approved or purchased voucher codes appear here immediately.",
                    icon = Icons.Outlined.ConfirmationNumber
                )
            }
        } else {
            items(filtered, key = { it.id }) { voucher ->
                VaultCard(highlightGold = voucher.parsedStatus == VoucherStatus.ASSIGNED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(voucher.planName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                "Assigned ${voucher.assignedDateKey} • ${formatTimestamp(voucher.assignedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        VoucherStatusPill(voucher.parsedStatus)
                    }
                    Spacer(Modifier.height(10.dp))
                    CopyableVoucherCodeRow(
                        code = voucher.code,
                        onCopy = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("WiFi Voucher", voucher.code))
                            Toast.makeText(context, "Copied ${voucher.code}", Toast.LENGTH_SHORT).show()
                        }
                    )
                    if (voucher.issueNote.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Reported note: ${voucher.issueNote}", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onMarkStatus(voucher, VoucherStatus.WORKING, "") },
                            border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.65f)),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("mark_working_${voucher.id}")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Working", color = SuccessEmerald)
                        }
                        OutlinedButton(
                            onClick = { flaggingVoucher = voucher },
                            border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.65f)),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("mark_bad_${voucher.id}")
                        ) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Not Working", color = ErrorCrimson, maxLines = 1)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    flaggingVoucher?.let { v ->
        var issueNote by remember { mutableStateOf(v.issueNote) }
        AlertDialog(
            onDismissRequest = { flaggingVoucher = null },
            containerColor = SurfaceNavy,
            title = { Text("Report Voucher Issue", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Code: ${v.code}", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                    OutlinedTextField(
                        value = issueNote,
                        onValueChange = { issueNote = it.take(220) },
                        label = { Text("Describe issue (e.g. Invalid / Expired)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        flaggingVoucher = null
                        onMarkStatus(v, VoucherStatus.NOT_WORKING, issueNote)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson, contentColor = OnGold)
                ) {
                    Text("Mark Not Working", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { flaggingVoucher = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
