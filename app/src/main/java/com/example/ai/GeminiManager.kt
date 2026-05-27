package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.EmiPayment
import com.example.data.Loan
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiManager {
    private const val TAG = "GeminiManager"
    private const val MODEL = "gemini-3.5-flash"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val mediaType = "application/json".toMediaType()

    suspend fun getAiResponse(
        prompt: String,
        loansContext: List<Loan> = emptyList(),
        paymentsContext: List<EmiPayment> = emptyList()
    ): String = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // High fidelity rule-based offline smart chatbot response
            return@withContext getRuleBasedResponse(prompt, loansContext, paymentsContext)
        }

        try {
            // Build rich contextual background
            val contextString = StringBuilder()
            contextString.append("You are the AI assistant for NISHA ENTERPRISES, a premium electronics EMI & loan management service in India.\n")
            contextString.append("Support Hindi, English, and Hinglish dynamically.\n")
            if (loansContext.isNotEmpty()) {
                contextString.append("Active Loans Context:\n")
                loansContext.forEach { loan ->
                    contextString.append("- Product: ${loan.productName}, price: INR ${loan.price}, Status: ${loan.status}, Tenure: ${loan.tenureMonths}m\n")
                }
            }
            if (paymentsContext.isNotEmpty()) {
                contextString.append("EMI Payments list:\n")
                paymentsContext.forEach { payment ->
                    contextString.append("- Loan ID: ${payment.loanId}, installment: ${payment.installmentNo}, Amount: INR ${payment.amount}, Status: ${payment.status}, Overdue/Bounced? ${payment.status == "Bounce" || payment.status == "Overdue"}\n")
                }
            }
            contextString.append("\nUser asks: $prompt")

            // Prepare JSON manually to avoid strict serialization mismatch
            val contentObj = JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", contextString.toString())
                    })
                })
            }
            val requestBodyJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(contentObj)
                })
            }

            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$apiKey")
                .post(requestBodyJson.toString().toRequestBody(mediaType))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val bodyString = response.body?.string()
                if (bodyString != null) {
                    val rootJson = JSONObject(bodyString)
                    val candidates = rootJson.optJSONArray("candidates")
                    if (candidates != null && candidates.length() > 0) {
                        val content = candidates.getJSONObject(0).optJSONObject("content")
                        val parts = content?.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            return@withContext parts.getJSONObject(0).optString("text")
                        }
                    }
                }
            }
            Log.e(TAG, "Gemini API failed with response code: ${response.code}")
            return@withContext getRuleBasedResponse(prompt, loansContext, paymentsContext)
        } catch (e: Exception) {
            Log.e(TAG, "Exception calling Gemini API: ${e.message}", e)
            return@withContext getRuleBasedResponse(prompt, loansContext, paymentsContext)
        }
    }

    private fun getRuleBasedResponse(
        prompt: String,
        loansContext: List<Loan>,
        paymentsContext: List<EmiPayment>
    ): String {
        val query = prompt.lowercase()

        // Gather relevant data
        val upcomingPayments = paymentsContext.filter { it.status == "Upcoming" || it.status == "Pending" }
        val bouncedPayments = paymentsContext.filter { it.status == "Bounce" || it.status == "Overdue" }
        val nextDue = upcomingPayments.minByOrNull { it.dueDate }
        val nextDueLoan = nextDue?.let { p -> loansContext.firstOrNull { it.id == p.loanId } }

        return when {
            query.contains("upcoming") || query.contains("next") || query.contains("due") || query.contains("kab h") || query.contains("tarikh") -> {
                if (nextDue != null && nextDueLoan != null) {
                    "📅 **Upcoming EMI Details:**\n" +
                            "- **Item:** ${nextDueLoan.productName}\n" +
                            "- **Amount:** ₹${String.format("%.2f", nextDue.amount)}\n" +
                            "- **Due Date:** ${java.text.SimpleDateFormat("dd-MMM-yyyy", java.util.Locale.getDefault()).format(java.util.Date(nextDue.dueDate))}\n\n" +
                            "💡 *Hinglish:* Aapka agla EMI ₹${String.format("%.2f", nextDue.amount)} date ${java.text.SimpleDateFormat("dd-MMM", java.util.Locale.getDefault()).format(java.util.Date(nextDue.dueDate))} ko due hai. Please make sure account me balance maintain rahe!\n" +
                            "💡 *Hindi:* आपका अगला ईएमआई ₹${String.format("%.2f", nextDue.amount)} दिनांक ${java.text.SimpleDateFormat("dd-MMM", java.util.Locale.getDefault()).format(java.util.Date(nextDue.dueDate))} को देय है।"
                } else {
                    "You have no upcoming EMIs due! Great job keeping your accounts clean. 🎉"
                }
            }
            query.contains("pending") || query.contains("bounced") || query.contains("overdue") || query.contains("outstanding") -> {
                if (bouncedPayments.isNotEmpty()) {
                    val totalBounced = bouncedPayments.sumOf { it.amount }
                    val items = bouncedPayments.mapNotNull { p -> loansContext.firstOrNull { it.id == p.loanId }?.productName }.distinct()
                    "🚨 **Overdue / Bounce Alert:**\n" +
                            "- **Total Outstanding:** ₹${String.format("%.2f", totalBounced)}\n" +
                            "- **Bounced Installments:** ${bouncedPayments.size}\n" +
                            "- **Underlying Products:** ${items.joinToString(", ")}\n\n" +
                            "⚠️ *Hinglish:* Aapka ₹${String.format("%.2f", totalBounced)} EMI bounce ho chuka hai. Isse credit score low ho sakta hai! Please click 'Pay EMI Now' in dashboard immediately to avoid ₹250 penalty.\n" +
                            "⚠️ *Hindi:* आपका कुल ₹${String.format("%.2f", totalBounced)} ईएमआई बाउंस हो चूका है। कृपया पेनल्टी से बचने के लिए तुरंत भुगतान करें।"
                } else {
                    "No pending or bounced EMIs! All your installments are up to date! Your default risk score is extremely low."
                }
            }
            query.contains("interest") || query.contains("rate") || query.contains("charging") || query.contains("byaj") -> {
                "At **NISHA ENTERPRISES**, we offer premium competitive electronics funding:\n" +
                        "- **Interest Rates:** Starts from 9.99% to 14.99% per annum.\n" +
                        "- **Processing Fee:** Flat 1% to 2% max.\n" +
                        "- **0% EMI Offer:** Available on premium smartphones (Apple/Samsung) and laptops during festive seasons!\n\n" +
                        "Aap direct calculator card me check kar sakte hain details check karne ke liye."
            }
            query.contains("calculator") || query.contains("calculate") -> {
                "You can use our in-app **EMI Calculator**! Input your Product Price, Down Payment, Tenure, and Interest Rate. It dynamically computes:\n" +
                        "- Monthly EMI\n" +
                        "- Total Payable Amount\n" +
                        "- Interest Amount\n" +
                        "- Exact Amortization table."
            }
            query.contains("eligibility") || query.contains("score") || query.contains("check") -> {
                "Our **Loan Eligibility Checker** allows you to see if you can buy products on EMI. Based on your current 785 credit score, you have an **Outstanding Eligibility limit of ₹1,80,000** at NISHA ENTERPRISES!"
            }
            query.contains("refer") || query.contains("reward") || query.contains("cashback") -> {
                "Share NISHA ENTERPRISES with your friends! Each signup earns you **100 reward points** (₹100 value). You can use these reward points directly to cut down your next EMI payment!"
            }
            else -> {
                "Hello! Welcome to **NISHA ENTERPRISES Smart Assistant**. \n" +
                        "I can assist you with your loan accounts, tell upcoming EMIs, risk scoring, reward credits, or answers around EMI calculations. Try asking:\n" +
                        "- *'What is my upcoming EMI date?'*\n" +
                        "- *'Help me calculate a loan'*\n" +
                        "- *'Tell me about pending bounced payments'*"
            }
        }
    }
}
