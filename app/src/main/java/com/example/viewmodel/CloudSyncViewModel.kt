package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserProfileEntity
import com.example.data.remote.CloudUserProfile
import com.example.data.remote.DailySyncSummary
import com.example.data.remote.FirestoreSyncRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class CloudSyncViewModel(
    private val syncRepository: FirestoreSyncRepository,
    private val currentUserId: String
) : ViewModel() {

    val cloudProfileState: StateFlow<CloudUiState<CloudUserProfile?>> = syncRepository
        .observeCloudProfile(currentUserId)
        .map<CloudUserProfile?, CloudUiState<CloudUserProfile?>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud profile", rootError)
            emit(CloudUiState.Error(rootError.message ?: "Failed to observe cloud profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudUiState.Loading
        )

    val dailyLogsState: StateFlow<CloudUiState<List<DailySyncSummary>>> = syncRepository
        .observeDailyLogs(currentUserId)
        .map<List<DailySyncSummary>, CloudUiState<List<DailySyncSummary>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing daily sync logs", rootError)
            emit(CloudUiState.Error(rootError.message ?: "Failed to observe daily logs"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudUiState.Loading
        )

    fun syncProfileNow(
        profile: UserProfileEntity,
        fallbackDisplayName: String?,
        fallbackEmail: String?,
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = syncRepository.upsertCloudProfile(profile, fallbackDisplayName, fallbackEmail)
            onComplete(res)
        }
    }

    fun syncDailySummaryNow(
        epochDay: Long,
        caloriesConsumed: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        waterMl: Int,
        steps: Int,
        weightKg: Double,
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = syncRepository.syncDailySummary(
                epochDay = epochDay,
                caloriesConsumed = caloriesConsumed,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                waterMl = waterMl,
                steps = steps,
                weightKg = weightKg
            )
            onComplete(res)
        }
    }

    private companion object {
        const val TAG = "CloudSyncVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
