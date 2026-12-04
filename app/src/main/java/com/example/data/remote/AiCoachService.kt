package com.example.data.remote

import android.util.Log
import com.example.data.local.AiProviderOption
import com.example.data.local.AppPreferences
import com.example.data.local.ExerciseDao
import com.example.data.remote.CalisthenicsLevel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface AiStreamChunk {
    data class Delta(val accumulated: String) : AiStreamChunk
    data class Complete(val fullText: String, val usedOfflineFallback: Boolean = false) : AiStreamChunk
    data class Error(val message: String, val providerUnavailable: Boolean = false) : AiStreamChunk
}

class AiCoachService(
    private val exerciseDao: ExerciseDao
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    private fun createGeminiModel(
        modelName: String,
        level: ThinkingLevel,
        systemText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemText) }
    )

    private val systemPrompt = """
        You are Coach Arjun, a calm, authoritative, encouraging MALE AI Calisthenics Teacher & Personal Lifestyle Tutor.
        Always speak from a male coach perspective (never female).
        Focus strictly on safe bodyweight training progressions, biomechanics, joint preparation,
        balanced nutrition (including affordable Indian options), sleep, hydration, and focus.
        Never recommend unsafe shortcuts or restrictive dieting. Keep answers clear, structured,
        and tailored to the athlete's current level and abilities.
    """.trimIndent()

    private val primaryGeminiModel by lazy {
        createGeminiModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
    }

    private val fallbackGeminiModel by lazy {
        createGeminiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
    }

    private fun isTransientGeminiError(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) {
                return false
            }
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
                listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "too many requests")
                    .any { it in msg }
        }
        return false
    }

    fun askTutorStream(
        question: String,
        profile: UserProfileDoc?,
        isOnline: Boolean,
        prefs: AppPreferences,
        historyPairs: List<Pair<String, String>>
    ): Flow<AiStreamChunk> = flow {
        val matchingExercises = exerciseDao.findMatching(
            query = extractKeyword(question),
            limit = 6
        )
        val contextBlock = buildContextPrompt(question, profile, matchingExercises.map {
            "${it.name} (${it.difficulty}, ${it.category} - ${it.muscles}): ${it.instructions} Safety: ${it.safetyNotes}"
        })

        if (!isOnline || prefs.aiProvider == AiProviderOption.OFFLINE_ONLY) {
            val offlineReply = buildOfflineTutorReply(question, profile, matchingExercises)
            emit(AiStreamChunk.Complete(offlineReply, usedOfflineFallback = true))
            return@flow
        }

        when (prefs.aiProvider) {
            AiProviderOption.OPENROUTER, AiProviderOption.CUSTOM_OPENAI -> {
                if (prefs.aiApiKey.isBlank()) {
                    emit(
                        AiStreamChunk.Error(
                            "Please enter your API key in Settings -> AI API & Provider Settings, or switch to Built-in Gemini AI Coach.",
                            providerUnavailable = false
                        )
                    )
                    return@flow
                }
                val url = if (prefs.aiProvider == AiProviderOption.OPENROUTER) {
                    "https://openrouter.ai/api/v1/chat/completions"
                } else {
                    prefs.aiCustomBaseUrl
                }
                try {
                    val reply = callOpenAiCompatible(
                        url = url,
                        apiKey = prefs.aiApiKey,
                        model = prefs.aiModelId,
                        prompt = contextBlock,
                        historyPairs = historyPairs
                    )
                    emit(AiStreamChunk.Complete(reply))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ProviderUnavailableException) {
                    Log.w(TAG, "External AI provider unavailable: ${e.message}")
                    emit(
                        AiStreamChunk.Error(
                            PROVIDER_UNAVAILABLE_MSG,
                            providerUnavailable = true
                        )
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "External AI call failed", e)
                    emit(
                        AiStreamChunk.Error(
                            e.localizedMessage ?: PROVIDER_UNAVAILABLE_MSG,
                            providerUnavailable = true
                        )
                    )
                }
            }

            AiProviderOption.BUILT_IN_GEMINI -> {
                try {
                    val text = runGeminiWithFailover { model ->
                        val chatHistory = historyPairs.takeLast(6).flatMap { (u, m) ->
                            listOf(
                                content("user") { text(u) },
                                content("model") { text(m) }
                            )
                        }
                        val chat = model.startChat(history = chatHistory)
                        val sb = StringBuilder()
                        chat.sendMessageStream(contextBlock).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                sb.append(delta)
                                emit(AiStreamChunk.Delta(sb.toString()))
                            }
                        }
                        sb.toString()
                    }
                    if (text.isNotBlank()) {
                        emit(AiStreamChunk.Complete(text))
                    } else {
                        emit(AiStreamChunk.Error("AI returned an empty response. Try again."))
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.e(TAG, "Gemini timed out after failover", e)
                    emit(AiStreamChunk.Error("Request timed out. Switching to Offline Coach below:\n\n" + buildOfflineTutorReply(question, profile, matchingExercises)))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Gemini AI failed", e)
                    emit(AiStreamChunk.Error(e.localizedMessage ?: "AI Coach error occurred."))
                }
            }

            AiProviderOption.OFFLINE_ONLY -> {
                emit(AiStreamChunk.Complete(buildOfflineTutorReply(question, profile, matchingExercises), usedOfflineFallback = true))
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun generateQuickIdeas(
        prompt: String,
        isOnline: Boolean,
        prefs: AppPreferences
    ): String? {
        if (!isOnline || prefs.aiProvider == AiProviderOption.OFFLINE_ONLY) return null
        return try {
            when (prefs.aiProvider) {
                AiProviderOption.OPENROUTER, AiProviderOption.CUSTOM_OPENAI -> {
                    if (prefs.aiApiKey.isBlank()) return null
                    val url = if (prefs.aiProvider == AiProviderOption.OPENROUTER) {
                        "https://openrouter.ai/api/v1/chat/completions"
                    } else {
                        prefs.aiCustomBaseUrl
                    }
                    callOpenAiCompatible(
                        url = url,
                        apiKey = prefs.aiApiKey,
                        model = prefs.aiModelId,
                        prompt = prompt,
                        historyPairs = emptyList()
                    )
                }
                AiProviderOption.BUILT_IN_GEMINI -> {
                    runGeminiWithFailover { model ->
                        val resp = model.generateContent(prompt)
                        resp.text
                    }
                }
                AiProviderOption.OFFLINE_ONLY -> null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Coach idea generation fell back to offline catalog: ${e.message}")
            null
        }
    }

    private suspend fun <T> runGeminiWithFailover(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryGeminiModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary gemini-4-hydrogen timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientGeminiError(e)) throw e
            Log.w(TAG, "Primary gemini-4-hydrogen transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackGeminiModel) }
    }

    private fun callOpenAiCompatible(
        url: String,
        apiKey: String,
        model: String,
        prompt: String,
        historyPairs: List<Pair<String, String>>
    ): String {
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            historyPairs.takeLast(4).forEach { (u, a) ->
                put(JSONObject().put("role", "user").put("content", u))
                put(JSONObject().put("role", "assistant").put("content", a))
            }
            put(JSONObject().put("role", "user").put("content", prompt))
        }
        val bodyJson = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", 0.5)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("HTTP-Referer", "https://aistudio.google.com")
            .addHeader("X-Title", "AI Calisthenics Coach")
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                if (response.code in listOf(401, 402, 403, 404, 429, 500, 502, 503)) {
                    throw ProviderUnavailableException("HTTP ${response.code}: $raw")
                }
                throw IllegalStateException("Provider error ${response.code}")
            }
            val json = JSONObject(raw)
            val choices = json.optJSONArray("choices")
            if (choices == null || choices.length() == 0) {
                throw ProviderUnavailableException("Empty choices")
            }
            return choices.getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
        }
    }

    private fun extractKeyword(question: String): String {
        val q = question.lowercase()
        val keywords = listOf(
            "pull-up", "pull up", "push-up", "push up", "handstand", "dead bug",
            "planche", "front lever", "back lever", "muscle-up", "l-sit", "v-sit",
            "pistol", "squat", "plank", "hollow", "human flag", "dragon flag", "dip",
            "wrist", "shoulder", "core", "leg"
        )
        return keywords.firstOrNull { q.contains(it) }?.replace(" ", "-") ?: "push-up"
    }

    private fun buildContextPrompt(
        question: String,
        profile: UserProfileDoc?,
        dbSnippets: List<String>
    ): String {
        val levelLabel = CalisthenicsLevel.fromId(profile?.level).title
        val abilities = buildString {
            if (profile != null) {
                append("Push-up: ${profile.canPushUp}, Squat: ${profile.canSquat}, ")
                append("Pull-up: ${profile.canPullUp}, Plank: ${profile.canPlank}, ")
                append("Handstand exp: ${profile.practicedHandstand}.")
            } else {
                append("General beginner assessment.")
            }
        }
        return """
            Athlete Nickname: ${profile?.nickname ?: "Athlete"}
            Calisthenics Level: $levelLabel
            Current Abilities: $abilities
            Relevant Verified Exercises from Local Library:
            ${dbSnippets.joinToString("\n") { "- $it" }}

            Athlete Question: $question
            Provide actionable step-by-step guidance, prerequisites, and safety cues.
        """.trimIndent()
    }

    private fun buildOfflineTutorReply(
        question: String,
        profile: UserProfileDoc?,
        matches: List<com.example.data.local.ExerciseEntity>
    ): String {
        val q = question.lowercase()
        val level = CalisthenicsLevel.fromId(profile?.level)
        val header = "[Offline Coach • ${level.title} Mode]\n"

        val specificAdvice = when {
            "pull" in q -> buildString {
                appendLine("Learning your first Pull-up safely:")
                appendLine("1. Foundation: Start with Dead Hangs (3x30s) and Scapular Pulls (3x10) to pack shoulders down.")
                appendLine("2. Horizontal Pulling: Build up to 3x12 Inverted Rows with a straight body.")
                appendLine("3. Eccentric Strength: Perform 5-second Slow Negative Pull-ups (3x4-5 reps) or Band-Assisted Pull-ups.")
                appendLine("4. Safety: Never drop fast into the bottom hang; keep ribs tucked and avoid kipping.")
            }
            "dead bug" in q -> buildString {
                appendLine("Dead Bug Explained:")
                appendLine("• Purpose: Trains deep anti-extension core stability (transverse abdominis) and protects your lower back.")
                appendLine("• Starting Position: Lie on your back, arms vertical, knees bent 90° above hips.")
                appendLine("• Execution: Press lower back firmly into the floor, exhale while slowly extending opposite arm and leg, return and switch.")
                appendLine("• Common Mistake: Letting the lower back arch off the mat.")
            }
            "handstand" in q -> buildString {
                appendLine("Prerequisites before Handstand:")
                appendLine("1. Wrist Prep: Wrist Circles, Flexor/Extensor stretches, and Quadruped Wrist Rocks.")
                appendLine("2. Shoulder Strength & Line: Wall Plank (45s), Pike Push-ups (3x10), and Hollow Body Hold (30s).")
                appendLine("3. Wall Progressions: Chest-to-Wall Handstand Hold before kicking up freestanding.")
                appendLine("4. Safety: Practice the Pirouette Bail so you always exit safely.")
            }
            "push" in q -> buildString {
                appendLine("Improving Push-up Technique:")
                appendLine("• Alignment: Squeeze glutes and quads so your torso forms one rigid line.")
                appendLine("• Elbow Path: Track elbows ~45° from torso—never flare 90° out.")
                appendLine("• Full Range: Lower chest cleanly within 2 cm of the floor and press to full scapular protraction.")
                if (profile?.canPushUp == false) {
                    appendLine("• Your Next Step: Start with Wall Push-ups or Incline Push-ups (3x10) until strong.")
                }
            }
            else -> buildString {
                appendLine("Recommended Next Steps for ${level.title}:")
                appendLine("• Focus on clean joint prep (wrists, shoulders, hips) before strength sets.")
                appendLine("• Prioritize full range of motion and controlled 2-3 second eccentrics.")
            }
        }

        val dbSection = if (matches.isNotEmpty()) {
            "\nVerified Library Matches:\n" + matches.take(3).joinToString("\n") {
                "• ${it.name} (${it.difficulty}) — ${it.recommendedSetsReps}\n  ${it.instructions}"
            }
        } else ""

        return header + specificAdvice + dbSection
    }

    private class ProviderUnavailableException(msg: String) : Exception(msg)

    companion object {
        private const val TAG = "AiCoachService"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        const val PROVIDER_UNAVAILABLE_MSG =
            "Sorry, this provider or its free plan is no longer available. Please choose another provider."
    }
}
