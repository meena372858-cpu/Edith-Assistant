package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AssistantState
import com.example.data.model.SpeechLanguageMode
import com.example.data.model.UserSettings
import com.example.ui.EdithUiState
import com.example.ui.components.EdithLogo
import com.example.ui.components.EdithOrb
import com.example.ui.components.EdithSoftBackground
import com.example.ui.components.GreenGradientIconTile
import com.example.ui.components.SoftCard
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
import com.example.ui.theme.SoftAlertRedBg
import com.example.ui.theme.SoftAmber
import com.example.ui.theme.SoftDivider
import com.example.ui.theme.SoftGrayText
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceAssistantScreen(
    uiState: EdithUiState,
    settings: UserSettings,
    rmsLevel: Float,
    isRecognizerAvailable: Boolean,
    onOpenDrawer: () -> Unit,
    onOrbOrMicClick: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onCycleLanguage: (SpeechLanguageMode) -> Unit,
    onSubmitText: (String) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onDismissError: () -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTextInput by rememberSaveable { mutableStateOf(false) }
    var textPrompt by rememberSaveable { mutableStateOf("") }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val greetingText = remember(settings.userName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeGreeting = when {
            hour in 5..11 -> "Good morning"
            hour in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
        if (settings.userName.isNotBlank()) "$timeGreeting, ${settings.userName}" else timeGreeting
    }

    val stateLabel = when (uiState.assistantState) {
        AssistantState.IDLE -> stringResource(R.string.state_idle)
        AssistantState.LISTENING -> stringResource(R.string.state_listening)
        AssistantState.THINKING -> stringResource(R.string.state_thinking)
        AssistantState.SPEAKING -> stringResource(R.string.state_speaking)
    }

    val statusChipBg = when (uiState.assistantState) {
        AssistantState.IDLE -> LightPurpleSoft
        AssistantState.LISTENING -> FreshGreenSoft
        AssistantState.THINKING -> LightPurpleSoft
        AssistantState.SPEAKING -> FreshGreenSoft
    }

    val statusChipColor = when (uiState.assistantState) {
        AssistantState.IDLE -> LightPurpleDeep
        AssistantState.LISTENING -> FreshGreenDeep
        AssistantState.THINKING -> LightPurpleDeep
        AssistantState.SPEAKING -> FreshGreenDeep
    }

    val hasAlertBadge = settings.geminiApiKey.isBlank() ||
        !uiState.hasMicPermission ||
        uiState.errorBanner != null ||
        uiState.statusNotice != null

    EdithSoftBackground(modifier = modifier) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar: Menu Left | Greeting Center | Notification Bell Right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CardWhite,
                        border = BorderStroke(1.dp, LightPurpleBorder.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(6.dp, CircleShape, ambientColor = LightPurple.copy(alpha = 0.14f))
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.menu_cd),
                                tint = CharcoalText
                            )
                        }
                    }

                    Text(
                        text = greetingText,
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    )

                    Box {
                        Surface(
                            shape = CircleShape,
                            color = CardWhite,
                            border = BorderStroke(1.dp, LightPurpleBorder.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(6.dp, CircleShape, ambientColor = LightPurple.copy(alpha = 0.14f))
                        ) {
                            IconButton(
                                onClick = { showNotificationsSheet = true },
                                modifier = Modifier.testTag("notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = stringResource(R.string.notifications_cd),
                                    tint = CharcoalText
                                )
                            }
                        }
                        if (hasAlertBadge) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(FreshGreen)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Brand Header: Logo + Name with only "Edith Assistant" directly below
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EdithLogo(size = 38.dp)
                    Text(
                        text = settings.assistantName.ifBlank { "Edith" },
                        style = MaterialTheme.typography.titleLarge,
                        color = CharcoalText,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Edith Assistant",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftGrayText,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Soft quick chips: Wake word & Language
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = settings.wakeWordEnabled && uiState.hasMicPermission,
                        onClick = {
                            if (!uiState.hasMicPermission) {
                                onRequestMicPermission()
                            } else {
                                onToggleWakeWord(!settings.wakeWordEnabled)
                            }
                        },
                        shape = CircleShape,
                        label = {
                            Text(
                                text = if (settings.wakeWordEnabled && uiState.hasMicPermission) {
                                    stringResource(R.string.wake_word_badge_on, settings.wakeWord)
                                } else {
                                    stringResource(R.string.wake_word_badge_off)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (settings.wakeWordEnabled && uiState.hasMicPermission) {
                                    Icons.Filled.GraphicEq
                                } else {
                                    Icons.Filled.MicOff
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CardWhite,
                            labelColor = SoftGrayText,
                            selectedContainerColor = FreshGreenSoft,
                            selectedLabelColor = FreshGreenDeep,
                            selectedLeadingIconColor = FreshGreenDeep
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = settings.wakeWordEnabled && uiState.hasMicPermission,
                            borderColor = SoftDivider,
                            selectedBorderColor = FreshGreenBorder
                        ),
                        modifier = Modifier.testTag("wake_word_chip")
                    )

                    val nextLang = when (settings.speechLanguageMode) {
                        SpeechLanguageMode.AUTO -> SpeechLanguageMode.HINDI
                        SpeechLanguageMode.HINDI -> SpeechLanguageMode.ENGLISH
                        SpeechLanguageMode.ENGLISH -> SpeechLanguageMode.AUTO
                    }
                    FilterChip(
                        selected = true,
                        onClick = { onCycleLanguage(nextLang) },
                        shape = CircleShape,
                        label = { Text(settings.speechLanguageMode.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LightPurpleSoft,
                            selectedLabelColor = LightPurpleDeep
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = true,
                            selectedBorderColor = LightPurpleBorder
                        ),
                        modifier = Modifier.testTag("language_cycle_chip")
                    )
                }

                // Inline banners for missing key / mic permission / error / TTS notice
                if (settings.geminiApiKey.isBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SoftBannerCard(
                        message = stringResource(R.string.error_no_gemini_key),
                        accentColor = SoftAmber,
                        bgColor = CardWhite,
                        actionLabel = "Settings",
                        onAction = onOpenSettings
                    )
                } else if (!uiState.hasMicPermission) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SoftBannerCard(
                        message = stringResource(R.string.mic_permission_desc),
                        accentColor = FreshGreenDeep,
                        bgColor = CardWhite,
                        actionLabel = stringResource(R.string.grant_permission),
                        onAction = onRequestMicPermission
                    )
                }

                AnimatedVisibility(visible = uiState.errorBanner != null) {
                    uiState.errorBanner?.let { err ->
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            SoftBannerCard(
                                message = err,
                                accentColor = SoftAlertRed,
                                bgColor = SoftAlertRedBg,
                                actionLabel = if (err.contains("key", ignoreCase = true)) "Settings" else null,
                                onAction = onOpenSettings,
                                onDismiss = onDismissError
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = uiState.statusNotice != null) {
                    uiState.statusNotice?.let { notice ->
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            SoftBannerCard(
                                message = notice,
                                accentColor = LightPurpleDeep,
                                bgColor = CardWhite,
                                onDismiss = onDismissNotice
                            )
                        }
                    }
                }

                if (!isRecognizerAvailable) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SoftBannerCard(
                        message = stringResource(R.string.error_speech_unavailable),
                        accentColor = SoftAmber,
                        bgColor = CardWhite
                    )
                }

                // Center Hero: Big Glowing Orb + Status Chip + Transcript Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    EdithOrb(
                        state = uiState.assistantState,
                        rmsLevel = rmsLevel,
                        assistantName = settings.assistantName,
                        onClick = {
                            if (!uiState.hasMicPermission) {
                                onRequestMicPermission()
                            } else {
                                onOrbOrMicClick()
                            }
                        },
                        orbSize = 230.dp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Status chip right below the orb
                    Surface(
                        shape = CircleShape,
                        color = statusChipBg,
                        border = BorderStroke(
                            1.dp,
                            if (uiState.assistantState == AssistantState.LISTENING ||
                                uiState.assistantState == AssistantState.SPEAKING
                            ) {
                                FreshGreenBorder
                            } else {
                                LightPurpleBorder
                            }
                        ),
                        modifier = Modifier.testTag("assistant_state_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusChipColor)
                            )
                            Text(
                                text = stateLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = statusChipColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val hasTranscript = uiState.liveTranscript.isNotBlank()
                    val hasReply = uiState.lastReply.isNotBlank()

                    if (hasTranscript || hasReply) {
                        SoftCard(
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            if (hasTranscript) {
                                Text(
                                    text = "“${uiState.liveTranscript}”",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FreshGreenDeep,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (hasReply) {
                                Text(
                                    text = uiState.lastReply,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = CharcoalText
                                )
                            }
                        }
                    } else {
                        Text(
                            text = if (uiState.hasMicPermission) {
                                "Say “${settings.wakeWord}” or tap the mic to talk in Hindi, English, or Hinglish."
                            } else {
                                "Grant microphone access or tap the keyboard icon below to type."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftGrayText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }

                // Optional Text Input Bar
                AnimatedVisibility(
                    visible = showTextInput || !isRecognizerAvailable,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = textPrompt,
                            onValueChange = { textPrompt = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.ask_anything_hint),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FreshGreen,
                                unfocusedBorderColor = LightPurpleBorder,
                                focusedContainerColor = CardWhite,
                                unfocusedContainerColor = CardWhite,
                                focusedTextColor = CharcoalText,
                                unfocusedTextColor = CharcoalText
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (textPrompt.isNotBlank()) {
                                        onSubmitText(textPrompt)
                                        textPrompt = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("voice_text_input")
                        )

                        Button(
                            onClick = {
                                if (textPrompt.isNotBlank()) {
                                    onSubmitText(textPrompt)
                                    textPrompt = ""
                                }
                            },
                            enabled = textPrompt.isNotBlank() && uiState.assistantState != AssistantState.THINKING,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(FreshGreen, FreshGreenDeep)))
                                .testTag("send_prompt_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.send_prompt_cd),
                                tint = Color.White
                            )
                        }
                    }
                }

                // Bottom Controls: Camera Button | Pill Mic Button | Keyboard Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CardWhite,
                        border = BorderStroke(
                            1.dp,
                            if (settings.cameraEnabled) LightPurpleBorder else SoftDivider
                        ),
                        modifier = Modifier
                            .size(54.dp)
                            .shadow(6.dp, CircleShape, ambientColor = LightPurple.copy(alpha = 0.16f))
                    ) {
                        IconButton(
                            onClick = onOpenCamera,
                            modifier = Modifier.testTag("camera_vision_button")
                        ) {
                            Icon(
                                imageVector = if (settings.cameraEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                contentDescription = stringResource(R.string.camera_vision_cd),
                                tint = if (settings.cameraEnabled) LightPurpleDeep else MutedGrayText
                            )
                        }
                    }

                    // Pill-shaped green gradient mic button
                    val isListeningOrSpeaking = uiState.assistantState == AssistantState.LISTENING ||
                        uiState.assistantState == AssistantState.SPEAKING

                    val micBrush = when (uiState.assistantState) {
                        AssistantState.THINKING -> Brush.horizontalGradient(listOf(LightPurple, LightPurpleDeep))
                        AssistantState.SPEAKING -> Brush.horizontalGradient(listOf(LightPurpleDeep, FreshGreen))
                        else -> Brush.horizontalGradient(listOf(FreshGreen, FreshGreenDeep))
                    }

                    Button(
                        onClick = {
                            if (!uiState.hasMicPermission) {
                                onRequestMicPermission()
                            } else {
                                onOrbOrMicClick()
                            }
                        },
                        enabled = uiState.assistantState != AssistantState.THINKING,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            contentColor = Color.White,
                            disabledContentColor = Color.White.copy(alpha = 0.9f)
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .height(58.dp)
                            .shadow(
                                elevation = 12.dp,
                                shape = CircleShape,
                                ambientColor = FreshGreen.copy(alpha = 0.35f),
                                spotColor = LightPurple.copy(alpha = 0.25f)
                            )
                            .clip(CircleShape)
                            .background(micBrush)
                            .testTag("tap_to_talk_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 28.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isListeningOrSpeaking) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = when (uiState.assistantState) {
                                    AssistantState.IDLE -> stringResource(R.string.tap_to_talk)
                                    AssistantState.LISTENING, AssistantState.SPEAKING -> stringResource(R.string.tap_to_stop)
                                    AssistantState.THINKING -> stringResource(R.string.state_thinking)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (showTextInput) FreshGreenSoft else CardWhite,
                        border = BorderStroke(
                            1.dp,
                            if (showTextInput) FreshGreenBorder else LightPurpleBorder
                        ),
                        modifier = Modifier
                            .size(54.dp)
                            .shadow(6.dp, CircleShape, ambientColor = LightPurple.copy(alpha = 0.16f))
                    ) {
                        IconButton(
                            onClick = { showTextInput = !showTextInput },
                            modifier = Modifier.testTag("toggle_keyboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Keyboard,
                                contentDescription = "Toggle text input",
                                tint = if (showTextInput) FreshGreenDeep else CharcoalText
                            )
                        }
                    }
                }

                // Required Footer
                Text(
                    text = stringResource(R.string.created_by_footer),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedGrayText,
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                )
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = CardWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Assistant Status",
                    style = MaterialTheme.typography.titleLarge,
                    color = CharcoalText
                )

                StatusItemRow(
                    title = "Gemini Brain",
                    detail = if (settings.geminiApiKey.isNotBlank()) "API key saved locally" else "API key not configured",
                    isHealthy = settings.geminiApiKey.isNotBlank()
                )
                StatusItemRow(
                    title = "Voice Engine",
                    detail = if (settings.elevenLabsApiKey.isNotBlank()) {
                        "ElevenLabs (eleven_multilingual_v2) + Device TTS fallback"
                    } else {
                        "Device Text-to-Speech active"
                    },
                    isHealthy = true
                )
                StatusItemRow(
                    title = "Microphone & Wake Word",
                    detail = if (uiState.hasMicPermission) {
                        if (settings.wakeWordEnabled) "Listening for “${settings.wakeWord}”" else "Tap-to-talk ready"
                    } else {
                        "Microphone permission needed"
                    },
                    isHealthy = uiState.hasMicPermission
                )
                StatusItemRow(
                    title = "Camera Vision",
                    detail = if (!settings.cameraEnabled) "Turned off in Settings" else if (uiState.hasCameraPermission) "Ready" else "Permission requested on open",
                    isHealthy = settings.cameraEnabled
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatusItemRow(
    title: String,
    detail: String,
    isHealthy: Boolean
) {
    SoftCard(cornerRadius = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GreenGradientIconTile(
                icon = if (isHealthy) Icons.Filled.GraphicEq else Icons.Filled.Settings,
                tileSize = 40.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CharcoalText
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftGrayText
                )
            }
        }
    }
}

@Composable
private fun SoftBannerCard(
    message: String,
    accentColor: Color,
    bgColor: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(18.dp), ambientColor = accentColor.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = CharcoalText,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    colors = ButtonDefaults.textButtonColors(contentColor = accentColor)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
            if (onDismiss != null) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss",
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
