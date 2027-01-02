package com.example.ui.commerce

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material.icons.outlined.Wifi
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import com.example.data.commerce.ProductMediaHelper
import com.example.data.commerce.ShopLanguage
import com.example.data.commerce.ShopOrderChannel
import com.example.data.commerce.ShopPaymentMethod
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.ShopPromotion
import com.example.data.commerce.ShopSeller
import com.example.data.commerce.ShopSettings
import com.example.data.commerce.ShopStrings
import com.example.data.commerce.formatNgn
import com.example.data.commerce.VerifiedBadge
import com.example.data.commerce.generateTransferTrackingId
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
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
    onFindCoupon: (String) -> ShopPromotion?,
    approvedSellers: List<ShopSeller> = emptyList(),
    verifiedBadges: Map<String, VerifiedBadge> = emptyMap(),
    onOpenVoucherData: () -> Unit = {},
    onOpenSellerCenter: () -> Unit = {},
    onOpenChatInbox: () -> Unit = {},
    onChatSeller: (ShopProduct?) -> Unit = {},
    onOpenProductDetail: ((ShopProduct) -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ProductCategory.ALL) }
    var selectedSellerUid by remember { mutableStateOf<String?>(null) }
    var selectedProduct by remember { mutableStateOf<ShopProduct?>(null) }
    var playingVideoProduct by remember { mutableStateOf<ShopProduct?>(null) }

    val activeProducts = remember(products) { products.filter { it.active } }
    val filteredProducts = remember(activeProducts, searchQuery, selectedCategory, selectedSellerUid) {
        activeProducts.filter { p ->
            val matchCat = selectedCategory == ProductCategory.ALL || p.parsedCategory == selectedCategory
            val matchSeller = selectedSellerUid == null || p.sellerUid == selectedSellerUid
            val q = searchQuery.trim()
            val matchQ = q.isBlank() ||
                p.name.contains(q, true) ||
                p.description.contains(q, true) ||
                p.sku.contains(q, true) ||
                p.sellerName.contains(q, true) ||
                p.parsedCategory.label.contains(q, true)
            matchCat && matchSeller && matchQ
        }
    }
    val flashPromos = remember(promotions) { promotions.filter { it.active && it.flashSale } }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_market_hero_1798828293839) else null
    val productRows = remember(filteredProducts) { filteredProducts.chunked(2) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(VoidNavy),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Shopline-inspired Pill Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = ChampagneGold) },
                placeholder = { Text(ShopStrings.searchHint(language), color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RoyalGold,
                    unfocusedBorderColor = BorderNavy,
                    focusedContainerColor = SurfaceNavy,
                    unfocusedContainerColor = SurfaceNavy,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("commerce_search_input")
            )
        }

        // Unified Quick Action Row (Bocha/Data + Chat + Flash Sale + Wallet)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = GoldContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenVoucherData() }
                        .testTag("market_buy_voucher_data_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Outlined.Wifi,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = ShopStrings.buyVoucherData(language),
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = SurfaceNavy,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderNavy),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenChatInbox() }
                        .testTag("market_chat_seller_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (language == ShopLanguage.HAUSA) "Chat" else "Chat",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Shopline-style Circular Category Story Icons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (language == ShopLanguage.HAUSA) "Rukunan Kaya" else "Categories",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Wallet: ${formatNgn(walletBalanceNgn)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ProductCategory.entries, key = { it.key }) { cat ->
                        val isSel = selectedCategory == cat
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(68.dp)
                                .clickable { selectedCategory = cat }
                                .testTag("cat_circle_${cat.key}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) GoldContainer else SurfaceNavy)
                                    .border(
                                        width = if (isSel) 2.dp else 1.dp,
                                        color = if (isSel) RoyalGold else BorderNavy,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon(cat),
                                    contentDescription = cat.display(language),
                                    tint = if (isSel) ChampagneGold else TextSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = cat.display(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSel) ChampagneGold else TextSecondary,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Sleek Editorial Hero Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                color = SurfaceNavy
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(148.dp)) {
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
                                    listOf(VoidNavy.copy(alpha = 0.94f), VoidNavy.copy(alpha = 0.25f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(0.72f)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StatusPill("SHOPLINE • SMARTX LUXURY", ChampagneGold, GoldContainer)
                        Text(
                            text = ShopStrings.heroHeadline(language),
                            style = MaterialTheme.typography.headlineSmall,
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
                            shape = RoundedCornerShape(14.dp),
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

        // Pinduoduo / 1688 Style Verified Shops Strip
        item {
            val shopEntries = remember(activeProducts, approvedSellers) {
                buildList {
                    add(Triple("BAQEER", "Baqeer SmartX", activeProducts.count { it.sellerUid == "BAQEER" }))
                    approvedSellers.forEach { s ->
                        val uid = s.ownerUid.ifBlank { s.id }
                        if (uid.isNotBlank() && uid != "BAQEER") {
                            add(Triple(uid, s.businessName.ifBlank { s.ownerName }, activeProducts.count { it.sellerUid == uid }))
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ShopStrings.shopsTitle(language),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = onOpenSellerCenter,
                        modifier = Modifier.testTag("storefront_open_shop_btn")
                    ) {
                        Text(ShopStrings.sellHere(language), color = ChampagneGold, fontWeight = FontWeight.Bold)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSellerUid == null,
                            onClick = { selectedSellerUid = null },
                            label = { Text(if (language == ShopLanguage.HAUSA) "Duka" else "All Shops") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = ChampagneGold
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                    items(shopEntries, key = { it.first }) { (uid, shopName, count) ->
                        val shopVerified = uid == "BAQEER" || verifiedBadges.containsKey(uid)
                        val shopLogo = if (uid == "BAQEER") {
                            settings.logoUrl
                        } else {
                            approvedSellers.firstOrNull { it.ownerUid == uid || it.id == uid }?.logoUrl.orEmpty()
                        }
                        FilterChip(
                            selected = selectedSellerUid == uid,
                            onClick = { selectedSellerUid = if (selectedSellerUid == uid) null else uid },
                            leadingIcon = {
                                if (shopLogo.isNotBlank()) {
                                    ShopLogoAvatar(
                                        logoUrl = shopLogo,
                                        fallbackName = shopName,
                                        size = 20.dp,
                                        isCircle = true,
                                        isVerified = shopVerified
                                    )
                                } else {
                                    Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("$shopName ($count)", maxLines = 1)
                                    if (shopVerified) {
                                        VerifiedBlueBadge(
                                            isCompany = uid == "BAQEER" || verifiedBadges[uid]?.isCompany == true,
                                            size = 14.dp
                                        )
                                    }
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = ChampagneGold
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        }

        // Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedCategory == ProductCategory.ALL && selectedSellerUid == null)
                        if (language == ShopLanguage.HAUSA) "Kayan da ake siyarwa (${filteredProducts.size})" else "Recommended (${filteredProducts.size})"
                    else "${selectedCategory.display(language)} (${filteredProducts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (selectedCategory != ProductCategory.ALL || selectedSellerUid != null || searchQuery.isNotBlank()) {
                    TextButton(onClick = { selectedCategory = ProductCategory.ALL; selectedSellerUid = null; searchQuery = "" }) {
                        Text(if (language == ShopLanguage.HAUSA) "Duka" else "See All", color = ChampagneGold)
                    }
                }
            }
        }

        // 2-Column Shopline Product Grid
        if (filteredProducts.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (language == ShopLanguage.HAUSA) "Babu Kaya Tukunna" else "No Products Listed Yet",
                    subtitle = if (profile.isAdminTier) "Open the Stock tab to add items with up to 5 photos & video." else "New arrivals from Baqeer SmartX will appear here shortly.",
                    icon = Icons.Outlined.Storefront
                )
            }
        } else {
            itemsIndexed(productRows, key = { idx, row -> "row_${idx}_${row.first().id}" }) { _, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { product ->
                        val sellerBadge = verifiedBadges[product.sellerUid]
                        val isSellerVerified = product.sellerUid == "BAQEER" || sellerBadge != null
                        ShoplineProductGridCard(
                            product = product,
                            isWishlisted = product.id in wishlistIds,
                            isSellerVerified = isSellerVerified,
                            isCompanyBadge = product.sellerUid == "BAQEER" || sellerBadge?.isCompany == true,
                            language = language,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (onOpenProductDetail != null) onOpenProductDetail(product) else selectedProduct = product
                            },
                            onToggleWishlist = { onToggleWishlist(product.id) },
                            onAddToCart = { onAddToCart(product) }
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    // Rich Multi-Photo & Video Product Detail Dialog
    selectedProduct?.let { p ->
        val imgs = p.allImages
        AlertDialog(
            onDismissRequest = { selectedProduct = null },
            containerColor = SurfaceNavy,
            title = {
                Text(p.name, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Multi-Photo Swipe Strip
                    if (imgs.isNotEmpty()) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(imgs) { idx, src ->
                                    val model = remember(src) { ProductMediaHelper.resolveImageModel(src) }
                                    Box(
                                        modifier = Modifier
                                            .size(220.dp, 180.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(ElevatedNavy)
                                    ) {
                                        AsyncImage(
                                            model = model,
                                            contentDescription = "${p.name} photo ${idx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp)
                                                .background(VoidNavy.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text("${idx + 1}/${imgs.size}", color = ChampagneGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Video Watch Action
                    if (p.hasVideo) {
                        item {
                            OutlinedButton(
                                onClick = { playingVideoProduct = p },
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("watch_product_video_button")
                            ) {
                                Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = ChampagneGold)
                                Spacer(Modifier.width(8.dp))
                                Text(if (language == ShopLanguage.HAUSA) "Kalli Bidiyon Kaya" else "Watch Product Video", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(p.parsedCategory.display(language), ChampagneGold, GoldContainer)
                            if (p.variantLabel.isNotBlank()) {
                                StatusPill(p.variantLabel, TextPrimary, ElevatedNavy)
                            }
                        }
                    }
                    if (p.description.isNotBlank()) {
                        item { Text(p.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary) }
                    }
                    item {
                        val badge = verifiedBadges[p.sellerUid]
                        val isVerified = p.sellerUid == "BAQEER" || badge != null
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text("Seller: ${p.sellerName}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            if (isVerified) {
                                VerifiedBlueBadge(
                                    isCompany = p.sellerUid == "BAQEER" || badge?.isCompany == true,
                                    size = 14.dp
                                )
                            }
                            Text("• SKU: ${p.sku}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                formatNgn(p.effectivePriceNgn),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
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
                    }
                    item {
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
                    item {
                        OutlinedButton(
                            onClick = {
                                val target = p
                                selectedProduct = null
                                onChatSeller(target)
                            },
                            border = BorderStroke(1.dp, BorderNavy),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("detail_chat_seller_button")
                        ) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = TextPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(ShopStrings.chatSeller(language), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddToCart(p)
                        selectedProduct = null
                    },
                    enabled = !p.isOutOfStock,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(ShopStrings.addToCart(language), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedProduct = null }) { Text("Close", color = TextSecondary) }
            }
        )
    }

    playingVideoProduct?.let { vp ->
        ProductVideoPlayerDialog(
            title = vp.name,
            videoUrl = vp.videoUrl,
            onDismiss = { playingVideoProduct = null }
        )
    }

    // Cart & Checkout Dialog (with Bank Transfer Account + Tracking ID Reference Notice)
    if (showCartDialog) {
        CartCheckoutDialog(
            profile = profile,
            cart = cart,
            settings = settings,
            approvedSellers = approvedSellers,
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
private fun ShoplineProductGridCard(
    product: ShopProduct,
    isWishlisted: Boolean,
    isSellerVerified: Boolean = false,
    isCompanyBadge: Boolean = false,
    language: ShopLanguage,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    onAddToCart: () -> Unit
) {
    val imgModel = remember(product.primaryImage) { ProductMediaHelper.resolveImageModel(product.primaryImage) }
    val discountPercent = if (product.discountPriceNgn > 0L && product.discountPriceNgn < product.retailPriceNgn && product.retailPriceNgn > 0L) {
        (((product.retailPriceNgn - product.discountPriceNgn) * 100L) / product.retailPriceNgn).toInt()
    } else 0

    Surface(
        color = SurfaceNavy,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (product.featured) RoyalGold.copy(alpha = 0.55f) else BorderNavy),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("product_card_${product.sku}")
    ) {
        Column {
            // Image Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(ElevatedNavy),
                contentAlignment = Alignment.Center
            ) {
                if (imgModel != null) {
                    AsyncImage(
                        model = imgModel,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = categoryIcon(product.parsedCategory),
                        contentDescription = null,
                        tint = ChampagneGold.copy(alpha = 0.45f),
                        modifier = Modifier.size(44.dp)
                    )
                }

                // Discount pill (top left)
                if (discountPercent > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(RoyalGold, RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("-$discountPercent%", color = OnGold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                } else if (product.featured) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(VoidNavy.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("TOP", color = ChampagneGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Wishlist heart (top right, 48dp touch target)
                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier.align(Alignment.TopEnd).testTag("wishlist_${product.sku}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(VoidNavy.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Save to wishlist",
                            tint = if (isWishlisted) ErrorCrimson else TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Media indicator (bottom left)
                if (product.hasVideo) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .background(VoidNavy.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(12.dp))
                        Text("VIDEO", color = ChampagneGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (product.allImages.size > 1) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .background(VoidNavy.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("${product.allImages.size} photos", color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Text & Quick Add Footer
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = product.sellerName.ifBlank { "Baqeer SmartX" },
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isSellerVerified) {
                        VerifiedBlueBadge(isCompany = isCompanyBadge, size = 13.dp)
                    }
                }
                Text(
                    text = when {
                        product.isOutOfStock -> ShopStrings.outOfStock(language)
                        product.isLowStock -> "${ShopStrings.lowStock(language)} • ${product.stockQty}"
                        else -> "${product.parsedCategory.display(language)} • ${product.stockQty}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        product.isOutOfStock -> ErrorCrimson
                        product.isLowStock -> WarningAmber
                        else -> TextSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatNgn(product.effectivePriceNgn),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = ChampagneGold,
                            maxLines = 1
                        )
                        if (product.discountPriceNgn > 0L && product.discountPriceNgn < product.retailPriceNgn) {
                            Text(
                                text = formatNgn(product.retailPriceNgn),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = TextSecondary,
                                textDecoration = TextDecoration.LineThrough,
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(
                        onClick = onAddToCart,
                        enabled = !product.isOutOfStock,
                        modifier = Modifier.testTag("add_cart_${product.sku}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (product.isOutOfStock) ElevatedNavy else RoyalGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.ShoppingBag,
                                contentDescription = ShopStrings.addToCart(language),
                                tint = if (product.isOutOfStock) TextSecondary else OnGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun categoryIcon(cat: ProductCategory): ImageVector = when (cat) {
    ProductCategory.ALL -> Icons.Outlined.AutoAwesome
    ProductCategory.WOMENS_JEWELRY,
    ProductCategory.EARRINGS,
    ProductCategory.NECKLACES,
    ProductCategory.RINGS,
    ProductCategory.BRACELETS -> Icons.Outlined.Diamond
    ProductCategory.TRADITIONAL_PERFUMES,
    ProductCategory.FRAGRANCES -> Icons.Outlined.LocalFlorist
    ProductCategory.COSMETICS,
    ProductCategory.MAKEUP,
    ProductCategory.POWDER_BRONZER,
    ProductCategory.BEAUTY_PRODUCTS -> Icons.Outlined.Spa
    ProductCategory.FASHION_ACCESSORIES -> Icons.Outlined.Watch
    ProductCategory.OTHER -> Icons.Outlined.ConfirmationNumber
}

@Composable
private fun CartCheckoutDialog(
    profile: UserProfile,
    cart: List<CartItem>,
    settings: ShopSettings,
    approvedSellers: List<ShopSeller>,
    language: ShopLanguage,
    walletBalanceNgn: Long,
    onDismiss: () -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onFindCoupon: (String) -> ShopPromotion?,
    onConfirmCheckout: (CheckoutPayload) -> Unit
) {
    val context = LocalContext.current
    var buyerPhone by remember { mutableStateOf(profile.phone) }
    var address by remember { mutableStateOf("") }
    var couponCode by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(ShopPaymentMethod.WALLET) }
    var error by remember { mutableStateOf<String?>(null) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }
    val transferTrackingId = remember { generateTransferTrackingId() }

    // Resolve bank details from the seller if buying from a single third-party shop with bank info
    val distinctSellerUids = remember(cart) { cart.map { it.product.sellerUid.ifBlank { "BAQEER" } }.distinct() }
    val matchedSeller = remember(distinctSellerUids, approvedSellers) {
        val singleUid = distinctSellerUids.singleOrNull()
        if (singleUid != null && singleUid != "BAQEER") {
            approvedSellers.firstOrNull { (it.ownerUid == singleUid || it.id == singleUid) && it.hasBankAccount }
        } else null
    }
    val transferBankName = matchedSeller?.bankName ?: settings.bankName
    val transferAccountNumber = matchedSeller?.accountNumber ?: settings.accountNumber
    val transferAccountName = matchedSeller?.accountName ?: settings.accountName
    val transferHasBank = transferBankName.isNotBlank() && transferAccountNumber.isNotBlank()
    val transferOwnerLabel = matchedSeller?.businessName ?: settings.businessName

    val subtotal = cart.sumOf { it.lineTotalNgn }
    val appliedPromo = onFindCoupon(couponCode)
    val discount = appliedPromo?.calculateDiscount(subtotal) ?: 0L
    val deliveryFee = if (cart.isNotEmpty()) settings.defaultDeliveryFeeNgn else 0L
    val grandTotal = (subtotal - discount + deliveryFee).coerceAtLeast(0L)

    fun copyText(label: String, value: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        copiedLabel = "$label copied!"
    }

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
                    modifier = Modifier.fillMaxWidth().height(390.dp),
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
                                    onClick = { method = m; error = null; copiedLabel = null },
                                    label = { Text(m.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldContainer,
                                        selectedLabelColor = ChampagneGold
                                    ),
                                    modifier = Modifier.height(48.dp).testTag("pay_method_${m.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // Bank Transfer Account Details + Mandatory Tracking ID Reference Notice
                    if (method == ShopPaymentMethod.BANK_TRANSFER) {
                        item {
                            Surface(
                                color = VoidNavy,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, RoyalGold),
                                modifier = Modifier.fillMaxWidth().testTag("bank_transfer_instructions_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = if (language == ShopLanguage.HAUSA) "Bayanin Asusun Banki (Transfer)" else "Seller Bank Transfer Details",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ChampagneGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    if (transferHasBank) {
                                        Text(
                                            text = "Paying: $transferOwnerLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChampagneGold
                                        )
                                        Surface(
                                            color = SurfaceNavy,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(transferBankName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                    Text(
                                                        text = transferAccountNumber,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 18.sp,
                                                        color = TextPrimary
                                                    )
                                                    Text(transferAccountName, style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                                                }
                                                IconButton(
                                                    onClick = { copyText("Account Number", transferAccountNumber) },
                                                    modifier = Modifier.testTag("copy_account_number_btn")
                                                ) {
                                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy account number", tint = RoyalGold)
                                                }
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = if (language == ShopLanguage.HAUSA)
                                                "Mai kaya bai sa lambar banki tukunna. Yi Chat da mai kaya ko ka zabi Wallet / Pay on Delivery."
                                            else
                                                "Bank account is not configured yet for this shop. Please chat the seller or use Wallet / Pay on Delivery.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = WarningAmber
                                        )
                                    }

                                    // Mandatory Tracking ID Box
                                    Surface(
                                        color = GoldContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "TRACKING ID (REFERENCE)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ChampagneGold,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = transferTrackingId,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 17.sp,
                                                    color = TextPrimary
                                                )
                                            }
                                            IconButton(
                                                onClick = { copyText("Tracking ID", transferTrackingId) },
                                                modifier = Modifier.testTag("copy_tracking_id_btn")
                                            ) {
                                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Tracking ID", tint = ChampagneGold)
                                            }
                                        }
                                    }

                                    // Bold Amber/Gold Reference Notice (EN / HA)
                                    Surface(
                                        color = WarningContainer,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = ShopStrings.transferRefNotice(language, transferTrackingId),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = WarningAmber,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }

                                    copiedLabel?.let { msg ->
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(14.dp))
                                            Text(msg, style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
                                        }
                                    }
                                }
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
                                    deliveryFeeNgn = deliveryFee,
                                    transferTrackingId = if (method == ShopPaymentMethod.BANK_TRANSFER) transferTrackingId else ""
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.height(48.dp).testTag("confirm_shop_checkout_button")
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
    valueColor: Color = TextPrimary,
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
