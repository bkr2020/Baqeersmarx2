package com.example.ui.commerce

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfile
import com.example.data.commerce.CartItem
import com.example.data.commerce.CheckoutPayload
import com.example.data.commerce.ShopOrder
import com.example.data.commerce.ShopOrderChannel
import com.example.data.commerce.ShopPaymentMethod
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.formatNgn
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@Composable
fun CommercePosScreen(
    profile: UserProfile,
    products: List<ShopProduct>,
    posCart: List<CartItem>,
    orders: List<ShopOrder>,
    onAddToPos: (ShopProduct) -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onClearPos: () -> Unit,
    onCompleteSale: (CheckoutPayload) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("Walk-in Customer") }
    var discountText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(ShopPaymentMethod.CASH) }

    val available = remember(products, search) {
        val q = search.trim()
        products.filter { it.active && !it.isOutOfStock }.filter { p ->
            q.isBlank() || p.name.contains(q, true) || p.sku.contains(q, true)
        }
    }

    val subtotal = posCart.sumOf { it.lineTotalNgn }
    val manualDiscount = (discountText.toLongOrNull() ?: 0L).coerceIn(0L, subtotal)
    val total = (subtotal - manualDiscount).coerceAtLeast(0L)

    val posOrders = remember(orders) { orders.filter { it.parsedChannel == ShopOrderChannel.POS } }
    val posRevenue = posOrders.sumOf { it.totalNgn }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("POS Sales", formatNgn(posRevenue), Icons.Outlined.PointOfSale, ChampagneGold, Modifier.weight(1f))
                KpiTile("POS Receipts", posOrders.size.toString(), Icons.Outlined.ReceiptLong, SuccessEmerald, Modifier.weight(1f))
            }
        }

        // Active POS Register Cart
        item {
            VaultCard(highlightGold = posCart.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Current Sale (${posCart.sumOf { it.quantity }} items)", style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    if (posCart.isNotEmpty()) {
                        IconButton(onClick = onClearPos) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear POS cart", tint = ErrorCrimson)
                        }
                    }
                }
                if (posCart.isEmpty()) {
                    Text("Tap any product below to ring up a sale.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    Spacer(Modifier.height(8.dp))
                    posCart.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${formatNgn(item.product.effectivePriceNgn)} × ${item.quantity}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onUpdateQty(item.product.id, -1) }) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "Remove one", tint = TextPrimary)
                                }
                                Text(formatNgn(item.lineTotalNgn), fontFamily = JetBrainsMonoFontFamily, color = ChampagneGold, fontSize = 13.sp)
                                IconButton(onClick = { onUpdateQty(item.product.id, 1) }) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Add one", tint = RoyalGold)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it.take(60) },
                            label = { Text("Customer") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { discountText = it.filter(Char::isDigit).take(9) },
                            label = { Text("Discount ₦") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(ShopPaymentMethod.CASH, ShopPaymentMethod.POS_CARD, ShopPaymentMethod.BANK_TRANSFER)) { m ->
                            FilterChip(
                                selected = paymentMethod == m,
                                onClick = { paymentMethod = m },
                                label = { Text(m.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = ChampagneGold
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(color = VoidNavy, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SummaryLine("Subtotal", formatNgn(subtotal))
                            if (manualDiscount > 0L) SummaryLine("Discount", "-${formatNgn(manualDiscount)}", SuccessEmerald)
                            SummaryLine("TOTAL DUE", formatNgn(total), ChampagneGold, bold = true)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onCompleteSale(
                                CheckoutPayload(
                                    buyerName = customerName.ifBlank { "Walk-in Customer" },
                                    buyerPhone = "",
                                    deliveryAddress = "In-Store Retail Counter",
                                    paymentMethod = paymentMethod,
                                    channel = ShopOrderChannel.POS,
                                    manualDiscountNgn = manualDiscount,
                                    note = "POS sale by ${profile.displayName}"
                                )
                            )
                            discountText = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pos_complete_sale_button")
                    ) {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Complete Sale & Issue Receipt (${formatNgn(total)})", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = ChampagneGold) },
                placeholder = { Text("Search product or SKU...", color = TextSecondary) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("pos_search_input")
            )
        }

        if (available.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No In-Stock Items",
                    subtitle = "Add products with stock quantity > 0 in the Stock tab."
                )
            }
        } else {
            items(available, key = { it.id }) { p ->
                Surface(
                    color = SurfaceNavy,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, BorderNavy),
                    onClick = { onAddToPos(p) },
                    modifier = Modifier.fillMaxWidth().testTag("pos_item_${p.sku}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("SKU: ${p.sku} • ${p.stockQty} in stock", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(formatNgn(p.effectivePriceNgn), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = ChampagneGold)
                            StatusPill("+ ADD", SuccessEmerald, SuccessContainer)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
