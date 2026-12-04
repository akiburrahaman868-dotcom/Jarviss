package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AssistantStatus
import com.example.data.NavTab
import com.example.data.ToolsSubTab
import com.example.data.VoiceLanguage
import com.example.ui.components.ArcReactorOrb
import com.example.ui.components.HudPanel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberPanel
import com.example.ui.theme.CyberPanelElevated
import com.example.ui.theme.DeepOnCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HudBorder
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ReactorCyan
import com.example.viewmodel.JarvisUiState

@Composable
fun HomeScreen(
    state: JarvisUiState,
    onLiveTalkToggle: () -> Unit,
    onSpeakClick: () -> Unit,
    onStopClick: () -> Unit,
    onLanguageSelected: (VoiceLanguage) -> Unit,
    onNavigateTab: (NavTab) -> Unit,
    onOpenTool: (ToolsSubTab) -> Unit,
    onOpenFloatingHud: () -> Unit,
    onRefreshStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Arc Reactor Section
            ArcReactorOrb(
                status = state.status,
                audioLevel = state.audioLevel,
                isLiveMode = state.isLiveConversationActive,
                contentDescriptionText = stringResource(R.string.cd_arc_reactor),
                size = 198.dp,
                onClick = onSpeakClick,
                modifier = Modifier
                    .padding(top = 6.dp, bottom = 14.dp)
                    .testTag("home_arc_reactor")
            )

            Text(
                text = state.partialTranscript.ifBlank { state.voiceCaption },
                style = MaterialTheme.typography.titleSmall,
                color = when {
                    state.status == AssistantStatus.LISTENING || state.isLiveConversationActive -> MintOnline
                    state.status == AssistantStatus.ERROR -> CoralAlert
                    state.status == AssistantStatus.THINKING -> ElectricBlue
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.home_voice_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Voice Action Row: Live Talk (continuous) + Speak + Stop
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onLiveTalkToggle,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isLiveConversationActive) MintOnline else ReactorCyan,
                        contentColor = DeepOnCyan
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("home_live_talk_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (state.isLiveConversationActive) R.string.btn_end_live else R.string.btn_live_talk
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onSpeakClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, ReactorCyan),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CyberPanelElevated.copy(alpha = 0.7f),
                        contentColor = ReactorCyan
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_speak_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_speak),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onStopClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HudBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CyberPanel.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 10.dp),
                    modifier = Modifier.testTag("home_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = stringResource(R.string.btn_stop),
                        tint = CoralAlert,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Voice Language Selector Chips
            Text(
                text = stringResource(R.string.label_voice_language),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceLanguage.entries.forEach { lang ->
                    val selected = state.settings.voiceLanguage == lang
                    FilterChip(
                        selected = selected,
                        onClick = { onLanguageSelected(lang) },
                        label = {
                            Text(
                                text = lang.shortLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CyberPanel,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = ReactorCyan.copy(alpha = 0.2f),
                            selectedLabelColor = ReactorCyan
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = HudBorder,
                            selectedBorderColor = ReactorCyan
                        ),
                        modifier = Modifier.testTag("lang_chip_${lang.code}")
                    )
                }
            }

            // Command Center Grid
            SectionHeader(
                title = stringResource(R.string.section_command_center),
                trailing = {
                    Surface(
                        onClick = onOpenFloatingHud,
                        shape = RoundedCornerShape(50),
                        color = ReactorCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ReactorCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("home_open_hud_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Dashboard,
                                contentDescription = null,
                                tint = ReactorCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.btn_open_hud),
                                style = MaterialTheme.typography.labelSmall,
                                color = ReactorCyan
                            )
                        }
                    }
                }
            )

            val tiles = listOf(
                CommandTileData(
                    icon = Icons.Filled.SmartToy,
                    title = stringResource(R.string.tile_assistant),
                    subtitle = stringResource(R.string.tile_assistant_sub),
                    accent = ReactorCyan,
                    tag = "tile_assistant",
                    onClick = { onNavigateTab(NavTab.CHAT) }
                ),
                CommandTileData(
                    icon = Icons.Filled.PhoneAndroid,
                    title = stringResource(R.string.tile_phone),
                    subtitle = stringResource(R.string.tile_phone_sub),
                    accent = MintOnline,
                    tag = "tile_phone",
                    onClick = { onNavigateTab(NavTab.PHONE) }
                ),
                CommandTileData(
                    icon = Icons.Filled.Translate,
                    title = stringResource(R.string.tile_translator),
                    subtitle = stringResource(R.string.tile_translator_sub),
                    accent = ElectricBlue,
                    tag = "tile_translator",
                    onClick = { onOpenTool(ToolsSubTab.TRANSLATOR) }
                ),
                CommandTileData(
                    icon = Icons.Filled.Email,
                    title = stringResource(R.string.tile_email),
                    subtitle = stringResource(R.string.tile_email_sub),
                    accent = ReactorCyan,
                    tag = "tile_email",
                    onClick = { onOpenTool(ToolsSubTab.EMAIL) }
                ),
                CommandTileData(
                    icon = Icons.Filled.Search,
                    title = stringResource(R.string.tile_search),
                    subtitle = stringResource(R.string.tile_search_sub),
                    accent = ElectricBlue,
                    tag = "tile_search",
                    onClick = { onOpenTool(ToolsSubTab.SEARCH) }
                ),
                CommandTileData(
                    icon = Icons.Filled.Settings,
                    title = stringResource(R.string.tile_settings),
                    subtitle = stringResource(R.string.tile_settings_sub),
                    accent = MintOnline,
                    tag = "tile_settings",
                    onClick = { onNavigateTab(NavTab.SETTINGS) }
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tiles.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { tile ->
                            CommandTileCard(
                                data = tile,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Live Device Telemetry Panel
            SectionHeader(title = stringResource(R.string.section_live_status))

            HudPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TelemetryMiniStat(
                        icon = if (state.telemetry.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                        label = "BATTERY",
                        value = "${state.telemetry.batteryPercent}%",
                        sub = if (state.telemetry.isCharging) "Charging" else "${state.telemetry.batteryTempC}°C",
                        tint = if (state.telemetry.batteryPercent <= 20) CoralAlert else MintOnline,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMiniStat(
                        icon = Icons.Filled.Schedule,
                        label = "LOCAL TIME",
                        value = state.formattedClock,
                        sub = state.formattedDate.ifBlank { state.telemetry.connectionType },
                        tint = ReactorCyan,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Memory,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "RAM: ${state.telemetry.availableRamMb} MB free • ${state.telemetry.connectionType}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onRefreshStatus,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HudBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_refresh_status_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_refresh_status),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(84.dp))
        }
    }
}

private data class CommandTileData(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
private fun CommandTileCard(
    data: CommandTileData,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(112.dp)
            .testTag(data.tag)
            .clickable(onClick = data.onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, HudBorder.copy(alpha = 0.9f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            CyberPanelElevated.copy(alpha = 0.92f),
                            CyberPanel.copy(alpha = 0.92f)
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(data.accent.copy(alpha = 0.16f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = null,
                    tint = data.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            Text(
                text = data.title,
                style = MaterialTheme.typography.titleSmall,
                color = ReactorCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = data.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TelemetryMiniStat(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(CyberPanel.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
