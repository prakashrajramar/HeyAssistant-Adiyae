package com.heyassistant.ai.presentation.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.heyassistant.ai.ai.conversation.ConversationManager
import com.heyassistant.ai.domain.model.AssistantState
import com.heyassistant.ai.domain.model.ConversationMessage
import com.heyassistant.ai.presentation.components.ChatMessageBubble
import com.heyassistant.ai.presentation.theme.NavyBorder
import com.heyassistant.ai.presentation.theme.NavyCard
import com.heyassistant.ai.presentation.theme.NeonCyan
import com.heyassistant.ai.presentation.theme.TextPrimary
import com.heyassistant.ai.presentation.theme.TextSecondary

private val quickSuggestions = listOf(
    "What time is it?",
    "Set an alarm for 7:30 AM",
    "Open Settings",
    "Navigate to nearest coffee shop",
    "Explain quantum computing simply"
)

@Composable
fun ChatThreadPanel(
    messages: List<ConversationMessage>,
    assistantState: AssistantState,
    onCopyMessage: (String) -> Unit,
    onRetryLast: () -> Unit,
    onSpeakMessage: (ConversationMessage) -> Unit,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, assistantState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    if (messages.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = ConversationManager.DEFAULT_GREETING,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                }
            }

            Text(
                text = "Try asking",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickSuggestions) { suggestion ->
                    Surface(
                        onClick = { onSuggestionClick(suggestion) },
                        shape = RoundedCornerShape(16.dp),
                        color = NavyCard.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    } else {
        val lastAssistantId = messages.lastOrNull {
            it.role == com.heyassistant.ai.domain.model.MessageRole.ASSISTANT
        }?.id

        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    onCopy = onCopyMessage,
                    onRetry = if (msg.id == lastAssistantId) onRetryLast else null,
                    onSpeakAgain = onSpeakMessage
                )
            }

            if (assistantState is AssistantState.Processing) {
                item(key = "loading_indicator") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = NeonCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Thinking...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
