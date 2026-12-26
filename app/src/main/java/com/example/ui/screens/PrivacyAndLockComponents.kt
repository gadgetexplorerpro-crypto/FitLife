package com.example.ui.screens

import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.habits.HabitPrivacySettings
import com.example.ui.components.FitLifeCard
import com.example.ui.components.FitLifeDangerButton
import com.example.ui.components.FitLifeOutlinedButton
import com.example.ui.components.FitLifePrimaryButton
import com.example.ui.components.SingleLineButtonText
import com.example.ui.theme.DangerRed
import com.example.ui.theme.FitLifeTheme

@Composable
fun AppLockGateOverlay(
    privacy: HabitPrivacySettings,
    onVerifyPin: (String) -> Boolean,
    onBiometricUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerPlatformBiometric() {
        launchPlatformBiometricPrompt(
            context = context,
            onSuccess = onBiometricUnlocked,
            onError = { msg -> errorMessage = msg }
        )
    }

    LaunchedEffect(privacy.biometricEnabled) {
        if (privacy.biometricEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            triggerPlatformBiometric()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            FitLifeCard(
                raised = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = FitLifeTheme.colors.accentGlow,
                        border = BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.45f)),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "App Locked",
                                tint = FitLifeTheme.colors.accentForText,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Text(
                        "FitLife Locked",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Enter your private PIN to unlock your workouts, nutrition, and habit vault.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                                pinInput = it
                                errorMessage = null
                            }
                        },
                        label = { Text("Enter 4–6 Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_lock_pin_input")
                    )

                    errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelMedium,
                            color = DangerRed,
                            textAlign = TextAlign.Center
                        )
                    }

                    FitLifePrimaryButton(
                        text = "Unlock",
                        icon = Icons.Rounded.LockOpen,
                        onClick = {
                            if (!onVerifyPin(pinInput)) {
                                errorMessage = "Incorrect PIN. Please try again."
                                pinInput = ""
                            }
                        },
                        enabled = pinInput.length >= 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_lock_unlock_btn")
                    )

                    if (privacy.biometricEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        FitLifeOutlinedButton(
                            text = "Use Biometrics",
                            icon = Icons.Rounded.Fingerprint,
                            onClick = { triggerPlatformBiometric() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

private fun launchPlatformBiometricPrompt(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        onError("Biometric prompt requires Android 9 or newer. Please use your PIN.")
        return
    }
    try {
        val cancelSignal = CancellationSignal()
        val prompt = BiometricPrompt.Builder(context)
            .setTitle("Unlock FitLife")
            .setSubtitle("Verify your identity to access private data")
            .setNegativeButton("Use PIN", context.mainExecutor) { _, _ -> }
            .build()
        prompt.authenticate(
            cancelSignal,
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    ) {
                        onError(errString?.toString() ?: "Biometric unavailable. Please use your PIN.")
                    }
                }

                override fun onAuthenticationFailed() {
                    onError("Biometric not recognized. Try again or enter PIN.")
                }
            }
        )
    } catch (_: Exception) {
        onError("Biometric hardware not configured on this device. Please use your PIN.")
    }
}

@Composable
fun PrivacySecuritySettingsCard(
    privacy: HabitPrivacySettings,
    onConfigurePin: (enabled: Boolean, rawPin: String?) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleHideInAppSwitcher: (Boolean) -> Unit,
    onDeleteAllDataClick: () -> Unit
) {
    var showSetPinDialog by remember { mutableStateOf(false) }

    FitLifeCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = FitLifeTheme.colors.accentForText)
            Column(modifier = Modifier.weight(1f)) {
                Text("Private Habit Security", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Encrypted local AES-256 storage • Neutral notifications • No social sharing on Quit habits",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(color = FitLifeTheme.colors.border)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("PIN App Lock", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    if (privacy.appLockEnabled) "Require PIN when opening FitLife" else "Off — tap to set a 4–6 digit PIN",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = privacy.appLockEnabled,
                onCheckedChange = { wantEnable ->
                    if (wantEnable) showSetPinDialog = true
                    else onConfigurePin(false, null)
                }
            )
        }

        if (privacy.appLockEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Biometric Unlock", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        "Use fingerprint or face unlock alongside your PIN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = privacy.biometricEnabled,
                    onCheckedChange = onToggleBiometric
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Hide Content in App Switcher", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    "Blurs / blanks recent apps preview & blocks screenshots",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = privacy.hideInAppSwitcher,
                onCheckedChange = onToggleHideInAppSwitcher
            )
        }

        if (privacy.appLockEnabled) {
            FitLifeOutlinedButton(
                text = "Change PIN",
                icon = Icons.Rounded.Password,
                onClick = { showSetPinDialog = true },
                modifier = Modifier.fillMaxWidth()
            )
        }

        FitLifeDangerButton(
            text = "Delete all my data",
            icon = Icons.Rounded.DeleteForever,
            onClick = onDeleteAllDataClick,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("privacy_delete_all_data_btn")
        )
    }

    if (showSetPinDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var pinErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            title = { Text("Set Private PIN (4–6 digits)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) newPin = it },
                        label = { Text("New PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) confirmPin = it },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    pinErr?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = DangerRed)
                    }
                }
            },
            confirmButton = {
                FitLifePrimaryButton(
                    text = "Save PIN",
                    onClick = {
                        when {
                            newPin.length < 4 -> pinErr = "PIN must be at least 4 digits."
                            newPin != confirmPin -> pinErr = "PINs do not match."
                            else -> {
                                onConfigurePin(true, newPin)
                                showSetPinDialog = false
                            }
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showSetPinDialog = false }) { SingleLineButtonText("Cancel") }
            }
        )
    }
}
