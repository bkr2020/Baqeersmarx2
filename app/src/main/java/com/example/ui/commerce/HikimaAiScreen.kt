package com.example.ui.commerce

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.commerce.ChinaImportShipment
import com.example.data.commerce.HikimaAiRepository
import com.example.data.commerce.HikimaChatMessage
import com.example.data.commerce.ShopDebt
import com.example.data.commerce.ShopExpense
import com.example.data.commerce.ShopLanguage
import com.example.data.commerce.ShopOrder
import com.example.data.commerce.ShopProduct
import com.example.data.commerce.ShopSeller
import com.example.data.commerce.buildHikimaStoreContext
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

private const val TAG = "HikimaAiScreen"

@Composable
fun HikimaAiScreen(
    isAdmin: Boolean,
    language: ShopLanguage,
    products: List<ShopProduct>,
    orders: List<ShopOrder>,
    expenses: List<ShopExpense>,
    debts: List<ShopDebt>,
    sellers: List<ShopSeller>,
    imports: List<ChinaImportShipment>
) {
    val repo = remember { HikimaAiRepository() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val messages = remember { mutableStateListOf<HikimaChatMessage>() }
    var inputText by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val quickPrompts = remember(isAdmin, language) {
        if (isAdmin) {
            if (language == ShopLanguage.HAUSA) {
                listOf(
                    "Takaita min ciniki da ribar shago",
                    "Wadanne kaya ne suka kusa karewa?",
                    "Rubuta tallan samfuri mai jan hankali",
                    "Shawarwari kan odar China da farashi"
                )
            } else {
                listOf(
                    "Summarize revenue, profit & debts",
                    "Which products need urgent restock?",
                    "Write a luxury product description",
                    "Advise on China import pricing"
                )
            }
        } else {
            if (language == ShopLanguage.HAUSA) {
                listOf(
                    "Wadanne kaya kuke da su yanzu?",
                    "Ka ba ni shawarar kyautar kamshi",
                    "Ta yaya zan yi oda a SmartX Market?"
                )
            } else {
                listOf(
                    "What products are in stock now?",
                    "Suggest a luxury gift under ₦25,000",
                    "How do I place an order?"
                )
            }
        }
    }

    val sendPrompt: (String) -> Unit = { raw ->
        val question = raw.trim()
        if (question.isNotEmpty() && !isGenerating) {
            errorMessage = null
            inputText = ""
            val historySnapshot = messages.toList()
            val userMsg = HikimaChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = true,
                text = question
            )
            val assistantId = UUID.randomUUID().toString()
            messages.add(userMsg)
            messages.add(
                HikimaChatMessage(
                    id = assistantId,
                    isUser = false,
                    text = "",
                    isStreaming = true
                )
            )
            isGenerating = true

            val storeContext = buildHikimaStoreContext(
                isAdmin = isAdmin,
                language = language,
                products = products,
                orders = orders,
                expenses = expenses,
                debts = debts,
                sellers = sellers,
                imports = imports
            )

            scope.launch {
                try {
                    val finalReply = repo.streamReply(
                        history = historySnapshot,
                        userMessage = question,
                        storeContext = storeContext,
                        onPartialText = { partial ->
                            val idx = messages.indexOfFirst { it.id == assistantId }
                            if (idx >= 0) {
                                messages[idx] = messages[idx].copy(text = partial, isStreaming = true)
                            }
                        }
                    )
                    val idx = messages.indexOfFirst { it.id == assistantId }
                    if (idx >= 0) {
                        messages[idx] = messages[idx].copy(text = finalReply, isStreaming = false)
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.e(TAG, "HIKIMA AI request timed out", e)
                    messages.removeAll { it.id == assistantId }
                    errorMessage = if (language == ShopLanguage.HAUSA) {
                        "Amsa ta dauki lokaci mai tsawo. Da fatan za a sake gwadawa."
                    } else {
                        "HIKIMA AI timed out. Please try again."
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "HIKIMA AI generation failed", e)
                    messages.removeAll { it.id == assistantId }
                    errorMessage = e.localizedMessage ?: "Unable to reach HIKIMA AI right now."
                } finally {
                    isGenerating = false
                }
            }
        }
    }

    val lastTextLen = messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(messages.size, lastTextLen / 40) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .imePadding()
    ) {
        // Header Card
        Surface(
            color = SurfaceNavy,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(GoldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HIKIMA AI",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    StatusPill("FAST • GEMINI", SuccessEmerald, SuccessContainer)
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            if (!isGenerating) {
                                messages.clear()
                                errorMessage = null
                            }
                        },
                        enabled = !isGenerating,
                        modifier = Modifier.testTag("hikima_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Clear conversation",
                            tint = TextSecondary
                        )
                    }
                }
            }
        }

        // Chat Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    VaultCard(highlightGold = true) {
                        Text(
                            text = if (language == ShopLanguage.HAUSA)
                                "Barka da zuwa HIKIMA AI!"
                            else
                                "Welcome to HIKIMA AI",
                            style = MaterialTheme.typography.titleLarge,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (language == ShopLanguage.HAUSA)
                                "Tambaye ni duk abin da ya shafi ciniki, riba, bashi, kayan da suka kare, ko rubuta tallan samfuri da Hausa ko Turanci."
                            else
                                "Ask about live sales, profit margins, restock alerts, debt tracking, China import pricing, or Hausa & English product copy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.isUser) GoldContainer else SurfaceNavy,
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (msg.isUser) 16.dp else 4.dp,
                            bottomEnd = if (msg.isUser) 4.dp else 16.dp
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (msg.isUser) RoyalGold.copy(alpha = 0.55f) else BorderNavy
                        ),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            if (msg.isStreaming && msg.text.isEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = ChampagneGold,
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = if (language == ShopLanguage.HAUSA) "Ana tunani..." else "Thinking...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChampagneGold
                                    )
                                }
                            } else {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isUser) TextPrimary else TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            errorMessage?.let { err ->
                item {
                    Surface(
                        color = ErrorContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = ErrorCrimson,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Quick Prompt Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                AssistChip(
                    onClick = { sendPrompt(prompt) },
                    enabled = !isGenerating,
                    label = { Text(prompt, maxLines = 1) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = ElevatedNavy,
                        labelColor = ChampagneGold
                    ),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.3f)),
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        // Input Composer
        Surface(
            color = SurfaceNavy,
            border = BorderStroke(1.dp, BorderNavy),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it.take(1000) },
                    placeholder = {
                        Text(
                            text = if (language == ShopLanguage.HAUSA)
                                "Tambayi HIKIMA AI..."
                            else
                                "Ask HIKIMA AI...",
                            color = TextSecondary
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    enabled = !isGenerating,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendPrompt(inputText) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = BorderNavy,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = RoyalGold
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hikima_input_field")
                )
                FilledIconButton(
                    onClick = { sendPrompt(inputText) },
                    enabled = !isGenerating && inputText.isNotBlank(),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = RoyalGold,
                        contentColor = OnGold,
                        disabledContainerColor = ElevatedNavy,
                        disabledContentColor = TextSecondary
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hikima_send_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ChampagneGold,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Send message"
                        )
                    }
                }
            }
        }
    }
}
