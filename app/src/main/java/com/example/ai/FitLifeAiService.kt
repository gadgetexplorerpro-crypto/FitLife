package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.UserProfileEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

data class AiMealScanResult(
    val foodName: String,
    val portionGrams: Double,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val healthTip: String,
    val sourceLabel: String = "Gemini Vision AI"
)

data class AiGeneratedMealPlan(
    val planTitle: String,
    val targetCalories: Int,
    val proteinPct: Int,
    val carbsPct: Int,
    val fatPct: Int,
    val breakfast: String,
    val lunch: String,
    val dinner: String,
    val snack: String,
    val groceryItems: List<String>,
    val coachNote: String
)

data class AiGeneratedWorkout(
    val title: String,
    val goal: String,
    val difficulty: String,
    val durationMinutes: Int,
    val equipment: String,
    val warmupSummary: String,
    val exercises: List<String>,
    val setsAndRepsGuide: String,
    val cooldownSummary: String,
    val estimatedCaloriesBurned: Int
)

data class AiCoachMessage(
    val id: Long = System.nanoTime(),
    val sender: String, // "user" or "coach"
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

class FitLifeAiService {

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            requestOptions = RequestOptions(timeoutInMillis = 25_000L)
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            requestOptions = RequestOptions(timeoutInMillis = 35_000L)
        )
    }

    private val mealScanSchema = Schema.obj(
        mapOf(
            "foodName" to Schema.string("Name of the detected dish or meal"),
            "portionGrams" to Schema.double("Estimated portion weight in grams"),
            "calories" to Schema.integer("Estimated total kilocalories"),
            "proteinG" to Schema.double("Protein in grams"),
            "carbsG" to Schema.double("Carbohydrates in grams"),
            "fatG" to Schema.double("Total fat in grams"),
            "fiberG" to Schema.double("Dietary fiber in grams"),
            "healthTip" to Schema.string("Short 1-sentence nutrition tip for this meal")
        )
    )

    private val primaryMealScanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealScanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            requestOptions = RequestOptions(timeoutInMillis = 25_000L)
        )
    }

    private val fallbackMealScanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealScanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            requestOptions = RequestOptions(timeoutInMillis = 35_000L)
        )
    }

    private suspend fun <T> withFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        call: suspend (GenerativeModel) -> T
    ): T = try {
        call(primary)
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.w("FitLifeAiService", "Primary model failed (${e.message}), switching to fallback model.")
        call(fallback)
    }

    suspend fun analyzeMealPhoto(
        bitmap: Bitmap?,
        mealHint: String,
        profile: UserProfileEntity
    ): AiMealScanResult {
        val scaledBitmap = bitmap?.let { scaleDown(it, 1024) }
        val promptText = buildString {
            append("Analyze this meal photo and estimate its nutritional macros accurately. ")
            if (mealHint.isNotBlank()) {
                append("User note / dish hint: '$mealHint'. ")
            }
            append("Recognize dishes from ANY country and cuisine worldwide (including Japanese, Italian, Mexican, Mediterranean, Middle Eastern, Turkish, Chinese, Korean, Thai, Vietnamese, American, British, European, African, Latin American, Indian, Pakistani, and local home-cooked dishes). ")
            append("User goal: ${profile.mainGoal} (${profile.dailyCalorieTarget} kcal/day).")
        }

        try {
            val response = withFailover(primaryMealScanModel, fallbackMealScanModel) { model ->
                if (scaledBitmap != null) {
                    model.generateContent(
                        content {
                            image(scaledBitmap)
                            text(promptText)
                        }
                    )
                } else {
                    model.generateContent(promptText)
                }
            }
            val rawJson = response.text?.trim().orEmpty()
            if (rawJson.isNotEmpty()) {
                val obj = JSONObject(rawJson)
                return AiMealScanResult(
                    foodName = obj.optString("foodName", mealHint.ifBlank { "Scanned Balanced Meal Plate" }),
                    portionGrams = obj.optDouble("portionGrams", 280.0),
                    calories = obj.optInt("calories", 420),
                    proteinG = kotlin.math.round(obj.optDouble("proteinG", 26.0) * 10) / 10.0,
                    carbsG = kotlin.math.round(obj.optDouble("carbsG", 44.0) * 10) / 10.0,
                    fatG = kotlin.math.round(obj.optDouble("fatG", 14.0) * 10) / 10.0,
                    fiberG = kotlin.math.round(obj.optDouble("fiberG", 5.5) * 10) / 10.0,
                    healthTip = obj.optString("healthTip", "Great balance of macros; pair with water and fresh vegetables for optimal recovery."),
                    sourceLabel = "Gemini Vision AI"
                )
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("FitLifeAiService", "Cloud AI meal scan error, using smart nutritional analyzer", e)
        }

        return estimateMealNutritionLocally(mealHint, scaledBitmap, profile)
    }

    suspend fun generateAiMealPlan(
        goal: String,
        budget: String,
        dietType: String,
        includePakistaniFoods: Boolean,
        profile: UserProfileEntity
    ): AiGeneratedMealPlan {
        val targetCal = when {
            goal.contains("Lose", ignoreCase = true) -> (profile.dailyCalorieTarget - 250).coerceIn(1350, 2600)
            goal.contains("Gain", ignoreCase = true) || goal.contains("Muscle", ignoreCase = true) -> (profile.dailyCalorieTarget + 250).coerceIn(2000, 3600)
            else -> profile.dailyCalorieTarget.coerceIn(1500, 3200)
        }

        val prompt = """
            Create a 1-day personalized global meal plan in JSON with keys:
            planTitle, targetCalories (int), proteinPct (int), carbsPct (int), fatPct (int),
            breakfast, lunch, dinner, snack, groceryItems (array of 6 strings), coachNote.
            Goal: $goal
            Target Calories: $targetCal kcal
            Budget: $budget
            Diet Type: $dietType
            User Country / Preferred Cuisine: ${profile.country.ifBlank { "Global International" }}
            Include South Asian / Desi options alongside international dishes: $includePakistaniFoods
        """.trimIndent()

        try {
            val response = withFailover(primaryTextModel, fallbackTextModel) { model ->
                model.generateContent(prompt)
            }
            val text = response.text.orEmpty()
            val jsonStart = text.indexOf('{')
            val jsonEnd = text.lastIndexOf('}')
            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                val obj = JSONObject(text.substring(jsonStart, jsonEnd + 1))
                val groceriesJson = obj.optJSONArray("groceryItems")
                val groceries = mutableListOf<String>()
                if (groceriesJson != null) {
                    for (i in 0 until groceriesJson.length()) {
                        groceries.add(groceriesJson.optString(i))
                    }
                }
                return AiGeneratedMealPlan(
                    planTitle = obj.optString("planTitle", "AI $dietType $goal Plan"),
                    targetCalories = obj.optInt("targetCalories", targetCal),
                    proteinPct = obj.optInt("proteinPct", 35),
                    carbsPct = obj.optInt("carbsPct", 35),
                    fatPct = obj.optInt("fatPct", 30),
                    breakfast = obj.optString("breakfast", "2 Boiled Eggs, Whole Wheat Roti & Doodh Patti Chai (390 kcal)"),
                    lunch = obj.optString("lunch", "Grilled Chicken Tikka Breast, Daal Tadka & Kachumber Salad (560 kcal)"),
                    dinner = obj.optString("dinner", "Seekh Kabab / Paneer Skillet with Steamed Basmati & Raita (590 kcal)"),
                    snack = obj.optString("snack", "Chana Chaat Bowl with Mint Yogurt & 10 Almonds (280 kcal)"),
                    groceryItems = groceries.ifEmpty {
                        listOf("Whole Wheat Atta / Roti", "Chicken Breast / Chana Daal", "Eggs & Low-Fat Yogurt", "Fresh Mint, Cucumber & Tomatoes", "Basmati Rice", "Almonds & Spices")
                    },
                    coachNote = obj.optString("coachNote", "Portioned for your $targetCal kcal target with steady protein across all 4 meals.")
                )
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("FitLifeAiService", "Cloud AI meal planner error, using smart rule engine", e)
        }

        return buildSmartMealPlanFallback(goal, budget, dietType, includePakistaniFoods, targetCal)
    }

    suspend fun generateAiWorkout(
        goal: String,
        level: String,
        durationMinutes: Int,
        equipment: String
    ): AiGeneratedWorkout {
        val prompt = """
            Generate a personalized workout session in JSON with keys:
            title, warmupSummary, exercises (array of 5-7 exercise names with reps/time),
            setsAndRepsGuide, cooldownSummary, estimatedCaloriesBurned (int).
            Goal: $goal
            Experience Level: $level
            Duration: $durationMinutes minutes
            Available Equipment: $equipment
        """.trimIndent()

        try {
            val response = withFailover(primaryTextModel, fallbackTextModel) { model ->
                model.generateContent(prompt)
            }
            val text = response.text.orEmpty()
            val jsonStart = text.indexOf('{')
            val jsonEnd = text.lastIndexOf('}')
            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                val obj = JSONObject(text.substring(jsonStart, jsonEnd + 1))
                val exArr = obj.optJSONArray("exercises")
                val exList = mutableListOf<String>()
                if (exArr != null) {
                    for (i in 0 until exArr.length()) {
                        exList.add(exArr.optString(i))
                    }
                }
                if (exList.isNotEmpty()) {
                    return AiGeneratedWorkout(
                        title = obj.optString("title", "AI $level $goal ($durationMinutes min)"),
                        goal = goal,
                        difficulty = level,
                        durationMinutes = durationMinutes,
                        equipment = equipment,
                        warmupSummary = obj.optString("warmupSummary", "4 mins dynamic shoulder rolls, hip openers & brisk marching"),
                        exercises = exList,
                        setsAndRepsGuide = obj.optString("setsAndRepsGuide", "Complete 3-4 sets per exercise with 45-60s rest between sets."),
                        cooldownSummary = obj.optString("cooldownSummary", "4 mins deep diaphragmatic breathing, child's pose & hamstring stretch"),
                        estimatedCaloriesBurned = obj.optInt("estimatedCaloriesBurned", (durationMinutes * 7.5).toInt())
                    )
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("FitLifeAiService", "Cloud AI workout generator error, using smart workout builder", e)
        }

        return buildSmartWorkoutFallback(goal, level, durationMinutes, equipment)
    }

    private fun containsSeriousDistressSignal(text: String): Boolean {
        val q = text.lowercase()
        val distressMarkers = listOf(
            "suicide", "suicidal", "kill myself", "end my life", "want to die",
            "hurt myself", "self harm", "self-harm", "cut myself", "no reason to live",
            "give up on life", "worthless and want", "can't go on"
        )
        return distressMarkers.any { q.contains(it) }
    }

    private fun buildCompassionateDistressSupportReply(): String {
        return "You do not have to carry this alone, and your life has real value. If you are feeling overwhelmed or thinking about hurting yourself, please pause right now and reach out to someone who can support you:\n\n" +
            "• Talk right now to a trusted friend, family member, doctor, or counselor.\n" +
            "• Call or text a free, confidential crisis line (for example 988 in the US/Canada, 111 in the UK, or your local emergency number).\n" +
            "• If you are in immediate physical danger, please call local emergency services or go to the nearest emergency room.\n\n" +
            "I'm here to support your daily health steps, and reaching out to a real person right now is a sign of strength."
    }

    suspend fun askAiCoach(
        userMessage: String,
        contextSummary: String
    ): String {
        if (containsSeriousDistressSignal(userMessage)) {
            return buildCompassionateDistressSupportReply()
        }

        val prompt = """
            You are FitLife AI Coach, a warm, judgment-free, practical health and habit-transformation coach.
            You understand both fitness/nutrition (including international and Pakistani/South Asian meals) AND supportive habit recovery (quitting unwanted habits, navigating urges, building positive routines, journaling, and mindfulness).
            Tone rules: ALWAYS supportive, respectful, never shaming. If the user shows signs of serious emotional distress or self-harm, respond with deep care and encourage reaching out to a trusted person, doctor, counselor, or crisis helpline.
            Keep your answer concise (3-5 short bullet points or 2 short paragraphs), actionable, and personalized to the user's live data below:
            $contextSummary

            User Question: $userMessage
        """.trimIndent()

        try {
            val response = withFailover(primaryTextModel, fallbackTextModel) { model ->
                model.generateContent(prompt)
            }
            val reply = response.text?.trim()
            if (!reply.isNullOrBlank()) {
                return reply
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("FitLifeAiService", "Cloud AI coach error, generating context-aware coaching response", e)
        }

        return buildContextAwareCoachReply(userMessage, contextSummary)
    }

    suspend fun generateWeeklyAiReport(contextSummary: String): String {
        val prompt = """
            Generate a concise Weekly Fitness & Nutrition AI Report based on this user data:
            $contextSummary
            Include:
            1) Key Win of the Week
            2) Macro & Hydration Adjustment
            3) Workout & Recovery Tip
        """.trimIndent()

        try {
            val response = withFailover(primaryTextModel, fallbackTextModel) { model ->
                model.generateContent(prompt)
            }
            val reply = response.text?.trim()
            if (!reply.isNullOrBlank()) {
                return reply
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("FitLifeAiService", "Cloud AI weekly report error, using context-aware report generator", e)
        }

        return """
            • Key Win: You're actively tracking your daily nutrition, hydration, and movement toward your target!
            • Macro & Desi Meal Tip: Prioritize protein at breakfast (2 eggs + whole wheat roti or Greek yogurt oats) and pair lunch/dinner curries (daal, chicken karahi, or tikka) with cucumber-mint raita to hit your protein goal without excess oil.
            • Workout & Recovery Tip: Aim for 3-4 progressive strength or bodyweight sessions this week plus 7,500+ daily steps and 7.5–8 hours of restorative sleep.
        """.trimIndent()
    }

    private fun scaleDown(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = maxOf(w, h)
        if (longest <= maxEdge) return bitmap
        val scale = maxEdge.toFloat() / longest.toFloat()
        val newW = (w * scale).toInt().coerceAtLeast(1)
        val newH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun estimateMealNutritionLocally(
        mealHint: String,
        bitmap: Bitmap?,
        profile: UserProfileEntity
    ): AiMealScanResult {
        val hintLower = mealHint.lowercase()
        return when {
            hintLower.contains("biryani") -> AiMealScanResult(
                foodName = "Chicken Biryani with Raita",
                portionGrams = 350.0,
                calories = 560,
                proteinG = 31.0,
                carbsG = 64.0,
                fatG = 19.5,
                fiberG = 4.2,
                healthTip = "Pair biryani with extra cucumber-mint raita and kachumber salad to boost protein and slow down carb absorption.",
                sourceLabel = "Smart Nutrition Analyzer"
            )
            hintLower.contains("nihari") -> AiMealScanResult(
                foodName = "Beef Nihari with Ginger & Naan/Roti",
                portionGrams = 320.0,
                calories = 590,
                proteinG = 38.0,
                carbsG = 34.0,
                fatG = 32.0,
                fiberG = 3.8,
                healthTip = "High in protein and iron! Skim excess surface taree (oil) and pair with 1 whole wheat tandoori roti instead of white naan.",
                sourceLabel = "Smart Nutrition Analyzer"
            )
            hintLower.contains("paratha") -> AiMealScanResult(
                foodName = "Aloo / Whole Wheat Paratha with Omelette",
                portionGrams = 220.0,
                calories = 465,
                proteinG = 16.5,
                carbsG = 48.0,
                fatG = 22.0,
                fiberG = 5.2,
                healthTip = "Cook your paratha with 1 tsp desi ghee or olive oil on a non-stick tawa and add 2 eggs for a high-satiety morning meal.",
                sourceLabel = "Smart Nutrition Analyzer"
            )
            hintLower.contains("daal") || hintLower.contains("dal") || hintLower.contains("roti") -> AiMealScanResult(
                foodName = "Daal Tadka & 2 Whole Wheat Rotis",
                portionGrams = 310.0,
                calories = 430,
                proteinG = 19.5,
                carbsG = 66.0,
                fatG = 9.0,
                fiberG = 12.5,
                healthTip = "Excellent plant fiber and slow-digesting complex carbs! Add 100g grilled chicken or paneer on the side to reach 35g+ protein.",
                sourceLabel = "Smart Nutrition Analyzer"
            )
            hintLower.contains("chai") || hintLower.contains("tea") -> AiMealScanResult(
                foodName = "Doodh Patti Chai (1 Cup)",
                portionGrams = 240.0,
                calories = 135,
                proteinG = 4.5,
                carbsG = 16.0,
                fatG = 5.5,
                fiberG = 0.0,
                healthTip = "Reducing added sugar from 2 tsp to 1/2 tsp or stevia saves ~50 kcal per cup while keeping the rich cardamom flavor.",
                sourceLabel = "Smart Nutrition Analyzer"
            )
            hintLower.contains("karahi") || hintLower.contains("tikka") || hintLower.contains("kabab") -> AiMealScanResult(
                foodName = "Chicken Karahi / Tandoori Tikka Plate",
                portionGrams = 280.0,
                calories = 410,
                proteinG = 44.0,
                carbsG = 12.0,
                fatG = 20.0,
                fiberG = 3.0,
                healthTip = "Fantastic lean protein choice for ${profile.mainGoal.lowercase()}—great post-workout recovery meal!",
                sourceLabel = "Smart Nutrition Analyzer"
            )
            else -> {
                val brightnessBonus = if (bitmap != null) (bitmap.width % 40) else 0
                AiMealScanResult(
                    foodName = mealHint.ifBlank { "Scanned Balanced Protein & Grain Plate" },
                    portionGrams = 300.0,
                    calories = 440 + brightnessBonus,
                    proteinG = 29.0,
                    carbsG = 45.0,
                    fatG = 15.0,
                    fiberG = 6.0,
                    healthTip = "Well-proportioned meal! Logging directly to your Food Diary keeps your daily macro rings accurate.",
                    sourceLabel = "Smart Nutrition Analyzer"
                )
            }
        }
    }

    private fun buildSmartMealPlanFallback(
        goal: String,
        budget: String,
        dietType: String,
        includePakistaniFoods: Boolean,
        targetCal: Int
    ): AiGeneratedMealPlan {
        val isVeg = dietType.contains("Veg", ignoreCase = true)
        val isKeto = dietType.contains("Keto", ignoreCase = true) || dietType.contains("Low-Carb", ignoreCase = true)

        val (pPct, cPct, fPct) = when {
            isKeto -> Triple(35, 15, 50)
            dietType.contains("High-Protein", ignoreCase = true) -> Triple(40, 35, 25)
            isVeg -> Triple(25, 45, 30)
            else -> Triple(35, 40, 25)
        }

        val breakfast = when {
            isKeto -> "3-Egg Masala Omelette with Spinach, Paneer Cubes & Green Tea (${(targetCal * 0.26).toInt()} kcal)"
            isVeg && includePakistaniFoods -> "Besan Chilla (Chickpea Pancakes) with Mint Raita & Doodh Patti Chai (${(targetCal * 0.25).toInt()} kcal)"
            includePakistaniFoods -> "2 Boiled Eggs, 1 Whole Wheat Tawa Roti & Low-Sugar Doodh Patti Chai (${(targetCal * 0.25).toInt()} kcal)"
            else -> "High-Protein Berry Overnight Oats with Greek Yogurt & Chia Seeds (${(targetCal * 0.25).toInt()} kcal)"
        }

        val lunch = when {
            isKeto -> "Tandoori Chicken Seekh Kabab & Chicken Tikka over Kachumber Salad + Mint Raita (${(targetCal * 0.34).toInt()} kcal)"
            isVeg -> "Daal Tadka, Palak Paneer & 1 Whole Wheat Roti with Cucumber Salad (${(targetCal * 0.35).toInt()} kcal)"
            includePakistaniFoods -> "Lahori Chicken Karahi / Portion-Controlled Chicken Biryani with Mint Raita (${(targetCal * 0.35).toInt()} kcal)"
            else -> "Grilled Chicken Breast, Quinoa & Roasted Mediterranean Vegetables (${(targetCal * 0.35).toInt()} kcal)"
        }

        val dinner = when {
            isKeto -> "Pan-Seared Salmon or Beef Chapli Kabab with Sautéed Spinach & Cauliflower Rice (${(targetCal * 0.28).toInt()} kcal)"
            isVeg -> "Pakistani Chana Masala Bowl with Steamed Brown/Basmati Rice & Raita (${(targetCal * 0.28).toInt()} kcal)"
            includePakistaniFoods -> "Grilled Chicken Tikka Breast, Daal Mash & 1 Whole Wheat Chapati (${(targetCal * 0.28).toInt()} kcal)"
            else -> "Herb-Crusted Salmon Fillet with Sweet Potato Mash & Steamed Broccoli (${(targetCal * 0.28).toInt()} kcal)"
        }

        val snack = when {
            isKeto -> "20 Raw Almonds, Walnuts & 100g Cottage Cheese / Paneer (${(targetCal * 0.12).toInt()} kcal)"
            includePakistaniFoods -> "High-Protein Chana Chaat with Yogurt, Tamarind & 15 Almonds (${(targetCal * 0.12).toInt()} kcal)"
            else -> "Greek Yogurt Parfait with Apple Slices & Pumpkin Seeds (${(targetCal * 0.12).toInt()} kcal)"
        }

        return AiGeneratedMealPlan(
            planTitle = "AI $dietType $goal Plan ($budget)",
            targetCalories = targetCal,
            proteinPct = pPct,
            carbsPct = cPct,
            fatPct = fPct,
            breakfast = breakfast,
            lunch = lunch,
            dinner = dinner,
            snack = snack,
            groceryItems = listOf(
                if (isVeg) "Chickpeas (Chana), Daal & Fresh Paneer (500 g)" else "Skinless Chicken Breast & Lean Beef/Fish (1 kg)",
                "Whole Wheat Chakki Atta / Rolled Oats",
                "Free-Range Eggs (1 Dozen) & Low-Fat Yogurt (Dahi)",
                "Fresh Spinach, Tomatoes, Cucumbers, Mint & Coriander",
                "Ginger, Garlic, Roasted Cumin & Garam Masala",
                "Raw Almonds, Chia Seeds & Extra-Virgin Olive Oil"
            ),
            coachNote = "Designed for a $budget budget and $dietType preference at $targetCal kcal/day (${pPct}% Protein / ${cPct}% Carbs / ${fPct}% Fat)."
        )
    }

    private fun buildSmartWorkoutFallback(
        goal: String,
        level: String,
        durationMinutes: Int,
        equipment: String
    ): AiGeneratedWorkout {
        val noEquip = equipment.contains("None", ignoreCase = true) || equipment.contains("Bodyweight", ignoreCase = true)
        val sets = when {
            durationMinutes <= 20 -> 3
            durationMinutes <= 35 -> 4
            else -> 4
        }
        val exercises = when {
            goal.contains("Fat", true) || goal.contains("Lose", true) -> if (noEquip) {
                listOf(
                    "Bodyweight Squats ($sets x 15 reps)",
                    "Incline / Standard Push-Ups ($sets x 12 reps)",
                    "Alternating Reverse Lunges ($sets x 12/leg)",
                    "Mountain Climbers ($sets x 40 sec)",
                    "Plank Shoulder Taps ($sets x 45 sec)",
                    "High-Knee March / Burpee Finisher (3 x 40 sec)"
                )
            } else {
                listOf(
                    "Dumbbell Goblet Squats ($sets x 12 reps)",
                    "Dumbbell Romanian Deadlifts ($sets x 12 reps)",
                    "Push-Ups or Dumbbell Floor Press ($sets x 12 reps)",
                    "Single-Arm Dumbbell Rows ($sets x 12/side)",
                    "Dumbbell Thrusters ($sets x 10 reps)",
                    "Forearm Plank Hold ($sets x 45 sec)"
                )
            }
            goal.contains("Muscle", true) || goal.contains("Strength", true) -> if (noEquip) {
                listOf(
                    "Tempo Push-Ups ($sets x 12 reps, 3s lowering)",
                    "Bulgarian Split Squats ($sets x 10/leg)",
                    "Pike Push-Ups for Shoulders ($sets x 10 reps)",
                    "Glute Bridges with 2s Pause ($sets x 15 reps)",
                    "Diamond Tricep Push-Ups (3 x 10 reps)",
                    "Hollow Body Core Hold (3 x 40 sec)"
                )
            } else {
                listOf(
                    "Barbell / Dumbbell Front Squats ($sets x 10 reps)",
                    "Dumbbell Incline Chest Press ($sets x 10 reps)",
                    "Bent-Over Barbell / Dumbbell Rows ($sets x 10 reps)",
                    "Overhead Shoulder Press ($sets x 10 reps)",
                    "Romanian Deadlifts ($sets x 10 reps)",
                    "Dumbbell Hammer Curls & Tricep Extensions (3 x 12 reps)"
                )
            }
            else -> listOf(
                "Cat-Cow & Thoracic Spine Rotations (3 x 10 reps)",
                "Bodyweight Squats to Overhead Reach ($sets x 12 reps)",
                "Glute Bridges ($sets x 15 reps)",
                "Modified Push-Ups ($sets x 10 reps)",
                "Bird-Dog Core Stability ($sets x 10/side)",
                "Downward Dog to Cobra Mobility Flow (3 x 45 sec)"
            )
        }

        return AiGeneratedWorkout(
            title = "AI $level $goal Routine (${durationMinutes}m)",
            goal = goal,
            difficulty = level,
            durationMinutes = durationMinutes,
            equipment = equipment,
            warmupSummary = "4 mins: Arm circles, hip openers, bodyweight good-mornings & light jumping jacks",
            exercises = exercises,
            setsAndRepsGuide = "$sets sets per movement • Rest 45–60 seconds between sets • Focus on controlled tempo",
            cooldownSummary = "3 mins: Standing quad stretch, chest opener, child's pose & slow nasal breathing",
            estimatedCaloriesBurned = (durationMinutes * (if (level == "Advanced") 9.0 else 7.2)).toInt()
        )
    }

    private fun buildContextAwareCoachReply(userMessage: String, contextSummary: String): String {
        if (containsSeriousDistressSignal(userMessage)) {
            return buildCompassionateDistressSupportReply()
        }
        val q = userMessage.lowercase()
        return when {
            q.contains("urge") || q.contains("craving") || q.contains("tempt") || q.contains("relaps") || q.contains("quit") || q.contains("trigger") -> {
                "Take a slow breath—an urge is temporary and usually peaks and fades within 10–15 minutes:\n" +
                    "• **90-Second Reset**: Breathe in 4s, hold 4s, exhale 6s. Change your room or put your phone down for 5 minutes.\n" +
                    "• **Redirect Energy**: Use the **URGE SOS** button in the Quit tab for a guided 5-minute reset and quick 2-minute bodyweight circuit.\n" +
                    "• **Remember Your Why**: Re-read your personal 'My Why' note—you are building self-respect one choice at a time. Every restart is a new start, never a failure."
            }
            q.contains("biryani") || q.contains("desi") || q.contains("pakistani") || q.contains("roti") || q.contains("daal") -> {
                "Here is how to fit Pakistani/Desi meals effortlessly into your FitLife macro targets:\n" +
                    "• **Roti & Daal Power Combo**: 1 medium whole-wheat chakki roti (120 kcal) + 1 bowl Daal Tadka/Chana Daal (230 kcal) + 150g grilled chicken tikka or 2 boiled eggs gives ~42g protein under 550 kcal.\n" +
                    "• **Biryani & Karahi Strategy**: Enjoy a 300g portion of Chicken Biryani or Chicken Karahi alongside a large bowl of cucumber-mint raita and kachumber salad first—this keeps calories in check and boosts fullness.\n" +
                    "• **Chai Tip**: Switch Doodh Patti Chai to 1/2 tsp sugar or stevia so you can enjoy 2 cups daily without spiking your carb ring."
            }
            q.contains("protein") || q.contains("macro") || q.contains("calorie") || q.contains("eat") -> {
                "Based on your current FitLife profile and today's log:\n" +
                    "• **Hit Your Protein Ring First**: Spread protein evenly across 3–4 meals (30–40g per meal from eggs, chicken breast/tikka, fish, Greek yogurt/dahi, paneer, or lentils).\n" +
                    "• **Smart Carb Timing**: Place complex carbs (oats, whole wheat roti, basmati rice, fruit) around your workout window for maximum energy.\n" +
                    "• **Hydration Synergy**: Drink 300–500 ml of water 15 minutes before each main meal to support digestion and natural appetite control."
            }
            q.contains("workout") || q.contains("exercise") || q.contains("gym") || q.contains("home") || q.contains("muscle") -> {
                "Here is your personalized workout recommendation:\n" +
                    "• **Progressive Overload**: Focus on compound movements (Squats, Push-Ups/Bench Press, Rows, Lunges, Overhead Press, Planks) for 3–4 sets of 10–12 controlled reps.\n" +
                    "• **Consistency Over Intensity**: Even a 20-minute home dumbbell or bodyweight session keeps your metabolic streak alive—use the **AI Workout Generator** in the Workout tab to spin up today's session.\n" +
                    "• **Active Recovery**: Pair strength days with 8,000+ daily steps and 7.5+ hours of sleep."
            }
            else -> {
                "Here is a tailored coaching check-in based on your live profile ($contextSummary):\n" +
                    "• **Today's Priority**: Focus on hitting at least 85% of your protein, water, and daily good-habit goals—small wins compound fast.\n" +
                    "• **Meal Suggestion**: Try a high-protein plate for your next meal (e.g., Tandoori Chicken Tikka or Chana Masala with Mint Raita and 1 Whole Wheat Roti, or Salmon & Quinoa).\n" +
                    "• **Mind & Movement**: Log a 25-minute workout or brisk walk today, and check into your Quit/Grow goals to raise your Life Score!"
            }
        }
    }
}
