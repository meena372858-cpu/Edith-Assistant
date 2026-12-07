package com.example.ui.screens

import android.graphics.Bitmap
import android.util.Base64
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.AssistantState
import com.example.data.model.UserSettings
import com.example.ui.EdithUiState
import com.example.ui.components.EdithSoftBackground
import com.example.ui.components.GreenGradientPillButton
import com.example.ui.components.SoftCard
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CharcoalText
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenBorder
import com.example.ui.theme.FreshGreenDeep
import com.example.ui.theme.LightPurple
import com.example.ui.theme.LightPurpleBorder
import com.example.ui.theme.LightPurpleDeep
import com.example.ui.theme.SoftAlertRed
import com.example.ui.theme.SoftAlertRedBg
import com.example.ui.theme.SoftGrayText
import java.io.ByteArrayOutputStream
import kotlin.math.max

@Composable
fun CameraVisionScreen(
    uiState: EdithUiState,
    settings: UserSettings,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onMicClick: () -> Unit,
    onAskWithFrame: (String) -> Unit,
    onRegisterFrameProvider: (Boolean, (() -> String?)?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var lensFacing by rememberSaveable { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var promptText by rememberSaveable { mutableStateOf("") }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val captureBase64: () -> String? = remember(previewView) {
        {
            val bmp = previewView.bitmap
            if (bmp != null) encodeBitmapToJpegBase64(bmp) else null
        }
    }

    DisposableEffect(settings.cameraEnabled, uiState.hasCameraPermission) {
        if (settings.cameraEnabled && uiState.hasCameraPermission) {
            onRegisterFrameProvider(true, captureBase64)
        }
        onDispose {
            onRegisterFrameProvider(false, null)
        }
    }

    LaunchedEffect(lensFacing, settings.cameraEnabled, uiState.hasCameraPermission) {
        if (!settings.cameraEnabled || !uiState.hasCameraPermission) return@LaunchedEffect

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
                cameraError = null
            }.onFailure { err ->
                cameraError = err.localizedMessage ?: "Unable to start camera preview."
            }
        }, ContextCompat.getMainExecutor(context))
    }

    if (!settings.cameraEnabled || !uiState.hasCameraPermission) {
        EdithSoftBackground(modifier = modifier) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                SoftCard(modifier = Modifier.widthIn(max = 420.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!settings.cameraEnabled) {
                            Icon(
                                imageVector = Icons.Filled.VideocamOff,
                                contentDescription = null,
                                tint = LightPurpleDeep,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = stringResource(R.string.camera_disabled_notice),
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalText,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                GreenGradientPillButton(
                                    text = "Open Settings",
                                    onClick = onOpenSettings
                                )
                                OutlinedButton(onClick = onBack, shape = CircleShape) {
                                    Text("Back")
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.camera_permission_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = CharcoalText
                            )
                            Text(
                                text = stringResource(R.string.camera_permission_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftGrayText,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                GreenGradientPillButton(
                                    text = stringResource(R.string.grant_permission),
                                    onClick = onRequestCameraPermission,
                                    modifier = Modifier.testTag("grant_camera_button")
                                )
                                OutlinedButton(onClick = onBack, shape = CircleShape) {
                                    Text("Back")
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Top Floating Soft Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = CardWhite.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, LightPurpleBorder),
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("camera_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.camera_close_cd),
                        tint = CharcoalText
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = CardWhite.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, FreshGreenBorder)
            ) {
                Text(
                    text = "${stringResource(R.string.camera_title)} • ${uiState.assistantState.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.labelLarge,
                    color = FreshGreenDeep,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = CardWhite.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, LightPurpleBorder),
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    },
                    modifier = Modifier.testTag("camera_switch_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cameraswitch,
                        contentDescription = stringResource(R.string.camera_switch_cd),
                        tint = LightPurpleDeep
                    )
                }
            }
        }

        // Bottom Frosted White Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val bannerText = cameraError ?: uiState.errorBanner
            if (bannerText != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SoftAlertRedBg.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, SoftAlertRed.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CharcoalText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (uiState.liveTranscript.isNotBlank() || uiState.lastReply.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = CardWhite.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, LightPurpleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (uiState.liveTranscript.isNotBlank()) {
                            Text(
                                text = "“${uiState.liveTranscript}”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FreshGreenDeep,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (uiState.lastReply.isNotBlank()) {
                            Text(
                                text = uiState.lastReply,
                                style = MaterialTheme.typography.bodyLarge,
                                color = CharcoalText
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.camera_prompt_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FreshGreen,
                        unfocusedBorderColor = LightPurpleBorder,
                        focusedContainerColor = CardWhite.copy(alpha = 0.95f),
                        unfocusedContainerColor = CardWhite.copy(alpha = 0.95f),
                        focusedTextColor = CharcoalText,
                        unfocusedTextColor = CharcoalText
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (promptText.isNotBlank()) {
                                onAskWithFrame(promptText)
                                promptText = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("camera_prompt_input")
                )

                Button(
                    onClick = {
                        val question = promptText.trim()
                            .ifBlank { "What do you see right now?" }
                        onAskWithFrame(question)
                        promptText = ""
                    },
                    enabled = uiState.assistantState != AssistantState.THINKING,
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(FreshGreen, FreshGreenDeep)))
                        .testTag("camera_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.camera_capture_ask),
                        tint = Color.White
                    )
                }

                val isActive = uiState.assistantState == AssistantState.LISTENING ||
                    uiState.assistantState == AssistantState.SPEAKING
                Button(
                    onClick = {
                        if (!uiState.hasMicPermission) {
                            onRequestMicPermission()
                        } else {
                            onMicClick()
                        }
                    },
                    enabled = uiState.assistantState != AssistantState.THINKING,
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) {
                                Brush.linearGradient(listOf(FreshGreen, FreshGreenDeep))
                            } else {
                                Brush.linearGradient(listOf(LightPurple, LightPurpleDeep))
                            }
                        )
                        .testTag("camera_mic_button")
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = stringResource(R.string.camera_mic_cd),
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

private fun encodeBitmapToJpegBase64(bitmap: Bitmap): String {
    val maxDim = 1024
    val longest = max(bitmap.width, bitmap.height)
    val scaled = if (longest > maxDim) {
        val ratio = maxDim.toFloat() / longest.toFloat()
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    } else {
        bitmap
    }
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
    if (scaled !== bitmap) {
        scaled.recycle()
    }
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
