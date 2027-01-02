package com.example.ui.commerce

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.commerce.ProductMediaHelper
import com.example.data.commerce.ShopLanguage
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.ShopReview
import com.example.data.commerce.ShopSeller
import com.example.data.commerce.VerifiedBadge
import com.example.data.commerce.formatNgn
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VerifiedBlueContainer
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch

@Composable
fun ProductDetailScreen(
    product: ShopProduct,
    allProducts: List<ShopProduct>,
    reviews: List<ShopReview>,
    seller: ShopSeller?,
    verifiedBadges: Map<String, VerifiedBadge>,
    isWishlisted: Boolean,
    language: ShopLanguage,
    onBack: () -> Unit,
    onToggleWishlist: () -> Unit,
    onAddToCart: (ShopProduct) -> Unit,
    onOrderNow: (ShopProduct) -> Unit,
    onChatSeller: (ShopProduct) -> Unit,
    onVisitStore: (String, String) -> Unit,
    onSelectProduct: (ShopProduct) -> Unit,
    onSubmitReview: (ShopProduct, Int, String) -> Unit
) {
    BackHandler { onBack() }

    val isHausa = language == ShopLanguage.HAUSA
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var activeTab by remember { mutableIntStateOf(0) }
    var showVideoDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }

    val images = remember(product.id, product.imageUrls, product.imageUrl) { product.allImages }
    val hasVideo = product.videoUrl.isNotBlank()
    val mediaCount = (if (hasVideo) 1 else 0) + images.size
    val pagerState = rememberPagerState(pageCount = { mediaCount.coerceAtLeast(1) })

    LaunchedEffect(product.id) {
        activeTab = 0
        listState.scrollToItem(0)
        pagerState.scrollToPage(0)
    }

    val productReviews = remember(reviews, product.id) {
        reviews.filter { it.productId == product.id }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    val avgRating = remember(productReviews) {
        if (productReviews.isEmpty()) 0.0 else productReviews.map { it.rating }.average()
    }
    val storeProducts = remember(allProducts, product.sellerUid, product.id) {
        allProducts.filter { it.active && it.sellerUid == product.sellerUid && it.id != product.id }
    }
    val similarProducts = remember(allProducts, product.category, product.id) {
        allProducts.filter { it.active && it.id != product.id }
            .sortedByDescending { if (it.category == product.category) 1 else 0 }
            .take(8)
    }

    val sellerUid = product.sellerUid.ifBlank { "BAQEER" }
    val sellerName = product.sellerName.ifBlank { "Baqeer SmartX" }
    val sellerBadge = verifiedBadges[sellerUid]
    val isSellerVerified = sellerUid == "BAQEER" || sellerBadge != null
    val isCompanyBadge = sellerUid == "BAQEER" || sellerBadge?.isCompany == true

    val discountPercent = if (product.discountPriceNgn > 0L && product.discountPriceNgn < product.retailPriceNgn && product.retailPriceNgn > 0L) {
        (((product.retailPriceNgn - product.discountPriceNgn) * 100L) / product.retailPriceNgn).toInt()
    } else 0

    // Indices inside LazyColumn for instant section jump (1688 sticky tab behavior)
    val tabLabels = if (isHausa) {
        listOf("Kaya", "Sharhi", "Shago", "Bayani", "Kamanceceniya")
    } else {
        listOf("Product", "Reviews", "Store", "Details", "Similar")
    }

    Column(modifier = Modifier.fillMaxSize().background(VoidNavy)) {
        // 1688-style Sticky Top Tab Header
        Surface(
            color = SurfaceNavy,
            border = BorderStroke(1.dp, BorderNavy),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                }
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(tabLabels) { idx, label ->
                        val selected = activeTab == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    activeTab = idx
                                    scope.launch {
                                        val target = when (idx) {
                                            0 -> 0
                                            1 -> 4
                                            2 -> 5
                                            3 -> 6
                                            else -> 7
                                        }
                                        listState.animateScrollToItem(target.coerceAtMost(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1))
                                    }
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) ChampagneGold else TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 24.dp else 0.dp)
                                    .height(2.dp)
                                    .background(RoyalGold, CircleShape)
                            )
                        }
                    }
                }
                IconButton(onClick = onToggleWishlist, modifier = Modifier.testTag("detail_wishlist_button")) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Save to wishlist",
                        tint = if (isWishlisted) ErrorCrimson else TextSecondary
                    )
                }
            }
        }

        // Scrollable 1688 Product Canvas
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 0: Full-Width Swipeable Photo & Video Gallery + Thumbnail Selector
            item {
                Column(modifier = Modifier.fillMaxWidth().background(SurfaceNavy)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .background(ElevatedNavy)
                    ) {
                        if (mediaCount == 0) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Storefront, contentDescription = null, tint = ChampagneGold.copy(alpha = 0.45f), modifier = Modifier.size(64.dp))
                            }
                        } else {
                            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                                if (hasVideo && page == 0) {
                                    val poster = images.firstOrNull()?.let { ProductMediaHelper.resolveImageModel(it) }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable { showVideoDialog = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (poster != null) {
                                            AsyncImage(
                                                model = poster,
                                                contentDescription = "${product.name} video preview",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Box(Modifier.fillMaxSize().background(VoidNavy.copy(alpha = 0.35f)))
                                        Surface(
                                            color = GoldContainer,
                                            shape = CircleShape,
                                            border = BorderStroke(2.dp, RoyalGold)
                                        ) {
                                            Icon(
                                                Icons.Outlined.PlayCircle,
                                                contentDescription = "Play product video",
                                                tint = ChampagneGold,
                                                modifier = Modifier.padding(10.dp).size(48.dp)
                                            )
                                        }
                                    }
                                } else {
                                    val imgIdx = if (hasVideo) page - 1 else page
                                    val model = images.getOrNull(imgIdx)?.let { ProductMediaHelper.resolveImageModel(it) }
                                    if (model != null) {
                                        AsyncImage(
                                            model = model,
                                            contentDescription = "${product.name} photo ${imgIdx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            // Slide counter pill
                            Surface(
                                color = VoidNavy.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1} / $mediaCount",
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // 1688 Thumbnail Strip right under main image
                    if (mediaCount > 1) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(mediaCount) { idx ->
                                val selected = pagerState.currentPage == idx
                                val isVid = hasVideo && idx == 0
                                val thumbUrl = if (isVid) images.firstOrNull() else images.getOrNull(if (hasVideo) idx - 1 else idx)
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) RoyalGold else BorderNavy,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            scope.launch { pagerState.animateScrollToPage(idx) }
                                        }
                                        .background(ElevatedNavy),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val m = thumbUrl?.let { ProductMediaHelper.resolveImageModel(it) }
                                    if (m != null) {
                                        AsyncImage(model = m, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                    if (isVid) {
                                        Box(Modifier.fillMaxSize().background(VoidNavy.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.PlayCircle, contentDescription = "Video", tint = ChampagneGold, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1: 1688 Price Tier Card (Retail + Wholesale + Title)
            item {
                Surface(color = SurfaceNavy, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatNgn(product.effectivePriceNgn),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (discountPercent > 0) {
                                        Text(
                                            text = formatNgn(product.retailPriceNgn),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            textDecoration = TextDecoration.LineThrough
                                        )
                                        Surface(color = RoyalGold, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = "-$discountPercent%",
                                                color = OnGold,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (product.wholesalePriceNgn > 0L) {
                                        Surface(color = GoldContainer, shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f))) {
                                            Text(
                                                text = "Wholesale: ${formatNgn(product.wholesalePriceNgn)}",
                                                color = ChampagneGold,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (productReviews.isEmpty()) "New" else String.format("%.1f", avgRating),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Text(
                                    text = "${productReviews.size} reviews",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 22.sp
                        )

                        if (product.variantLabel.isNotBlank()) {
                            Surface(color = ElevatedNavy, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "Variant: ${product.variantLabel}",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2: Guarantees Strip (1688 Commitment / Protection Row)
            item {
                Surface(color = SurfaceNavy, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        GuaranteeChip(Icons.Outlined.LocalShipping, if (isHausa) "Isarwa da sauri" else "Fast Dispatch")
                        GuaranteeChip(Icons.Outlined.Shield, if (isHausa) "Tracking ID" else "Ref. Protection")
                        GuaranteeChip(Icons.Outlined.VerifiedUser, if (isSellerVerified) (if (isHausa) "An Tantance" else "Verified Shop") else "Direct Chat")
                    }
                }
            }

            // 3: 1688 Product Attributes / Specifications Table
            item {
                Surface(color = SurfaceNavy, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isHausa) "Bayanan Kaya (Attributes)" else "Product Attributes",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        SpecRow(if (isHausa) "Rukuni" else "Category", product.parsedCategory.display(language))
                        SpecRow("SKU", product.sku.ifBlank { "-" })
                        if (product.variantLabel.isNotBlank()) SpecRow(if (isHausa) "Siffa / Girma" else "Variant / Size", product.variantLabel)
                        SpecRow(
                            if (isHausa) "Adadi a Shago" else "Available Stock",
                            "${product.stockQty} units",
                            valueColor = when {
                                product.isOutOfStock -> ErrorCrimson
                                product.isLowStock -> WarningAmber
                                else -> SuccessEmerald
                            }
                        )
                        SpecRow(if (isHausa) "Farashin Saye Daya" else "Retail Price", formatNgn(product.effectivePriceNgn), ChampagneGold)
                        if (product.wholesalePriceNgn > 0L) {
                            SpecRow(if (isHausa) "Farashin Jumla" else "Wholesale Tier", formatNgn(product.wholesalePriceNgn), ChampagneGold)
                        }
                        SpecRow(if (isHausa) "Mai Siyarwa" else "Seller / Shop", sellerName)
                    }
                }
            }

            // 4: Product Reviews Section (Real Firestore reviews + Write Review)
            item {
                Surface(color = SurfaceNavy, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (isHausa) "Sharhin Masu Saye (${productReviews.size})" else "Product Reviews (${productReviews.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (productReviews.isNotEmpty()) {
                                    Text(
                                        text = "${String.format("%.1f", avgRating)} / 5.0 average rating",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showReviewDialog = true },
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                                modifier = Modifier.height(48.dp).testTag("write_review_button")
                            ) {
                                Icon(Icons.Outlined.RateReview, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isHausa) "Rubuta Sharhi" else "Write Review", color = ChampagneGold, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (productReviews.isEmpty()) {
                            Text(
                                text = if (isHausa) "Ba a rubuta sharhi tukunna. Kasance na farko!" else "No reviews yet. Be the first buyer to rate this product!",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        } else {
                            productReviews.take(5).forEach { rev ->
                                val revBadge = verifiedBadges[rev.buyerUid]
                                Surface(
                                    color = ElevatedNavy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(rev.buyerName, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                                if (revBadge != null) VerifiedBlueBadge(isCompany = revBadge.isCompany, size = 13.dp)
                                            }
                                            Text(formatTimestamp(rev.createdAt), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            repeat(5) { idx ->
                                                Icon(
                                                    imageVector = if (idx < rev.rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                                    contentDescription = null,
                                                    tint = if (idx < rev.rating) RoyalGold else TextSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5: 1688 "Super Factory" / Company Store Card + Store Picks
            item {
                Surface(color = SurfaceNavy, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSellerVerified) VerifiedBlueContainer else GoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = sellerName.take(1).uppercase().ifBlank { "S" },
                                    color = if (isSellerVerified) VerifiedBlue else ChampagneGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = sellerName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isSellerVerified) VerifiedBlueBadge(isCompany = isCompanyBadge, size = 16.dp)
                                }
                                Text(
                                    text = buildString {
                                        if (isSellerVerified) append(if (isCompanyBadge) "Verified Company • " else "KYC Verified • ")
                                        append("${storeProducts.size + 1} products")
                                        if (seller?.categoryFocus?.isNotBlank() == true) append(" • ${seller.categoryFocus}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSellerVerified) VerifiedBlue else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onVisitStore(sellerUid, sellerName) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldContainer, contentColor = ChampagneGold),
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                                modifier = Modifier.height(48.dp).testTag("visit_store_button")
                            ) {
                                Text(if (isHausa) "Ziyarci Shago" else "Visit Store", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        if (storeProducts.isNotEmpty()) {
                            Text(
                                text = if (isHausa) "Sauran Kayayyakin Wannan Shagon" else "Store Picks",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampagneGold,
                                fontWeight = FontWeight.SemiBold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(storeProducts.take(8), key = { it.id }) { sp ->
                                    val m = remember(sp.primaryImage) { ProductMediaHelper.resolveImageModel(sp.primaryImage) }
                                    Surface(
                                        color = ElevatedNavy,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, BorderNavy),
                                        modifier = Modifier
                                            .width(116.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectProduct(sp) }
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().height(100.dp).background(VoidNavy),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (m != null) {
                                                    AsyncImage(model = m, contentDescription = sp.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(Icons.Outlined.Storefront, contentDescription = null, tint = ChampagneGold.copy(alpha = 0.4f))
                                                }
                                            }
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text(sp.name, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(formatNgn(sp.effectivePriceNgn), style = MaterialTheme.typography.labelSmall, color = ChampagneGold, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6: 1688 Full Details Section (Description + Transfer Notice + Full-Width Photos Stack)
            item {
                Surface(color = SurfaceNavy, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (isHausa) "Cikakken Bayanin Kaya (Details)" else "Product Details",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        if (product.description.isNotBlank()) {
                            Text(
                                text = product.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                lineHeight = 22.sp
                            )
                        }
                        Surface(
                            color = GoldContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isHausa) {
                                    "Idan ka zabi biya ta Transfer, za ka ga lambar bankin $sellerName tare da Tracking ID da za ka saka a cikin Reference don tabbacin biya."
                                } else {
                                    "Paying by Bank Transfer displays $sellerName's bank details along with a unique Tracking ID to include in your transfer Reference."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        images.forEachIndexed { idx, img ->
                            val m = remember(img) { ProductMediaHelper.resolveImageModel(img) }
                            if (m != null) {
                                AsyncImage(
                                    model = m,
                                    contentDescription = "${product.name} detail image ${idx + 1}",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                    }
                }
            }

            // 7: Similar / Recommended 2-Column Grid
            if (similarProducts.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isHausa) "Wasu Kaya Masu Kama da Wannan" else "Similar & Recommended",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        similarProducts.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { sim ->
                                    val simBadge = verifiedBadges[sim.sellerUid]
                                    val m = remember(sim.primaryImage) { ProductMediaHelper.resolveImageModel(sim.primaryImage) }
                                    Surface(
                                        color = SurfaceNavy,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, BorderNavy),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectProduct(sim) }
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(ElevatedNavy),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (m != null) {
                                                    AsyncImage(model = m, contentDescription = sim.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(Icons.Outlined.Storefront, contentDescription = null, tint = ChampagneGold.copy(alpha = 0.4f))
                                                }
                                            }
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(sim.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(sim.sellerName, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                                    if (sim.sellerUid == "BAQEER" || simBadge != null) {
                                                        VerifiedBlueBadge(isCompany = sim.sellerUid == "BAQEER" || simBadge?.isCompany == true, size = 12.dp)
                                                    }
                                                }
                                                Text(formatNgn(sim.effectivePriceNgn), style = MaterialTheme.typography.titleSmall, color = ChampagneGold, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }

        // 1688 Signature Sticky Bottom Action Bar: Store | Chat | Add to Cart | Order Now
        Surface(
            color = SurfaceNavy,
            border = BorderStroke(1.dp, BorderNavy),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BottomQuickIcon(
                    icon = Icons.Outlined.Storefront,
                    label = if (isHausa) "Shago" else "Store",
                    onClick = { onVisitStore(sellerUid, sellerName) },
                    modifier = Modifier.testTag("detail_bar_store")
                )
                BottomQuickIcon(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    label = "Chat",
                    onClick = { onChatSeller(product) },
                    modifier = Modifier.testTag("detail_bar_chat")
                )
                OutlinedButton(
                    onClick = { onAddToCart(product) },
                    enabled = !product.isOutOfStock,
                    border = BorderStroke(1.dp, RoyalGold),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("detail_add_to_cart_button")
                ) {
                    Text(
                        text = if (isHausa) "Sa a Kwando" else "Add to cart",
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = { onOrderNow(product) },
                    enabled = !product.isOutOfStock,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("detail_order_now_button")
                ) {
                    Text(
                        text = if (product.isOutOfStock) (if (isHausa) "Ya Kare" else "Out of Stock") else (if (isHausa) "Siyi Yanzu" else "Order now"),
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    if (showVideoDialog && hasVideo) {
        ProductVideoPlayerDialog(
            title = product.name,
            videoUrl = product.videoUrl,
            onDismiss = { showVideoDialog = false }
        )
    }

    if (showReviewDialog) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            containerColor = SurfaceNavy,
            title = { Text(if (isHausa) "Rubuta Sharhin Kaya" else "Write a Review", color = ChampagneGold, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) RoyalGold else TextSecondary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it.take(500) },
                        label = { Text(if (isHausa) "Me kake cewa game da wannan kayan?" else "Share your experience with this product") },
                        minLines = 3,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalGold,
                            unfocusedBorderColor = BorderNavy,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("review_comment_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReview(product, rating, comment)
                        showReviewDialog = false
                    },
                    enabled = comment.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                    modifier = Modifier.testTag("submit_review_button")
                ) {
                    Text(if (isHausa) "Aika" else "Submit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun GuaranteeChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(15.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
    }
}

@Composable
private fun SpecRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = TextPrimary) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(0.45f))
            Text(value, style = MaterialTheme.typography.bodySmall, color = valueColor, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.55f))
        }
        HorizontalDivider(color = BorderNavy.copy(alpha = 0.5f))
    }
}

@Composable
private fun BottomQuickIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Icon(icon, contentDescription = label, tint = ChampagneGold, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
    }
}
