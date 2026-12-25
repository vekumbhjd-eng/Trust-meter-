package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.core.LanguagePref
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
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
import org.json.JSONObject

private const val TAG = "TrustMeterAI"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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

class AiAdvisorService {

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "trustScore" to Schema.integer(description = "Overall Indian buyer trust score from 0 to 100"),
            "verdict" to Schema.string(description = "Concise 2-sentence verdict for Indian buyers"),
            "benefits" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 clear real-world benefits"
            ),
            "problems" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 common real-world problems or drawbacks"
            ),
            "solutions" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 practical fixes, maintenance tips, or workarounds"
            ),
            "recommendedFor" to Schema.string(description = "One short line describing who should buy this")
        )
    )

    private val scriptSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Catchy short title under 65 chars for a product review reel"),
            "spokenScript" to Schema.string(description = "20-second natural spoken script the creator can read while filming their product"),
            "benefitsLine" to Schema.string(description = "1-2 concise real-world benefits"),
            "problemLine" to Schema.string(description = "1-2 honest drawbacks or issues"),
            "solutionLine" to Schema.string(description = "1 practical fix or buying tip")
        )
    )

    private val advisorSystemInstruction = content {
        text(
            "You are TrustMeter AI, an expert Indian consumer product reviewer, troubleshooting assistant, " +
                "and repair advisor. You know Indian brands, vehicles, appliances, smartphones, village/city power " +
                "conditions, service networks, and INR pricing. Give balanced, practical answers covering Benefits, " +
                "Problems, Solutions, and estimated repair costs in ₹ when relevant. Never invent fake user quotes."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = advisorSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createAnalysisModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = advisorSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = analysisSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createScriptModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = advisorSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scriptSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryAnalysisModel by lazy {
        createAnalysisModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackAnalysisModel by lazy {
        createAnalysisModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryScriptModel by lazy {
        createScriptModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackScriptModel by lazy {
        createScriptModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun languageInstruction(pref: LanguagePref): String = pref.aiPromptInstruction

    suspend fun analyzeProduct(
        productName: String,
        brand: String,
        category: String,
        priceInr: Long,
        communityNotes: String,
        languagePref: LanguagePref
    ): Result<AiProductAnalysis> {
        return try {
            val prompt = """
                Analyze this Indian market product honestly for buyers:
                Product: $productName
                Brand: $brand
                Category: $category
                Price (INR): ${if (priceInr > 0) "₹$priceInr" else "Not specified"}
                Community opinions/notes: ${communityNotes.ifBlank { "No community notes yet; rely on typical real-world Indian usage." }}
                ${languageInstruction(languagePref)}
            """.trimIndent()

            val jsonStr = runWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty analysis."))
            }

            val obj = JSONObject(jsonStr)
            val benefitsArr = obj.getJSONArray("benefits")
            val problemsArr = obj.getJSONArray("problems")
            val solutionsArr = obj.getJSONArray("solutions")

            val analysis = AiProductAnalysis(
                trustScore = obj.optInt("trustScore", 75).coerceIn(0, 100),
                verdict = obj.optString("verdict", ""),
                benefits = (0 until benefitsArr.length()).map { benefitsArr.getString(it) },
                problems = (0 until problemsArr.length()).map { problemsArr.getString(it) },
                solutions = (0 until solutionsArr.length()).map { solutionsArr.getString(it) },
                recommendedFor = obj.optString("recommendedFor", "")
            )
            Result.success(analysis)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Product analysis timed out", e)
            Result.failure(IllegalStateException("AI analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Product analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun streamAdvisorReply(
        userMessage: String,
        history: List<ChatMessage>,
        imageBitmap: Bitmap?,
        languagePref: LanguagePref,
        onChunk: (String) -> Unit
    ): Result<String> {
        return try {
            val chatHistory = history.takeLast(8).map { msg ->
                content(if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }
            val promptText = "${languageInstruction(languagePref)}\n\nUser question: $userMessage"
            val userContent: Content = if (imageBitmap != null) {
                content("user") {
                    image(imageBitmap)
                    text(promptText)
                }
            } else {
                content("user") {
                    text(promptText)
                }
            }

            val fullText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                val acc = StringBuilder()
                if (imageBitmap != null) {
                    model.generateContentStream(userContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            acc.append(delta)
                            onChunk(acc.toString())
                        }
                    }
                } else {
                    val chat = model.startChat(history = chatHistory)
                    chat.sendMessageStream(promptText).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            acc.append(delta)
                            onChunk(acc.toString())
                        }
                    }
                }
                acc.toString()
            }

            if (fullText.isBlank()) {
                Result.failure(IllegalStateException("AI returned an empty reply."))
            } else {
                Result.success(fullText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Advisor chat timed out", e)
            Result.failure(IllegalStateException("AI response timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Advisor chat failed", e)
            Result.failure(e)
        }
    }

    suspend fun streamMechanicDiagnosis(
        issueDescription: String,
        deviceCategory: String,
        imageBitmap: Bitmap?,
        languagePref: LanguagePref,
        onChunk: (String) -> Unit
    ): Result<String> {
        val prompt = """
            A user in India needs a mechanic diagnosis BEFORE calling a local technician.
            Category: $deviceCategory
            Issue described: $issueDescription
            Provide:
            1) Likely Root Cause (2-3 possibilities)
            2) Quick Safe DIY Check (only if safe!)
            3) Estimated Repair Cost in India (₹ range for parts + labor)
            4) Questions to ask the mechanic so they don't overcharge.
            ${languageInstruction(languagePref)}
        """.trimIndent()
        return streamAdvisorReply(prompt, emptyList(), imageBitmap, languagePref, onChunk)
    }

    suspend fun generateVideoScript(
        productName: String,
        category: String,
        notes: String,
        languagePref: LanguagePref
    ): Result<AiVideoScript> {
        return try {
            val prompt = """
                Write a crisp, high-engagement 20-second product review video reel script for an Indian creator.
                Product: $productName
                Category: $category
                User notes: ${notes.ifBlank { "Cover practical pros, cons, and a smart buyer tip." }}
                ${languageInstruction(languagePref)}
            """.trimIndent()

            val jsonStr = runWithFallback(primaryScriptModel, fallbackScriptModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty script."))
            }

            val obj = JSONObject(jsonStr)
            Result.success(
                AiVideoScript(
                    headline = obj.optString("headline", "$productName Honest Review").take(110),
                    spokenScript = obj.optString("spokenScript", "").take(900),
                    benefitsLine = obj.optString("benefitsLine", "").take(400),
                    problemLine = obj.optString("problemLine", "").take(400),
                    solutionLine = obj.optString("solutionLine", "").take(400)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Script generation timed out", e)
            Result.failure(IllegalStateException("AI script timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Script generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun streamCompareProducts(
        productA: String,
        productB: String,
        languagePref: LanguagePref,
        onChunk: (String) -> Unit
    ): Result<String> {
        val prompt = """
            Compare these two products for Indian buyers side-by-side:
            Product A: $productA
            Product B: $productB
            Include:
            1) Price & Value in India (₹)
            2) Key Benefits of each
            3) Common Problems / Maintenance
            4) Service network & resale in India
            5) Clear Winner Verdict (who should buy A vs B)
            Keep formatting clean with short bullet points.
            ${languageInstruction(languagePref)}
        """.trimIndent()
        return streamAdvisorReply(prompt, emptyList(), null, languagePref, onChunk)
    }

    suspend fun streamStatusCaption(
        productName: String,
        vibe: String,
        languagePref: LanguagePref,
        onChunk: (String) -> Unit
    ): Result<String> {
        val prompt = """
            Write ONE catchy, short 1-2 line WhatsApp/Instagram-style Product Status caption (max 180 characters, no hashtags spam, natural tone) for:
            Product: $productName
            Mood/Focus: ${vibe.ifBlank { "honest daily review" }}
            ${languageInstruction(languagePref)}
            Output ONLY the caption text.
        """.trimIndent()
        return streamAdvisorReply(prompt, emptyList(), null, languagePref, onChunk)
    }
}
