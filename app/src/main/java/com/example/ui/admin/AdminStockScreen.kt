package com.example.ui.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExtractedCodesResult
import com.example.data.UploadBatch
import com.example.data.Voucher
import com.example.data.VoucherPlan
import com.example.data.VoucherStatus
import com.example.ui.components.CopyableVoucherCodeRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.VoucherStatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun AdminStockScreen(
    plans: List<VoucherPlan>,
    vouchers: List<Voucher>,
    uploads: List<UploadBatch>,
    pendingPreview: ExtractedCodesResult?,
    pendingPlanId: String?,
    onPickFile: (android.net.Uri, String) -> Unit,
    onPreviewManual: (String, String) -> Unit,
    onConfirmUpload: (VoucherPlan) -> Unit,
    onDismissPreview: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedPlanId by remember(plans) { mutableStateOf(plans.firstOrNull()?.id ?: "plan_14h") }
    var statusFilter by remember { mutableStateOf<String>("ALL") }
    var planFilter by remember { mutableStateOf<String>("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var showManualDialog by remember { mutableStateOf(false) }
    var showUploadHistory by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickFile(uri, selectedPlanId)
        }
    }

    val filteredVouchers = remember(vouchers, statusFilter, planFilter, searchQuery) {
        vouchers.filter { v ->
            (statusFilter == "ALL" || v.status == statusFilter) &&
                (planFilter == "ALL" || v.planId == planFilter) &&
                (searchQuery.isBlank() ||
                    v.code.contains(searchQuery.trim(), ignoreCase = true) ||
                    v.assignedToAgentName.contains(searchQuery.trim(), ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Upload Panel Card
        item {
            VaultCard(highlightGold = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = RoyalGold)
                    Column {
                        Text("Import Voucher Stock", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Upload PDF / TXT / CSV • Auto-extracts unique codes & blocks duplicates",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Select Target Plan", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    plans.forEach { plan ->
                        FilterChip(
                            selected = selectedPlanId == plan.id,
                            onClick = { selectedPlanId = plan.id },
                            label = { Text(plan.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = ChampagneGold
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            filePicker.launch(arrayOf("application/pdf", "text/plain", "text/csv"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("upload_pdf_button")
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick PDF File", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showManualDialog = true },
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("paste_codes_button")
                    ) {
                        Icon(Icons.Outlined.VpnKey, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Paste Codes", color = ChampagneGold, maxLines = 1)
                    }
                }
            }
        }

        // Toggle between Inventory & Upload Batches
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showUploadHistory,
                    onClick = { showUploadHistory = false },
                    label = { Text("Inventory (${vouchers.size})") },
                    modifier = Modifier.height(48.dp).testTag("tab_inventory")
                )
                FilterChip(
                    selected = showUploadHistory,
                    onClick = { showUploadHistory = true },
                    label = { Text("Upload History (${uploads.size})") },
                    modifier = Modifier.height(48.dp).testTag("tab_upload_history")
                )
            }
        }

        if (showUploadHistory) {
            if (uploads.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Uploads Yet",
                        subtitle = "Imported PDF and text batches will be logged here."
                    )
                }
            } else {
                items(uploads, key = { it.id }) { batch ->
                    VaultCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(batch.fileName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "${batch.planName} • By ${batch.uploadedByName} • ${formatTimestamp(batch.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            StatusPill(
                                label = batch.status,
                                textColor = if (batch.uniqueInserted > 0) SuccessEmerald else WarningAmber,
                                containerColor = if (batch.uniqueInserted > 0) SuccessContainer else WarningContainer
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("Extracted: ${batch.totalExtracted}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("Inserted: ${batch.uniqueInserted}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                            Text("Dupes Skipped: ${batch.duplicatesSkipped}", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                        }
                    }
                }
            }
        } else {
            // Search & Filters
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = ChampagneGold) },
                    placeholder = { Text("Search voucher code or agent name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("stock_search_input")
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL", "AVAILABLE", "ASSIGNED", "WORKING", "NOT_WORKING").forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.replace("_", " ")) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = planFilter == "ALL",
                        onClick = { planFilter = "ALL" },
                        label = { Text("All Plans") },
                        modifier = Modifier.height(48.dp)
                    )
                    plans.forEach { p ->
                        FilterChip(
                            selected = planFilter == p.id,
                            onClick = { planFilter = p.id },
                            label = { Text(p.name) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            if (filteredVouchers.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Vouchers Found",
                        subtitle = "Import codes using Pick PDF File or adjust filters.",
                        icon = Icons.Outlined.Inventory2
                    )
                }
            } else {
                items(filteredVouchers.take(150), key = { it.id }) { voucher ->
                    VaultCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(voucher.planName, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            VoucherStatusPill(voucher.parsedStatus)
                        }
                        Spacer(Modifier.height(8.dp))
                        CopyableVoucherCodeRow(
                            code = voucher.code,
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Voucher Code", voucher.code))
                                android.widget.Toast.makeText(context, "Copied ${voucher.code}", android.widget.Toast.LENGTH_SHORT).show()
                                onShowMessage("Copied ${voucher.code}")
                            }
                        )
                        if (voucher.assignedToAgentName.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Assigned to: ${voucher.assignedToAgentName} (${voucher.assignedDateKey})",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold
                            )
                        }
                        if (voucher.issueNote.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Note: ${voucher.issueNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showManualDialog) {
        var raw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            containerColor = SurfaceNavy,
            title = { Text("Paste Voucher Codes", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste codes separated by spaces, commas, or new lines. Duplicates will be automatically removed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = raw,
                        onValueChange = { raw = it },
                        placeholder = { Text("SX14-8829A\nSX14-9910B\nSX14-4412C") },
                        minLines = 5,
                        maxLines = 10,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.fillMaxWidth().testTag("manual_codes_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showManualDialog = false
                        onPreviewManual(raw, selectedPlanId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
                ) {
                    Text("Extract & Preview", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (pendingPreview != null) {
        val targetPlan = plans.firstOrNull { it.id == pendingPlanId } ?: plans.firstOrNull()
        if (targetPlan != null) {
            AlertDialog(
                onDismissRequest = onDismissPreview,
                containerColor = SurfaceNavy,
                title = { Text("Confirm Voucher Import", color = TextPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("File: ${pendingPreview.fileName}", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                        Text("Target Plan: ${targetPlan.name}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Surface(
                            color = ElevatedNavy,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderNavy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Unique codes detected: ${pendingPreview.uniqueCodes.size}", style = MaterialTheme.typography.titleSmall, color = SuccessEmerald)
                                Text("In-file duplicates removed: ${pendingPreview.inFileDuplicates}", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Preview: ${pendingPreview.uniqueCodes.take(8).joinToString(", ")}${if (pendingPreview.uniqueCodes.size > 8) " ..." else ""}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                        Text(
                            "Database duplicates will also be checked and skipped automatically during import.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onConfirmUpload(targetPlan) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                        modifier = Modifier.testTag("confirm_import_button")
                    ) {
                        Text("Import Stock", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissPreview) { Text("Cancel", color = TextSecondary) }
                }
            )
        }
    }
}
