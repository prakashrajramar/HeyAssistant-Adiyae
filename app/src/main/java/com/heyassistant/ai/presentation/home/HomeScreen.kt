package com.heyassistant.ai.presentation.home

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.heyassistant.ai.domain.model.AssistantState
import com.heyassistant.ai.domain.model.WakeWordStatus
import com.heyassistant.ai.presentation.chat.ChatThreadPanel
import com.heyassistant.ai.presentation.components.ActionConfirmationDialog
import com.heyassistant.ai.presentation.components.MicButton
import com.heyassistant.ai.presentation.components.MicrophonePermissionDialog
import com.heyassistant.ai.presentation.components.VoiceOrb
import com.heyassistant.ai.presentation.theme.CosmicPurple
import com.heyassistant.ai.presentation.theme.DeepNavy
import com.heyassistant.ai.presentation.theme.ElectricBlue
import com.heyassistant.ai.presentation.theme.ErrorRose
import com.heyassistant.ai.presentation.theme.NavyBorder
import com.heyassistant.ai.presentation.theme.NavyCard
import com.heyassistant.ai.presentation.theme.NavySurface
import com.heyassistant.ai.presentation.theme.NeonCyan
import com.heyassistant.ai.presentation.theme.ObsidianBlack
import com.heyassistant.ai.presentation.theme.SuccessMint
import com.heyassistant.ai.presentation.theme.TextPrimary
import com.heyassistant.ai.presentation.theme.TextSecondary

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val copyToClipboard: (String) -> Unit = { text ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Hey Assistant", text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicrophonePermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                HomeUiEvent.RequestRecordAudioPermission -> {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                is HomeUiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    if (state.showMicRationale) {
        MicrophonePermissionDialog(
            onGrantPermission = { viewModel.requestMicrophonePermission() },
            onDismiss = { viewModel.dismissMicRationale() }
        )
    }

    state.pendingConfirmation?.let { pending ->
        ActionConfirmationDialog(
            title = pending.title,
            detail = pending.detail,
            onConfirm = { viewModel.confirmPendingAction() },
            onDismiss = { viewModel.dismissPendingAction() }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepNavy, ObsidianBlack)
                )
            )
    ) {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                HomeTopBar(
                    wakeWordStatus = state.wakeWordStatus,
                    hasMessages = state.messages.isNotEmpty(),
                    onNewChat = { viewModel.startNewConversation() },
                    onClearChat = { viewModel.clearCurrentConversation() },
                    onOpenHistory = onOpenHistory,
                    onOpenSettings = onOpenSettings
                )
            },
            bottomBar = {
                HomeBottomBar(
                    inputText = state.inputText,
                    assistantState = state.assistantState,
                    onInputChange = viewModel::onInputTextChanged,
                    onSendText = viewModel::onSendTypedText,
                    onMicClick = viewModel::onMicOrOrbPressed,
                    onStopSpeaking = viewModel::stopSpeaking
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWide = maxWidth >= 720.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OrbStatusPanel(
                            state = state,
                            onOrbClick = viewModel::onMicOrOrbPressed,
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight()
                        )
                        ChatThreadPanel(
                            messages = state.messages,
                            assistantState = state.assistantState,
                            onCopyMessage = copyToClipboard,
                            onRetryLast = viewModel::retryLastPrompt,
                            onSpeakMessage = viewModel::speakMessage,
                            onSuggestionClick = viewModel::onSuggestionClicked,
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        OrbStatusPanel(
                            state = state,
                            onOrbClick = viewModel::onMicOrOrbPressed,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ChatThreadPanel(
                            messages = state.messages,
                            assistantState = state.assistantState,
                            onCopyMessage = copyToClipboard,
                            onRetryLast = viewModel::retryLastPrompt,
                            onSpeakMessage = viewModel::speakMessage,
                            onSuggestionClick = viewModel::onSuggestionClicked,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    wakeWordStatus: WakeWordStatus,
    hasMessages: Boolean,
    onNewChat: () -> Unit,
    onClearChat: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Hey Assistant",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        brush = Brush.horizontalGradient(
                            listOf(NeonCyan, ElectricBlue, CosmicPurple)
                        ),
                        fontWeight = FontWeight.Bold
                    )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val badgeColor = when (wakeWordStatus) {
                        WakeWordStatus.Listening -> SuccessMint
                        is WakeWordStatus.Error, WakeWordStatus.PermissionDenied -> ErrorRose
                        else -> TextSecondary
                    }
                    Icon(
                        imageVector = Icons.Rounded.Hearing,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = wakeWordStatus.summaryLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasMessages) {
                    IconButton(onClick = onNewChat) {
                        Icon(
                            imageVector = Icons.Rounded.AddComment,
                            contentDescription = "New conversation",
                            tint = TextPrimary
                        )
                    }
                    IconButton(onClick = onClearChat) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear conversation",
                            tint = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onOpenHistory) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Conversation history",
                        tint = TextPrimary
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun OrbStatusPanel(
    state: HomeUiState,
    onOrbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        VoiceOrb(
            state = state.assistantState,
            onClick = onOrbClick,
            size = 164.dp
        )

        val statusTitle = when (val s = state.assistantState) {
            AssistantState.Idle -> "Ready — Tap orb or mic to speak"
            is AssistantState.Listening -> "Listening..."
            is AssistantState.Processing -> "Processing your request..."
            is AssistantState.Speaking -> "Speaking..."
            is AssistantState.Error -> s.message
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = NavySurface.copy(alpha = 0.85f),
            border = BorderStroke(
                1.dp,
                if (state.assistantState is AssistantState.Error) ErrorRose.copy(alpha = 0.5f) else NavyBorder
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = statusTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.assistantState is AssistantState.Error) ErrorRose else NeonCyan
                )
                val speechPreview = when (val s = state.assistantState) {
                    is AssistantState.Listening -> s.partialTranscript
                    is AssistantState.Processing -> s.userTranscript
                    else -> state.lastRecognizedSpeech
                }
                if (speechPreview.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "\"$speechPreview\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeBottomBar(
    inputText: String,
    assistantState: AssistantState,
    onInputChange: (String) -> Unit,
    onSendText: () -> Unit,
    onMicClick: () -> Unit,
    onStopSpeaking: () -> Unit
) {
    Surface(
        color = NavySurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, NavyBorder),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(visible = assistantState is AssistantState.Speaking) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    FilledTonalButton(
                        onClick = onStopSpeaking,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.StopCircle,
                            contentDescription = null,
                            tint = ErrorRose,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stop Speaking", color = TextPrimary)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = "Ask Hey Assistant anything...",
                            color = TextSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NavyCard,
                        unfocusedContainerColor = NavyCard,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = NavyBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = NeonCyan
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSendText() }),
                    trailingIcon = {
                        if (inputText.isNotBlank()) {
                            IconButton(
                                onClick = onSendText,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(36.dp)
                                    .background(ElectricBlue, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send message",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                MicButton(
                    state = assistantState,
                    onClick = onMicClick
                )
            }
        }
    }
}
