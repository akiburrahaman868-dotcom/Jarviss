package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VoiceLanguage
import com.example.ui.components.HudPanel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberPanel
import com.example.ui.theme.DeepOnCyan
import com.example.ui.theme.HudBorder
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ReactorCyan
import com.example.viewmodel.JarvisUiState

@Composable
fun SettingsScreen(
    state: JarvisUiState,
    onVoiceLanguageChange: (VoiceLanguage) -> Unit,
    onReplyLanguageChange: (String) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onShowFloatingHudChange: (Boolean) -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onStopAllVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(title = stringResource(R.string.settings_title))

            // Gemini AI Engine Card (Firebase AI Logic - No API key needed)
            HudPanel(borderColor = MintOnline.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MintOnline,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ai_engine_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MintOnline
                        )
                    }
                    StatusPill(text = "ACTIVE", dotColor = MintOnline)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.ai_engine_connected),
                    style = MaterialTheme.typography.labelMedium,
                    color = ReactorCyan
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.ai_engine_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = ReactorCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Primary: gemini-4-hydrogen • Auto-failover: gemini-3.5-flash-lite",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Voice & Speech Preferences
            HudPanel {
                Text(
                    text = "VOICE & SPEECH",
                    style = MaterialTheme.typography.titleSmall,
                    color = ReactorCyan
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "SPEECH RECOGNITION LANGUAGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = s.voiceLanguage == lang,
                            onClick = { onVoiceLanguageChange(lang) },
                            label = { Text(lang.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ReactorCyan.copy(alpha = 0.2f),
                                selectedLabelColor = ReactorCyan,
                                containerColor = CyberPanel
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "ASSISTANT REPLY LANGUAGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                val replyOptions = listOf(
                    "auto" to "Auto (Same)",
                    VoiceLanguage.BENGALI_BD.code to "বাংলা",
                    VoiceLanguage.ENGLISH_IN.code to "English (IN)",
                    VoiceLanguage.ENGLISH_US.code to "English (US)",
                    VoiceLanguage.HINDI_IN.code to "हिन्दी"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    replyOptions.forEach { (code, label) ->
                        FilterChip(
                            selected = s.replyLanguageCode == code,
                            onClick = { onReplyLanguageChange(code) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ReactorCyan.copy(alpha = 0.2f),
                                selectedLabelColor = ReactorCyan,
                                containerColor = CyberPanel
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Speech Speed", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = String.format("%.2fx", s.speechRate),
                        style = MaterialTheme.typography.labelMedium,
                        color = ReactorCyan
                    )
                }
                Slider(
                    value = s.speechRate,
                    onValueChange = onSpeechRateChange,
                    valueRange = 0.65f..1.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = ReactorCyan,
                        activeTrackColor = ReactorCyan,
                        inactiveTrackColor = HudBorder
                    ),
                    modifier = Modifier.testTag("settings_speech_rate_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Voice Pitch", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = String.format("%.2f", s.speechPitch),
                        style = MaterialTheme.typography.labelMedium,
                        color = ReactorCyan
                    )
                }
                Slider(
                    value = s.speechPitch,
                    onValueChange = onSpeechPitchChange,
                    valueRange = 0.75f..1.35f,
                    colors = SliderDefaults.colors(
                        thumbColor = ReactorCyan,
                        activeTrackColor = ReactorCyan,
                        inactiveTrackColor = HudBorder
                    ),
                    modifier = Modifier.testTag("settings_speech_pitch_slider")
                )

                HorizontalDivider(
                    color = HudBorder.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                ToggleSettingRow(
                    title = "Auto-Speak AI Replies",
                    subtitle = "Automatically read Gemini responses aloud via TTS",
                    checked = s.autoSpeakReplies,
                    tag = "settings_auto_speak_switch",
                    onCheckedChange = onAutoSpeakChange
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleSettingRow(
                    title = "Floating Command Dashboard",
                    subtitle = "Keep draggable Jarvis HUD orb visible over all screens",
                    checked = s.showFloatingHud,
                    tag = "settings_floating_hud_switch",
                    onCheckedChange = onShowFloatingHudChange
                )
            }

            // Permissions Overview
            HudPanel {
                Text(
                    text = "DEVICE PERMISSIONS",
                    style = MaterialTheme.typography.titleSmall,
                    color = ReactorCyan
                )
                Spacer(modifier = Modifier.height(8.dp))
                PermissionRow(
                    icon = Icons.Filled.Mic,
                    title = "Microphone",
                    description = "Required for live two-way voice conversation",
                    granted = state.hasMicPermission,
                    tag = "settings_grant_mic",
                    onGrant = onRequestMicPermission
                )
                HorizontalDivider(
                    color = HudBorder.copy(alpha = 0.45f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                PermissionRow(
                    icon = Icons.Filled.Contacts,
                    title = "Contacts",
                    description = "Enables calling, SMS & WhatsApp by contact name",
                    granted = state.hasContactsPermission,
                    tag = "settings_grant_contacts",
                    onGrant = onRequestContactsPermission
                )
            }

            // About & Reset Voice
            HudPanel {
                Text(
                    text = "ABOUT JARVIS AI",
                    style = MaterialTheme.typography.titleSmall,
                    color = ReactorCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "J.A.R.V.I.S Personal AI Assistant • Version 3.0\nNative Android Edition with real-time voice, Gemini AI, phone controls, contacts integration, and floating command dashboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onStopAllVoice,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_stop_voice_button")
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("STOP VOICE & SPEECH", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DeepOnCyan,
                checkedTrackColor = ReactorCyan,
                uncheckedTrackColor = CyberPanel
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    tag: String,
    onGrant: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (granted) MintOnline else ReactorCyan, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (granted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Granted", tint = MintOnline, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Granted", style = MaterialTheme.typography.labelSmall, color = MintOnline)
            }
        } else {
            TextButton(
                onClick = onGrant,
                modifier = Modifier.testTag(tag)
            ) {
                Text("Allow", style = MaterialTheme.typography.labelLarge, color = ReactorCyan)
            }
        }
    }
}
