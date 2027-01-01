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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.commerce.ProductCategory
import com.example.data.commerce.ShopBranch
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.formatNgn
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorContainer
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
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun CommerceInventoryScreen(
    products: List<ShopProduct>,
    branches: List<ShopBranch>,
    onSaveProduct: (
        existingId: String?,
        sku: String,
        name: String,
        description: String,
        category: ProductCategory,
        variantLabel: String,
        costPriceNgn: Long,
        wholesalePriceNgn: Long,
        retailPriceNgn: Long,
        discountPriceNgn: Long,
        stockQty: Long,
        lowStockThreshold: Long,
        branchId: String,
        featured: Boolean,
        active: Boolean
    ) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    var editingProduct by remember { mutableStateOf<ShopProduct?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var onlyLowStock by remember { mutableStateOf(false) }

    val lowStockCount = products.count { it.isLowStock || it.isOutOfStock }
    val inventoryCostValue = products.sumOf { it.costPriceNgn * it.stockQty.coerceAtLeast(0L) }
    val displayed = remember(products, onlyLowStock) {
        if (onlyLowStock) products.filter { it.isLowStock || it.isOutOfStock } else products
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Total SKUs", products.size.toString(), Icons.Outlined.Inventory2, InfoSky, Modifier.weight(1f))
                KpiTile("Low / Out Stock", lowStockCount.toString(), Icons.Outlined.WarningAmber, if (lowStockCount > 0) WarningAmber else SuccessEmerald, Modifier.weight(1f))
            }
        }
        item {
            VaultCard(highlightGold = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("STOCK VALUE (AT COST)", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        Text(formatNgn(inventoryCostValue), style = MaterialTheme.typography.headlineSmall, fontFamily = JetBrainsMonoFontFamily, color = TextPrimary)
                    }
                    Button(
                        onClick = { showCreate = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                        modifier = Modifier.height(48.dp).testTag("add_product_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Product", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !onlyLowStock,
                    onClick = { onlyLowStock = false },
                    label = { Text("All (${products.size})") },
                    modifier = Modifier.height(48.dp)
                )
                FilterChip(
                    selected = onlyLowStock,
                    onClick = { onlyLowStock = true },
                    label = { Text("Low Stock ($lowStockCount)") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = WarningContainer, selectedLabelColor = WarningAmber),
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        if (displayed.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Inventory Records",
                    subtitle = "Tap Add Product to stock jewelry, cosmetics, traditional perfumes & more."
                )
            }
        } else {
            items(displayed, key = { it.id }) { p ->
                VaultCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(p.parsedCategory.label, ChampagneGold, GoldContainer)
                                when {
                                    p.isOutOfStock -> StatusPill("OUT OF STOCK", ErrorCrimson, ErrorContainer)
                                    p.isLowStock -> StatusPill("LOW: ${p.stockQty}", WarningAmber, WarningContainer)
                                    else -> StatusPill("QTY: ${p.stockQty}", SuccessEmerald, SuccessContainer)
                                }
                            }
                            Text(p.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("SKU: ${p.sku} • Branch: ${p.branchId}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                "Cost: ${formatNgn(p.costPriceNgn)} • Retail: ${formatNgn(p.retailPriceNgn)} • Margin: ${formatNgn(p.unitMarginNgn)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                        Row {
                            IconButton(onClick = { editingProduct = p }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit product", tint = RoyalGold)
                            }
                            IconButton(onClick = { onDeleteProduct(p.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete product", tint = ErrorCrimson)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCreate || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct,
            branches = branches,
            onDismiss = { showCreate = false; editingProduct = null },
            onSave = { sku, name, desc, cat, variant, cost, wholesale, retail, discount, qty, low, branch, feat, act ->
                onSaveProduct(editingProduct?.id, sku, name, desc, cat, variant, cost, wholesale, retail, discount, qty, low, branch, feat, act)
                showCreate = false
                editingProduct = null
            }
        )
    }
}

@Composable
private fun ProductEditorDialog(
    initial: ShopProduct?,
    branches: List<ShopBranch>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, ProductCategory, String, Long, Long, Long, Long, Long, Long, String, Boolean, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var sku by remember { mutableStateOf(initial?.sku.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var variant by remember { mutableStateOf(initial?.variantLabel.orEmpty()) }
    var category by remember { mutableStateOf(initial?.parsedCategory ?: ProductCategory.WOMENS_JEWELRY) }
    var costText by remember { mutableStateOf(initial?.costPriceNgn?.toString() ?: "") }
    var wholesaleText by remember { mutableStateOf(initial?.wholesalePriceNgn?.toString() ?: "") }
    var retailText by remember { mutableStateOf(initial?.retailPriceNgn?.toString() ?: "") }
    var discountText by remember { mutableStateOf(initial?.discountPriceNgn?.takeIf { it > 0 }?.toString() ?: "") }
    var stockText by remember { mutableStateOf(initial?.stockQty?.toString() ?: "10") }
    var lowText by remember { mutableStateOf(initial?.lowStockThreshold?.toString() ?: "5") }
    var branchId by remember { mutableStateOf(initial?.branchId ?: branches.firstOrNull()?.code ?: "MAIN") }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNavy,
        title = { Text(if (initial == null) "New Product" else "Edit Product", color = TextPrimary) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth().height(380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(100); error = null }, label = { Text("Product Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sku, onValueChange = { sku = it.uppercase().take(32) }, label = { Text("SKU / Code") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = variant, onValueChange = { variant = it.take(40) }, label = { Text("Variant (e.g. Gold 18K)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ProductCategory.purchasable, key = { it.key }) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldContainer, selectedLabelColor = ChampagneGold),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = costText, onValueChange = { costText = it.filter(Char::isDigit) }, label = { Text("Cost ₦") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = retailText, onValueChange = { retailText = it.filter(Char::isDigit); error = null }, label = { Text("Retail ₦ *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = wholesaleText, onValueChange = { wholesaleText = it.filter(Char::isDigit) }, label = { Text("Wholesale ₦") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = discountText, onValueChange = { discountText = it.filter(Char::isDigit) }, label = { Text("Sale Price ₦") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = stockText, onValueChange = { stockText = it.filter(Char::isDigit) }, label = { Text("Stock Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = lowText, onValueChange = { lowText = it.filter(Char::isDigit) }, label = { Text("Low Alert") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    OutlinedTextField(value = branchId, onValueChange = { branchId = it.uppercase().take(32) }, label = { Text("Branch Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(400) }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Featured in Storefront", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = featured, onCheckedChange = { featured = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active & Visible", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
                error?.let { item { Text(it, color = ErrorCrimson, style = MaterialTheme.typography.bodySmall) } }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val retail = retailText.toLongOrNull() ?: 0L
                    when {
                        name.trim().length < 2 -> error = "Enter product name."
                        retail <= 0L -> error = "Enter a valid retail price."
                        else -> onSave(
                            sku, name, desc, category, variant,
                            costText.toLongOrNull() ?: 0L,
                            wholesaleText.toLongOrNull() ?: retail,
                            retail,
                            discountText.toLongOrNull() ?: 0L,
                            stockText.toLongOrNull() ?: 0L,
                            lowText.toLongOrNull() ?: 5L,
                            branchId.ifBlank { "MAIN" },
                            featured,
                            active
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                modifier = Modifier.testTag("save_product_button")
            ) { Text("Save", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
