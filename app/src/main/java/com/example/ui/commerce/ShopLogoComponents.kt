package com.example.ui.commerce

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.commerce.ProductMediaHelper
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VerifiedBlueContainer
import kotlinx.coroutines.launch

/**
 * Reusable logo avatar for both individual marketplace shops and the official company store.
 * Falls back cleanly to a branded initial letter when no logo has been uploaded.
 */
@Composable
fun ShopLogoAvatar(
    logoUrl: String,
    fallbackName: String,
    size: Dp = 44.dp,
    isCircle: Boolean = false,
    isVerified: Boolean = false,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(cornerRadius)
    val model = remember(logoUrl) { ProductMediaHelper.resolveImageModel(logoUrl) }
    val bg = if (isVerified) VerifiedBlueContainer else GoldContainer
    val fg = if (isVerified) VerifiedBlue else ChampagneGold
    val borderColor = if (isVerified) VerifiedBlue.copy(alpha = 0.55f) else BorderNavy

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = "$fallbackName logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val fontSize = (size.value * 0.42f).coerceIn(10f, 24f).sp
            Text(
                text = fallbackName.trim().take(1).uppercase().ifBlank { "S" },
                color = fg,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                maxLines = 1
            )
        }
    }
}

/**
 * Zero-permission Android Photo Picker control for uploading, replacing, or removing a
 * Shop or Company logo.
 */
@Composable
fun ShopLogoPickerRow(
    title: String,
    subtitle: String,
    logoUrl: String,
    fallbackName: String,
    onLogoPicked: (String) -> Unit,
    onRemoveLogo: () -> Unit,
    testTagPrefix: String = "shop_logo"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isProcessing by remember { mutableStateOf(false) }
    var pickError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessing = true
                pickError = null
                val dataUrl = ProductMediaHelper.compressLogoToDataUrl(context, uri)
                isProcessing = false
                if (dataUrl != null) {
                    onLogoPicked(dataUrl)
                } else {
                    pickError = "Could not load selected image."
                }
            }
        }
    }

    Surface(
        color = GoldContainer.copy(alpha = 0.25f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ShopLogoAvatar(
                        logoUrl = logoUrl,
                        fallbackName = fallbackName,
                        size = 60.dp,
                        cornerRadius = 14.dp
                    )
                    if (isProcessing) {
                        CircularProgressIndicator(
                            color = RoyalGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isProcessing,
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${testTagPrefix}_pick_btn")
                ) {
                    Icon(
                        Icons.Outlined.AddPhotoAlternate,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (logoUrl.isNotBlank()) "Change Logo" else "Upload Logo",
                        color = ChampagneGold,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                if (logoUrl.isNotBlank()) {
                    TextButton(
                        onClick = {
                            pickError = null
                            onRemoveLogo()
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("${testTagPrefix}_remove_btn")
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove logo",
                            tint = ErrorCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", color = ErrorCrimson)
                    }
                }
            }
            pickError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelSmall, color = ErrorCrimson)
            }
        }
    }
}
