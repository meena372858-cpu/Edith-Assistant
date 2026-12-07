package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SpeechLanguageMode
import com.example.data.model.UserSettings
import com.example.ui.ActionStatus
import com.example.ui.EdithUiState
import com.example.ui.components.EdithSoftBackground
import com.example.ui.components.GreenGradientPillButton
import com.example.ui.components.IosToggleSwitch
import com.example.ui.components.SettingsNavCard
import com.example.ui.components.SoftCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CharcoalText
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenBorder
import com.example.ui.theme.FreshGreenDeep
import com.example.ui.theme.FreshGreenSoft
import com.example.ui.theme.LightPurpleBorder
import com.example.ui.theme.LightPurpleDeep
import com.example.ui.theme.LightPurpleSoft
import com.example.ui.theme.MutedGrayText
import com.example.ui.theme.SoftAlertRed
import com.example.ui.theme.SoftDivider
import com.example.ui.theme.SoftGrayText
import com.example.ui.theme.SoftSurfaceMuted

@Composable
fun SettingsHubScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onOpenPersonal: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenBehaviour: () -> Unit,
    modifier: Modifier = Modifier
) {
    EdithSoftBackground(modifier = modifier) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SubScreenHeader(
                    title = stringResource(R.string.settings_title),
                    subtitle = "Personalize your voice assistant",
                    onBack = onBack
                )

                Spacer(modifier = Modifier.height(4.dp))

                SettingsNavCard(
                    icon = Icons.Filled.Person,
                    title = stringResource(R.string.settings_personal_title),
                    subtitle = if (settings.geminiApiKey.isNotBlank()) {
                        "${settings.userName.ifBlank { "Your profile" }} • Gemini key configured"
                    } else {
                        stringResource(R.string.settings_personal_subtitle)
                    },
                    onClick = onOpenPersonal,
                    testTag = "settings_card_personal"
                )

                SettingsNavCard(
                    icon = Icons.Filled.RecordVoiceOver,
                    title = stringResource(R.string.settings_voice_title),
                    subtitle = if (settings.elevenLabsApiKey.isNotBlank()) {
                        settings.selectedVoiceName.ifBlank { "ElevenLabs multilingual v2 active" }
                    } else {
                        stringResource(R.string.settings_voice_subtitle)
                    },
                    onClick = onOpenVoice,
                    testTag = "settings_card_voice"
                )

                SettingsNavCard(
                    icon = Icons.Filled.Tune,
                    title = stringResource(R.string.settings_behaviour_title),
                    subtitle = "Wake word “${settings.wakeWord}” • ${if (settings.echoGuardEnabled) "Echo Guard ON" else "Echo Guard OFF"}",
                    onClick = onOpenBehaviour,
                    testTag = "settings_card_behaviour"
                )

                Spacer(modifier = Modifier.weight(1f, fill = false))

                Text(
                    text = "All keys and preferences are stored locally on your device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedGrayText,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun PersonalSettingsScreen(
    settings: UserSettings,
    uiState: EdithUiState,
    onBack: () -> Unit,
    onSaveIdentity: (String, String, String) -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onTestGeminiKey: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current

    var userName by rememberSaveable { mutableStateOf(settings.userName) }
    var assistantName by rememberSaveable { mutableStateOf(settings.assistantName) }
    var geminiKey by rememberSaveable { mutableStateOf(settings.geminiApiKey) }
    var showGeminiKey by remember { mutableStateOf(false) }

    LaunchedEffect(settings.userName, settings.assistantName) {
        if (userName.isEmpty() && settings.userName.isNotEmpty()) userName = settings.userName
        if (assistantName.isEmpty()) assistantName = settings.assistantName
    }
    LaunchedEffect(settings.geminiApiKey) {
        if (geminiKey.isEmpty() && settings.geminiApiKey.isNotEmpty()) geminiKey = settings.geminiApiKey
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SubScreenHeader(
                    title = stringResource(R.string.settings_personal_title),
                    subtitle = "Identity & Gemini Brain API key",
                    onBack = onBack
                )

                SavedNoticeBanner(uiState.settingsSavedNotice)

                SoftCard {
                    Text(
                        text = "Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalText
                    )
                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it },
                        label = { Text(stringResource(R.string.settings_user_name)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = softTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_user_name")
                    )
                    OutlinedTextField(
                        value = assistantName,
                        onValueChange = { assistantName = it },
                        label = { Text(stringResource(R.string.settings_assistant_name)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = softTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_assistant_name")
                    )
                    GreenGradientPillButton(
                        text = "Save Profile",
                        onClick = { onSaveIdentity(userName, assistantName, settings.wakeWord) },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("save_identity_button")
                    )
                }

                SoftCard {
                    Text(
                        text = "Gemini Brain (Flash)",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalText
                    )
                    OutlinedTextField(
                        value = geminiKey,
                        onValueChange = { geminiKey = it },
                        label = { Text(stringResource(R.string.settings_gemini_key)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                                Icon(
                                    imageVector = if (showGeminiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showGeminiKey) "Hide key" else "Show key"
                                )
                            }
                        },
                        colors = softTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_gemini_key_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GreenGradientPillButton(
                            text = stringResource(R.string.settings_save),
                            onClick = { onSaveGeminiKey(geminiKey) },
                            modifier = Modifier.testTag("save_gemini_key_button")
                        )

                        OutlinedButton(
                            onClick = { onTestGeminiKey(geminiKey) },
                            enabled = uiState.testKeyStatus !is ActionStatus.Loading,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, LightPurpleBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("test_gemini_key_button")
                        ) {
                            if (uiState.testKeyStatus is ActionStatus.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = stringResource(R.string.settings_test_key),
                                color = LightPurpleDeep,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    ActionStatusRow(uiState.testKeyStatus)

                    Row(
                        modifier = Modifier
                            .clickable { uriHandler.openUri("https://aistudio.google.com/apikey") }
                            .padding(vertical = 4.dp)
                            .testTag("get_gemini_key_link"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = LightPurpleDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_get_gemini_key),
                            style = MaterialTheme.typography.labelLarge,
                            color = LightPurpleDeep
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSettingsScreen(
    settings: UserSettings,
    uiState: EdithUiState,
    onBack: () -> Unit,
    onSaveElevenLabsKey: (String) -> Unit,
    onFetchVoices: (String) -> Unit,
    onSelectVoice: (String, String) -> Unit,
    onSaveManualVoiceId: (String) -> Unit,
    onPreviewVoice: (String, String) -> Unit,
    onSelectLanguageMode: (SpeechLanguageMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var elevenKey by rememberSaveable { mutableStateOf(settings.elevenLabsApiKey) }
    var manualVoiceId by rememberSaveable { mutableStateOf(settings.manualVoiceId) }
    var showElevenKey by remember { mutableStateOf(false) }
    var voiceDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(settings.elevenLabsApiKey) {
        if (elevenKey.isEmpty() && settings.elevenLabsApiKey.isNotEmpty()) elevenKey = settings.elevenLabsApiKey
    }
    LaunchedEffect(settings.manualVoiceId) {
        if (manualVoiceId.isEmpty() && settings.manualVoiceId.isNotEmpty()) manualVoiceId = settings.manualVoiceId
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SubScreenHeader(
                    title = stringResource(R.string.settings_voice_title),
                    subtitle = "ElevenLabs TTS & speech recognition language",
                    onBack = onBack
                )

                SavedNoticeBanner(uiState.settingsSavedNotice)

                SoftCard {
                    Text(
                        text = stringResource(R.string.language_mode_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpeechLanguageMode.entries.forEach { mode ->
                            val selected = settings.speechLanguageMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectLanguageMode(mode) },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        when (mode) {
                                            SpeechLanguageMode.AUTO -> "Auto (HI/EN)"
                                            SpeechLanguageMode.HINDI -> "Hindi"
                                            SpeechLanguageMode.ENGLISH -> "English"
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = SoftSurfaceMuted,
                                    selectedContainerColor = FreshGreenSoft,
                                    selectedLabelColor = FreshGreenDeep
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = SoftDivider,
                                    selectedBorderColor = FreshGreenBorder
                                )
                            )
                        }
                    }
                }

                SoftCard {
                    Text(
                        text = "ElevenLabs (eleven_multilingual_v2)",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalText
                    )
                    Text(
                        text = stringResource(R.string.settings_voice_fallback_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftGrayText
                    )

                    OutlinedTextField(
                        value = elevenKey,
                        onValueChange = { elevenKey = it },
                        label = { Text(stringResource(R.string.settings_elevenlabs_key)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        visualTransformation = if (showElevenKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showElevenKey = !showElevenKey }) {
                                Icon(
                                    imageVector = if (showElevenKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showElevenKey) "Hide key" else "Show key"
                                )
                            }
                        },
                        colors = softTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_eleven_key_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GreenGradientPillButton(
                            text = stringResource(R.string.settings_save),
                            onClick = { onSaveElevenLabsKey(elevenKey) },
                            modifier = Modifier.testTag("save_eleven_key_button")
                        )

                        OutlinedButton(
                            onClick = { onFetchVoices(elevenKey) },
                            enabled = uiState.fetchVoicesStatus !is ActionStatus.Loading,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, LightPurpleBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("fetch_voices_button")
                        ) {
                            if (uiState.fetchVoicesStatus is ActionStatus.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = LightPurpleDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_fetch_voices),
                                color = LightPurpleDeep,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    ActionStatusRow(uiState.fetchVoicesStatus)

                    val selectedLabel = settings.cachedVoices
                        .firstOrNull { it.voiceId == settings.selectedVoiceId }
                        ?.let { "${it.name}${if (it.category.isNotBlank()) " (${it.category})" else ""}" }
                        ?: settings.selectedVoiceName.ifBlank {
                            if (settings.cachedVoices.isEmpty()) "Tap Fetch Voices first" else "Select a voice"
                        }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = voiceDropdownExpanded,
                            onExpandedChange = {
                                if (settings.cachedVoices.isNotEmpty()) {
                                    voiceDropdownExpanded = !voiceDropdownExpanded
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedLabel,
                                onValueChange = {},
                                readOnly = true,
                                shape = RoundedCornerShape(16.dp),
                                label = { Text(stringResource(R.string.settings_voice_dropdown)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceDropdownExpanded)
                                },
                                colors = softTextFieldColors(),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("voice_dropdown_field")
                            )

                            ExposedDropdownMenu(
                                expanded = voiceDropdownExpanded,
                                onDismissRequest = { voiceDropdownExpanded = false }
                            ) {
                                settings.cachedVoices.forEach { voice ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (voice.category.isNotBlank()) {
                                                    "${voice.name} (${voice.category})"
                                                } else {
                                                    voice.name
                                                }
                                            )
                                        },
                                        onClick = {
                                            onSelectVoice(voice.voiceId, voice.name)
                                            voiceDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val idToTest = manualVoiceId.trim().ifBlank { settings.selectedVoiceId }
                                onPreviewVoice(elevenKey, idToTest)
                            },
                            enabled = elevenKey.isNotBlank() && uiState.previewVoiceStatus !is ActionStatus.Loading,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, LightPurpleBorder),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("preview_voice_button")
                        ) {
                            if (uiState.previewVoiceStatus is ActionStatus.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(R.string.settings_preview_voice),
                                    tint = LightPurpleDeep
                                )
                            }
                        }
                    }

                    ActionStatusRow(uiState.previewVoiceStatus)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualVoiceId,
                            onValueChange = { manualVoiceId = it },
                            label = { Text(stringResource(R.string.settings_manual_voice_id)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = softTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_voice_id_input")
                        )
                        GreenGradientPillButton(
                            text = stringResource(R.string.settings_save),
                            onClick = { onSaveManualVoiceId(manualVoiceId) },
                            modifier = Modifier.testTag("save_manual_voice_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BehaviourSettingsScreen(
    settings: UserSettings,
    uiState: EdithUiState,
    onBack: () -> Unit,
    onSaveWakeWord: (String, String, String) -> Unit,
    onToggleChime: (Boolean) -> Unit,
    onToggleEchoGuard: (Boolean) -> Unit,
    onToggleCamera: (Boolean) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var wakeWord by rememberSaveable { mutableStateOf(settings.wakeWord) }

    LaunchedEffect(settings.wakeWord) {
        if (wakeWord.isEmpty()) wakeWord = settings.wakeWord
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SubScreenHeader(
                    title = stringResource(R.string.settings_behaviour_title),
                    subtitle = "Wake word, echo guard, chime & camera",
                    onBack = onBack
                )

                SavedNoticeBanner(uiState.settingsSavedNotice)

                SoftCard {
                    Text(
                        text = "Wake Word Phrase",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalText
                    )
                    OutlinedTextField(
                        value = wakeWord,
                        onValueChange = { wakeWord = it },
                        label = { Text(stringResource(R.string.settings_wake_word)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = softTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_wake_word")
                    )
                    GreenGradientPillButton(
                        text = "Save Wake Word",
                        onClick = { onSaveWakeWord(settings.userName, settings.assistantName, wakeWord) },
                        leadingIcon = Icons.Filled.GraphicEq,
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("save_wake_word_button")
                    )
                }

                SoftCard {
                    Text(
                        text = "Controls & Audio Guards",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalText
                    )

                    BehaviourToggleRow(
                        title = "Wake Word Listener",
                        subtitle = "Listen continuously for “${settings.wakeWord}” while app is open",
                        checked = settings.wakeWordEnabled,
                        onCheckedChange = onToggleWakeWord,
                        testTag = "toggle_wake_word_setting"
                    )
                    BehaviourToggleRow(
                        title = stringResource(R.string.settings_toggle_chime),
                        subtitle = stringResource(R.string.settings_toggle_chime_desc),
                        checked = settings.activationChimeEnabled,
                        onCheckedChange = onToggleChime,
                        testTag = "toggle_activation_chime"
                    )
                    BehaviourToggleRow(
                        title = stringResource(R.string.settings_toggle_echo_guard),
                        subtitle = stringResource(R.string.settings_toggle_echo_guard_desc),
                        checked = settings.echoGuardEnabled,
                        onCheckedChange = onToggleEchoGuard,
                        testTag = "toggle_echo_guard"
                    )
                    BehaviourToggleRow(
                        title = stringResource(R.string.settings_toggle_camera),
                        subtitle = stringResource(R.string.settings_toggle_camera_desc),
                        checked = settings.cameraEnabled,
                        onCheckedChange = onToggleCamera,
                        testTag = "toggle_camera_vision"
                    )
                }
            }
        }
    }
}

@Composable
private fun BehaviourToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = CharcoalText,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SoftGrayText
            )
        }
        IosToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescription = title,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SavedNoticeBanner(notice: String?) {
    if (!notice.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = FreshGreenSoft,
            border = BorderStroke(1.dp, FreshGreenBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = notice,
                style = MaterialTheme.typography.bodyMedium,
                color = FreshGreenDeep,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun ActionStatusRow(status: ActionStatus) {
    when (status) {
        ActionStatus.Idle, ActionStatus.Loading -> Unit
        is ActionStatus.Success -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = FreshGreenDeep,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = status.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FreshGreenDeep
                )
            }
        }
        is ActionStatus.Error -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = SoftAlertRed,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = status.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftAlertRed
                )
            }
        }
    }
}

@Composable
private fun softTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FreshGreen,
    unfocusedBorderColor = SoftDivider,
    focusedLabelColor = FreshGreenDeep,
    unfocusedLabelColor = SoftGrayText,
    focusedContainerColor = CardWhite,
    unfocusedContainerColor = SoftSurfaceMuted.copy(alpha = 0.6f),
    focusedTextColor = CharcoalText,
    unfocusedTextColor = CharcoalText
)
