package com.example.ui.commerce

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.commerce.ProductMediaHelper
import com.example.data.commerce.ShopLanguage
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.ShopReview
import com.example.data.commerce.ShopSeller
import com.example.data.commerce.VerifiedBadge
import com.example.data.commerce.formatNgn
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VaultCard
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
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

@Composable
fun SellerStorefrontPage(
    sellerUid: String,
    sellerName: String,
    seller: ShopSeller?,
    products: List<ShopProduct>,
    reviews: List<ShopReview>,
    verifiedBadges: Map<String, VerifiedBadge>,
    language: ShopLanguage,
    onBack: () -> Unit,
    onChatShop: (String, String) -> Unit,
    onSelectProduct: (ShopProduct) -> Unit
) {
    BackHandler { onBack() }

    val isHausa = language == ShopLanguage.HAUSA
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Products, 1 = Company Info
    val shopProducts = remember(products, sellerUid) {
        products.filter { it.active && it.sellerUid == sellerUid }
    }
    val shopReviews = remember(reviews, sellerUid) {
        reviews.filter { it.sellerUid == sellerUid }
    }
    val avgRating = remember(shopReviews) {
        if (shopReviews.isEmpty()) 0.0 else shopReviews.map { it.rating }.average()
    }
    val badge = verifiedBadges[sellerUid]
    val isVerified = sellerUid == "BAQEER" || badge != null
    val isCompanyBadge = sellerUid == "BAQEER" || badge?.isCompany == true

    Column(modifier = Modifier.fillMaxSize().background(VoidNavy)) {
        // Storefront Header Banner (1688 Super Factory Style)
        Surface(
            color = SurfaceNavy,
            border = BorderStroke(1.dp, BorderNavy),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("store_page_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                    }
                    Text(
                        text = if (isHausa) "Shagon Kamfani" else "Storefront",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onChatShop(sellerUid, sellerName) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = OnGold),
                        modifier = Modifier.padding(end = 8.dp).height(48.dp).testTag("store_page_chat_button")
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Chat", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isVerified) VerifiedBlueContainer else GoldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = sellerName.take(1).uppercase().ifBlank { "S" },
                            color = if (isVerified) VerifiedBlue else ChampagneGold,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = sellerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isVerified) VerifiedBlueBadge(isCompany = isCompanyBadge, size = 18.dp)
                        }
                        Text(
                            text = if (isVerified) {
                                if (isCompanyBadge) "Verified Company • Official Store" else "KYC Verified Merchant"
                            } else {
                                seller?.categoryFocus?.ifBlank { "Marketplace Merchant" } ?: "Marketplace Merchant"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isVerified) VerifiedBlue else ChampagneGold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${shopProducts.size} items", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(13.dp))
                                Text(
                                    text = if (shopReviews.isEmpty()) "New" else "${String.format("%.1f", avgRating)} (${shopReviews.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text(if (isHausa) "Kayayyaki (${shopProducts.size})" else "Products (${shopProducts.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldContainer,
                            selectedLabelColor = ChampagneGold
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text(if (isHausa) "Bayanan Kamfani" else "Company Info") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VerifiedBlueContainer,
                            selectedLabelColor = VerifiedBlue
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedTab == 0) {
                if (shopProducts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (isHausa) "Babu Kaya a Shagon Nan" else "No Products Listed",
                            subtitle = "This store has not published active items yet.",
                            icon = Icons.Outlined.Storefront
                        )
                    }
                } else {
                    items(shopProducts.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { prod ->
                                val m = remember(prod.primaryImage) { ProductMediaHelper.resolveImageModel(prod.primaryImage) }
                                Surface(
                                    color = SurfaceNavy,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderNavy),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectProduct(prod) }
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(ElevatedNavy),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (m != null) {
                                                AsyncImage(model = m, contentDescription = prod.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            } else {
                                                Icon(Icons.Outlined.Storefront, contentDescription = null, tint = ChampagneGold.copy(alpha = 0.4f))
                                            }
                                        }
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(prod.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(formatNgn(prod.effectivePriceNgn), style = MaterialTheme.typography.titleSmall, color = ChampagneGold, fontWeight = FontWeight.Bold)
                                            if (prod.wholesalePriceNgn > 0L) {
                                                Text("Wholesale: ${formatNgn(prod.wholesalePriceNgn)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Public zero-PII Company / Factory Info card
                item {
                    VaultCard(highlightGold = isVerified) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = if (isVerified) VerifiedBlue else ChampagneGold)
                            Text(
                                text = if (isVerified) (if (isCompanyBadge) "Company KYC Verified" else "Merchant KYC Verified") else "Unverified Merchant",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isVerified) VerifiedBlue else TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isVerified) {
                                "Identity documents have been reviewed and approved by Baqeer SmartX Admin. Private CAC/ID records remain strictly confidential."
                            } else {
                                "This seller has not yet completed Blue Badge KYC verification. Chat the seller directly or use Tracking ID reference protection when transferring."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                item {
                    VaultCard {
                        Text(if (isHausa) "Bayanai" else "Business Overview", style = MaterialTheme.typography.titleSmall, color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("Store Name: $sellerName", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        if (seller?.categoryFocus?.isNotBlank() == true) {
                            Text("Specialty: ${seller.categoryFocus}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Text("Active Listings: ${shopProducts.size} items", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(
                            text = "Buyer Rating: ${if (shopReviews.isEmpty()) "New Store" else "${String.format("%.1f", avgRating)} / 5.0 (${shopReviews.size} reviews)"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGold
                        )
                    }
                }
                item {
                    VaultCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = SuccessEmerald)
                            Text(if (isHausa) "Hanyoyin Biya" else "Accepted Payment Methods", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        val hasDirectBank = sellerUid == "BAQEER" || seller?.hasBankAccount == true
                        Text(
                            text = if (hasDirectBank) {
                                "SmartX Wallet • Direct Bank Transfer (with mandatory Tracking ID reference) • Pay on Delivery"
                            } else {
                                "SmartX Wallet • Platform Bank Transfer (with Tracking ID reference) • Pay on Delivery"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}
