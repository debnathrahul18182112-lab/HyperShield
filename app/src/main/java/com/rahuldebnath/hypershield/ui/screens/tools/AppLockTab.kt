package com.rahuldebnath.hypershield.ui.screens.tools

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.rahuldebnath.hypershield.data.HyperShieldSettingsState
import com.rahuldebnath.hypershield.hardware.HardwareTelemetry
import com.rahuldebnath.hypershield.hardware.InstalledAppEntry
import com.rahuldebnath.hypershield.hardware.SystemSettingsNavigator
import com.rahuldebnath.hypershield.ui.PermissionSnapshot
import com.rahuldebnath.hypershield.ui.components.AppIconThumbnail
import com.rahuldebnath.hypershield.ui.components.ObsidianCard
import com.rahuldebnath.hypershield.ui.components.SectionHeader
import com.rahuldebnath.hypershield.ui.components.StatusPill
import com.rahuldebnath.hypershield.ui.theme.HyperAmber
import com.rahuldebnath.hypershield.ui.theme.HyperCyan
import com.rahuldebnath.hypershield.ui.theme.HyperEmerald
import com.rahuldebnath.hypershield.ui.theme.HyperRed
import com.rahuldebnath.hypershield.ui.theme.ObsidianBg
import com.rahuldebnath.hypershield.ui.theme.ObsidianBorder
import com.rahuldebnath.hypershield.ui.theme.ObsidianCardElevated
import com.rahuldebnath.hypershield.ui.theme.TextPrimary
import com.rahuldebnath.hypershield.ui.theme.TextSecondary

@Composable
fun AppLockTab(
    settings: HyperShieldSettingsState,
    permissions: PermissionSnapshot,
    launcherApps: List<InstalledAppEntry>,
    onSavePin: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleLockedApp: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val canUseBiometrics = remember(context) {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        result == BiometricManager.BIOMETRIC_SUCCESS
    }

    var isUnlocked by rememberSaveable { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showChangePinDialog by remember { mutableStateOf(false) }

    fun launchBiometricPrompt() {
        val host = activity ?: run {
            authError = "Biometric prompt unavailable; please enter your 4-digit PIN."
            return
        }
        val executor = ContextCompat.getMainExecutor(host)
        val prompt = BiometricPrompt(
            host,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    authError = null
                    isUnlocked = true
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        authError = errString.toString()
                    }
                }

                override fun onAuthenticationFailed() {
                    authError = "Biometric not recognized. Try again or use your 4-digit PIN."
                }
            },
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock HyperShield App Lock")
            .setSubtitle("Verify your identity to manage protected apps")
            .setNegativeButtonText("Use 4-Digit PIN")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()
        prompt.authenticate(promptInfo)
    }

    if (!settings.hasAppLockPin) {
        PinSetupGate(
            onPinCreated = { newPin ->
                onSavePin(newPin)
                isUnlocked = true
            },
            modifier = modifier,
        )
        return
    }

    if (!isUnlocked) {
        PinAndBiometricUnlockGate(
            biometricEnabled = settings.appLockBiometricEnabled && canUseBiometrics,
            errorText = authError,
            onVerifyPin = { enteredPin ->
                if (onVerifyPin(enteredPin)) {
                    authError = null
                    isUnlocked = true
                } else {
                    authError = "Incorrect 4-digit PIN. Please try again."
                }
            },
            onRequestBiometric = { launchBiometricPrompt() },
            modifier = modifier,
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(launcherApps, searchQuery, settings.lockedAppPackages) {
        launcherApps
            .filter { app ->
                searchQuery.isBlank() ||
                    app.appName.contains(searchQuery, ignoreCase = true) ||
                    app.packageName.contains(searchQuery, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<InstalledAppEntry> { settings.lockedAppPackages.contains(it.packageName) }
                    .thenBy { it.appName.lowercase() }
            )
    }
    val isXiaomiFamily = remember { HardwareTelemetry.isXiaomiFamilyDevice() }

    if (showChangePinDialog) {
        ChangePinDialog(
            onConfirmNewPin = { pin ->
                onSavePin(pin)
                showChangePinDialog = false
            },
            onDismiss = { showChangePinDialog = false },
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Vault Security Status Card
        item {
            ObsidianCard(borderColor = HyperEmerald.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = "App Lock Vault",
                            tint = HyperEmerald,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = "App Lock Vault Unlocked",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${settings.lockedAppPackages.size} app(s) marked as protected",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { isUnlocked = false },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Lock Vault",
                            tint = HyperAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Lock", color = HyperAmber, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Biometric Unlock (Fingerprint / Face)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = if (canUseBiometrics) {
                                "Use hardware biometrics alongside your 4-digit PIN"
                            } else {
                                "Biometric hardware not enrolled on this device"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = settings.appLockBiometricEnabled && canUseBiometrics,
                        enabled = canUseBiometrics,
                        onCheckedChange = onToggleBiometric,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF001F24),
                            checkedTrackColor = HyperCyan,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showChangePinDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("change_applock_pin_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.45f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = "Change PIN",
                        tint = HyperCyan,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Change 4-Digit Security PIN", color = HyperCyan)
                }
            }
        }

        // Guided Background Setup Card
        item {
            ObsidianCard {
                Text(
                    text = "Guided Background Setup",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Enable required system privileges for reliable App Lock enforcement",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GuidedSetupRow(
                        icon = Icons.Rounded.QueryStats,
                        title = "Usage Access",
                        isGranted = permissions.hasUsageAccess,
                        onClick = { SystemSettingsNavigator.openUsageAccessSettings(context) },
                    )
                    GuidedSetupRow(
                        icon = Icons.Rounded.Layers,
                        title = "Display Over Other Apps",
                        isGranted = permissions.hasOverlay,
                        onClick = { SystemSettingsNavigator.openOverlayPermissionSettings(context) },
                    )
                    GuidedSetupRow(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Unrestricted Battery",
                        isGranted = permissions.isIgnoringBatteryOpt,
                        onClick = { SystemSettingsNavigator.openIgnoreBatteryOptimizations(context) },
                    )

                    // Conditional OEM shortcuts ONLY for Xiaomi, Redmi, or Poco devices
                    if (isXiaomiFamily) {
                        GuidedSetupRow(
                            icon = Icons.Rounded.PowerSettingsNew,
                            title = "Autostart (MIUI / HyperOS)",
                            isGranted = null,
                            onClick = { SystemSettingsNavigator.openXiaomiAutostartSettings(context) },
                        )
                        GuidedSetupRow(
                            icon = Icons.Rounded.Layers,
                            title = "Background Pop-up Windows",
                            isGranted = null,
                            onClick = { SystemSettingsNavigator.openXiaomiBackgroundPopupSettings(context) },
                        )
                    }
                }
            }
        }

        // Protected Apps Toggle List
        item {
            SectionHeader(
                title = "Protected Apps",
                subtitle = "Toggle which installed apps require protection",
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search apps to protect...", color = TextSecondary) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = TextSecondary,
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HyperCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = ObsidianCardElevated,
                    unfocusedContainerColor = ObsidianCardElevated,
                ),
            )
        }

        items(filteredApps, key = { it.packageName }) { app ->
            val isLocked = settings.lockedAppPackages.contains(app.packageName)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianCardElevated,
                border = BorderStroke(
                    1.dp,
                    if (isLocked) HyperAmber.copy(alpha = 0.45f) else ObsidianBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppIconThumbnail(
                        drawable = app.icon,
                        contentDescription = app.appName,
                        size = 40.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Switch(
                        checked = isLocked,
                        onCheckedChange = { checked -> onToggleLockedApp(app.packageName, checked) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF281800),
                            checkedTrackColor = HyperAmber,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun PinSetupGate(
    onPinCreated: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ObsidianCard(borderColor = HyperCyan.copy(alpha = 0.4f)) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Setup PIN",
                    tint = HyperCyan,
                    modifier = Modifier.size(34.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Set Up App Lock Security PIN",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "Create a 4-digit fallback PIN stored securely as a hash in DataStore. Biometric unlock can be enabled once created.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = pin,
                    onValueChange = { value ->
                        if (value.length <= 4 && value.all(Char::isDigit)) {
                            pin = value
                            error = null
                        }
                    },
                    label = { Text("Enter 4-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applock_setup_pin_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HyperCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { value ->
                        if (value.length <= 4 && value.all(Char::isDigit)) {
                            confirmPin = value
                            error = null
                        }
                    },
                    label = { Text("Confirm 4-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applock_confirm_pin_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HyperCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )

                if (!error.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = HyperRed,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        when {
                            pin.length != 4 -> error = "PIN must be exactly 4 digits."
                            pin != confirmPin -> error = "PINs do not match."
                            else -> onPinCreated(pin)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("applock_save_pin_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HyperCyan,
                        contentColor = Color(0xFF001F24),
                    ),
                ) {
                    Text("Create Security PIN", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PinAndBiometricUnlockGate(
    biometricEnabled: Boolean,
    errorText: String?,
    onVerifyPin: (String) -> Unit,
    onRequestBiometric: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var enteredPin by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ObsidianCard(borderColor = HyperAmber.copy(alpha = 0.45f)) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = "Unlock App Lock",
                    tint = HyperAmber,
                    modifier = Modifier.size(34.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "App Lock Settings Protected",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "Authenticate with Fingerprint/Face or enter your 4-digit PIN to manage protected apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = enteredPin,
                    onValueChange = { value ->
                        if (value.length <= 4 && value.all(Char::isDigit)) {
                            enteredPin = value
                        }
                    },
                    label = { Text("4-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("applock_unlock_pin_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HyperCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )

                if (!errorText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = HyperRed,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { onVerifyPin(enteredPin) },
                    enabled = enteredPin.length == 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("applock_unlock_pin_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HyperCyan,
                        contentColor = Color(0xFF001F24),
                    ),
                ) {
                    Text("Unlock with PIN", fontWeight = FontWeight.Bold)
                }

                if (biometricEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRequestBiometric,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("applock_biometric_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HyperEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = "Unlock with Biometrics",
                            tint = HyperEmerald,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use Fingerprint / Face Unlock", color = HyperEmerald)
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidedSetupRow(
    icon: ImageVector,
    title: String,
    isGranted: Boolean?,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianCardElevated,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = when (isGranted) {
                    true -> HyperEmerald
                    false -> HyperAmber
                    null -> HyperCyan
                },
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            when (isGranted) {
                true -> StatusPill(text = "READY", accentColor = HyperEmerald)
                false -> {
                    OutlinedButton(
                        onClick = onClick,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HyperAmber),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("Enable", color = HyperAmber, style = MaterialTheme.typography.labelMedium)
                    }
                }
                null -> {
                    OutlinedButton(
                        onClick = onClick,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("Configure", color = HyperCyan, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangePinDialog(
    onConfirmNewPin: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCardElevated,
        title = { Text("Change 4-Digit PIN", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("New 4-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text("Confirm New PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                )
                if (!error.isNullOrBlank()) {
                    Text(error!!, color = HyperRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        newPin.length != 4 -> error = "PIN must be 4 digits."
                        newPin != confirmPin -> error = "PINs do not match."
                        else -> onConfirmNewPin(newPin)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = HyperCyan,
                    contentColor = Color(0xFF001F24),
                ),
            ) {
                Text("Save PIN", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}
