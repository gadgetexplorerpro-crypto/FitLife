package com.example.workout.catalog

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Scalable lazy-loading repository for FitLife's 1,135+ exercise catalog.
 *
 * Startup cost: loads ONLY assets/data/exercises/index.json (~120KB) on Dispatchers.IO.
 * Category JSON files (chest.json, back.json, etc.) are loaded on demand and cached in an LRU map.
 * Persists user favorites, recents, global Home/Gym filter, custom exercises, custom workout plans,
 * and per-exercise PR / set history offline.
 */
class ScalableExerciseRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences("fitlife_scalable_catalog_v1", Context.MODE_PRIVATE)
    }
    private val loadMutex = Mutex()
    private val prefsMutex = Mutex()
    @Volatile
    private var prefsLoaded = false

    // In-memory LRU cache of lazily loaded category files (keeps up to 10 categories hot in RAM)
    private val categoryCache = object : LinkedHashMap<String, List<CatalogExercise>>(12, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<CatalogExercise>>?): Boolean {
            return size > 10
        }
    }
    private val exerciseByIdCache = LinkedHashMap<String, CatalogExercise>()

    private val _isIndexLoaded = MutableStateFlow(false)
    val isIndexLoaded: StateFlow<Boolean> = _isIndexLoaded.asStateFlow()

    private val _categories = MutableStateFlow<List<CatalogCategoryMeta>>(emptyList())
    val categories: StateFlow<List<CatalogCategoryMeta>> = _categories.asStateFlow()

    private val _searchIndex = MutableStateFlow<List<CatalogIndexEntry>>(emptyList())
    val searchIndex: StateFlow<List<CatalogIndexEntry>> = _searchIndex.asStateFlow()

    private val _globalLocationMode = MutableStateFlow(HomeGymFilterMode.ALL)
    val globalLocationMode: StateFlow<HomeGymFilterMode> = _globalLocationMode.asStateFlow()

    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    private val _recentIds = MutableStateFlow<List<String>>(emptyList())
    val recentIds: StateFlow<List<String>> = _recentIds.asStateFlow()

    private val _customExercises = MutableStateFlow<List<CatalogExercise>>(emptyList())
    val customExercises: StateFlow<List<CatalogExercise>> = _customExercises.asStateFlow()

    private val _savedWorkouts = MutableStateFlow<List<CustomWorkoutPlan>>(emptyList())
    val savedWorkouts: StateFlow<List<CustomWorkoutPlan>> = _savedWorkouts.asStateFlow()

    private val _exerciseHistory = MutableStateFlow<List<ExerciseHistoryRecord>>(emptyList())
    val exerciseHistory: StateFlow<List<ExerciseHistoryRecord>> = _exerciseHistory.asStateFlow()

    suspend fun ensurePrefsLoaded() {
        if (prefsLoaded) return
        prefsMutex.withLock {
            if (prefsLoaded) return
            withContext(Dispatchers.IO) {
                try {
                    _globalLocationMode.value = loadLocationMode()
                    _favoriteIds.value = loadFavorites()
                    _recentIds.value = loadRecents()
                    _customExercises.value = loadCustomExercises()
                    _savedWorkouts.value = loadSavedWorkouts()
                    _exerciseHistory.value = loadExerciseHistory()
                } catch (_: Exception) {
                } finally {
                    prefsLoaded = true
                }
            }
        }
    }

    suspend fun ensureIndexLoaded() {
        ensurePrefsLoaded()
        if (_isIndexLoaded.value) return
        loadMutex.withLock {
            if (_isIndexLoaded.value) return
            withContext(Dispatchers.IO) {
                try {
                    val raw = appContext.assets.open("data/exercises/index.json").bufferedReader().use { it.readText() }
                    val root = JSONObject(raw)
                    val catsArr = root.getJSONArray("categories")
                    val parsedCats = ArrayList<CatalogCategoryMeta>(catsArr.length())
                    for (i in 0 until catsArr.length()) {
                        val o = catsArr.getJSONObject(i)
                        parsedCats.add(
                            CatalogCategoryMeta(
                                id = o.getString("id"),
                                title = o.getString("title"),
                                file = o.getString("file"),
                                count = o.getInt("count"),
                                homeCount = o.optInt("homeCount", 0),
                                gymCount = o.optInt("gymCount", 0)
                            )
                        )
                    }
                    val idxArr = root.getJSONArray("searchIndex")
                    val parsedIdx = ArrayList<CatalogIndexEntry>(idxArr.length())
                    for (i in 0 until idxArr.length()) {
                        val o = idxArr.getJSONObject(i)
                        parsedIdx.add(
                            CatalogIndexEntry(
                                id = o.getString("id"),
                                name = o.getString("n"),
                                aliases = o.optJSONArray("a").toStringList(),
                                category = o.getString("c"),
                                primaryMuscles = o.optJSONArray("pm").toStringList(),
                                equipment = o.optJSONArray("eq").toStringList(),
                                location = o.getString("loc"),
                                difficulty = o.getString("d"),
                                type = o.getString("t"),
                                caloriesPerMinute = o.optDouble("cal", 6.0).toFloat(),
                                template = o.optString("tpl", "push"),
                                equipmentProp = o.optString("prop", "none"),
                                tags = o.optJSONArray("tags").toStringList()
                            )
                        )
                    }
                    _categories.value = parsedCats
                    _searchIndex.value = parsedIdx
                    _isIndexLoaded.value = true
                } catch (_: Exception) {
                    _isIndexLoaded.value = true
                }
            }
        }
    }

    /**
     * Returns combined search index (bundled 1,135+ exercises + user's custom exercises).
     */
    fun getAllIndexEntries(): List<CatalogIndexEntry> {
        val customAsIndex = _customExercises.value.map { c ->
            CatalogIndexEntry(
                id = c.id,
                name = c.name,
                aliases = c.aliases,
                category = c.category,
                primaryMuscles = c.primaryMuscles,
                equipment = c.equipment,
                location = c.location,
                difficulty = c.difficulty,
                type = c.type,
                caloriesPerMinute = c.caloriesPerMinute,
                template = c.animation.template,
                equipmentProp = c.animation.equipmentProp,
                tags = c.tags + "custom",
                isCustom = true,
                customImageUri = c.animation.imageUrl
            )
        }
        return customAsIndex + _searchIndex.value
    }

    /**
     * Lazy category loader with LRU caching. Only reads the requested JSON file from assets.
     */
    suspend fun loadCategory(categoryId: String): List<CatalogExercise> {
        synchronized(categoryCache) {
            categoryCache[categoryId]?.let { return it }
        }
        return withContext(Dispatchers.IO) {
            try {
                val raw = appContext.assets.open("data/exercises/$categoryId.json").bufferedReader().use { it.readText() }
                val root = JSONObject(raw)
                val arr = root.getJSONArray("exercises")
                val list = ArrayList<CatalogExercise>(arr.length())
                for (i in 0 until arr.length()) {
                    val ex = parseExerciseJson(arr.getJSONObject(i))
                    list.add(ex)
                }
                synchronized(categoryCache) {
                    categoryCache[categoryId] = list
                    list.forEach { exerciseByIdCache[it.id] = it }
                }
                list
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    /**
     * Resolves a full CatalogExercise by ID, loading only its category file lazily if needed.
     */
    suspend fun getExerciseById(exerciseId: String): CatalogExercise? {
        _customExercises.value.firstOrNull { it.id == exerciseId }?.let { return it }
        synchronized(categoryCache) {
            exerciseByIdCache[exerciseId]?.let { return it }
        }
        ensureIndexLoaded()
        val entry = _searchIndex.value.firstOrNull { it.id == exerciseId } ?: return null
        val catList = loadCategory(entry.category)
        return catList.firstOrNull { it.id == exerciseId }
    }

    suspend fun getExercisesByIds(ids: List<String>): List<CatalogExercise> {
        ensureIndexLoaded()
        val byCat = ids.mapNotNull { id ->
            val custom = _customExercises.value.firstOrNull { it.id == id }
            if (custom != null) return@mapNotNull null
            _searchIndex.value.firstOrNull { it.id == id }?.category
        }.distinct()
        byCat.forEach { loadCategory(it) }
        return ids.mapNotNull { getExerciseById(it) }
    }

    /**
     * Fast Fuse-style fuzzy search & multi-facet filter across 1,135+ index entries (<5ms).
     */
    fun searchAndFilter(
        query: String,
        locationMode: HomeGymFilterMode,
        categoryId: String? = null,
        muscleFilter: String? = null,
        equipmentFilter: String? = null,
        difficultyFilter: String? = null,
        typeFilter: String? = null,
        quickFilter: String? = null, // "no-equipment", "10-minute", "low-impact", "apartment-friendly", "favorites", "recent"
        sortOption: CatalogSortOption = CatalogSortOption.RELEVANCE
    ): List<CatalogIndexEntry> {
        val favs = _favoriteIds.value
        val recents = _recentIds.value
        val all = getAllIndexEntries()

        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }

        val scored = ArrayList<Pair<CatalogIndexEntry, Int>>(all.size)
        for (item in all) {
            // 1. Global Home/Gym filter
            when (locationMode) {
                HomeGymFilterMode.HOME -> if (item.location !in setOf("home", "outdoor", "office", "travel")) continue
                HomeGymFilterMode.GYM -> if (item.location != "gym" && !item.isCustom) continue
                HomeGymFilterMode.ALL -> Unit
            }

            // 2. Category / Muscle / Equipment / Difficulty / Type
            if (categoryId != null && item.category != categoryId) continue
            if (muscleFilter != null && !item.primaryMuscles.any { it.equals(muscleFilter, ignoreCase = true) }) continue
            if (equipmentFilter != null && !item.equipment.any { it.equals(equipmentFilter, ignoreCase = true) }) continue
            if (difficultyFilter != null && !item.difficulty.equals(difficultyFilter, ignoreCase = true)) continue
            if (typeFilter != null && !item.type.equals(typeFilter, ignoreCase = true)) continue

            // 3. Quick filters
            when (quickFilter) {
                "no-equipment" -> if (!(item.equipment.size == 1 && item.equipment.first() == "none") && "no-equipment" !in item.tags) continue
                "10-minute" -> if ("10-minute" !in item.tags) continue
                "low-impact" -> if ("low-impact" !in item.tags && "silent" !in item.tags) continue
                "apartment-friendly" -> if ("apartment-friendly" !in item.tags && "silent" !in item.tags) continue
                "favorites" -> if (item.id !in favs) continue
                "recent" -> if (item.id !in recents) continue
            }

            // 4. Fuzzy / token score
            val score = if (tokens.isEmpty()) {
                if (quickFilter == "recent") 1000 - recents.indexOf(item.id).coerceAtLeast(0) else 10
            } else {
                computeFuzzyScore(item, tokens)
            }
            if (score > 0) {
                scored.add(item to score)
            }
        }

        return when (sortOption) {
            CatalogSortOption.RELEVANCE -> scored.sortedWith(compareByDescending<Pair<CatalogIndexEntry, Int>> { it.second }.thenBy { it.first.name }).map { it.first }
            CatalogSortOption.NAME_ASC -> scored.map { it.first }.sortedBy { it.name }
            CatalogSortOption.DIFFICULTY_ASC -> {
                val rank = mapOf("beginner" to 0, "intermediate" to 1, "advanced" to 2)
                scored.map { it.first }.sortedWith(compareBy<CatalogIndexEntry> { rank[it.difficulty] ?: 1 }.thenBy { it.name })
            }
            CatalogSortOption.CALORIES_DESC -> scored.map { it.first }.sortedByDescending { it.caloriesPerMinute }
            CatalogSortOption.FAVORITES_FIRST -> scored.map { it.first }.sortedWith(compareByDescending<CatalogIndexEntry> { it.id in favs }.thenBy { it.name })
        }
    }

    private fun computeFuzzyScore(item: CatalogIndexEntry, tokens: List<String>): Int {
        val nameLower = item.name.lowercase()
        val aliasesLower = item.aliases.joinToString(" ").lowercase()
        val haystack = buildString {
            append(nameLower).append(' ')
            append(aliasesLower).append(' ')
            append(item.category).append(' ')
            append(item.primaryMuscles.joinToString(" ")).append(' ')
            append(item.equipment.joinToString(" ")).append(' ')
            append(item.tags.joinToString(" "))
        }

        var total = 0
        for (tok in tokens) {
            val pts = when {
                nameLower.startsWith(tok) -> 120
                nameLower.contains(tok) -> 90
                aliasesLower.contains(tok) -> 75
                haystack.contains(tok) -> 45
                tok.length >= 4 && fuzzySubsequenceMatch(tok, nameLower) -> 28
                else -> 0
            }
            if (pts == 0) return 0
            total += pts
        }
        return total
    }

    private fun fuzzySubsequenceMatch(query: String, target: String): Boolean {
        // Lightweight typo tolerance: allow 1 character skip/mismatch in words of length >= 4
        val words = target.split(' ', '-')
        for (w in words) {
            if (kotlin.math.abs(w.length - query.length) > 2) continue
            var matches = 0
            var qi = 0
            var wi = 0
            while (qi < query.length && wi < w.length) {
                if (query[qi] == w[wi]) {
                    matches++
                    qi++
                    wi++
                } else {
                    wi++
                }
            }
            if (matches >= query.length - 1) return true
        }
        return false
    }

    // --- State mutations ---

    fun setGlobalLocationMode(mode: HomeGymFilterMode) {
        _globalLocationMode.value = mode
        prefs.edit().putString("global_location_mode", mode.name).apply()
    }

    fun toggleFavorite(exerciseId: String) {
        val next = _favoriteIds.value.toMutableSet()
        if (!next.add(exerciseId)) next.remove(exerciseId)
        _favoriteIds.value = next
        prefs.edit().putStringSet("favorite_ids", next).apply()
    }

    fun recordRecentlyUsed(exerciseId: String) {
        val next = (_recentIds.value.filterNot { it == exerciseId }.take(29)).toMutableList()
        next.add(0, exerciseId)
        _recentIds.value = next
        prefs.edit().putString("recent_ids", next.joinToString(",")).apply()
    }

    fun addCustomExercise(
        name: String,
        primaryMuscle: String,
        equipment: String,
        location: String,
        difficulty: String,
        isTimed: Boolean,
        notes: String,
        template: String,
        mediaUri: String
    ): CatalogExercise {
        val id = "custom_${UUID.randomUUID().toString().take(8)}"
        val isVideo = mediaUri.contains("video", ignoreCase = true) || mediaUri.endsWith(".mp4", ignoreCase = true)
        val ex = CatalogExercise(
            id = id,
            name = name.trim(),
            aliases = listOf("Custom"),
            category = primaryMuscle.lowercase().replace(" ", "-"),
            primaryMuscles = listOf(primaryMuscle.lowercase()),
            secondaryMuscles = emptyList(),
            location = location.lowercase(),
            equipment = listOf(equipment.lowercase()),
            difficulty = difficulty.lowercase(),
            type = if (isTimed) "timed" else "reps",
            defaultSets = 3,
            defaultRepsOrSeconds = if (isTimed) 40 else 12,
            restSeconds = 60,
            caloriesPerMinute = 6.5f,
            mechanics = "compound",
            force = "push",
            formCues = if (notes.isNotBlank()) listOf(notes, "Maintain controlled tempo", "Breathe rhythmically") else listOf("Keep neutral spine", "Control both phases", "Breathe steadily"),
            commonMistakes = listOf("Rushing repetitions", "Using momentum"),
            animation = CatalogAnimationConfig(
                engine = if (isVideo) "video" else "skeleton",
                template = template,
                equipmentProp = if (equipment.lowercase() == "none") "none" else equipment.lowercase(),
                imageUrl = if (!isVideo) mediaUri else "",
                videoUrl = if (isVideo) mediaUri else ""
            ),
            tags = listOf("custom", location.lowercase(), difficulty.lowercase()),
            notes = notes,
            isCustom = true
        )
        val updated = listOf(ex) + _customExercises.value
        _customExercises.value = updated
        saveCustomExercises(updated)
        return ex
    }

    fun deleteCustomExercise(exerciseId: String) {
        val updated = _customExercises.value.filterNot { it.id == exerciseId }
        _customExercises.value = updated
        saveCustomExercises(updated)
    }

    fun saveCustomWorkoutPlan(plan: CustomWorkoutPlan) {
        val existing = _savedWorkouts.value.filterNot { it.id == plan.id }
        val updated = listOf(plan) + existing
        _savedWorkouts.value = updated
        persistSavedWorkouts(updated)
    }

    fun duplicateCustomWorkoutPlan(planId: String): CustomWorkoutPlan? {
        val src = _savedWorkouts.value.firstOrNull { it.id == planId } ?: return null
        val copy = src.copy(
            id = "wk_${UUID.randomUUID().toString().take(8)}",
            title = "${src.title} (Copy)",
            createdAtMillis = System.currentTimeMillis()
        )
        saveCustomWorkoutPlan(copy)
        return copy
    }

    fun deleteCustomWorkoutPlan(planId: String) {
        val updated = _savedWorkouts.value.filterNot { it.id == planId }
        _savedWorkouts.value = updated
        persistSavedWorkouts(updated)
    }

    fun logExerciseHistory(
        exerciseId: String,
        exerciseName: String,
        weightKg: Float,
        reps: Int,
        sets: Int,
        notes: String = ""
    ): ExerciseHistoryRecord {
        val rec = ExerciseHistoryRecord(
            id = "hist_${UUID.randomUUID().toString().take(8)}",
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            timestampMillis = System.currentTimeMillis(),
            weightKg = weightKg,
            reps = reps,
            sets = sets,
            notes = notes
        )
        val updated = listOf(rec) + _exerciseHistory.value
        _exerciseHistory.value = updated
        persistExerciseHistory(updated)
        recordRecentlyUsed(exerciseId)
        return rec
    }

    fun getHistoryForExercise(exerciseId: String): List<ExerciseHistoryRecord> =
        _exerciseHistory.value.filter { it.exerciseId == exerciseId }.sortedByDescending { it.timestampMillis }

    // --- Persistence helpers ---

    private fun loadLocationMode(): HomeGymFilterMode {
        val saved = prefs.getString("global_location_mode", HomeGymFilterMode.ALL.name)
        return HomeGymFilterMode.entries.firstOrNull { it.name == saved } ?: HomeGymFilterMode.ALL
    }

    private fun loadFavorites(): Set<String> =
        prefs.getStringSet("favorite_ids", emptySet()) ?: emptySet()

    private fun loadRecents(): List<String> =
        prefs.getString("recent_ids", "")?.split(",")?.filter { it.isNotBlank() } ?: emptyList()

    private fun loadCustomExercises(): List<CatalogExercise> {
        val raw = prefs.getString("custom_exercises_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { parseExerciseJson(arr.getJSONObject(it), forceCustom = true) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCustomExercises(list: List<CatalogExercise>) {
        val arr = JSONArray()
        list.forEach { ex ->
            arr.put(JSONObject().apply {
                put("id", ex.id)
                put("name", ex.name)
                put("aliases", JSONArray(ex.aliases))
                put("category", ex.category)
                put("primaryMuscles", JSONArray(ex.primaryMuscles))
                put("secondaryMuscles", JSONArray(ex.secondaryMuscles))
                put("location", ex.location)
                put("equipment", JSONArray(ex.equipment))
                put("difficulty", ex.difficulty)
                put("type", ex.type)
                put("defaultSets", ex.defaultSets)
                put("defaultRepsOrSeconds", ex.defaultRepsOrSeconds)
                put("restSeconds", ex.restSeconds)
                put("caloriesPerMinute", ex.caloriesPerMinute.toDouble())
                put("mechanics", ex.mechanics)
                put("force", ex.force)
                put("formCues", JSONArray(ex.formCues))
                put("commonMistakes", JSONArray(ex.commonMistakes))
                put("tags", JSONArray(ex.tags))
                put("notes", ex.notes)
                put("animation", JSONObject().apply {
                    put("engine", ex.animation.engine)
                    put("template", ex.animation.template)
                    put("equipmentProp", ex.animation.equipmentProp)
                    put("imageUrl", ex.animation.imageUrl)
                    put("videoUrl", ex.animation.videoUrl)
                })
            })
        }
        prefs.edit().putString("custom_exercises_json", arr.toString()).apply()
    }

    private fun loadSavedWorkouts(): List<CustomWorkoutPlan> {
        val raw = prefs.getString("saved_workouts_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val itemsArr = o.getJSONArray("exercises")
                val items = (0 until itemsArr.length()).map { j ->
                    val itObj = itemsArr.getJSONObject(j)
                    CustomWorkoutExerciseItem(
                        uid = itObj.getString("uid"),
                        exerciseId = itObj.getString("exerciseId"),
                        exerciseName = itObj.getString("exerciseName"),
                        category = itObj.optString("category", "full-body"),
                        sets = itObj.optInt("sets", 3),
                        repsOrSeconds = itObj.optInt("repsOrSeconds", 12),
                        restSeconds = itObj.optInt("restSeconds", 60),
                        isTimed = itObj.optBoolean("isTimed", false),
                        template = itObj.optString("template", "push"),
                        equipmentProp = itObj.optString("equipmentProp", "none"),
                        supersetGroup = itObj.optString("supersetGroup", "")
                    )
                }
                CustomWorkoutPlan(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    description = o.optString("description", ""),
                    location = o.optString("location", "all"),
                    estimatedMinutes = o.optInt("estimatedMinutes", 30),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    exercises = items
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistSavedWorkouts(list: List<CustomWorkoutPlan>) {
        val arr = JSONArray()
        list.forEach { w ->
            arr.put(JSONObject().apply {
                put("id", w.id)
                put("title", w.title)
                put("description", w.description)
                put("location", w.location)
                put("estimatedMinutes", w.estimatedMinutes)
                put("createdAtMillis", w.createdAtMillis)
                put("exercises", JSONArray().apply {
                    w.exercises.forEach { it ->
                        put(JSONObject().apply {
                            put("uid", it.uid)
                            put("exerciseId", it.exerciseId)
                            put("exerciseName", it.exerciseName)
                            put("category", it.category)
                            put("sets", it.sets)
                            put("repsOrSeconds", it.repsOrSeconds)
                            put("restSeconds", it.restSeconds)
                            put("isTimed", it.isTimed)
                            put("template", it.template)
                            put("equipmentProp", it.equipmentProp)
                            put("supersetGroup", it.supersetGroup)
                        })
                    }
                })
            })
        }
        prefs.edit().putString("saved_workouts_json", arr.toString()).apply()
    }

    private fun loadExerciseHistory(): List<ExerciseHistoryRecord> {
        val raw = prefs.getString("exercise_history_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ExerciseHistoryRecord(
                    id = o.getString("id"),
                    exerciseId = o.getString("exerciseId"),
                    exerciseName = o.getString("exerciseName"),
                    timestampMillis = o.getLong("timestampMillis"),
                    weightKg = o.optDouble("weightKg", 0.0).toFloat(),
                    reps = o.optInt("reps", 10),
                    sets = o.optInt("sets", 3),
                    notes = o.optString("notes", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistExerciseHistory(list: List<ExerciseHistoryRecord>) {
        val arr = JSONArray()
        list.take(500).forEach { h ->
            arr.put(JSONObject().apply {
                put("id", h.id)
                put("exerciseId", h.exerciseId)
                put("exerciseName", h.exerciseName)
                put("timestampMillis", h.timestampMillis)
                put("weightKg", h.weightKg.toDouble())
                put("reps", h.reps)
                put("sets", h.sets)
                put("notes", h.notes)
            })
        }
        prefs.edit().putString("exercise_history_json", arr.toString()).apply()
    }

    private fun parseExerciseJson(o: JSONObject, forceCustom: Boolean = false): CatalogExercise {
        val animObj = o.optJSONObject("animation") ?: JSONObject()
        return CatalogExercise(
            id = o.getString("id"),
            name = o.getString("name"),
            aliases = o.optJSONArray("aliases").toStringList(),
            category = o.optString("category", "full-body"),
            primaryMuscles = o.optJSONArray("primaryMuscles").toStringList(),
            secondaryMuscles = o.optJSONArray("secondaryMuscles").toStringList(),
            location = o.optString("location", "home"),
            equipment = o.optJSONArray("equipment").toStringList().ifEmpty { listOf("none") },
            difficulty = o.optString("difficulty", "beginner"),
            type = o.optString("type", "reps"),
            defaultSets = o.optInt("defaultSets", 3),
            defaultRepsOrSeconds = o.optInt("defaultRepsOrSeconds", 12),
            restSeconds = o.optInt("restSeconds", 60),
            caloriesPerMinute = o.optDouble("caloriesPerMinute", 6.0).toFloat(),
            mechanics = o.optString("mechanics", "compound"),
            force = o.optString("force", "push"),
            formCues = o.optJSONArray("formCues").toStringList(),
            commonMistakes = o.optJSONArray("commonMistakes").toStringList(),
            easierVariationId = o.optString("easierVariationId", "").takeIf { it.isNotBlank() && it != "null" },
            harderVariationId = o.optString("harderVariationId", "").takeIf { it.isNotBlank() && it != "null" },
            animation = CatalogAnimationConfig(
                engine = animObj.optString("engine", "skeleton"),
                template = animObj.optString("template", "push"),
                stanceWidth = animObj.optString("stanceWidth", "standard"),
                grip = animObj.optString("grip", "standard"),
                rangeScale = animObj.optDouble("rangeScale", 1.0).toFloat(),
                tempo = animObj.optString("tempo", "2-1-2"),
                defaultView = animObj.optString("defaultView", "side"),
                equipmentProp = animObj.optString("equipmentProp", "none"),
                imageUrl = animObj.optString("imageUrl", ""),
                lottieUrl = animObj.optString("lottieUrl", ""),
                videoUrl = animObj.optString("videoUrl", "")
            ),
            tags = o.optJSONArray("tags").toStringList(),
            notes = o.optString("notes", ""),
            isCustom = forceCustom
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        val out = ArrayList<String>(length())
        for (i in 0 until length()) {
            val s = optString(i, "")
            if (s.isNotBlank()) out.add(s)
        }
        return out
    }

    companion object {
        @Volatile
        private var INSTANCE: ScalableExerciseRepository? = null

        fun getInstance(context: Context): ScalableExerciseRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: ScalableExerciseRepository(context).also { INSTANCE = it }
            }
    }
}
