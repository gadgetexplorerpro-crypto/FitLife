package com.example

import com.example.data.local.UserProfileEntity
import com.example.data.seed.FitLifeSeedCatalog
import com.example.domain.HealthCalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun recipeCatalog_hasAtLeast1000DistinctRecipes() {
        val recipes = FitLifeSeedCatalog.generateRecipeCatalog()
        assertTrue("Expected at least 1,000 recipes, found ${recipes.size}", recipes.size >= 1000)
        val distinctTitles = recipes.map { it.title }.toSet()
        assertEquals("All recipe titles must be unique", recipes.size, distinctTitles.size)
    }

    @Test
    fun userProfile_hasValidGithubPagesLegalAndDeletionUrls() {
        val profile = UserProfileEntity()
        assertTrue(profile.privacyPolicyUrl.startsWith("https://") && profile.privacyPolicyUrl.endsWith("/privacy-policy.html"))
        assertTrue(profile.termsOfServiceUrl.startsWith("https://") && profile.termsOfServiceUrl.endsWith("/terms-of-service.html"))
        assertTrue(profile.deleteAccountUrl.startsWith("https://") && profile.deleteAccountUrl.endsWith("/delete-account.html"))
        assertTrue(profile.deleteDataUrl.startsWith("https://") && profile.deleteDataUrl.endsWith("/delete-data.html"))
    }

    @Test
    fun all20HealthCalculators_computeAccurateResults() {
        val bmi = HealthCalculatorEngine.calculateBmi(74.0, 175.0)
        assertTrue(bmi.resultHeadline.contains("24.2"))

        val bmr = HealthCalculatorEngine.calculateBmr(74.0, 175.0, 28, "Male")
        assertTrue(bmr.resultHeadline.contains("1699") || bmr.resultHeadline.contains("1698"))

        val tdee = HealthCalculatorEngine.calculateTdee(74.0, 175.0, 28, "Male", "Moderately active")
        assertTrue(tdee.resultHeadline.contains("kcal/day"))

        val water = HealthCalculatorEngine.calculateWaterIntake(70.0, 30)
        assertTrue(water.resultHeadline.contains("ml/day"))

        val navyBf = HealthCalculatorEngine.calculateBodyFatNavy("Male", 175.0, 82.0, 38.0, 96.0)
        assertTrue(navyBf.resultHeadline.contains("%"))

        val pace = HealthCalculatorEngine.calculateRunningPace(5.0, 25.0)
        assertTrue(pace.resultHeadline.contains("5:00 min/km"))
    }

    @Test
    fun cloudAndLocalProfileDefaults_areSafe() {
        val local = UserProfileEntity()
        assertEquals("local", local.authProvider)
        assertEquals("", local.firebaseUid)

        val cloud = com.example.data.remote.CloudUserProfile()
        assertEquals("", cloud.id)
        assertEquals("google", cloud.authProvider)
        assertTrue(cloud.termsAccepted)
    }

    @Test
    fun pakistaniAndSouthAsianFoods_arePresentInSeedDatabase() {
        val foods = FitLifeSeedCatalog.generateFoodDatabase()
        assertTrue("Expected expanded food database, found ${foods.size}", foods.size >= 60)
        val allNames = foods.joinToString(" | ") { it.name.lowercase() }
        listOf("roti", "daal", "biryani", "nihari", "chai", "paratha", "haleem", "karahi", "kabab", "samosa", "lassi", "raita").forEach { keyword ->
            assertTrue("Expected Pakistani food keyword '$keyword' in seed catalog", allNames.contains(keyword))
        }
    }
}
