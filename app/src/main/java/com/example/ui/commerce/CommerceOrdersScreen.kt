package com.example.ui.commerce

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ReceiptLong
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.commerce.ShopOrder
import com.example.data.commerce.ShopOrderStatus
import com.example.data.commerce.formatNgn
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampagneGold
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
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun CommerceOrdersScreen(
    orders: List<ShopOrder>,
    isAdmin: Boolean,
    isApprovedSeller: Boolean = false,
    sellerOrders: List<ShopOrder> = emptyList(),
    currentUserId: String = "",
    onUpdateStatus: (String, ShopOrderStatus, String) -> Unit
) {
    val context = LocalContext.current
    var showSellerSales by remember(isApprovedSeller, isAdmin) { mutableStateOf(isApprovedSeller && !isAdmin) }
    var statusFilter by remember { mutableStateOf<ShopOrderStatus?>(null) }
    var managingOrder by remember { mutableStateOf<ShopOrder?>(null) }
    var copiedOrderId by remember { mutableStateOf<String?>(null) }

    val sourceOrders = if (isApprovedSeller && !isAdmin && showSellerSales) sellerOrders else orders
    val filtered = remember(sourceOrders, statusFilter) {
        val base = if (statusFilter == null) sourceOrders else sourceOrders.filter { it.parsedStatus == statusFilter }
        base.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isApprovedSeller && !isAdmin) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = showSellerSales,
                        onClick = { showSellerSales = true; statusFilter = null },
                        label = { Text("My Sales (${sellerOrders.size})") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldContainer, selectedLabelColor = ChampagneGold),
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = !showSellerSales,
                        onClick = { showSellerSales = false; statusFilter = null },
                        label = { Text("My Purchases (${orders.size})") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldContainer, selectedLabelColor = ChampagneGold),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("All (${sourceOrders.size})") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldContainer, selectedLabelColor = ChampagneGold),
                        modifier = Modifier.height(48.dp)
                    )
                }
                items(ShopOrderStatus.entries) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldContainer, selectedLabelColor = ChampagneGold),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Orders Found",
                    subtitle = "Storefront and POS orders will appear here in real time.",
                    icon = Icons.Outlined.ReceiptLong
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                val (fg, bg) = orderStatusColors(order.parsedStatus)
                VaultCard(highlightGold = order.parsedStatus == ShopOrderStatus.PENDING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(order.orderNumber, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = ChampagneGold)
                        StatusPill(order.parsedStatus.label, fg, bg)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${order.buyerName} • ${order.parsedChannel.label} • ${order.parsedPayment.label}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    if (order.transferTrackingId.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = GoldContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("TRANSFER REF / TRACKING ID", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(
                                        text = order.transferTrackingId,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    if (copiedOrderId == order.id) {
                                        Text("Copied!", style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Transfer Ref", order.transferTrackingId))
                                        copiedOrderId = order.id
                                    }
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Transfer Ref", tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTimestamp(order.createdAt), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(formatNgn(order.totalNgn), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    val canSellerManage = isApprovedSeller && showSellerSales && order.sellerUids.size == 1 && currentUserId in order.sellerUids
                    if (isAdmin || canSellerManage) {
                        if (isAdmin) {
                            Text(
                                "Gross Profit: ${formatNgn(order.grossProfitNgn)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (order.grossProfitNgn >= 0) SuccessEmerald else ErrorCrimson
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { managingOrder = order },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Update Order Status", color = ChampagneGold)
                        }
                    } else if (order.timelineNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Note: ${order.timelineNote}", style = MaterialTheme.typography.labelSmall, color = InfoSky)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    managingOrder?.let { order ->
        var nextStatus by remember { mutableStateOf(order.parsedStatus) }
        var note by remember { mutableStateOf(order.timelineNote) }

        AlertDialog(
            onDismissRequest = { managingOrder = null },
            containerColor = SurfaceNavy,
            title = { Text("Manage ${order.orderNumber}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${order.buyerName} • ${formatNgn(order.totalNgn)}", color = ChampagneGold, style = MaterialTheme.typography.bodySmall)
                    if (order.transferTrackingId.isNotBlank()) {
                        Text("Verify Transfer Ref: ${order.transferTrackingId}", fontFamily = JetBrainsMonoFontFamily, color = WarningAmber, style = MaterialTheme.typography.bodySmall)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ShopOrderStatus.entries) { st ->
                            FilterChip(
                                selected = nextStatus == st,
                                onClick = { nextStatus = st },
                                label = { Text(st.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldContainer, selectedLabelColor = ChampagneGold),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(250) },
                        label = { Text("Timeline / Dispatch Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateStatus(order.id, nextStatus, note)
                        managingOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
                ) { Text("Update", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { managingOrder = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

private fun orderStatusColors(status: ShopOrderStatus) = when (status) {
    ShopOrderStatus.PENDING -> WarningAmber to WarningContainer
    ShopOrderStatus.PAID -> InfoSky to InfoContainer
    ShopOrderStatus.PROCESSING -> ChampagneGold to GoldContainer
    ShopOrderStatus.DISPATCHED -> InfoSky to InfoContainer
    ShopOrderStatus.DELIVERED -> SuccessEmerald to SuccessContainer
    ShopOrderStatus.CANCELLED, ShopOrderStatus.REFUNDED -> ErrorCrimson to ErrorContainer
}
