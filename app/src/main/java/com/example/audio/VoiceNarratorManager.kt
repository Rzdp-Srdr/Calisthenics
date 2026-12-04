package com.example.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.local.ExerciseEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class NarrationLanguageOption(
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val locale: Locale,
    val isSupported: Boolean
)

class VoiceNarratorManager(context: Context) {
    private val appContext = context.applicationContext
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _languageOptions = MutableStateFlow<List<NarrationLanguageOption>>(defaultLanguages())
    val languageOptions: StateFlow<List<NarrationLanguageOption>> = _languageOptions.asStateFlow()

    private val _availableVoicesForLang = MutableStateFlow<List<Voice>>(emptyList())
    val availableVoicesForLang: StateFlow<List<Voice>> = _availableVoicesForLang.asStateFlow()

    private var currentLangCode = "en"
    private var currentVoiceType = "MALE"
    private var currentSpeed = 1.0f
    private var lastText = ""

    init {
        Handler(Looper.getMainLooper()).postDelayed({
            initTtsEngine()
        }, 450L)
    }

    private fun initTtsEngine() {
        if (tts != null) return
        try {
            val engine = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isReady = true
                    ioScope.launch {
                        refreshLanguageAvailability()
                        applyConfigInternal(currentLangCode, currentSpeed)
                    }
                } else {
                    Log.w(TAG, "TTS initialization status: $status")
                }
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    _isPaused.value = false
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }
            })
            tts = engine
        } catch (e: Exception) {
            Log.w(TAG, "Deferred TTS init failed", e)
        }
    }

    private fun defaultLanguages(): List<NarrationLanguageOption> = listOf(
        NarrationLanguageOption("en", "English", "English", Locale.ENGLISH, true),
        NarrationLanguageOption("hi", "Hindi", "हिन्दी", Locale.forLanguageTag("hi-IN"), false),
        NarrationLanguageOption("bn", "Bengali", "বাংলা", Locale.forLanguageTag("bn-IN"), false),
        NarrationLanguageOption("ta", "Tamil", "தமிழ்", Locale.forLanguageTag("ta-IN"), false),
        NarrationLanguageOption("te", "Telugu", "తెలుగు", Locale.forLanguageTag("te-IN"), false),
        NarrationLanguageOption("mr", "Marathi", "मराठी", Locale.forLanguageTag("mr-IN"), false),
        NarrationLanguageOption("gu", "Gujarati", "ગુજરાતી", Locale.forLanguageTag("gu-IN"), false),
        NarrationLanguageOption("kn", "Kannada", "ಕನ್ನಡ", Locale.forLanguageTag("kn-IN"), false),
        NarrationLanguageOption("ml", "Malayalam", "മലയാളം", Locale.forLanguageTag("ml-IN"), false),
        NarrationLanguageOption("pa", "Punjabi", "ਪੰਜਾਬੀ", Locale.forLanguageTag("pa-IN"), false)
    )

    suspend fun refreshLanguageAvailability() = withContext(Dispatchers.IO) {
        val engine = tts ?: return@withContext
        val updated = defaultLanguages().map { opt ->
            val avail = try {
                engine.isLanguageAvailable(opt.locale)
            } catch (_: Exception) {
                TextToSpeech.LANG_NOT_SUPPORTED
            }
            val supported = opt.code == "en" || (
                avail != TextToSpeech.LANG_NOT_SUPPORTED &&
                    avail != TextToSpeech.LANG_MISSING_DATA
                )
            opt.copy(isSupported = supported)
        }
        _languageOptions.value = updated
    }

    fun applyConfig(langCode: String, @Suppress("UNUSED_PARAMETER") voiceType: String, speed: Float) {
        currentLangCode = langCode
        // AI Teacher is strictly male as required
        currentVoiceType = "MALE"
        currentSpeed = speed.coerceIn(0.6f, 1.5f)
        if (!isReady) return
        ioScope.launch {
            applyConfigInternal(currentLangCode, currentSpeed)
        }
    }

    private fun applyConfigInternal(langCode: String, speed: Float) {
        val engine = tts ?: return
        if (!isReady) return

        val chosen = _languageOptions.value.firstOrNull { it.code == langCode && it.isSupported }
            ?: _languageOptions.value.first()
        try {
            engine.language = chosen.locale
            engine.setSpeechRate(speed.coerceIn(0.6f, 1.5f))

            val voices = try {
                engine.voices?.filter { it.locale.language == chosen.locale.language }.orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
            _availableVoicesForLang.value = voices

            val explicitMale = voices.firstOrNull { v ->
                val name = v.name.lowercase()
                val features = v.features.orEmpty().joinToString(" ").lowercase()
                val isFemaleTag = "female" in name || "-f-" in name || "sfg" in name || "iob" == name.takeLast(3)
                !isFemaleTag && (
                    "male" in name || "-m-" in name || "m0" in name ||
                        "iom" in name || "iol" in name || "tpd" in name ||
                        "gbd" in name || "ene" in name || "male" in features
                    )
            }
            if (explicitMale != null) {
                engine.voice = explicitMale
                engine.setPitch(0.95f)
            } else {
                val nonFemale = voices.firstOrNull { v ->
                    val n = v.name.lowercase()
                    "female" !in n && "-f-" !in n && "f0" !in n
                }
                if (nonFemale != null) {
                    engine.voice = nonFemale
                }
                // Distinct male pitch floor if device TTS only bundles neutral/default voice
                engine.setPitch(0.86f)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error applying male TTS config", e)
        }
    }

    fun speakExercise(exercise: ExerciseEntity) {
        val script = buildExerciseNarration(exercise, currentLangCode)
        speakText(script)
    }

    fun speakText(text: String, interrupt: Boolean = true) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        lastText = clean
        _isPaused.value = false
        val engine = tts
        if (engine == null || !isReady) {
            Log.w(TAG, "TTS not ready yet")
            return
        }
        applyConfigInternal(currentLangCode, currentSpeed)
        val queueMode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        engine.speak(clean, queueMode, null, "calisthenics_utterance_${System.currentTimeMillis()}")
    }

    fun previewVoice(langCode: String, @Suppress("UNUSED_PARAMETER") voiceType: String, speed: Float) {
        applyConfig(langCode, "MALE", speed)
        val sample = when (langCode) {
            "hi" -> "नमस्ते! मैं कोच अर्जुन हूँ, आपका पुरुष एआई कैलिस्थेनिक्स टीचर। तैयार हो जाओ, हम साथ में मजबूत बनेंगे!"
            "bn" -> "নমস্কার! আমি কোচ অর্জুন, আপনার এআই ক্যালিস্থেনিক্স শিক্ষক। সঠিক ভঙ্গিতে অনুশীলন শুরু করুন!"
            else -> "Hey athlete! I am Coach Arjun, your male AI Calisthenics Teacher. Lock in your core and let's hit every rep!"
        }
        speakText(sample)
    }

    fun pause() {
        tts?.stop()
        _isSpeaking.value = false
        _isPaused.value = true
    }

    fun resumeOrReplay() {
        if (lastText.isNotEmpty()) {
            speakText(lastText)
        }
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
        _isPaused.value = false
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
    }

    private fun buildExerciseNarration(ex: ExerciseEntity, langCode: String): String {
        return when (langCode) {
            "hi" -> "${ex.name}। यह ${ex.category} श्रेणी का ${ex.difficulty} स्तर का व्यायाम है और मुख्य रूप से ${ex.muscles} को मजबूत करता है। " +
                "प्रारंभिक स्थिति: ${ex.startingPosition} " +
                "कैसे करें: ${ex.instructions} " +
                "सांस लेने का तरीका: ${ex.breathing} " +
                "सामान्य गलतियाँ: ${ex.commonMistakes} " +
                "सुरक्षा निर्देश: ${ex.safetyNotes}"
            "bn" -> "${ex.name}। এটি ${ex.category} বিভাগের একটি ${ex.difficulty} স্তরের ব্যায়াম এবং ${ex.muscles} শক্তিশালী করে। " +
                "শুরুর অবস্থান: ${ex.startingPosition} " +
                "কীভাবে করবেন: ${ex.instructions} " +
                "শ্বাস-প্রশ্বাস: ${ex.breathing} " +
                "সাধারণ ভুল: ${ex.commonMistakes} " +
                "নিরাপত্তা নির্দেশিকা: ${ex.safetyNotes}"
            else -> "${ex.name}. This is a ${ex.difficulty} ${ex.category} movement targeting ${ex.muscles}. " +
                "Starting position: ${ex.startingPosition} " +
                "How to perform: ${ex.instructions} " +
                "Breathing: ${ex.breathing} " +
                "Common mistakes to avoid: ${ex.commonMistakes} " +
                "Safety instructions: ${ex.safetyNotes}"
        }
    }

    companion object {
        private const val TAG = "VoiceNarrator"
    }
}
