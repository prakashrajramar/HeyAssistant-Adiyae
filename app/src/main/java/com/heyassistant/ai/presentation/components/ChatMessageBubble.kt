package com.heyassistant.ai.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.heyassistant.ai.domain.model.ConversationMessage
import com.heyassistant.ai.domain.model.MessageRole
import com.heyassistant.ai.presentation.theme.CosmicPurple
import com.heyassistant.ai.presentation.theme.ElectricBlue
import com.heyassistant.ai.presentation.theme.ErrorRose
import com.heyassistant.ai.presentation.theme.NavyBorder
import com.heyassistant.ai.presentation.theme.NavyCard
import com.heyassistant.ai.presentation.theme.NeonCyan
import com.heyassistant.ai.presentation.theme.TextPrimary
import com.heyassistant.ai.presentation.theme.TextSecondary
import com.heyassistant.ai.utils.DateTimeFormatterUtil

@Composable
fun ChatMessageBubble(
    message: ConversationMessage,
    onCopy: (String) -> Unit,
    onRetry: (() -> Unit)? = null,
    onSpeakAgain: ((ConversationMessage) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isUser = message.role == MessageRole.USER

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = if (isUser) ElectricBlue.copy(alpha = 0.22f) else NavyCard,
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    message.isError -> ErrorRose.copy(alpha = 0.6f)
                    isUser -> NeonCyan.copy(alpha = 0.45f)
                    else -> NavyBorder
                }
            ),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (!message.actionSummary.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .background(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        NeonCyan.copy(alpha = 0.16f),
                                        CosmicPurple.copy(alpha = 0.16f)
                                    )
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = message.actionSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                        }
                    }
                }

                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (message.isError) ErrorRose else TextPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateTimeFormatterUtil.formatMessageTime(message.timestampMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary.copy(alpha = 0.8f)
                    )

                    if (!isUser) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onSpeakAgain != null && !message.isError) {
                                IconButton(
                                    onClick = { onSpeakAgain(message) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Speak response",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onCopy(message.content) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy response",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            if (onRetry != null) {
                                IconButton(
                                    onClick = onRetry,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Retry response",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
