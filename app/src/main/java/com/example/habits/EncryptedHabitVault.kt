package com.example.habits

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed local AES-256-GCM encrypted store for private Quit Habits,
 * triggers, journals, reflections, "My Why", and app-lock PIN hash.
 * Never syncs private quit-habit details to any public or social channel.
 */
class EncryptedHabitVault(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "fitlife_encrypted_habit_vault"
        private const val KEY_PAYLOAD = "vault_ciphertext_v1"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "fitlife_habit_vault_aes_256"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val IV_LENGTH_BYTES = 12
    }

    private fun getOrCreateAesKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptString(plaintext: String): String {
        val key = getOrCreateAesKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptString(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > IV_LENGTH_BYTES) { "Encrypted habit vault payload is malformed." }
        val iv = combined.copyOfRange(0, IV_LENGTH_BYTES)
        val ciphertext = combined.copyOfRange(IV_LENGTH_BYTES, combined.size)
        val key = getOrCreateAesKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plaintextBytes = cipher.doFinal(ciphertext)
        return String(plaintextBytes, Charsets.UTF_8)
    }

    suspend fun loadSnapshot(): Result<HabitVaultSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = prefs.getString(KEY_PAYLOAD, null)
            if (encoded.isNullOrBlank()) {
                return@runCatching HabitVaultSnapshot()
            }
            val jsonStr = decryptString(encoded)
            decodeSnapshot(JSONObject(jsonStr))
        }
    }

    suspend fun saveSnapshot(snapshot: HabitVaultSnapshot): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonStr = encodeSnapshot(snapshot).toString()
            val encrypted = encryptString(jsonStr)
            prefs.edit().putString(KEY_PAYLOAD, encrypted).commit()
            Unit
        }
    }

    suspend fun clearAllVaultData(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            prefs.edit().clear().commit()
            try {
                val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
                if (keyStore.containsAlias(KEY_ALIAS)) {
                    keyStore.deleteEntry(KEY_ALIAS)
                }
            } catch (_: Exception) {
            }
            Unit
        }
    }

    fun hashPin(pin: String): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val digest = sha256Hex("$saltB64:$pin")
        return "$saltB64:$digest"
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        if (parts.size != 2) return false
        val expected = sha256Hex("${parts[0]}:$pin")
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            parts[1].toByteArray(Charsets.UTF_8)
        )
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun encodeSnapshot(s: HabitVaultSnapshot): JSONObject {
        return JSONObject().apply {
            put("quitHabits", JSONArray().apply {
                s.quitHabits.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("name", h.name)
                        put("presetKey", h.presetKey)
                        put("startedAtMillis", h.startedAtMillis)
                        if (h.lastRelapseAtMillis != null) put("lastRelapseAtMillis", h.lastRelapseAtMillis)
                        put("bestStreakHours", h.bestStreakHours)
                        put("dailyMoneySaved", h.dailyMoneySaved)
                        put("dailyMinutesSaved", h.dailyMinutesSaved)
                        put("urgesBeatenCount", h.urgesBeatenCount)
                        put("createdAtMillis", h.createdAtMillis)
                    })
                }
            })
            put("quitCheckIns", JSONArray().apply {
                s.quitCheckIns.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("habitId", c.habitId)
                        put("dateEpochDay", c.dateEpochDay)
                        put("status", c.status.name)
                        put("note", c.note)
                        put("timestampMillis", c.timestampMillis)
                    })
                }
            })
            put("triggerLogs", JSONArray().apply {
                s.triggerLogs.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("habitId", t.habitId)
                        put("habitName", t.habitName)
                        put("timestampMillis", t.timestampMillis)
                        put("hourOfDay", t.hourOfDay)
                        put("mood", t.mood)
                        put("place", t.place)
                        put("beforeEvent", t.beforeEvent)
                    })
                }
            })
            put("urgeRescueLogs", JSONArray().apply {
                s.urgeRescueLogs.forEach { u ->
                    put(JSONObject().apply {
                        put("id", u.id)
                        put("habitId", u.habitId)
                        put("timestampMillis", u.timestampMillis)
                        put("dateEpochDay", u.dateEpochDay)
                        put("beaten", u.beaten)
                        put("durationSeconds", u.durationSeconds)
                    })
                }
            })
            put("growHabits", JSONArray().apply {
                s.growHabits.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("presetKey", g.presetKey)
                        put("targetLabel", g.targetLabel)
                        put("reminderEnabled", g.reminderEnabled)
                        put("reminderHour", g.reminderHour)
                        put("reminderMinute", g.reminderMinute)
                        put("completedEpochDays", JSONArray().apply {
                            g.completedEpochDays.sorted().forEach { put(it) }
                        })
                        put("createdAtMillis", g.createdAtMillis)
                    })
                }
            })
            put("journalEntries", JSONArray().apply {
                s.journalEntries.forEach { j ->
                    put(JSONObject().apply {
                        put("id", j.id)
                        put("dateEpochDay", j.dateEpochDay)
                        put("mood", j.mood)
                        put("gratitudePrompt", j.gratitudePrompt)
                        put("gratitudeText", j.gratitudeText)
                        put("reflectionText", j.reflectionText)
                        put("timestampMillis", j.timestampMillis)
                    })
                }
            })
            put("weeklyReflections", JSONArray().apply {
                s.weeklyReflections.forEach { w ->
                    put(JSONObject().apply {
                        put("id", w.id)
                        put("weekStartEpochDay", w.weekStartEpochDay)
                        put("wins", w.wins)
                        put("challenges", w.challenges)
                        put("nextWeekFocus", w.nextWeekFocus)
                        put("timestampMillis", w.timestampMillis)
                    })
                }
            })
            put("meditationLogs", JSONArray().apply {
                s.meditationLogs.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("style", m.style)
                        put("durationMinutes", m.durationMinutes)
                        put("dateEpochDay", m.dateEpochDay)
                        put("timestampMillis", m.timestampMillis)
                    })
                }
            })
            put("privacy", JSONObject().apply {
                put("appLockEnabled", s.privacy.appLockEnabled)
                put("pinHash", s.privacy.pinHash)
                put("biometricEnabled", s.privacy.biometricEnabled)
                put("hideInAppSwitcher", s.privacy.hideInAppSwitcher)
                put("quitIntroSeen", s.privacy.quitIntroSeen)
                put("myWhyText", s.privacy.myWhyText)
            })
        }
    }

    private fun decodeSnapshot(root: JSONObject): HabitVaultSnapshot {
        val quitHabits = root.optJSONArray("quitHabits")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                QuitHabit(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    presetKey = o.optString("presetKey", "custom"),
                    startedAtMillis = o.optLong("startedAtMillis", System.currentTimeMillis()),
                    lastRelapseAtMillis = if (o.has("lastRelapseAtMillis")) o.optLong("lastRelapseAtMillis") else null,
                    bestStreakHours = o.optLong("bestStreakHours", 0L),
                    dailyMoneySaved = o.optDouble("dailyMoneySaved", 0.0),
                    dailyMinutesSaved = o.optInt("dailyMinutesSaved", 30),
                    urgesBeatenCount = o.optInt("urgesBeatenCount", 0),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
            }
        } ?: emptyList()

        val quitCheckIns = root.optJSONArray("quitCheckIns")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val status = runCatching {
                    QuitCheckInStatus.valueOf(o.optString("status", QuitCheckInStatus.CLEAN.name))
                }.getOrDefault(QuitCheckInStatus.CLEAN)
                QuitCheckIn(
                    id = o.optString("id"),
                    habitId = o.optString("habitId"),
                    dateEpochDay = o.optLong("dateEpochDay"),
                    status = status,
                    note = o.optString("note", ""),
                    timestampMillis = o.optLong("timestampMillis")
                )
            }
        } ?: emptyList()

        val triggerLogs = root.optJSONArray("triggerLogs")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                TriggerLogEntry(
                    id = o.optString("id"),
                    habitId = o.optString("habitId"),
                    habitName = o.optString("habitName"),
                    timestampMillis = o.optLong("timestampMillis"),
                    hourOfDay = o.optInt("hourOfDay", 20),
                    mood = o.optString("mood", "Stressed"),
                    place = o.optString("place", "Home"),
                    beforeEvent = o.optString("beforeEvent", "")
                )
            }
        } ?: emptyList()

        val urgeRescueLogs = root.optJSONArray("urgeRescueLogs")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                UrgeRescueLog(
                    id = o.optString("id"),
                    habitId = o.optString("habitId"),
                    timestampMillis = o.optLong("timestampMillis"),
                    dateEpochDay = o.optLong("dateEpochDay"),
                    beaten = o.optBoolean("beaten", true),
                    durationSeconds = o.optInt("durationSeconds", 300)
                )
            }
        } ?: emptyList()

        val growHabits = root.optJSONArray("growHabits")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val days = o.optJSONArray("completedEpochDays")?.let { dArr ->
                    (0 until dArr.length()).map { dArr.optLong(it) }.toSet()
                } ?: emptySet()
                GrowHabit(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    presetKey = o.optString("presetKey", "custom"),
                    targetLabel = o.optString("targetLabel", "Daily check-in"),
                    reminderEnabled = o.optBoolean("reminderEnabled", false),
                    reminderHour = o.optInt("reminderHour", 9),
                    reminderMinute = o.optInt("reminderMinute", 0),
                    completedEpochDays = days,
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
            }
        } ?: emptyList()

        val journalEntries = root.optJSONArray("journalEntries")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                JournalEntry(
                    id = o.optString("id"),
                    dateEpochDay = o.optLong("dateEpochDay"),
                    mood = o.optString("mood", "Calm"),
                    gratitudePrompt = o.optString("gratitudePrompt", "What is one small win you're grateful for today?"),
                    gratitudeText = o.optString("gratitudeText", ""),
                    reflectionText = o.optString("reflectionText", ""),
                    timestampMillis = o.optLong("timestampMillis")
                )
            }
        } ?: emptyList()

        val weeklyReflections = root.optJSONArray("weeklyReflections")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                WeeklyReflection(
                    id = o.optString("id"),
                    weekStartEpochDay = o.optLong("weekStartEpochDay"),
                    wins = o.optString("wins", ""),
                    challenges = o.optString("challenges", ""),
                    nextWeekFocus = o.optString("nextWeekFocus", ""),
                    timestampMillis = o.optLong("timestampMillis")
                )
            }
        } ?: emptyList()

        val meditationLogs = root.optJSONArray("meditationLogs")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                MeditationSessionLog(
                    id = o.optString("id"),
                    style = o.optString("style", "Box Breathing"),
                    durationMinutes = o.optInt("durationMinutes", 5),
                    dateEpochDay = o.optLong("dateEpochDay"),
                    timestampMillis = o.optLong("timestampMillis")
                )
            }
        } ?: emptyList()

        val pObj = root.optJSONObject("privacy")
        val privacy = if (pObj != null) {
            HabitPrivacySettings(
                appLockEnabled = pObj.optBoolean("appLockEnabled", false),
                pinHash = pObj.optString("pinHash", ""),
                biometricEnabled = pObj.optBoolean("biometricEnabled", false),
                hideInAppSwitcher = pObj.optBoolean("hideInAppSwitcher", false),
                quitIntroSeen = pObj.optBoolean("quitIntroSeen", false),
                myWhyText = pObj.optString("myWhyText", "")
            )
        } else {
            HabitPrivacySettings()
        }

        return HabitVaultSnapshot(
            quitHabits = quitHabits,
            quitCheckIns = quitCheckIns,
            triggerLogs = triggerLogs,
            urgeRescueLogs = urgeRescueLogs,
            growHabits = growHabits,
            journalEntries = journalEntries,
            weeklyReflections = weeklyReflections,
            meditationLogs = meditationLogs,
            privacy = privacy
        )
    }
}
