package com.example.data

import com.example.model.Ghazal
import com.example.model.IntentionTopic
import com.example.util.PersianNumbers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface OptionalAiResult {
    data class Success(val text: String) : OptionalAiResult
    data class Error(val persianMessage: String) : OptionalAiResult
}

/**
 * Optional Gemini REST API client that ONLY runs when:
 * 1) the user explicitly entered their own API key in local settings, AND
 * 2) the device has active internet connectivity, AND
 * 3) the user explicitly requests a fresh online interpretation.
 *
 * The application never depends on this service for its core offline experience.
 */
class OptionalGeminiService {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val modelCandidates = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-flash-lite",
    )

    suspend fun generateFreshInterpretation(
        apiKey: String,
        ghazal: Ghazal,
        selectedTopic: IntentionTopic?,
        customIntention: String,
    ): OptionalAiResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext OptionalAiResult.Error("کلید API وارد نشده است.")
        }

        val prompt = buildPersianPrompt(ghazal, selectedTopic, customIntention)
        var lastError = "پاسخی از سرویس دریافت نشد."

        for (modelName in modelCandidates) {
            val result = callGeminiModel(cleanKey, modelName, prompt)
            when (result) {
                is OptionalAiResult.Success -> return@withContext result
                is OptionalAiResult.Error -> {
                    lastError = result.persianMessage
                    // Do not retry another model on authentication/key errors
                    if (lastError.contains("کلید API")) {
                        return@withContext result
                    }
                }
            }
        }

        OptionalAiResult.Error(lastError)
    }

    private fun callGeminiModel(
        apiKey: String,
        modelName: String,
        prompt: String,
    ): OptionalAiResult {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent"

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put(
                            "parts",
                            JSONArray().put(
                                JSONObject().put("text", prompt),
                            ),
                        )
                    },
                ),
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.7)
                    put("maxOutputTokens", 1400)
                },
            )
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json; charset=utf-8")
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val codeFa = PersianNumbers.toPersian(response.code)
                    val friendly = when (response.code) {
                        400, 401, 403 -> "کلید API نامعتبر است یا دسترسی لازم را ندارد (کد $codeFa)."
                        429 -> "سقف درخواست رایگان Gemini موقتاً پر شده است. کمی بعد دوباره تلاش کنید."
                        in 500..599 -> "سرور Gemini موقتاً در دسترس نیست (کد $codeFa)."
                        else -> "خطا در برقراری ارتباط با سرویس (کد $codeFa)."
                    }
                    return OptionalAiResult.Error(friendly)
                }

                val root = JSONObject(rawBody)
                val candidates = root.optJSONArray("candidates")
                val firstCandidate = candidates?.optJSONObject(0)
                val content = firstCandidate?.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                val combined = buildString {
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            val t = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                            if (t.isNotBlank()) append(t)
                        }
                    }
                }.trim()

                if (combined.isBlank()) {
                    OptionalAiResult.Error("پاسخ خالی از سرویس دریافت شد.")
                } else {
                    OptionalAiResult.Success(combined)
                }
            }
        } catch (_: IOException) {
            OptionalAiResult.Error("اتصال اینترنت برقرار نشد یا زمان پاسخ به پایان رسید.")
        } catch (_: Exception) {
            OptionalAiResult.Error("خطای غیرمنتظره در پردازش پاسخ آنلاین.")
        }
    }

    private fun buildPersianPrompt(
        ghazal: Ghazal,
        selectedTopic: IntentionTopic?,
        customIntention: String,
    ): String {
        val poemText = ghazal.beyts.joinToString("\n") { "${it.first} / ${it.second}" }
        val intentionContext = buildString {
            if (selectedTopic != null) {
                append("موضوع نیت انتخاب‌شده: ${selectedTopic.persianTitle}\n")
            }
            if (customIntention.isNotBlank()) {
                append("نیت اختصاصی کاربر: ${customIntention.trim()}\n")
            }
            if (isEmpty()) {
                append("نیت کاربر: نیت عمومی قلبی برای گشایش و آرامش\n")
            }
        }

        return """
            تو یک ادب‌پژوه مهربان و مسلط به دیوان حافظ هستی. برای غزل زیر و بر اساس نیت کاربر، یک تعبیر تازه، دلگرم‌کننده، روان و فارسیِ معیار بنویس.
            
            غزل شماره ${ghazal.number} حافظ:
            $poemText
            
            $intentionContext
            
            ساختار پاسخ را دقیقاً به این شکل و بدون حاشیه‌گویی بنویس:
            ۱) یک پاراگراف آغازینِ معنایی کوتاه دربارهٔ امید، پایداری و گشایش این غزل در پیوند با نیت کاربر.
            ۲) سه نکتهٔ شماره‌دار (۱. ...، ۲. ...، ۳. ...) با ذکر یک بیت کوتاه مرتبط از همین غزل و پیام کاربردی آن برای نیت کاربر.
            ۳) «جمع‌بندی فال» شامل یک جملهٔ پیام اصلی و سه بولت کوتاه و کاربردی.
            ۴) یک پاراگراف کوتاه «برداشت شخصی» متناسب با نیت کاربر.
        """.trimIndent()
    }
}
