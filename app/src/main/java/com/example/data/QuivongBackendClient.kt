package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class VirtualAccountResponse(
    val bankName: String,
    val accountNumber: String,
    val accountName: String,
    val reference: String
)

data class VtuVendResponse(
    val success: Boolean,
    val reference: String,
    val message: String
)

data class DeliveredVoucherItem(
    val id: String,
    val code: String,
    val planName: String,
    val durationHours: Long
)

data class VoucherPurchaseResponse(
    val requestId: String,
    val totalPriceNgn: Long,
    val balanceAfterNgn: Long,
    val vouchers: List<DeliveredVoucherItem>,
    val message: String
)

/**
 * Secure HTTPS client for the merchant's backend proxy (which holds QUIVONG_SECRET_KEY
 * and VTU provider credentials strictly server-side and verifies X-quivong-Signature webhooks).
 */
object QuivongBackendClient {

    private fun baseUrl(): String {
        val raw = runCatching { BuildConfig.PAYMENTS_BACKEND_URL }.getOrDefault("").trim().trimEnd('/')
        return if (raw.startsWith("https://", ignoreCase = true)) raw else ""
    }

    fun isConfigured(): Boolean = baseUrl().isNotEmpty()

    suspend fun requestVirtualAccount(
        firebaseIdToken: String,
        email: String,
        displayName: String,
        phone: String
    ): Result<VirtualAccountResponse> = withContext(Dispatchers.IO) {
        val base = baseUrl()
        if (base.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Payments backend URL is not configured yet.")
            )
        }
        val payload = JSONObject().apply {
            put("email", email)
            put("name", displayName)
            put("phone", phone)
            put("provider", "quivong")
        }
        postJson("$base/wallet/virtual-account", firebaseIdToken, payload).mapCatching { json ->
            val data = json.optJSONObject("data") ?: json
            val bank = data.optString("bankName").ifBlank { data.optString("bank_name") }
            val number = data.optString("accountNumber").ifBlank { data.optString("account_number") }
            val name = data.optString("accountName").ifBlank { data.optString("account_name") }
            val ref = data.optString("reference").ifBlank { data.optString("va_reference") }
            require(number.length in 8..20 && bank.isNotBlank()) {
                json.optString("message").ifBlank { "Backend did not return a valid virtual account." }
            }
            VirtualAccountResponse(
                bankName = bank.take(80),
                accountNumber = number.take(20),
                accountName = name.ifBlank { displayName }.take(120),
                reference = ref.ifBlank { "QV_$number" }.take(128)
            )
        }
    }

    suspend fun vendData(
        firebaseIdToken: String,
        orderId: String,
        network: String,
        phoneNumber: String,
        bundleId: String,
        amountNgn: Long
    ): Result<VtuVendResponse> = withContext(Dispatchers.IO) {
        val base = baseUrl()
        if (base.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Live VTU backend is not configured yet.")
            )
        }
        val payload = JSONObject().apply {
            put("orderId", orderId)
            put("network", network)
            put("phoneNumber", phoneNumber)
            put("bundleId", bundleId)
            put("amountNgn", amountNgn)
        }
        postJson("$base/vtu/data", firebaseIdToken, payload).mapCatching { json ->
            parseVendResponse(json)
        }
    }

    suspend fun vendAirtime(
        firebaseIdToken: String,
        orderId: String,
        network: String,
        phoneNumber: String,
        amountNgn: Long
    ): Result<VtuVendResponse> = withContext(Dispatchers.IO) {
        val base = baseUrl()
        if (base.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Live VTU backend is not configured yet.")
            )
        }
        val payload = JSONObject().apply {
            put("orderId", orderId)
            put("network", network)
            put("phoneNumber", phoneNumber)
            put("amountNgn", amountNgn)
        }
        postJson("$base/vtu/airtime", firebaseIdToken, payload).mapCatching { json ->
            parseVendResponse(json)
        }
    }

    suspend fun purchaseVoucherWithWallet(
        firebaseIdToken: String,
        planId: String,
        quantity: Int
    ): Result<VoucherPurchaseResponse> = withContext(Dispatchers.IO) {
        val base = baseUrl()
        if (base.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Live payments backend is not configured yet.")
            )
        }
        val payload = JSONObject().apply {
            put("planId", planId)
            put("quantity", quantity)
        }
        postJson("$base/vouchers/purchase", firebaseIdToken, payload).mapCatching { json ->
            val arr = json.optJSONArray("vouchers")
            val delivered = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val code = obj.optString("code")
                        if (code.isNotBlank()) {
                            add(
                                DeliveredVoucherItem(
                                    id = obj.optString("id"),
                                    code = code,
                                    planName = obj.optString("planName"),
                                    durationHours = obj.optLong("durationHours", 24L)
                                )
                            )
                        }
                    }
                }
            }
            VoucherPurchaseResponse(
                requestId = json.optString("requestId"),
                totalPriceNgn = json.optLong("totalPriceNgn", 0L),
                balanceAfterNgn = json.optLong("balanceAfterNgn", 0L),
                vouchers = delivered,
                message = json.optString("message").ifBlank { "${delivered.size} voucher(s) delivered instantly!" }
            )
        }
    }

    private fun parseVendResponse(json: JSONObject): VtuVendResponse {
        val data = json.optJSONObject("data") ?: json
        val success = json.optBoolean("success", true) && !json.optString("status").equals("failed", ignoreCase = true)
        val ref = data.optString("reference").ifBlank { json.optString("reference") }
        val message = json.optString("message").ifBlank { if (success) "Delivered successfully." else "Vending failed." }
        return VtuVendResponse(success = success, reference = ref.take(128), message = message.take(240))
    }

    private fun postJson(urlStr: String, idToken: String, body: JSONObject): Result<JSONObject> {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlStr)
            require(url.protocol.equals("https", ignoreCase = true)) {
                "Only HTTPS backend URLs are permitted for payment requests."
            }
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 25_000
                doOutput = true
                instanceFollowRedirects = false
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $idToken")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).readText()
            }.orEmpty()
            val json = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
            if (code in 200..299) {
                Result.success(json)
            } else {
                val msg = json.optString("message")
                    .ifBlank { json.optString("error") }
                    .ifBlank { "Payment server returned HTTP $code." }
                Result.failure(IllegalStateException(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }
}
