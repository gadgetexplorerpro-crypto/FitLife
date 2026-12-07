package com.example.domain

import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round

data class CalculationOutput(
    val calculatorName: String,
    val inputSummary: String,
    val resultHeadline: String,
    val unit: String,
    val explanation: String
)

object HealthCalculatorEngine {

    private fun r1(v: Double): Double = round(v * 10.0) / 10.0
    private fun r2(v: Double): Double = round(v * 100.0) / 100.0

    // 1. BMI Calculator
    fun calculateBmi(weightKg: Double, heightCm: Double): CalculationOutput {
        val hM = (heightCm / 100.0).coerceAtLeast(0.5)
        val bmi = r1(weightKg / (hM * hM))
        val category = when {
            bmi < 18.5 -> "Underweight range (< 18.5)"
            bmi < 25.0 -> "Normal weight range (18.5–24.9)"
            bmi < 30.0 -> "Overweight range (25.0–29.9)"
            else -> "Higher BMI range (≥ 30.0)"
        }
        return CalculationOutput(
            calculatorName = "1. BMI Calculator",
            inputSummary = "Weight: ${r1(weightKg)} kg, Height: ${r1(heightCm)} cm",
            resultHeadline = "$bmi kg/m²",
            unit = "kg/m²",
            explanation = "Informational estimate only ($category). BMI measures weight relative to height and does not distinguish lean muscle mass from body fat."
        )
    }

    // 2. BMR Calculator (Mifflin-St Jeor Equation)
    fun calculateBmr(weightKg: Double, heightCm: Double, age: Int, sex: String): CalculationOutput {
        val base = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age)
        val bmr = when (sex.lowercase()) {
            "female" -> base - 161.0
            "male" -> base + 5.0
            else -> base - 78.0
        }.coerceAtLeast(900.0)
        return CalculationOutput(
            calculatorName = "2. BMR Calculator",
            inputSummary = "${r1(weightKg)} kg, ${r1(heightCm)} cm, Age $age, Sex: $sex",
            resultHeadline = "${bmr.toInt()} kcal/day",
            unit = "kcal/day",
            explanation = "Calculated via the validated Mifflin-St Jeor formula. Represents estimated resting energy expenditure before physical activity."
        )
    }

    fun activityMultiplier(activityLevel: String): Double = when (activityLevel) {
        "Sedentary" -> 1.2
        "Lightly active" -> 1.375
        "Moderately active" -> 1.55
        "Very active" -> 1.725
        "Extremely active" -> 1.9
        else -> 1.55
    }

    // 3. Estimated TDEE Calculator
    fun calculateTdee(weightKg: Double, heightCm: Double, age: Int, sex: String, activityLevel: String): CalculationOutput {
        val bmrVal = calculateBmr(weightKg, heightCm, age, sex).resultHeadline.substringBefore(" ").toIntOrNull() ?: 1600
        val mult = activityMultiplier(activityLevel)
        val tdee = (bmrVal * mult).toInt()
        return CalculationOutput(
            calculatorName = "3. Estimated TDEE Calculator",
            inputSummary = "BMR $bmrVal kcal × $activityLevel ($mult)",
            resultHeadline = "$tdee kcal/day",
            unit = "kcal/day",
            explanation = "Total Daily Energy Expenditure combines Basal Metabolic Rate with your daily movement and exercise factor ($mult)."
        )
    }

    // 4. Daily Calorie Needs Estimator
    fun calculateDailyCalorieNeeds(tdeeKcal: Int, goal: String): CalculationOutput {
        val target = when (goal) {
            "Lose weight" -> (tdeeKcal - 400).coerceAtLeast(1200)
            "Gain weight", "Build muscle" -> tdeeKcal + 300
            else -> tdeeKcal
        }
        return CalculationOutput(
            calculatorName = "4. Daily Calorie Needs Estimator",
            inputSummary = "TDEE $tdeeKcal kcal, Goal: $goal",
            resultHeadline = "$target kcal/day",
            unit = "kcal/day",
            explanation = "Applies a safe, sustainable energy adjustment (±300–400 kcal) to prevent extreme calorie restriction while supporting $goal."
        )
    }

    // 5. Protein Intake Calculator
    fun calculateProteinIntake(weightKg: Double, goal: String): CalculationOutput {
        val factor = when (goal) {
            "Build muscle" -> 2.0
            "Lose weight" -> 1.8
            "Improve endurance" -> 1.6
            else -> 1.4
        }
        val grams = (weightKg * factor).toInt()
        return CalculationOutput(
            calculatorName = "5. Protein Intake Calculator",
            inputSummary = "Weight ${r1(weightKg)} kg, Goal: $goal",
            resultHeadline = "$grams g/day (${ grams * 4 } kcal)",
            unit = "g/day",
            explanation = "Recommends ${factor}g of protein per kg of body weight to support lean tissue preservation, recovery, and satiety."
        )
    }

    // 6. Carbohydrate Calculator
    fun calculateCarbohydrateIntake(dailyCalories: Int, carbPercentage: Int): CalculationOutput {
        val pct = carbPercentage.coerceIn(10, 65)
        val kcal = (dailyCalories * (pct / 100.0)).toInt()
        val grams = kcal / 4
        return CalculationOutput(
            calculatorName = "6. Carbohydrate Calculator",
            inputSummary = "$dailyCalories kcal @ $pct% carbohydrates",
            resultHeadline = "$grams g/day ($kcal kcal)",
            unit = "g/day",
            explanation = "Carbohydrates provide 4 kcal per gram and serve as the primary fuel source for high-intensity training and brain function."
        )
    }

    // 7. Fat Intake Calculator
    fun calculateFatIntake(dailyCalories: Int, fatPercentage: Int): CalculationOutput {
        val pct = fatPercentage.coerceIn(15, 70)
        val kcal = (dailyCalories * (pct / 100.0)).toInt()
        val grams = kcal / 9
        return CalculationOutput(
            calculatorName = "7. Fat Intake Calculator",
            inputSummary = "$dailyCalories kcal @ $pct% dietary fat",
            resultHeadline = "$grams g/day ($kcal kcal)",
            unit = "g/day",
            explanation = "Dietary fats provide 9 kcal per gram and are essential for hormone synthesis, cell membranes, and fat-soluble vitamins (A, D, E, K)."
        )
    }

    // 8. Macro Distribution Calculator
    fun calculateMacroDistribution(dailyCalories: Int, pPct: Int, cPct: Int, fPct: Int): CalculationOutput {
        val pG = ((dailyCalories * (pPct / 100.0)) / 4.0).toInt()
        val cG = ((dailyCalories * (cPct / 100.0)) / 4.0).toInt()
        val fG = ((dailyCalories * (fPct / 100.0)) / 9.0).toInt()
        return CalculationOutput(
            calculatorName = "8. Macro Distribution Calculator",
            inputSummary = "$dailyCalories kcal ($pPct% P / $cPct% C / $fPct% F)",
            resultHeadline = "P: ${pG}g | C: ${cG}g | F: ${fG}g",
            unit = "grams/day",
            explanation = "Balanced daily macro split totaling ${pG * 4 + cG * 4 + fG * 9} kcal across protein (4 kcal/g), carbs (4 kcal/g), and fat (9 kcal/g)."
        )
    }

    // 9. Ideal-Weight Estimation Calculator (Robinson & Healthy BMI Range)
    fun calculateIdealWeight(heightCm: Double, sex: String): CalculationOutput {
        val hM = (heightCm / 100.0).coerceAtLeast(1.0)
        val minHealthy = r1(18.5 * hM * hM)
        val maxHealthy = r1(24.9 * hM * hM)
        val midpoint = r1((minHealthy + maxHealthy) / 2.0)
        return CalculationOutput(
            calculatorName = "9. Ideal-Weight Estimation Calculator",
            inputSummary = "Height ${r1(heightCm)} cm ($sex)",
            resultHeadline = "$minHealthy – $maxHealthy kg (Mid: $midpoint kg)",
            unit = "kg",
            explanation = "Informational reference range corresponding to a BMI of 18.5–24.9 kg/m². Individual healthy weight varies with muscle mass and frame size."
        )
    }

    // 10. Body Fat Estimate Calculator (Validated U.S. Navy Circumference Method)
    fun calculateBodyFatNavy(
        sex: String,
        heightCm: Double,
        waistCm: Double,
        neckCm: Double,
        hipsCm: Double
    ): CalculationOutput {
        val h = heightCm.coerceAtLeast(120.0)
        val w = waistCm.coerceAtLeast(50.0)
        val n = neckCm.coerceIn(25.0, w - 10.0)
        val hp = hipsCm.coerceAtLeast(60.0)
        val bf = if (sex.equals("Female", ignoreCase = true)) {
            163.205 * log10(w + hp - n) - 97.684 * log10(h) - 78.387
        } else {
            86.010 * log10((w - n).coerceAtLeast(10.0)) - 70.041 * log10(h) + 36.76
        }.coerceIn(4.0, 55.0)
        return CalculationOutput(
            calculatorName = "10. Body Fat Estimate Calculator (U.S. Navy Method)",
            inputSummary = "Height ${r1(h)}cm, Waist ${r1(w)}cm, Neck ${r1(n)}cm",
            resultHeadline = "${r1(bf)}% Body Fat",
            unit = "%",
            explanation = "Estimated using the validated U.S. Navy tape-circumference equation. Informational estimate only, not a clinical DEXA measurement."
        )
    }

    // 11. Water Intake Estimator
    fun calculateWaterIntake(weightKg: Double, workoutMinutesPerDay: Int): CalculationOutput {
        val baseMl = (weightKg * 33.0).toInt()
        val exerciseBonusMl = (workoutMinutesPerDay / 30.0 * 350.0).toInt()
        val totalMl = (baseMl + exerciseBonusMl).coerceIn(1500, 5000)
        return CalculationOutput(
            calculatorName = "11. Water Intake Estimator",
            inputSummary = "Weight ${r1(weightKg)} kg, Exercise $workoutMinutesPerDay min/day",
            resultHeadline = "$totalMl ml/day (${r2(totalMl / 1000.0)} L)",
            unit = "ml/day",
            explanation = "Estimated at ~33 ml/kg baseline plus 350 ml per 30 minutes of active sweat loss. Hydration needs vary with climate, health, and diet."
        )
    }

    // 12. Waist-to-Height Ratio Calculator
    fun calculateWaistToHeightRatio(waistCm: Double, heightCm: Double): CalculationOutput {
        val ratio = r2(waistCm / heightCm.coerceAtLeast(100.0))
        val guidance = when {
            ratio < 0.40 -> "Below 0.40 (slender central profile)"
            ratio < 0.50 -> "0.40–0.49 (favorable waist-to-height proportion)"
            ratio < 0.60 -> "0.50–0.59 (elevated central circumference)"
            else -> "≥ 0.60 (consider discussing central wellness goals with a professional)"
        }
        return CalculationOutput(
            calculatorName = "12. Waist-to-Height Ratio Calculator",
            inputSummary = "Waist ${r1(waistCm)} cm / Height ${r1(heightCm)} cm",
            resultHeadline = "$ratio Ratio",
            unit = "ratio",
            explanation = "General wellness guideline: keeping waist circumference near or under half of your height (< 0.50). Status: $guidance."
        )
    }

    // 13. Target-Weight Progress Calculator
    fun calculateTargetWeightTimeline(currentKg: Double, targetKg: Double, dailyCalorieDelta: Int): CalculationOutput {
        val diffKg = r1(kotlin.math.abs(currentKg - targetKg))
        val safeDelta = kotlin.math.abs(dailyCalorieDelta).coerceIn(200, 1000)
        val totalKcal = diffKg * 7700.0
        val days = (totalKcal / safeDelta).toInt().coerceAtLeast(1)
        val weeks = r1(days / 7.0)
        return CalculationOutput(
            calculatorName = "13. Target-Weight Progress Calculator",
            inputSummary = "Current ${r1(currentKg)}kg → Target ${r1(targetKg)}kg (Δ $safeDelta kcal/day)",
            resultHeadline = "~$weeks weeks ($days days)",
            unit = "weeks",
            explanation = "Based on ~7,700 kcal per kg of body tissue change at a steady $safeDelta kcal/day adjustment."
        )
    }

    // 14. Running Pace Calculator
    fun calculateRunningPace(distanceKm: Double, durationMinutes: Double): CalculationOutput {
        val dist = distanceKm.coerceAtLeast(0.1)
        val paceMinPerKm = r2(durationMinutes / dist)
        val wholeMins = paceMinPerKm.toInt()
        val secs = ((paceMinPerKm - wholeMins) * 60).toInt()
        val speedKmh = r1((dist / (durationMinutes / 60.0)))
        return CalculationOutput(
            calculatorName = "14. Running Pace Calculator",
            inputSummary = "${r2(dist)} km in ${r1(durationMinutes)} min",
            resultHeadline = "$wholeMins:${secs.toString().padStart(2, '0')} min/km ($speedKmh km/h)",
            unit = "min/km",
            explanation = "Shows average running pace per kilometer and equivalent speed in km/h."
        )
    }

    // 15. Walking Speed Calculator
    fun calculateWalkingSpeed(distanceKm: Double, durationMinutes: Double): CalculationOutput {
        val hours = (durationMinutes / 60.0).coerceAtLeast(0.05)
        val kmh = r2(distanceKm / hours)
        val mph = r2(kmh * 0.621371)
        val intensity = when {
            kmh < 4.0 -> "Leisurely stroll"
            kmh < 5.6 -> "Moderate walking pace"
            else -> "Brisk power walking pace"
        }
        return CalculationOutput(
            calculatorName = "15. Walking Speed Calculator",
            inputSummary = "${r2(distanceKm)} km in ${r1(durationMinutes)} min",
            resultHeadline = "$kmh km/h ($mph mph)",
            unit = "km/h",
            explanation = "Walking speed classification: $intensity."
        )
    }

    // 16. Distance Converter
    fun convertDistance(kilometers: Double): CalculationOutput {
        val miles = r2(kilometers * 0.621371)
        val meters = (kilometers * 1000).toInt()
        val estSteps = (kilometers / 0.00076).toInt()
        return CalculationOutput(
            calculatorName = "16. Distance Converter",
            inputSummary = "${r2(kilometers)} km",
            resultHeadline = "$miles miles ($meters m)",
            unit = "miles / meters",
            explanation = "${r2(kilometers)} km equals $miles miles, $meters meters, or approximately $estSteps walking steps."
        )
    }

    // 17. Weight Converter
    fun convertWeight(kilograms: Double): CalculationOutput {
        val lbs = r1(kilograms * 2.20462)
        val stones = (lbs / 14.0).toInt()
        val remLbs = r1(lbs % 14.0)
        return CalculationOutput(
            calculatorName = "17. Weight Converter",
            inputSummary = "${r1(kilograms)} kg",
            resultHeadline = "$lbs lbs ($stones st $remLbs lbs)",
            unit = "lbs / stone",
            explanation = "Precise conversion between Metric kilograms (kg), Imperial pounds (lbs), and British stones."
        )
    }

    // 18. Height Converter
    fun convertHeight(centimeters: Double): CalculationOutput {
        val totalInches = centimeters / 2.54
        val feet = (totalInches / 12.0).toInt()
        val inches = r1(totalInches % 12.0)
        return CalculationOutput(
            calculatorName = "18. Height Converter",
            inputSummary = "${r1(centimeters)} cm",
            resultHeadline = "${feet}' ${inches}\" (${r1(totalInches)} in)",
            unit = "ft / in",
            explanation = "1 inch = 2.54 cm. ${r1(centimeters)} cm converts to $feet feet and $inches inches."
        )
    }

    // 19. Food Serving Converter
    fun convertFoodServing(grams: Double): CalculationOutput {
        val oz = r2(grams / 28.3495)
        val cupsApprox = r2(grams / 240.0)
        val tbspApprox = r1(grams / 15.0)
        return CalculationOutput(
            calculatorName = "19. Food Serving Converter",
            inputSummary = "${r1(grams)} g serving",
            resultHeadline = "$oz oz | ~$tbspApprox tbsp | ~$cupsApprox cups",
            unit = "oz / tbsp / cup",
            explanation = "Exact weight conversion: 1 oz = 28.35 g. Volume equivalents (~15 g/tbsp, ~240 g/cup) are calibrated for water/yogurt density."
        )
    }

    // 20. Exercise Duration & Calorie Burn Calculator
    fun calculateExerciseDurationForBurn(targetCalories: Int, weightKg: Double, metValue: Double): CalculationOutput {
        val burnPerMin = ((metValue * 3.5 * weightKg) / 200.0).coerceAtLeast(1.0)
        val minutesNeeded = (targetCalories / burnPerMin).toInt().coerceAtLeast(1)
        return CalculationOutput(
            calculatorName = "20. Exercise Duration Calculator",
            inputSummary = "Target $targetCalories kcal @ MET $metValue (${r1(weightKg)} kg)",
            resultHeadline = "$minutesNeeded minutes (${r1(burnPerMin)} kcal/min)",
            unit = "minutes",
            explanation = "Uses standard metabolic equivalent (MET) formula: kcal/min = (MET × 3.5 × weight_kg) / 200."
        )
    }
}
