package com.example.ui.commerce

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.commerce.ChinaImportShipment
import com.example.data.commerce.ShopDebt
import com.example.data.commerce.ShopExpense
import com.example.data.commerce.ShopLanguage
import com.example.data.commerce.ShopOrder
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.ShopSeller
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidNavy
import kotlin.math.roundToInt

/**
 * Compact circular draggable "Hikima AI" floating button visible across the entire app.
 * Users can drag it freely anywhere on screen so it never blocks controls, and tap it to
 * open the live Gemini-powered HIKIMA AI assistant modal.
 */
@Composable
fun FloatingHikimaAiOverlay(
    isAdmin: Boolean,
    language: ShopLanguage = ShopLanguage.HAUSA,
    products: List<ShopProduct> = emptyList(),
    orders: List<ShopOrder> = emptyList(),
    expenses: List<ShopExpense> = emptyList(),
    debts: List<ShopDebt> = emptyList(),
    sellers: List<ShopSeller> = emptyList(),
    imports: List<ChinaImportShipment> = emptyList()
) {
    val density = LocalDensity.current
    var showChatModal by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val buttonSizeDp = 64.dp
        val marginDp = 12.dp
        val bottomMarginDp = 92.dp
        val containerW = constraints.maxWidth.toFloat()
        val containerH = constraints.maxHeight.toFloat()
        val btnPx = with(density) { buttonSizeDp.toPx() }
        val marginPx = with(density) { marginDp.toPx() }
        val bottomMarginPx = with(density) { bottomMarginDp.toPx() }

        val maxX = (containerW - btnPx - marginPx).coerceAtLeast(marginPx)
        val maxY = (containerH - btnPx - bottomMarginPx).coerceAtLeast(marginPx)

        var offsetX by remember(containerW) { mutableFloatStateOf(maxX) }
        var offsetY by remember(containerH) { mutableFloatStateOf(maxY) }

        val clampedX = offsetX.coerceIn(marginPx, maxX.coerceAtLeast(marginPx))
        val clampedY = offsetY.coerceIn(marginPx, (containerH - btnPx - marginPx).coerceAtLeast(marginPx))

        Surface(
            shape = CircleShape,
            color = VoidNavy,
            border = BorderStroke(2.dp, RoyalGold),
            modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .size(buttonSizeDp)
                .shadow(elevation = 10.dp, shape = CircleShape)
                .pointerInput(containerW, containerH) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val upperY = (containerH - btnPx - marginPx).coerceAtLeast(marginPx)
                        offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, maxX.coerceAtLeast(marginPx))
                        offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, upperY)
                    }
                }
                .clickable { showChatModal = true }
                .testTag("floating_hikima_ai_button")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(listOf(RoyalGold, ChampagneGold))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "Open Hikima AI Assistant",
                        tint = OnGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Hikima AI",
                        color = OnGold,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }

    if (showChatModal) {
        Dialog(
            onDismissRequest = { showChatModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = VoidNavy,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .padding(top = 24.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceNavy)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HIKIMA AI • SmartX",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { showChatModal = false },
                            modifier = Modifier.testTag("close_floating_hikima_ai")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close Hikima AI", tint = TextPrimary)
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        HikimaAiScreen(
                            isAdmin = isAdmin,
                            language = language,
                            products = products,
                            orders = orders,
                            expenses = expenses,
                            debts = debts,
                            sellers = sellers,
                            imports = imports
                        )
                    }
                }
            }
        }
    }
}
