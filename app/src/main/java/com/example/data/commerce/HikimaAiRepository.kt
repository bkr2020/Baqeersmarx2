package com.example.data.commerce

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "HikimaAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class HikimaChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

class HikimaAiRepository {

    private val systemInstructionContent: Content = content {
        text(
            "You are HIKIMA AI, the official executive business and commerce assistant for " +
                "BAQEER SMARTX LIMITED (SmartX Market • Kasuwa) in Nigeria. " +
                "All monetary figures use Nigerian Naira (NGN / ₦) and China imports use RMB (¥). " +
                "Respond clearly, accurately, and practically in the same language the user writes " +
                "(Hausa or English). Use the live store snapshot provided in each prompt when " +
                "answering about stock, orders, revenue, profits, expenses, debts, or China imports. " +
                "Never invent sales numbers or products that are not in the provided snapshot; " +
                "if data is empty, say so clearly and suggest practical next steps. " +
                "Keep answers well-structured and concise for mobile reading."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemInstructionContent
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamReply(
        history: List<HikimaChatMessage>,
        userMessage: String,
        storeContext: String,
        onPartialText: (String) -> Unit
    ): String {
        val sdkHistory = history
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(16)
            .map { msg ->
                content(if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val enrichedPrompt = buildString {
            if (storeContext.isNotBlank()) {
                append("[LIVE STORE SNAPSHOT]\n")
                append(storeContext)
                append("\n\n[USER QUESTION]\n")
            }
            append(userMessage.trim())
        }

        val fullText = runWithFallback { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("HIKIMA AI returned an empty response. Please try again.")
        }
        return fullText
    }
}

fun buildHikimaStoreContext(
    isAdmin: Boolean,
    language: ShopLanguage,
    products: List<ShopProduct>,
    orders: List<ShopOrder>,
    expenses: List<ShopExpense>,
    debts: List<ShopDebt>,
    sellers: List<ShopSeller>,
    imports: List<ChinaImportShipment>
): String = buildString {
    appendLine("Preferred UI Language: ${language.label}")
    appendLine("User Role: ${if (isAdmin) "Admin / Owner" else "Customer / Agent"}")
    appendLine("Total Catalog Products: ${products.size}")

    val inStock = products.filter { !it.isOutOfStock }
    appendLine("In-Stock Products: ${inStock.size}")
    if (products.isNotEmpty()) {
        appendLine("Sample Products (up to 12):")
        products.take(12).forEach { p ->
            appendLine(
                "- ${p.name} | Cat: ${p.parsedCategory.label} | Price: ${formatNgn(p.effectivePriceNgn)} | Stock: ${p.stockQty}"
            )
        }
    }

    if (isAdmin) {
        val lowStock = products.filter { it.isLowStock || it.isOutOfStock }
        val totalRevenue = orders.sumOf { it.totalNgn }
        val grossProfit = orders.sumOf { it.grossProfitNgn }
        val totalExpenses = expenses.sumOf { it.amountNgn }
        val openDebts = debts.sumOf { it.remainingNgn }
        val activeSellers = sellers.count { it.parsedStatus == SellerStatus.APPROVED }
        val pendingSellers = sellers.count { it.parsedStatus == SellerStatus.PENDING }

        appendLine("Low/Out-of-Stock SKUs: ${lowStock.size}")
        if (lowStock.isNotEmpty()) {
            appendLine("Urgent Restock: ${lowStock.take(8).joinToString { "${it.name} (${it.stockQty})" }}")
        }
        appendLine("Total Orders: ${orders.size}")
        appendLine("Total Revenue: ${formatNgn(totalRevenue)}")
        appendLine("Gross Profit: ${formatNgn(grossProfit)}")
        appendLine("Total Expenses: ${formatNgn(totalExpenses)}")
        appendLine("Net Profit: ${formatNgn(grossProfit - totalExpenses)}")
        appendLine("Outstanding Debts: ${formatNgn(openDebts)} across ${debts.count { it.remainingNgn > 0L }} record(s)")
        appendLine("Sellers: $activeSellers approved, $pendingSellers pending")
        appendLine("China Import Shipments: ${imports.size}")
        if (imports.isNotEmpty()) {
            imports.take(5).forEach { imp ->
                appendLine(
                    "- ${imp.productName} (${imp.quantity} units, ${imp.shippingMode}) | " +
                        "Landed: ${formatNgn(imp.totalLandedCostNgn)} | Status: ${imp.parsedStatus.label}"
                )
            }
        }
    } else {
        appendLine("Your Orders Count: ${orders.size}")
    }
}
