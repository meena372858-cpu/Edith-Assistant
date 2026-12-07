package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.UserSettings
import com.example.ui.components.EdithSoftBackground
import com.example.ui.components.GreenGradientIconTile
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CharcoalText
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenBorder
import com.example.ui.theme.FreshGreenDeep
import com.example.ui.theme.FreshGreenSoft
import com.example.ui.theme.LightPurple
import com.example.ui.theme.LightPurpleBorder
import com.example.ui.theme.LightPurpleDeep
import com.example.ui.theme.LightPurpleSoft
import com.example.ui.theme.MutedGrayText
import com.example.ui.theme.SoftAlertRed
import com.example.ui.theme.SoftGrayText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatHistoryScreen(
    messages: List<ChatMessage>,
    settings: UserSettings,
    onBack: () -> Unit,
    onClearAll: () -> Unit,
    onDeleteMessage: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearConfirm by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    EdithSoftBackground(modifier = modifier) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                SubScreenHeader(
                    title = stringResource(R.string.history_title),
                    subtitle = "${messages.size} messages saved locally",
                    onBack = onBack,
                    trailingAction = {
                        if (messages.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = CardWhite,
                                border = BorderStroke(1.dp, SoftAlertRed.copy(alpha = 0.3f)),
                                modifier = Modifier.size(46.dp)
                            ) {
                                IconButton(
                                    onClick = { showClearConfirm = true },
                                    modifier = Modifier.testTag("clear_history_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = stringResource(R.string.history_clear),
                                        tint = SoftAlertRed
                                    )
                                }
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            GreenGradientIconTile(
                                icon = Icons.Filled.Forum,
                                tileSize = 64.dp
                            )
                            Text(
                                text = stringResource(R.string.history_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = CharcoalText
                            )
                            Text(
                                text = stringResource(R.string.history_empty_desc, settings.wakeWord),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftGrayText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            SoftChatBubble(
                                message = msg,
                                assistantName = settings.assistantName,
                                onDelete = { onDeleteMessage(msg.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear chat history?") },
            text = { Text("All local conversation turns stored on this device will be permanently removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = SoftAlertRed)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SoftChatBubble(
    message: ChatMessage,
    assistantName: String,
    onDelete: () -> Unit
) {
    val isUser = message.role == "user"
    val timeText = remember(message.timestamp) {
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(message.timestamp))
    }

    val bubbleShape = RoundedCornerShape(
        topStart = 22.dp,
        topEnd = 22.dp,
        bottomStart = if (isUser) 22.dp else 6.dp,
        bottomEnd = if (isUser) 6.dp else 22.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = bubbleShape,
            color = if (isUser) FreshGreenSoft else CardWhite,
            border = BorderStroke(
                1.dp,
                if (isUser) FreshGreenBorder else LightPurpleBorder
            ),
            modifier = Modifier
                .widthIn(max = 330.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = bubbleShape,
                    ambientColor = if (isUser) FreshGreen.copy(alpha = 0.12f) else LightPurple.copy(alpha = 0.12f)
                )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isUser) stringResource(R.string.history_role_user) else assistantName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isUser) FreshGreenDeep else LightPurpleDeep,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (message.isVision) {
                            Surface(
                                shape = CircleShape,
                                color = LightPurpleSoft
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = null,
                                        tint = LightPurpleDeep,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.history_vision_tag),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LightPurpleDeep
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedGrayText
                        )
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete message",
                                tint = MutedGrayText,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = CharcoalText
                )
            }
        }
    }
}
