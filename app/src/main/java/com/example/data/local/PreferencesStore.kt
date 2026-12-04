package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.remote.CalisthenicsLevel
import com.example.data.remote.UserProfileDoc
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "calisthenics_prefs")

enum class AiProviderOption(val id: String, val displayName: String, val requiresKey: Boolean) {
    BUILT_IN_GEMINI("BUILT_IN_GEMINI", "Built-in Gemini AI Coach (No Key Needed)", false),
    OPENROUTER("OPENROUTER", "OpenRouter AI", true),
    CUSTOM_OPENAI("CUSTOM_OPENAI", "Custom OpenAI-Compatible Provider", true),
    OFFLINE_ONLY("OFFLINE_ONLY", "Offline Rule-Based Coach", false);

    companion object {
        fun fromId(id: String?): AiProviderOption =
            entries.firstOrNull { it.id == id } ?: BUILT_IN_GEMINI
    }
}

data class AppPreferences(
    val darkTheme: Boolean = true,
    val narrationLanguageCode: String = "en",
    val narrationVoiceType: String = "MALE", // Always male AI teacher voice
    val narrationSpeed: Float = 1.0f,
    val aiProvider: AiProviderOption = AiProviderOption.BUILT_IN_GEMINI,
    val aiApiKey: String = "",
    val aiModelId: String = "google/gemini-2.0-flash-exp:free",
    val aiCustomBaseUrl: String = "https://openrouter.ai/api/v1/chat/completions",
    val reminderWorkout: Boolean = false,
    val reminderWater: Boolean = false,
    val reminderSleep: Boolean = false,
    val reminderStudy: Boolean = false,
    val reminderMeditation: Boolean = false,
    val reminderRest: Boolean = false,
    val missedWorkoutAlertEnabled: Boolean = true,
    val missedWorkoutHour: Int = 20,
    val missedWorkoutMinute: Int = 0,
    val lastActiveUserId: String = "",
    val activeLocalUserId: String = "",
    val activeLocalDisplayName: String = "",
    val githubRepoSlug: String = "Rzdp-Srdr/Calisthenics",
    val pendingUpdateVersion: String = "",
    val pendingUpdateUrl: String = "",
    val pendingUpdateNotes: String = "",
    val lastUpdateCheckMs: Long = 0L
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val NARRATION_LANG = stringPreferencesKey("narration_lang")
        val NARRATION_VOICE = stringPreferencesKey("narration_voice")
        val NARRATION_SPEED = floatPreferencesKey("narration_speed")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")
        val AI_MODEL_ID = stringPreferencesKey("ai_model_id")
        val AI_CUSTOM_URL = stringPreferencesKey("ai_custom_url")
        val REM_WORKOUT = booleanPreferencesKey("rem_workout")
        val REM_WATER = booleanPreferencesKey("rem_water")
        val REM_SLEEP = booleanPreferencesKey("rem_sleep")
        val REM_STUDY = booleanPreferencesKey("rem_study")
        val REM_MEDITATION = booleanPreferencesKey("rem_meditation")
        val REM_REST = booleanPreferencesKey("rem_rest")
        val MISSED_WORKOUT_ENABLED = booleanPreferencesKey("missed_workout_enabled")
        val MISSED_WORKOUT_HOUR = intPreferencesKey("missed_workout_hour")
        val MISSED_WORKOUT_MINUTE = intPreferencesKey("missed_workout_minute")
        val LAST_ACTIVE_UID = stringPreferencesKey("last_active_uid")
        val CACHED_PROFILE_JSON = stringPreferencesKey("cached_profile_json")
        val ACTIVE_LOCAL_UID = stringPreferencesKey("active_local_uid")
        val ACTIVE_LOCAL_NAME = stringPreferencesKey("active_local_name")
        val LOCAL_PROFILES_MAP_JSON = stringPreferencesKey("local_profiles_map_json")
        val LOCAL_USERNAMES_JSON = stringPreferencesKey("local_usernames_json")
        val GITHUB_REPO_SLUG = stringPreferencesKey("github_repo_slug")
        val PENDING_UPDATE_VERSION = stringPreferencesKey("pending_update_version")
        val PENDING_UPDATE_URL = stringPreferencesKey("pending_update_url")
        val PENDING_UPDATE_NOTES = stringPreferencesKey("pending_update_notes")
        val LAST_UPDATE_CHECK_MS = stringPreferencesKey("last_update_check_ms")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            narrationLanguageCode = prefs[Keys.NARRATION_LANG] ?: "en",
            narrationVoiceType = "MALE",
            narrationSpeed = prefs[Keys.NARRATION_SPEED] ?: 1.0f,
            aiProvider = AiProviderOption.fromId(prefs[Keys.AI_PROVIDER]),
            aiApiKey = prefs[Keys.AI_API_KEY] ?: "",
            aiModelId = prefs[Keys.AI_MODEL_ID] ?: "google/gemini-2.0-flash-exp:free",
            aiCustomBaseUrl = prefs[Keys.AI_CUSTOM_URL] ?: "https://openrouter.ai/api/v1/chat/completions",
            reminderWorkout = prefs[Keys.REM_WORKOUT] ?: false,
            reminderWater = prefs[Keys.REM_WATER] ?: false,
            reminderSleep = prefs[Keys.REM_SLEEP] ?: false,
            reminderStudy = prefs[Keys.REM_STUDY] ?: false,
            reminderMeditation = prefs[Keys.REM_MEDITATION] ?: false,
            reminderRest = prefs[Keys.REM_REST] ?: false,
            missedWorkoutAlertEnabled = prefs[Keys.MISSED_WORKOUT_ENABLED] ?: true,
            missedWorkoutHour = (prefs[Keys.MISSED_WORKOUT_HOUR] ?: 20).coerceIn(0, 23),
            missedWorkoutMinute = (prefs[Keys.MISSED_WORKOUT_MINUTE] ?: 0).coerceIn(0, 59),
            lastActiveUserId = prefs[Keys.LAST_ACTIVE_UID] ?: "",
            activeLocalUserId = prefs[Keys.ACTIVE_LOCAL_UID] ?: "",
            activeLocalDisplayName = prefs[Keys.ACTIVE_LOCAL_NAME] ?: "",
            githubRepoSlug = prefs[Keys.GITHUB_REPO_SLUG]?.ifBlank { "Rzdp-Srdr/Calisthenics" } ?: "Rzdp-Srdr/Calisthenics",
            pendingUpdateVersion = prefs[Keys.PENDING_UPDATE_VERSION] ?: "",
            pendingUpdateUrl = prefs[Keys.PENDING_UPDATE_URL] ?: "",
            pendingUpdateNotes = prefs[Keys.PENDING_UPDATE_NOTES] ?: "",
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS]?.toLongOrNull() ?: 0L
        )
    }

    suspend fun getSnapshot(): AppPreferences = preferencesFlow.first()

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setNarrationSettings(langCode: String, @Suppress("UNUSED_PARAMETER") voiceType: String, speed: Float) {
        context.dataStore.edit {
            it[Keys.NARRATION_LANG] = langCode
            it[Keys.NARRATION_VOICE] = "MALE"
            it[Keys.NARRATION_SPEED] = speed.coerceIn(0.6f, 1.5f)
        }
    }

    suspend fun setAiSettings(
        provider: AiProviderOption,
        apiKey: String,
        modelId: String,
        customBaseUrl: String
    ) {
        context.dataStore.edit {
            it[Keys.AI_PROVIDER] = provider.id
            it[Keys.AI_API_KEY] = apiKey.trim()
            it[Keys.AI_MODEL_ID] = modelId.trim().ifBlank { "google/gemini-2.0-flash-exp:free" }
            it[Keys.AI_CUSTOM_URL] = customBaseUrl.trim().ifBlank { "https://openrouter.ai/api/v1/chat/completions" }
        }
    }

    suspend fun setReminder(type: String, enabled: Boolean) {
        context.dataStore.edit {
            when (type) {
                "workout" -> it[Keys.REM_WORKOUT] = enabled
                "water" -> it[Keys.REM_WATER] = enabled
                "sleep" -> it[Keys.REM_SLEEP] = enabled
                "study" -> it[Keys.REM_STUDY] = enabled
                "meditation" -> it[Keys.REM_MEDITATION] = enabled
                "rest" -> it[Keys.REM_REST] = enabled
                "missed_workout" -> it[Keys.MISSED_WORKOUT_ENABLED] = enabled
            }
        }
    }

    suspend fun setMissedWorkoutSchedule(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.MISSED_WORKOUT_ENABLED] = enabled
            it[Keys.MISSED_WORKOUT_HOUR] = hour.coerceIn(0, 23)
            it[Keys.MISSED_WORKOUT_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setLastActiveUserId(uid: String) {
        context.dataStore.edit { it[Keys.LAST_ACTIVE_UID] = uid }
    }

    suspend fun setActiveLocalUser(localUid: String, displayName: String) {
        context.dataStore.edit {
            it[Keys.ACTIVE_LOCAL_UID] = localUid
            it[Keys.ACTIVE_LOCAL_NAME] = displayName.trim().take(40)
            it[Keys.LAST_ACTIVE_UID] = localUid
        }
    }

    suspend fun clearActiveLocalUser() {
        context.dataStore.edit {
            it.remove(Keys.ACTIVE_LOCAL_UID)
            it.remove(Keys.ACTIVE_LOCAL_NAME)
        }
    }

    suspend fun setGithubRepoSlug(slug: String) {
        val clean = slug.trim().ifBlank { "Rzdp-Srdr/Calisthenics" }.take(120)
        context.dataStore.edit { it[Keys.GITHUB_REPO_SLUG] = clean }
    }

    suspend fun setPendingApkUpdate(version: String, url: String, notes: String, checkedAtMs: Long) {
        context.dataStore.edit {
            it[Keys.PENDING_UPDATE_VERSION] = version.take(40)
            it[Keys.PENDING_UPDATE_URL] = url.take(400)
            it[Keys.PENDING_UPDATE_NOTES] = notes.take(600)
            it[Keys.LAST_UPDATE_CHECK_MS] = checkedAtMs.toString()
        }
    }

    suspend fun recordUpdateCheckedNoUpdate(checkedAtMs: Long) {
        context.dataStore.edit {
            it.remove(Keys.PENDING_UPDATE_VERSION)
            it.remove(Keys.PENDING_UPDATE_URL)
            it.remove(Keys.PENDING_UPDATE_NOTES)
            it[Keys.LAST_UPDATE_CHECK_MS] = checkedAtMs.toString()
        }
    }

    suspend fun clearPendingApkUpdate() {
        context.dataStore.edit {
            it.remove(Keys.PENDING_UPDATE_VERSION)
            it.remove(Keys.PENDING_UPDATE_URL)
            it.remove(Keys.PENDING_UPDATE_NOTES)
        }
    }

    suspend fun saveLocalProfile(profile: UserProfileDoc) {
        val profileObj = profileToJson(profile)
        context.dataStore.edit { prefs ->
            val rawMap = prefs[Keys.LOCAL_PROFILES_MAP_JSON] ?: "{}"
            val mapObj = try { JSONObject(rawMap) } catch (_: Exception) { JSONObject() }
            mapObj.put(profile.userId, profileObj)
            prefs[Keys.LOCAL_PROFILES_MAP_JSON] = mapObj.toString()
            prefs[Keys.CACHED_PROFILE_JSON] = profileObj.toString()
            prefs[Keys.LAST_ACTIVE_UID] = profile.userId
            if (profile.usernameLower.isNotBlank()) {
                val uMap = try { JSONObject(prefs[Keys.LOCAL_USERNAMES_JSON] ?: "{}") } catch (_: Exception) { JSONObject() }
                uMap.put(profile.usernameLower, profile.userId)
                prefs[Keys.LOCAL_USERNAMES_JSON] = uMap.toString()
            }
        }
    }

    suspend fun getLocalProfile(localUid: String): UserProfileDoc? {
        val data = context.dataStore.data.first()
        val rawMap = data[Keys.LOCAL_PROFILES_MAP_JSON]
        if (!rawMap.isNullOrBlank()) {
            try {
                val mapObj = JSONObject(rawMap)
                val obj = mapObj.optJSONObject(localUid)
                if (obj != null) return jsonToProfile(obj, localUid)
            } catch (_: Exception) {
            }
        }
        return getCachedUserProfile(localUid)
    }

    suspend fun isLocalUsernameTakenByOther(usernameLower: String, currentUid: String): Boolean {
        val data = context.dataStore.data.first()
        val raw = data[Keys.LOCAL_USERNAMES_JSON] ?: return false
        return try {
            val obj = JSONObject(raw)
            val owner = obj.optString(usernameLower, "")
            owner.isNotBlank() && owner != currentUid
        } catch (_: Exception) {
            false
        }
    }

    suspend fun removeLocalProfile(localUid: String) {
        context.dataStore.edit { prefs ->
            val rawMap = prefs[Keys.LOCAL_PROFILES_MAP_JSON] ?: return@edit
            val mapObj = try { JSONObject(rawMap) } catch (_: Exception) { return@edit }
            mapObj.remove(localUid)
            prefs[Keys.LOCAL_PROFILES_MAP_JSON] = mapObj.toString()
        }
    }

    suspend fun cacheUserProfile(profile: UserProfileDoc) {
        val json = profileToJson(profile).toString()
        context.dataStore.edit {
            it[Keys.CACHED_PROFILE_JSON] = json
            it[Keys.LAST_ACTIVE_UID] = profile.userId
        }
    }

    suspend fun getCachedUserProfile(uid: String): UserProfileDoc? {
        val raw = context.dataStore.data.first()[Keys.CACHED_PROFILE_JSON] ?: return null
        return try {
            val o = JSONObject(raw)
            val cachedUid = o.optString("userId")
            if (cachedUid != uid) return null
            jsonToProfile(o, uid)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun clearCachedProfile() {
        context.dataStore.edit {
            it.remove(Keys.CACHED_PROFILE_JSON)
            it.remove(Keys.LAST_ACTIVE_UID)
        }
    }

    private fun profileToJson(profile: UserProfileDoc): JSONObject = JSONObject().apply {
        put("userId", profile.userId)
        put("shortUid", profile.shortUid)
        put("nickname", profile.nickname)
        put("username", profile.username)
        put("usernameLower", profile.usernameLower)
        put("gender", profile.gender)
        put("level", profile.level)
        put("onboardingDone", profile.onboardingDone)
        put("canPushUp", profile.canPushUp)
        put("canSquat", profile.canSquat)
        put("canPullUp", profile.canPullUp)
        put("canPlank", profile.canPlank)
        put("practicedHandstand", profile.practicedHandstand)
        put("priorTraining", profile.priorTraining)
        put("waterGoalMl", profile.waterGoalMl)
        put("dietPreference", profile.dietPreference)
        put("allergies", profile.allergies)
        put("narrationLang", profile.narrationLang)
        put("narrationVoice", "MALE")
        put("narrationSpeed", profile.narrationSpeed)
        put("darkThemeEnabled", profile.darkThemeEnabled)
        put("programStartDateIso", profile.programStartDateIso)
        put("programPaused", profile.programPaused)
        put("xp", profile.xp)
        put("weeklyXp", profile.weeklyXp)
        put("streakDays", profile.streakDays)
        put("adminRole", profile.adminRole)
        put("photoUrl", profile.photoUrl)
        put("avatarId", profile.avatarId)
        put("instagramHandle", profile.instagramHandle)
        put("facebookHandle", profile.facebookHandle)
        put("unlockedSkillsCsv", profile.unlockedSkillsCsv)
        put("equipmentCsv", profile.equipmentCsv)
        put("weeklyScheduleJson", profile.weeklyScheduleJson)
        put("periodLastStartIso", profile.periodLastStartIso)
        put("cycleLengthDays", profile.cycleLengthDays)
        put("periodLengthDays", profile.periodLengthDays)
        put("sosContactNumber", profile.sosContactNumber)
        put("lastActiveEpochMs", profile.lastActiveEpochMs)
        put("updatedAtClientMs", profile.updatedAtClientMs)
    }

    private fun jsonToProfile(o: JSONObject, uid: String): UserProfileDoc = UserProfileDoc(
        id = uid,
        userId = o.optString("userId", uid),
        shortUid = o.optString("shortUid", ""),
        nickname = o.optString("nickname", "Athlete"),
        username = o.optString("username", ""),
        usernameLower = o.optString("usernameLower", ""),
        gender = o.optString("gender", ""),
        level = o.optString("level", CalisthenicsLevel.BEGINNER.id),
        onboardingDone = o.optBoolean("onboardingDone", false),
        canPushUp = o.optBoolean("canPushUp", false),
        canSquat = o.optBoolean("canSquat", true),
        canPullUp = o.optBoolean("canPullUp", false),
        canPlank = o.optBoolean("canPlank", true),
        practicedHandstand = o.optBoolean("practicedHandstand", false),
        priorTraining = o.optBoolean("priorTraining", false),
        waterGoalMl = o.optLong("waterGoalMl", 2500L),
        dietPreference = o.optString("dietPreference", "VEG"),
        allergies = o.optString("allergies", ""),
        narrationLang = o.optString("narrationLang", "en"),
        narrationVoice = "MALE",
        narrationSpeed = o.optDouble("narrationSpeed", 1.0),
        darkThemeEnabled = o.optBoolean("darkThemeEnabled", true),
        programStartDateIso = o.optString("programStartDateIso", ""),
        programPaused = o.optBoolean("programPaused", false),
        xp = o.optLong("xp", 0L),
        weeklyXp = o.optLong("weeklyXp", 0L),
        streakDays = o.optLong("streakDays", 0L),
        adminRole = o.optBoolean("adminRole", false),
        photoUrl = o.optString("photoUrl", ""),
        avatarId = o.optString("avatarId", "spark"),
        instagramHandle = o.optString("instagramHandle", ""),
        facebookHandle = o.optString("facebookHandle", ""),
        unlockedSkillsCsv = o.optString("unlockedSkillsCsv", ""),
        equipmentCsv = o.optString("equipmentCsv", "NO_EQUIPMENT").ifBlank { "NO_EQUIPMENT" },
        weeklyScheduleJson = o.optString("weeklyScheduleJson", ""),
        periodLastStartIso = o.optString("periodLastStartIso", ""),
        cycleLengthDays = o.optLong("cycleLengthDays", 28L).coerceIn(20L, 45L),
        periodLengthDays = o.optLong("periodLengthDays", 5L).coerceIn(2L, 10L),
        sosContactNumber = o.optString("sosContactNumber", ""),
        lastActiveEpochMs = o.optLong("lastActiveEpochMs", 0L),
        updatedAtClientMs = o.optLong("updatedAtClientMs", 0L)
    )

    companion object {
        fun isLocalUserId(uid: String?): Boolean = uid?.startsWith("local_") == true

        fun buildLocalUserId(name: String): String {
            val clean = name.trim().lowercase()
            val slug = clean.replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24)
            return if (slug.isNotBlank()) {
                "local_$slug"
            } else {
                "local_u_${clean.hashCode().toUInt().toString(16)}"
            }
        }
    }
}
