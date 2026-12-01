package com.heyassistant.ai.presentation.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.heyassistant.ai.BuildConfig
import com.heyassistant.ai.domain.model.AiProviderType
import com.heyassistant.ai.presentation.theme.CosmicPurple
import com.heyassistant.ai.presentation.theme.DeepNavy
import com.heyassistant.ai.presentation.theme.ErrorRose
import com.heyassistant.ai.presentation.theme.NavyBorder
import com.heyassistant.ai.presentation.theme.NavyCard
import com.heyassistant.ai.presentation.theme.NeonCyan
import com.heyassistant.ai.presentation.theme.ObsidianBlack
import com.heyassistant.ai.presentation.theme.SuccessMint
import com.heyassistant.ai.presentation.theme.TextPrimary
import com.heyassistant.ai.presentation.theme.TextSecondary
import com.heyassistant.ai.presentation.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings

    var backendUrlDraft by remember(settings.backendBaseUrl) {
        mutableStateOf(settings.backendBaseUrl)
    }
    
    var showClearConfirm by remember { mutableStateOf(false) }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var voiceMenuExpanded by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshDiagnostics()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshDiagnostics()
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = NavyCard,
            title = { Text("Clear Conversation History?", color = TextPrimary) },
            text = {
                Text(
                    "All stored conversations on this device will be permanently erased.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllHistory()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRose)
                ) {
                    Text("Clear", color = ObsidianBlack)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = TextPrimary)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepNavy, ObsidianBlack)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text("Settings", color = TextPrimary) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                state.statusBanner?.let { banner ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = NavyCard,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = banner,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NeonCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = viewModel::clearStatusBanner) {
                                    Text("Dismiss", color = TextPrimary)
                                }
                            }
                        }
                    }
                }

                // 1. Wake-Word Activation
item {
    SettingsSectionCard(
        title = "Wake-Word Activation (\"Hey Assistant\")"
    ) {
        SettingsSwitchRow(
            title = "Hands-free Wake Word",
            subtitle = "Offline wake-word detection using OpenWakeWord",
            checked = settings.wakeWordEnabled,
            onCheckedChange = viewModel::setWakeWordEnabled
        )

        Spacer(modifier = Modifier.height(6.dp))

        StatusRow(
            "Background Status",
            state.wakeWordStatus.summaryLabel()
        )

        StatusRow(
            "Wake-Word Engine",
            "OpenWakeWord"
        )

        StatusRow(
            "ONNX Models",
            if (state.hasCustomWakeWordModel) {
                "Ready"
            } else {
                "Missing"
            }
        )

        StatusRow(
            "AccessKey",
            "Not required"
        )

        StatusRow(
            "Detection Mode",
            "Offline"
        )

        Text(
            text = "Sensitivity: ${
                String.format(
                    Locale.US,
                    "%.2f",
                    settings.wakeWordSensitivity
                )
            }",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Slider(
            value = settings.wakeWordSensitivity,
            onValueChange = viewModel::setWakeWordSensitivity,
            valueRange = 0.1f..0.95f,
            colors = SliderDefaults.colors(
                thumbColor = NeonCyan,
                activeTrackColor = NeonCyan
            )
        )

        if (!state.hasCustomWakeWordModel) {
            Text(
                text = "ONNX models are missing from assets/models.",
                style = MaterialTheme.typography.labelMedium,
                color = WarningAmber
            )
        } else {
            Text(
                text = "Enable hands-free mode and say Hey Assistant.",
                style = MaterialTheme.typography.labelMedium,
                color = SuccessMint
            )
        }
    }
}
                    

                // 2. Xiaomi / Redmi / OEM Battery Guidance
                item {
                    SettingsSectionCard(
                        title = if (state.isXiaomiDevice) {
                            "Xiaomi / Redmi Background Optimization"
                        } else {
                            "Battery & Background Reliability"
                        }
                    ) {
                        Text(
                            text = if (state.ignoringBatteryOptimizations) {
                                "Battery optimization is currently unrestricted for Hey Assistant."
                            } else {
                                "Battery saver may pause continuous wake-word listening in the background. On Xiaomi/Redmi (MIUI/HyperOS), allow Autostart and set Battery Saver to \"No restrictions\"."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.ignoringBatteryOptimizations) SuccessMint else TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = viewModel::openBatterySettings,
                                border = BorderStroke(1.dp, NavyBorder),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.padding(3.dp))
                                Text("Battery Settings", color = TextPrimary)
                            }
                            if (state.isXiaomiDevice) {
                                OutlinedButton(
                                    onClick = viewModel::openMiuiAutostart,
                                    border = BorderStroke(1.dp, NavyBorder),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("MIUI Autostart", color = TextPrimary)
                                }
                            }
                        }
                    }
                }

                // 3. Language & Voice
                item {
                    SettingsSectionCard(title = "Language & Speech Voice") {
                        val currentLangLabel = viewModel.supportedLanguages
                            .firstOrNull { it.tag == settings.languageTag }?.label ?: settings.languageTag

                        Box {
                            OutlinedButton(
                                onClick = { languageMenuExpanded = true },
                                border = BorderStroke(1.dp, NavyBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Language: $currentLangLabel", color = TextPrimary)
                            }
                            DropdownMenu(
                                expanded = languageMenuExpanded,
                                onDismissRequest = { languageMenuExpanded = false }
                            ) {
                                viewModel.supportedLanguages.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = {
                                            viewModel.setLanguageTag(option.tag)
                                            languageMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        val currentVoiceLabel = state.availableVoices
                            .firstOrNull { it.name == settings.voiceName }?.label ?: "System Default Voice"

                        Box {
                            OutlinedButton(
                                onClick = { voiceMenuExpanded = true },
                                border = BorderStroke(1.dp, NavyBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Voice: $currentVoiceLabel", color = TextPrimary)
                            }
                            DropdownMenu(
                                expanded = voiceMenuExpanded,
                                onDismissRequest = { voiceMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("System Default Voice") },
                                    onClick = {
                                        viewModel.setVoiceName("")
                                        voiceMenuExpanded = false
                                    }
                                )
                                state.availableVoices.take(20).forEach { voice ->
                                    DropdownMenuItem(
                                        text = { Text(voice.label) },
                                        onClick = {
                                            viewModel.setVoiceName(voice.name)
                                            voiceMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Speech Speed: ${String.format(Locale.US, "%.2fx", settings.speechRate)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Slider(
                            value = settings.speechRate,
                            onValueChange = viewModel::setSpeechRate,
                            valueRange = 0.5f..2.0f,
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )

                        Text(
                            text = "Speech Pitch: ${String.format(Locale.US, "%.2fx", settings.speechPitch)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Slider(
                            value = settings.speechPitch,
                            onValueChange = viewModel::setSpeechPitch,
                            valueRange = 0.5f..2.0f,
                            colors = SliderDefaults.colors(thumbColor = CosmicPurple, activeTrackColor = CosmicPurple)
                        )

                        SettingsSwitchRow(
                            title = "Auto-Speak Responses",
                            subtitle = "Read replies aloud automatically",
                            checked = settings.autoSpeakResponses,
                            onCheckedChange = viewModel::setAutoSpeakResponses
                        )

                        OutlinedButton(
                            onClick = viewModel::previewVoice,
                            border = BorderStroke(1.dp, NavyBorder),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Test Speaking Voice", color = TextPrimary)
                        }
                    }
                }

                // 4. AI Provider & Backend Configuration
                item {
                    SettingsSectionCard(title = "AI Provider Configuration") {
                        AiProviderType.entries.forEach { provider ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setAiProviderType(provider) }
                                    .padding(vertical = 4.dp)
                            ) {
                                RadioButton(
                                    selected = settings.aiProviderType == provider,
                                    onClick = { viewModel.setAiProviderType(provider) },
                                    colors = RadioButtonDefaults.colors(selectedColor = NeonCyan)
                                )
                                Column {
                                    Text(provider.displayName, color = TextPrimary)
                                    Text(
                                        provider.description,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }

                        if (settings.aiProviderType == AiProviderType.BACKEND_PROXY) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = backendUrlDraft,
                                onValueChange = { backendUrlDraft = it },
                                label = { Text("HTTPS Backend Proxy URL") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = NavyBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { viewModel.setBackendBaseUrl(backendUrlDraft) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Save Backend URL", color = ObsidianBlack)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "API keys are stored exclusively on your backend server in environment variables — never in this app.",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }

                        SettingsSwitchRow(
                            title = "Concise Voice Replies",
                            subtitle = "Prefer short, spoken-friendly answers",
                            checked = settings.conciseResponses,
                            onCheckedChange = viewModel::setConciseResponses
                        )
                    }
                }

                // 5. Privacy & Permissions
                item {
                    SettingsSectionCard(title = "Privacy & Permissions") {
                        SettingsSwitchRow(
                            title = "Save Conversation History",
                            subtitle = "Store messages locally in encrypted device app storage (Room)",
                            checked = settings.storeConversationHistory,
                            onCheckedChange = viewModel::setStoreConversationHistory
                        )

                        StatusRow(
                            "Microphone Permission",
                            if (state.micPermissionGranted) "Granted" else "Not granted"
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            StatusRow(
                                "Notifications Permission",
                                if (state.notificationPermissionGranted) "Granted" else "Not granted"
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val perms = buildList {
                                        add(Manifest.permission.RECORD_AUDIO)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            add(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }.toTypedArray()
                                    permissionLauncher.launch(perms)
                                },
                                border = BorderStroke(1.dp, NavyBorder),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.padding(3.dp))
                                Text("Request Permissions", color = TextPrimary)
                            }

                            OutlinedButton(
                                onClick = viewModel::openAppPermissionSettings,
                                border = BorderStroke(1.dp, NavyBorder),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("App Info", color = TextPrimary)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = ErrorRose)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text("Clear All Conversation History", color = ErrorRose)
                        }
                    }
                }

                // 6. About
                item {
                    SettingsSectionCard(title = "About Hey Assistant") {
                        StatusRow("Application", "Hey Assistant v${BuildConfig.VERSION_NAME}")
                        StatusRow("Package", BuildConfig.APPLICATION_ID)
                        Text(
                            text = "Built with Jetpack Compose, Material 3, Room, DataStore, WorkManager, Android SpeechRecognizer, TextToSpeech, and offline OpenWakeWord ONNX wake-word detection. Raw microphone audio is never saved.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = NeonCyan
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = NeonCyan
            )
        )
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}
