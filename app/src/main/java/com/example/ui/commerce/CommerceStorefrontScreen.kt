package com.example.ui.commerce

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UserProfile
import com.example.data.commerce.CartItem
import com.example.data.commerce.CheckoutPayload
import com.example.data.commerce.ProductCategory
import com.example.data.commerce.ShopLanguage
import com.example.data.commerce.ShopOrderChannel
import com.example.data.commerce.ShopPaymentMethod
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.ShopPromotion
import com.example.data.commerce.ShopSettings
import com.example.data.commerce.ShopStrings
import com.example.data.commerce.formatNgn
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorContainer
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
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun CommerceStorefrontScreen(
    profile: UserProfile,
    products: List<ShopProduct>,
    cart: List<CartItem>,
    wishlistIds: Set<String>,
    promotions: List<ShopPromotion>,
    settings: ShopSettings,
    language: ShopLanguage,
    walletBalanceNgn: Long,
    showCartDialog: Boolean,
    onDismissCartDialog: () -> Unit,
    onAddToCart: (ShopProduct) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onCheckout: (CheckoutPayload) -> Unit,
    onFindCoupon: (String) -> ShopPromotion?
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ProductCategory.ALL) }
    var selectedProduct by remember { mutableStateOf<ShopProduct?>(null) }

    val activeProducts = remember(products) { products.filter { it.active } }
    val filteredProducts = remember(activeProducts, searchQuery, selectedCategory) {
        activeProducts.filter { p ->
            val matchCat = selectedCategory == ProductCategory.ALL || p.parsedCategory == selectedCategory
            val q = searchQuery.trim()
            val matchQ = q.isBlank() ||
                p.name.contains(q, true) ||
                p.description.contains(q, true) ||
                p.sku.contains(q, true) ||
                p.parsedCategory.label.contains(q, true)
            matchCat && matchQ
        }
    }
    val flashPromos = remember(promotions) { promotions.filter { it.active && it.flashSale } }
    val featured = remember(activeProducts) { activeProducts.filter { it.featured }.take(5) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_market_hero_1798828293839) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Luxury Storefront Hero Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                color = SurfaceNavy
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(164.dp)) {
                    AsyncImage(
                        model = R.drawable.img_market_hero_1798828293839,
                        contentDescription = "SmartX Market luxury collection",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(VoidNavy.copy(alpha = 0.94f), VoidNavy.copy(alpha = 0.35f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(0.68f)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill("BAQEER SMARTX LIMITED", ChampagneGold, GoldContainer)
                        Text(
                            text = ShopStrings.heroHeadline(language),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = ShopStrings.heroSubtitle(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Flash Sale / Active Promotions Strip
        if (flashPromos.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(flashPromos, key = { it.id }) { promo ->
                        Surface(
                            color = GoldContainer,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.LocalOffer, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(promo.title, style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                    val desc = if (promo.discountType == "PERCENT") "${promo.discountValue}% OFF" else "${formatNgn(promo.discountValue)} OFF"
                                    Text("Code: ${promo.code} • $desc", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search Field
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = ChampagneGold) },
                placeholder = { Text(ShopStrings.searchHint(language), color = TextSecondary) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().testTag("commerce_search_input")
            )
        }

        // Category Horizontal Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductCategory.entries, key = { it.key }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.display(language), maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldContainer,
                            selectedLabelColor = ChampagneGold,
                            containerColor = SurfaceNavy,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        // Featured Row (when viewing All with no search)
        if (featured.isNotEmpty() && selectedCategory == ProductCategory.ALL && searchQuery.isBlank()) {
            item {
                Text(
                    text = ShopStrings.featuredTitle(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(featured, key = { "feat_${it.id}" }) { p ->
                        Surface(
                            color = SurfaceNavy,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .width(200.dp)
                                .clickable { selectedProduct = p }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill("FEATURED", ChampagneGold, GoldContainer)
                                Text(p.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(p.parsedCategory.display(language), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(formatNgn(p.effectivePriceNgn), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = ChampagneGold)
                            }
                        }
                    }
                }
            }
        }

        // Catalog Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedCategory == ProductCategory.ALL) "Catalog (${filteredProducts.size})" else "${selectedCategory.display(language)} (${filteredProducts.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Wallet: ${formatNgn(walletBalanceNgn)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneGold,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }
        }

        if (filteredProducts.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Products Listed Yet",
                    subtitle = if (profile.isAdminTier) "Open the Stock tab to add jewelry, cosmetics, perfumes & more." else "New luxury arrivals from Baqeer SmartX will appear here shortly.",
                    icon = Icons.Outlined.Storefront
                )
            }
        } else {
            items(filteredProducts, key = { it.id }) { product ->
                ProductStoreCard(
                    product = product,
                    isWishlisted = product.id in wishlistIds,
                    language = language,
                    onClick = { selectedProduct = product },
                    onToggleWishlist = { onToggleWishlist(product.id) },
                    onAddToCart = { onAddToCart(product) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    // Product Detail Dialog
    selectedProduct?.let { p ->
        AlertDialog(
            onDismissRequest = { selectedProduct = null },
            containerColor = SurfaceNavy,
            title = { Text(p.name, color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(p.parsedCategory.display(language), ChampagneGold, GoldContainer)
                        if (p.variantLabel.isNotBlank()) {
                            StatusPill(p.variantLabel, TextPrimary, ElevatedNavy)
                        }
                    }
                    if (p.description.isNotBlank()) {
                        Text(p.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Text("Seller: ${p.sellerName} • SKU: ${p.sku}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            formatNgn(p.effectivePriceNgn),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = ChampagneGold
                        )
                        if (p.discountPriceNgn > 0L && p.discountPriceNgn < p.retailPriceNgn) {
                            Text(
                                formatNgn(p.retailPriceNgn),
                                fontFamily = JetBrainsMonoFontFamily,
                                color = TextSecondary,
                                textDecoration = TextDecoration.LineThrough,
                                fontSize = 13.sp
                            )
                        }
                    }
                    Text(
                        text = when {
                            p.isOutOfStock -> ShopStrings.outOfStock(language)
                            p.isLowStock -> "${ShopStrings.lowStock(language)} (${p.stockQty} left)"
                            else -> "${p.stockQty} in stock"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            p.isOutOfStock -> ErrorCrimson
                            p.isLowStock -> WarningAmber
                            else -> SuccessEmerald
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddToCart(p)
                        selectedProduct = null
                    },
                    enabled = !p.isOutOfStock,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold)
                ) {
                    Text(ShopStrings.addToCart(language), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedProduct = null }) { Text("Close", color = TextSecondary) }
            }
        )
    }

    // Cart & Checkout Dialog
    if (showCartDialog) {
        CartCheckoutDialog(
            profile = profile,
            cart = cart,
            settings = settings,
            language = language,
            walletBalanceNgn = walletBalanceNgn,
            onDismiss = onDismissCartDialog,
            onUpdateQty = onUpdateCartQty,
            onFindCoupon = onFindCoupon,
            onConfirmCheckout = { payload ->
                onCheckout(payload)
                onDismissCartDialog()
            }
        )
    }
}

@Composable
private fun ProductStoreCard(
    product: ShopProduct,
    isWishlisted: Boolean,
    language: ShopLanguage,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    onAddToCart: () -> Unit
) {
    VaultCard(highlightGold = product.featured, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(product.parsedCategory.display(language), ChampagneGold, GoldContainer)
                    when {
                        product.isOutOfStock -> StatusPill(ShopStrings.outOfStock(language), ErrorCrimson, ErrorContainer)
                        product.isLowStock -> StatusPill(ShopStrings.lowStock(language), WarningAmber, WarningContainer)
                        else -> StatusPill("${product.stockQty} left", SuccessEmerald, SuccessContainer)
                    }
                }
                Text(product.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 2)
                if (product.variantLabel.isNotBlank()) {
                    Text(product.variantLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Text(
                    "By ${product.sellerName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            IconButton(
                onClick = onToggleWishlist,
                modifier = Modifier.testTag("wishlist_${product.sku}")
            ) {
                Icon(
                    imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Save to wishlist",
                    tint = if (isWishlisted) ErrorCrimson else TextSecondary
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = formatNgn(product.effectivePriceNgn),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = ChampagneGold
                )
                if (product.discountPriceNgn > 0L && product.discountPriceNgn < product.retailPriceNgn) {
                    Text(
                        text = formatNgn(product.retailPriceNgn),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        textDecoration = TextDecoration.LineThrough
                    )
                }
            }
            Button(
                onClick = onAddToCart,
                enabled = !product.isOutOfStock,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.height(48.dp).testTag("add_cart_${product.sku}")
            ) {
                Icon(Icons.Outlined.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(ShopStrings.addToCart(language), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CartCheckoutDialog(
    profile: UserProfile,
    cart: List<CartItem>,
    settings: ShopSettings,
    language: ShopLanguage,
    walletBalanceNgn: Long,
    onDismiss: () -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onFindCoupon: (String) -> ShopPromotion?,
    onConfirmCheckout: (CheckoutPayload) -> Unit
) {
    var buyerPhone by remember { mutableStateOf(profile.phone) }
    var address by remember { mutableStateOf("") }
    var couponCode by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(ShopPaymentMethod.WALLET) }
    var error by remember { mutableStateOf<String?>(null) }

    val subtotal = cart.sumOf { it.lineTotalNgn }
    val appliedPromo = onFindCoupon(couponCode)
    val discount = appliedPromo?.calculateDiscount(subtotal) ?: 0L
    val deliveryFee = if (cart.isNotEmpty()) settings.defaultDeliveryFeeNgn else 0L
    val grandTotal = (subtotal - discount + deliveryFee).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNavy,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.ShoppingCart, contentDescription = null, tint = ChampagneGold)
                Text("${ShopStrings.checkout(language)} (${cart.sumOf { it.quantity }})", color = TextPrimary)
            }
        },
        text = {
            if (cart.isEmpty()) {
                Text(ShopStrings.emptyCart(language), color = TextSecondary)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(cart, key = { it.product.id }) { item ->
                        Surface(
                            color = VoidNavy,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderNavy)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.product.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatNgn(item.lineTotalNgn), fontFamily = JetBrainsMonoFontFamily, color = ChampagneGold, fontSize = 12.sp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onUpdateQty(item.product.id, -1) }) {
                                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease quantity", tint = TextPrimary)
                                    }
                                    Text(item.quantity.toString(), color = TextPrimary, fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { onUpdateQty(item.product.id, 1) }) {
                                        Icon(Icons.Outlined.Add, contentDescription = "Increase quantity", tint = RoyalGold)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = buyerPhone,
                            onValueChange = { buyerPhone = it.take(20); error = null },
                            label = { Text("Phone Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it.take(200); error = null },
                            label = { Text("Delivery Address") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = couponCode,
                            onValueChange = { couponCode = it.uppercase().take(24) },
                            label = { Text("Coupon Code (optional)") },
                            singleLine = true,
                            supportingText = {
                                if (appliedPromo != null) {
                                    Text("Applied: -${formatNgn(discount)}", color = SuccessEmerald)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Payment Method", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(ShopPaymentMethod.WALLET, ShopPaymentMethod.BANK_TRANSFER, ShopPaymentMethod.COD)) { m ->
                                FilterChip(
                                    selected = method == m,
                                    onClick = { method = m; error = null },
                                    label = { Text(m.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldContainer,
                                        selectedLabelColor = ChampagneGold
                                    ),
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                    item {
                        Surface(color = VoidNavy, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SummaryLine("Subtotal", formatNgn(subtotal))
                                if (discount > 0L) SummaryLine(ShopStrings.discountLabel(language), "-${formatNgn(discount)}", SuccessEmerald)
                                SummaryLine("Delivery Fee", formatNgn(deliveryFee))
                                SummaryLine(ShopStrings.totalLabel(language), formatNgn(grandTotal), ChampagneGold, bold = true)
                                if (method == ShopPaymentMethod.WALLET) {
                                    SummaryLine("Wallet Balance", formatNgn(walletBalanceNgn), if (walletBalanceNgn < grandTotal) ErrorCrimson else SuccessEmerald)
                                }
                            }
                        }
                    }
                    error?.let { msg ->
                        item { Text(msg, style = MaterialTheme.typography.bodySmall, color = ErrorCrimson) }
                    }
                }
            }
        },
        confirmButton = {
            if (cart.isNotEmpty()) {
                Button(
                    onClick = {
                        when {
                            method == ShopPaymentMethod.WALLET && walletBalanceNgn < grandTotal -> {
                                error = "Insufficient wallet balance. Switch to Transfer / COD or fund your wallet."
                            }
                            else -> onConfirmCheckout(
                                CheckoutPayload(
                                    buyerName = profile.displayName,
                                    buyerPhone = buyerPhone,
                                    deliveryAddress = address,
                                    paymentMethod = method,
                                    channel = ShopOrderChannel.STOREFRONT,
                                    couponCode = appliedPromo?.code.orEmpty(),
                                    deliveryFeeNgn = deliveryFee
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.testTag("confirm_shop_checkout_button")
                ) {
                    Text(ShopStrings.checkout(language), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
        }
    )
}

@Composable
fun SummaryLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TextPrimary,
    bold: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = if (bold) TextPrimary else TextSecondary
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = if (bold) 15.sp else 13.sp,
            color = valueColor
        )
    }
}
