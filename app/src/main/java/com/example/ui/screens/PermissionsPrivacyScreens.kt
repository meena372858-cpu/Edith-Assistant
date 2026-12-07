package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.EdithUiState
import com.example.ui.components.EdithSoftBackground
import com.example.ui.components.GreenGradientIconTile
import com.example.ui.components.GreenGradientPillButton
import com.example.ui.components.SoftCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.CharcoalText
import com.example.ui.theme.FreshGreenDeep
import com.example.ui.theme.FreshGreenSoft
import com.example.ui.theme.LightPurpleDeep
import com.example.ui.theme.LightPurpleSoft
import com.example.ui.theme.SoftAlertRed
import com.example.ui.theme.SoftGrayText

@Composable
fun PermissionsScreen(
    uiState: EdithUiState,
    onBack: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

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
                    title = "Permissions",
                    subtitle = "Manage microphone and camera access",
                    onBack = onBack
                )

                SoftCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        GreenGradientIconTile(icon = Icons.Filled.Mic)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Microphone",
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalText
                            )
                            Text(
                                text = "Used for wake-word detection and voice queries in Hindi, English, or Hinglish.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftGrayText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PermissionBadge(granted = uiState.hasMicPermission)
                        if (!uiState.hasMicPermission) {
                            GreenGradientPillButton(
                                text = "Allow Mic",
                                onClick = onRequestMicPermission,
                                modifier = Modifier.testTag("perm_allow_mic")
                            )
                        }
                    }
                }

                SoftCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        GreenGradientIconTile(icon = Icons.Filled.CameraAlt)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Camera",
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalText
                            )
                            Text(
                                text = "Used only when you open Live Camera Vision to ask questions about what you see.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftGrayText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PermissionBadge(granted = uiState.hasCameraPermission)
                        if (!uiState.hasCameraPermission) {
                            GreenGradientPillButton(
                                text = "Allow Camera",
                                onClick = onRequestCameraPermission,
                                modifier = Modifier.testTag("perm_allow_camera")
                            )
                        }
                    }
                }

                SoftCard {
                    Text(
                        text = "System App Settings",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalText
                    )
                    Text(
                        text = "If a permission was permanently denied, you can enable it anytime in Android App Settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftGrayText
                    )
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Open App Settings")
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionBadge(granted: Boolean) {
    Surface(
        shape = androidx.compose.foundation.shape.CircleShape,
        color = if (granted) FreshGreenSoft else LightPurpleSoft
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (granted) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = FreshGreenDeep,
                    modifier = Modifier.padding(0.dp)
                )
            }
            Text(
                text = if (granted) "Granted" else "Not granted",
                style = MaterialTheme.typography.labelLarge,
                color = if (granted) FreshGreenDeep else LightPurpleDeep,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    onClearAllLocalData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showConfirmDialog by remember { mutableStateOf(false) }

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
                    title = "Privacy",
                    subtitle = "Your keys and conversations stay on this device",
                    onBack = onBack
                )

                SoftCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        GreenGradientIconTile(icon = Icons.Filled.Storage)
                        Column {
                            Text(
                                text = "Local-Only Storage",
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalText
                            )
                            Text(
                                text = "Your Gemini API key, ElevenLabs API key, personal preferences, and chat history are stored strictly in private on-device storage. No external Edith server or cloud database is used.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftGrayText
                            )
                        }
                    }
                }

                SoftCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        GreenGradientIconTile(icon = Icons.Filled.Security)
                        Column {
                            Text(
                                text = "Voice & Camera Processing",
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalText
                            )
                            Text(
                                text = "Frames are captured only when you ask a question inside Live Camera Vision, and microphone audio is paused while Edith speaks when Echo Guard is enabled.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftGrayText
                            )
                        }
                    }
                }

                SoftCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        GreenGradientIconTile(icon = Icons.Filled.Lock)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reset Local Data",
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalText
                            )
                            Text(
                                text = "Erase all saved API keys, preferences, and conversation history from this device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftGrayText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedButton(
                        onClick = { showConfirmDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftAlertRed),
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("privacy_clear_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteForever,
                            contentDescription = null
                        )
                        Text("  Clear All Local Data")
                    }
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Erase all local data?") },
            text = { Text("This will remove your saved Gemini and ElevenLabs API keys, profile name, and all chat history from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        onClearAllLocalData()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = SoftAlertRed)
                ) {
                    Text("Erase All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
