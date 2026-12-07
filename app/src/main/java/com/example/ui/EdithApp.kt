package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.EdithLoadingScreen
import com.example.ui.components.EdithLogo
import com.example.ui.components.GreenGradientIconTile
import kotlinx.coroutines.delay
import com.example.ui.screens.BehaviourSettingsScreen
import com.example.ui.screens.CameraVisionScreen
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.PersonalSettingsScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.VoiceSettingsScreen
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CharcoalText
import com.example.ui.theme.FreshGreenBorder
import com.example.ui.theme.FreshGreenDeep
import com.example.ui.theme.FreshGreenSoft
import com.example.ui.theme.LightPurpleDeep
import com.example.ui.theme.MutedGrayText
import com.example.ui.theme.SoftDivider
import com.example.ui.theme.SoftGrayText
import com.example.ui.theme.SoftLavenderTint
import com.example.ui.theme.SoftMintTint
import com.example.ui.theme.SoftOffWhite
import kotlinx.coroutines.launch

const val ROUTE_VOICE = "voice"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_SETTINGS_PERSONAL = "settings_personal"
const val ROUTE_SETTINGS_VOICE = "settings_voice"
const val ROUTE_SETTINGS_BEHAVIOUR = "settings_behaviour"
const val ROUTE_PERMISSIONS = "permissions"
const val ROUTE_PRIVACY = "privacy"
const val ROUTE_CAMERA = "camera"

private data class DrawerDestination(
    val route: String,
    val labelRes: Int,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String
)

private val drawerDestinations = listOf(
    DrawerDestination(
        route = ROUTE_VOICE,
        labelRes = R.string.nav_voice,
        subtitle = "Voice orb & live assistant",
        icon = Icons.Filled.GraphicEq,
        testTag = "drawer_item_voice"
    ),
    DrawerDestination(
        route = ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        subtitle = "Personal, Voice & Behaviour",
        icon = Icons.Filled.Settings,
        testTag = "drawer_item_settings"
    ),
    DrawerDestination(
        route = ROUTE_HISTORY,
        labelRes = R.string.nav_history,
        subtitle = "Past voice & vision chats",
        icon = Icons.Filled.Forum,
        testTag = "drawer_item_history"
    ),
    DrawerDestination(
        route = ROUTE_PERMISSIONS,
        labelRes = R.string.nav_permissions,
        subtitle = "Microphone & Camera access",
        icon = Icons.Filled.Security,
        testTag = "drawer_item_permissions"
    ),
    DrawerDestination(
        route = ROUTE_PRIVACY,
        labelRes = R.string.nav_privacy,
        subtitle = "Local storage & data reset",
        icon = Icons.Filled.Lock,
        testTag = "drawer_item_privacy"
    )
)

@Composable
fun EdithApp(
    viewModel: EdithViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_VOICE

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val isRecognizerAvailable by viewModel.isRecognizerAvailable.collectAsStateWithLifecycle()
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(850L)
        showSplash = false
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.onPermissionsUpdated()
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.onPermissionsUpdated()
    }

    LaunchedEffect(Unit) {
        if (!uiState.hasMicPermission) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForegroundChanged(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun navigateDrawerTo(route: String) {
        coroutineScope.launch { drawerState.close() }
        if (route == ROUTE_VOICE) {
            navController.popBackStack(ROUTE_VOICE, inclusive = false)
        } else {
            navController.navigate(route) {
                popUpTo(ROUTE_VOICE) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentRoute != ROUTE_CAMERA,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = SoftOffWhite,
                modifier = Modifier.width(304.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    SoftMintTint,
                                    SoftOffWhite,
                                    SoftLavenderTint
                                )
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Drawer Brand Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        EdithLogo(size = 48.dp)
                        Column {
                            Text(
                                text = settings.assistantName.ifBlank { "Edith" },
                                style = MaterialTheme.typography.titleLarge,
                                color = CharcoalText
                            )
                            Text(
                                text = "Edith Assistant",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftGrayText
                            )
                        }
                    }

                    HorizontalDivider(color = SoftDivider)
                    Spacer(modifier = Modifier.height(2.dp))

                    // Drawer Items
                    drawerDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route ||
                            (dest.route == ROUTE_SETTINGS && currentRoute.startsWith("settings_"))
                        DrawerItemRow(
                            icon = dest.icon,
                            title = stringResource(dest.labelRes),
                            subtitle = dest.subtitle,
                            selected = selected,
                            onClick = { navigateDrawerTo(dest.route) },
                            testTag = dest.testTag
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    HorizontalDivider(color = SoftDivider)
                    Text(
                        text = stringResource(R.string.created_by_footer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGrayText,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 6.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = SoftOffWhite,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_VOICE
                ) {
                    composable(ROUTE_VOICE) {
                        VoiceAssistantScreen(
                            uiState = uiState,
                            settings = settings,
                            rmsLevel = rmsLevel,
                            isRecognizerAvailable = isRecognizerAvailable,
                            onOpenDrawer = {
                                coroutineScope.launch { drawerState.open() }
                            },
                            onOrbOrMicClick = { viewModel.onOrbOrMicTapped() },
                            onToggleWakeWord = { viewModel.setWakeWordEnabled(it) },
                            onCycleLanguage = { viewModel.setSpeechLanguageMode(it) },
                            onSubmitText = { viewModel.submitTextPrompt(it) },
                            onOpenCamera = {
                                if (!uiState.hasCameraPermission && settings.cameraEnabled) {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                                navController.navigate(ROUTE_CAMERA)
                            },
                            onOpenSettings = {
                                navController.navigate(ROUTE_SETTINGS_PERSONAL)
                            },
                            onRequestMicPermission = {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onDismissError = { viewModel.dismissError() },
                            onDismissNotice = { viewModel.dismissNotice() }
                        )
                    }

                    composable(ROUTE_CAMERA) {
                        CameraVisionScreen(
                            uiState = uiState,
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = {
                                navController.popBackStack()
                                navController.navigate(ROUTE_SETTINGS_BEHAVIOUR)
                            },
                            onRequestCameraPermission = {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            onRequestMicPermission = {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onMicClick = { viewModel.onOrbOrMicTapped() },
                            onAskWithFrame = { prompt ->
                                viewModel.submitTextPrompt(prompt, forceVisionFrame = true)
                            },
                            onRegisterFrameProvider = { active, provider ->
                                viewModel.setCameraVisionActive(active, provider)
                            }
                        )
                    }

                    composable(ROUTE_HISTORY) {
                        ChatHistoryScreen(
                            messages = chatHistory,
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onClearAll = { viewModel.clearHistory() },
                            onDeleteMessage = { viewModel.deleteMessage(it) }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsHubScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onOpenPersonal = { navController.navigate(ROUTE_SETTINGS_PERSONAL) },
                            onOpenVoice = { navController.navigate(ROUTE_SETTINGS_VOICE) },
                            onOpenBehaviour = { navController.navigate(ROUTE_SETTINGS_BEHAVIOUR) }
                        )
                    }

                    composable(ROUTE_SETTINGS_PERSONAL) {
                        PersonalSettingsScreen(
                            settings = settings,
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSaveIdentity = { u, a, w -> viewModel.updateIdentity(u, a, w) },
                            onSaveGeminiKey = { viewModel.saveGeminiKey(it) },
                            onTestGeminiKey = { viewModel.testGeminiKey(it) }
                        )
                    }

                    composable(ROUTE_SETTINGS_VOICE) {
                        VoiceSettingsScreen(
                            settings = settings,
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSaveElevenLabsKey = { viewModel.saveElevenLabsKey(it) },
                            onFetchVoices = { viewModel.fetchElevenLabsVoices(it) },
                            onSelectVoice = { id, name -> viewModel.selectElevenLabsVoice(id, name) },
                            onSaveManualVoiceId = { viewModel.saveManualVoiceId(it) },
                            onPreviewVoice = { key, id -> viewModel.previewSelectedVoice(key, id) },
                            onSelectLanguageMode = { viewModel.setSpeechLanguageMode(it) }
                        )
                    }

                    composable(ROUTE_SETTINGS_BEHAVIOUR) {
                        BehaviourSettingsScreen(
                            settings = settings,
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSaveWakeWord = { u, a, w -> viewModel.updateIdentity(u, a, w) },
                            onToggleChime = { viewModel.setActivationChime(it) },
                            onToggleEchoGuard = { viewModel.setEchoGuard(it) },
                            onToggleCamera = { viewModel.setCameraEnabled(it) },
                            onToggleWakeWord = { viewModel.setWakeWordEnabled(it) }
                        )
                    }

                    composable(ROUTE_PERMISSIONS) {
                        PermissionsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onRequestMicPermission = {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onRequestCameraPermission = {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        )
                    }

                    composable(ROUTE_PRIVACY) {
                        PrivacyScreen(
                            onBack = { navController.popBackStack() },
                            onClearAllLocalData = { viewModel.clearAllLocalData() }
                        )
                    }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = showSplash,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        EdithLoadingScreen(assistantName = settings.assistantName)
    }
}

@Composable
private fun DrawerItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = if (selected) FreshGreenSoft else CardWhite.copy(alpha = 0.85f),
        border = BorderStroke(
            1.dp,
            if (selected) FreshGreenBorder else Color.Transparent
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GreenGradientIconTile(icon = icon, tileSize = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) FreshGreenDeep else CharcoalText,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftGrayText
                )
            }
        }
    }
}
