package com.example.ui.commerce

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.commerce.ProductCategory
import com.example.data.commerce.ProductMediaHelper
import com.example.data.commerce.ShopBranch
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.formatNgn
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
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
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import kotlinx.coroutines.launch

@Composable
fun CommerceInventoryScreen(
    products: List<ShopProduct>,
    branches: List<ShopBranch>,
    isAdmin: Boolean = true,
    currentSellerUid: String = "BAQEER",
    shopTitle: String = "Baqeer SmartX",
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
        imageUrls: List<String>,
        videoUrl: String,
        featured: Boolean,
        active: Boolean
    ) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    var editingProduct by remember { mutableStateOf<ShopProduct?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var onlyLowStock by remember { mutableStateOf(false) }

    val scopedProducts = remember(products, isAdmin, currentSellerUid) {
        if (isAdmin) products else products.filter { it.sellerUid == currentSellerUid }
    }
    val lowStockCount = scopedProducts.count { it.isLowStock || it.isOutOfStock }
    val inventoryCostValue = scopedProducts.sumOf { it.costPriceNgn * it.stockQty.coerceAtLeast(0L) }
    val displayed = remember(scopedProducts, onlyLowStock) {
        if (onlyLowStock) scopedProducts.filter { it.isLowStock || it.isOutOfStock } else scopedProducts
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(if (isAdmin) "Total SKUs" else "My Listings", scopedProducts.size.toString(), Icons.Outlined.Inventory2, InfoSky, Modifier.weight(1f))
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isAdmin) "STOCK VALUE (AT COST)" else shopTitle.uppercase(), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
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
                    label = { Text("All (${scopedProducts.size})") },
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
                    subtitle = "Tap Add Product to stock items with up to 5 photos & a video."
                )
            }
        } else {
            items(displayed, key = { it.id }) { p ->
                val thumbModel = remember(p.primaryImage) { ProductMediaHelper.resolveImageModel(p.primaryImage) }
                VaultCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Product Thumbnail
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedNavy),
                            contentAlignment = Alignment.Center
                        ) {
                            if (thumbModel != null) {
                                AsyncImage(
                                    model = thumbModel,
                                    contentDescription = p.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.Inventory2,
                                    contentDescription = null,
                                    tint = ChampagneGold.copy(alpha = 0.6f),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            if (p.hasVideo) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .background(VoidNavy.copy(alpha = 0.8f), CircleShape)
                                        .padding(2.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.PlayCircle,
                                        contentDescription = "Has video",
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else if (p.allImages.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .background(VoidNavy.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text("${p.allImages.size}", color = ChampagneGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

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
                            Text(
                                "SKU: ${p.sku} • ${p.allImages.size} photo(s)" + if (p.hasVideo) " • Video" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                "Cost: ${formatNgn(p.costPriceNgn)} • Retail: ${formatNgn(p.retailPriceNgn)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                        Column {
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
        item { Spacer(Modifier.height(84.dp)) }
    }

    if (showCreate || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct,
            branches = branches,
            isAdmin = isAdmin,
            onDismiss = { showCreate = false; editingProduct = null },
            onSave = { sku, name, desc, cat, variant, cost, wholesale, retail, discount, qty, low, branch, imgs, vid, feat, act ->
                onSaveProduct(editingProduct?.id, sku, name, desc, cat, variant, cost, wholesale, retail, discount, qty, low, branch, imgs, vid, feat, act)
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
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, ProductCategory, String, Long, Long, Long, Long, Long, Long, String, List<String>, String, Boolean, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
    var imageUrls by remember { mutableStateOf(initial?.allImages.orEmpty().take(5)) }
    var videoUrl by remember { mutableStateOf(initial?.videoUrl.orEmpty()) }
    var mediaBusy by remember { mutableStateOf(false) }
    var previewVideo by remember { mutableStateOf(false) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    // Zero-permission multi-photo picker (up to 5 photos total)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val remaining = (5 - imageUrls.size).coerceAtLeast(0)
        if (remaining == 0) {
            error = "Maximum 5 photos per product."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            mediaBusy = true
            val encoded = uris.take(remaining).mapNotNull { uri ->
                ProductMediaHelper.compressPhotoToDataUrl(context, uri)
            }
            if (encoded.isEmpty()) {
                error = "Could not load selected photo(s)."
            } else {
                imageUrls = (imageUrls + encoded).take(5)
                error = null
            }
            mediaBusy = false
        }
    }

    // Zero-permission single video picker
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            mediaBusy = true
            val result = ProductMediaHelper.copyVideoToAppStorage(context, uri)
            result.onSuccess { path ->
                videoUrl = path
                error = null
            }.onFailure { err ->
                error = err.message ?: "Could not save selected video."
            }
            mediaBusy = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNavy,
        title = { Text(if (initial == null) "New Product" else "Edit Product", color = TextPrimary) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth().height(420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Multi-Photo Section (up to 5 photos)
                item {
                    Surface(
                        color = VoidNavy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderNavy),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Photos (${imageUrls.size}/5)", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = imageUrls.size < 5 && !mediaBusy,
                                    modifier = Modifier.height(48.dp).testTag("pick_product_photos_button")
                                ) {
                                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (imageUrls.isEmpty()) "Add Photos" else "Add More", color = ChampagneGold, fontSize = 12.sp)
                                }
                            }
                            if (mediaBusy) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(color = RoyalGold, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("Processing media...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            if (imageUrls.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(imageUrls) { idx, src ->
                                        val model = remember(src) { ProductMediaHelper.resolveImageModel(src) }
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ElevatedNavy)
                                        ) {
                                            AsyncImage(
                                                model = model,
                                                contentDescription = "Product photo ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(VoidNavy.copy(alpha = 0.85f))
                                                    .clickable { imageUrls = imageUrls.filterIndexed { i, _ -> i != idx } },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Remove photo", tint = ErrorCrimson, modifier = Modifier.size(14.dp))
                                            }
                                            if (idx == 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .background(RoyalGold, RoundedCornerShape(topEnd = 6.dp))
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                ) {
                                                    Text("COVER", color = OnGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text("Select up to 5 photos from your gallery. No storage permission required.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }

                // Video Section (0-1 video)
                item {
                    Surface(
                        color = VoidNavy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderNavy),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Product Video (Optional)", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                OutlinedButton(
                                    onClick = {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    enabled = !mediaBusy,
                                    modifier = Modifier.height(48.dp).testTag("pick_product_video_button")
                                ) {
                                    Icon(Icons.Outlined.Videocam, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (videoUrl.isBlank()) "Pick Video" else "Replace", color = ChampagneGold, fontSize = 12.sp)
                                }
                            }
                            if (videoUrl.isNotBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    FilterChip(
                                        selected = true,
                                        onClick = { previewVideo = true },
                                        leadingIcon = { Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        label = { Text("Preview Video") },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldContainer, selectedLabelColor = ChampagneGold),
                                        modifier = Modifier.height(48.dp)
                                    )
                                    TextButton(onClick = { videoUrl = "" }) {
                                        Text("Remove", color = ErrorCrimson)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = if (videoUrl.startsWith("http", ignoreCase = true)) videoUrl else "",
                                onValueChange = { videoUrl = it.take(500) },
                                label = { Text("Or paste HTTPS video link (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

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
                    if (isAdmin) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Featured in Storefront", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = featured, onCheckedChange = { featured = it })
                        }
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
                        mediaBusy -> error = "Please wait for media processing to finish."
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
                            imageUrls.take(5),
                            videoUrl.trim(),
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

    if (previewVideo && videoUrl.isNotBlank()) {
        ProductVideoPlayerDialog(
            title = name.ifBlank { "Product Video Preview" },
            videoUrl = videoUrl,
            onDismiss = { previewVideo = false }
        )
    }
}

