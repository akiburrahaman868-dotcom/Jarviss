package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActionLogEntry
import com.example.data.AssistantStatus
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberPanel
import com.example.ui.theme.CyberPanelElevated
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HudBorderBright
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ReactorCyan
import com.example.viewmodel.JarvisUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Draggable Floating Command Dashboard HUD that floats across every screen.
 * Collapsed: luminous draggable mini Arc Reactor orb.
 * Expanded: live voice equalizer, real-time transcript, quick phone actions, and execution feed.
 */
@Composable
fun FloatingDashboardOverlay(
    state: JarvisUiState,
    onToggleExpanded: (Boolean) -> Unit,
    onLiveTalkToggle: () -> Unit,
    onSpeakClick: () -> Unit,
    onStopClick: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenCamera: () -> Unit,
    onSendCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.settings.showFloatingHud) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val orbSize = 62.dp
        val orbPx = with(density) { orbSize.toPx() }
        val maxX = (with(density) { maxWidth.toPx() } - orbPx - with(density) { 12.dp.toPx() }).coerceAtLeast(0f)
        val maxY = (with(density) { maxHeight.toPx() } - orbPx - with(density) { 96.dp.toPx() }).coerceAtLeast(0f)
        val minPadding = with(density) { 12.dp.toPx() }

        var offsetX by remember(maxX) { mutableFloatStateOf(maxX) }
        var offsetY by remember(maxY) { mutableFloatStateOf((maxY * 0.78f).coerceAtLeast(minPadding)) }

        AnimatedContent(
            targetState = state.isFloatingHudExpanded,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.88f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.88f))
            },
            label = "floating_hud_transition"
        ) { expanded ->
            if (!expanded) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        shape = CircleShape,
                        color = DeepSpace.copy(alpha = 0.92f),
                        border = BorderStroke(
                            1.5.dp,
                            if (state.isLiveConversationActive || state.status == AssistantStatus.LISTENING) MintOnline else ReactorCyan
                        ),
                        modifier = Modifier
                            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                            .size(orbSize)
                            .shadow(14.dp, CircleShape, ambientColor = ReactorCyan, spotColor = ReactorCyan)
                            .pointerInput(maxX, maxY) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    offsetX = (offsetX + dragAmount.x).coerceIn(minPadding, maxX)
                                    offsetY = (offsetY + dragAmount.y).coerceIn(minPadding, maxY)
                                }
                            }
                            .testTag("floating_hud_orb")
                    ) {
                        ArcReactorOrb(
                            status = state.status,
                            audioLevel = state.audioLevel,
                            isLiveMode = state.isLiveConversationActive,
                            contentDescriptionText = stringResource(R.string.cd_floating_hud),
                            size = orbSize,
                            onClick = { onToggleExpanded(true) }
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 72.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    ExpandedHudCard(
                        state = state,
                        onClose = { onToggleExpanded(false) },
                        onLiveTalkToggle = onLiveTalkToggle,
                        onSpeakClick = onSpeakClick,
                        onStopClick = onStopClick,
                        onToggleTorch = onToggleTorch,
                        onOpenContacts = {
                            onToggleExpanded(false)
                            onOpenContacts()
                        },
                        onOpenCamera = onOpenCamera,
                        onSendCommand = onSendCommand
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedHudCard(
    state: JarvisUiState,
    onClose: () -> Unit,
    onLiveTalkToggle: () -> Unit,
    onSpeakClick: () -> Unit,
    onStopClick: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenCamera: () -> Unit,
    onSendCommand: (String) -> Unit
) {
    var quickInput by remember { mutableStateOf("") }
    val statusColor = when {
        state.status == AssistantStatus.ERROR -> CoralAlert
        state.status == AssistantStatus.LISTENING || state.isLiveConversationActive -> MintOnline
        state.status == AssistantStatus.THINKING -> ElectricBlue
        else -> ReactorCyan
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .shadow(24.dp, RoundedCornerShape(24.dp), ambientColor = ReactorCyan, spotColor = ReactorCyan)
            .testTag("floating_hud_card"),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, HudBorderBright.copy(alpha = 0.9f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CyberPanelElevated.copy(alpha = 0.97f),
                            DeepSpace.copy(alpha = 0.98f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ArcReactorOrb(
                        status = state.status,
                        audioLevel = state.audioLevel,
                        isLiveMode = state.isLiveConversationActive,
                        contentDescriptionText = stringResource(R.string.cd_arc_reactor),
                        size = 42.dp,
                        onClick = onSpeakClick
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.hud_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = ReactorCyan
                        )
                        Text(
                            text = if (state.isLiveConversationActive) "LIVE TWO-WAY VOICE ON" else stringResource(R.string.hud_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("floating_hud_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Minimize floating dashboard",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live Transcript / Voice Status Readout
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyberPanel.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.status == AssistantStatus.LISTENING || state.status == AssistantStatus.SPEAKING) {
                        LiveWaveformStrip(
                            audioLevel = state.audioLevel.coerceAtLeast(0.35f),
                            color = statusColor,
                            barCount = 5,
                            modifier = Modifier
                                .width(34.dp)
                                .height(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = state.partialTranscript.ifBlank { state.voiceCaption },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Phone Control Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HudQuickButton(
                    icon = Icons.Filled.GraphicEq,
                    label = if (state.isLiveConversationActive) "End Live" else "Live",
                    active = state.isLiveConversationActive,
                    activeColor = MintOnline,
                    tag = "hud_live_button",
                    onClick = onLiveTalkToggle
                )
                HudQuickButton(
                    icon = Icons.Filled.Mic,
                    label = "Speak",
                    active = state.status == AssistantStatus.LISTENING,
                    activeColor = ReactorCyan,
                    tag = "hud_mic_button",
                    onClick = onSpeakClick
                )
                HudQuickButton(
                    icon = if (state.telemetry.torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                    label = if (state.telemetry.torchOn) "On" else "Torch",
                    active = state.telemetry.torchOn,
                    activeColor = ReactorCyan,
                    tag = "hud_torch_button",
                    onClick = onToggleTorch
                )
                HudQuickButton(
                    icon = Icons.Filled.Contacts,
                    label = "Contacts",
                    active = false,
                    activeColor = ElectricBlue,
                    tag = "hud_contacts_button",
                    onClick = onOpenContacts
                )
                HudQuickButton(
                    icon = Icons.Filled.CameraAlt,
                    label = "Camera",
                    active = false,
                    activeColor = ElectricBlue,
                    tag = "hud_camera_button",
                    onClick = onOpenCamera
                )
                HudQuickButton(
                    icon = Icons.Filled.Stop,
                    label = "Stop",
                    active = false,
                    activeColor = CoralAlert,
                    tag = "hud_stop_button",
                    onClick = onStopClick
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Live Action Execution Feed
            Text(
                text = "RECENT PHONE ACTIONS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (state.actionLogs.isEmpty()) {
                Text(
                    text = stringResource(R.string.hud_empty_actions),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.actionLogs.take(6), key = { it.id }) { entry ->
                        ActionLogRow(entry)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Inline Quick Command Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = quickInput,
                    onValueChange = { quickInput = it },
                    placeholder = {
                        Text(
                            "Type a command…",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ReactorCyan,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = CyberPanel,
                        unfocusedContainerColor = CyberPanel
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (quickInput.isNotBlank()) {
                                onSendCommand(quickInput)
                                quickInput = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hud_command_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = {
                        if (quickInput.isNotBlank()) {
                            onSendCommand(quickInput)
                            quickInput = ""
                        }
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = ReactorCyan,
                        contentColor = DeepSpace
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hud_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send command"
                    )
                }
            }
        }
    }
}

@Composable
private fun HudQuickButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(
            onClick = onClick,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (active) activeColor.copy(alpha = 0.28f) else CyberPanel,
                contentColor = if (active) activeColor else MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier
                .size(48.dp)
                .testTag(tag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun ActionLogRow(entry: ActionLogEntry) {
    val timeStr = remember(entry.timestamp) {
        SimpleDateFormat("hh:mm:ss", Locale.getDefault()).format(Date(entry.timestamp))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CyberPanel.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (entry.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
            contentDescription = null,
            tint = if (entry.isSuccess) MintOnline else CoralAlert,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = timeStr,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}
