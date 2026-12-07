package com.example.data.remote

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.data.local.UserProfileEntity
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val authProvider: String = "google",
    val mainGoal: String = "Lose weight",
    val dietaryPreference: String = "Balanced",
    val dailyCalorieTarget: Long = 2150L,
    val proteinTargetG: Long = 150L,
    val carbsTargetG: Long = 220L,
    val fatTargetG: Long = 65L,
    val waterGoalMl: Long = 2500L,
    val currentWeightKg: Double = 74.0,
    val targetWeightKg: Double = 68.0,
    val termsAccepted: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailySyncSummary(
    @DocumentId val id: String = "",
    val epochDay: Long = 0L,
    val caloriesConsumed: Long = 0L,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val waterMl: Long = 0L,
    val steps: Long = 0L,
    val weightKg: Double = 0.0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCloudProfile(userId: String): Flow<CloudUserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDailyLogs(userId: String): Flow<List<DailySyncSummary>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/daily_logs"
        emitAll(
            db.collection("users").document(userId).collection("daily_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailySyncSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.epochDay }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getCloudProfile(userId: String): Result<CloudUserProfile?> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
            val snapshot = db.collection("users").document(uid).get().await()
            val profile = if (snapshot.exists()) {
                snapshot.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCloudProfile(profile: UserProfileEntity, fallbackDisplayName: String?, fallbackEmail: String?): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in with Google before saving cloud profile."))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existingSnapshot = docRef.get().await()

            val safeName = profile.name.ifBlank { fallbackDisplayName ?: "FitLife Member" }.take(80)
            val safeEmail = profile.email.ifBlank { fallbackEmail.orEmpty() }.take(160).takeIf { it.isNotBlank() }
            val safeGoal = profile.mainGoal.ifBlank { "Lose weight" }.take(60)
            val safeDiet = profile.dietaryPreference.ifBlank { "Balanced" }.take(60)
            val cal = profile.dailyCalorieTarget.coerceIn(800, 10000).toLong()
            val prot = profile.proteinTargetG.coerceIn(10, 600).toLong()
            val carbs = profile.carbsTargetG.coerceIn(0, 1200).toLong()
            val fat = profile.fatTargetG.coerceIn(10, 500).toLong()
            val water = profile.waterGoalMl.coerceIn(500, 12000).toLong()
            val curW = profile.currentWeightKg.coerceIn(20.0, 450.0)
            val tgtW = profile.targetWeightKg.coerceIn(20.0, 450.0)

            if (!existingSnapshot.exists()) {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "authProvider" to "google",
                    "mainGoal" to safeGoal,
                    "dietaryPreference" to safeDiet,
                    "dailyCalorieTarget" to cal,
                    "proteinTargetG" to prot,
                    "carbsTargetG" to carbs,
                    "fatTargetG" to fat,
                    "waterGoalMl" to water,
                    "currentWeightKg" to curW,
                    "targetWeightKg" to tgtW,
                    "termsAccepted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "mainGoal" to safeGoal,
                    "dietaryPreference" to safeDiet,
                    "dailyCalorieTarget" to cal,
                    "proteinTargetG" to prot,
                    "carbsTargetG" to carbs,
                    "fatTargetG" to fat,
                    "waterGoalMl" to water,
                    "currentWeightKg" to curW,
                    "targetWeightKg" to tgtW,
                    "termsAccepted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncDailySummary(
        epochDay: Long,
        caloriesConsumed: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        waterMl: Int,
        steps: Int,
        weightKg: Double
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in with Google before syncing daily summary."))
        val safeEpochDay = epochDay.coerceIn(0L, 100000L)
        val dayId = "day_$safeEpochDay"
        val path = "users/$uid/daily_logs/$dayId"
        return try {
            val docRef = db.collection("users").document(uid).collection("daily_logs").document(dayId)
            val existingSnapshot = docRef.get().await()
            val cal = caloriesConsumed.coerceIn(0, 25000).toLong()
            val prot = proteinG.coerceIn(0.0, 1000.0)
            val carbs = carbsG.coerceIn(0.0, 2000.0)
            val fat = fatG.coerceIn(0.0, 1000.0)
            val water = waterMl.coerceIn(0, 30000).toLong()
            val stepCount = steps.coerceIn(0, 250000).toLong()
            val weight = weightKg.coerceIn(0.0, 500.0)

            if (!existingSnapshot.exists()) {
                val createPayload = mapOf(
                    "epochDay" to safeEpochDay,
                    "caloriesConsumed" to cal,
                    "proteinG" to prot,
                    "carbsG" to carbs,
                    "fatG" to fat,
                    "waterMl" to water,
                    "steps" to stepCount,
                    "weightKg" to weight,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "caloriesConsumed" to cal,
                    "proteinG" to prot,
                    "carbsG" to carbs,
                    "fatG" to fat,
                    "waterMl" to water,
                    "steps" to stepCount,
                    "weightKg" to weight,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyLogsOnly(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val logsPath = "users/$uid/daily_logs"
        return try {
            val snapshot = db.collection("users").document(uid).collection("daily_logs").get().await()
            for (doc in snapshot.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, logsPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudAccountData(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val userPath = "users/$uid"
        return try {
            deleteDailyLogsOnly().getOrThrow()
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, userPath)
            Result.failure(e)
        }
    }
}
