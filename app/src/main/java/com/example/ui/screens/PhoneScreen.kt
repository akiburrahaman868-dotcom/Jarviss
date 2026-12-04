package com.example.ui.screens

import android.media.AudioManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeviceContact
import com.example.data.PhoneSubTab
import com.example.ui.components.HudPanel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyberPanel
import com.example.ui.theme.CyberPanelElevated
import com.example.ui.theme.DeepOnCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HudBorder
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ReactorCyan
import com.example.viewmodel.JarvisUiState

@Composable
fun PhoneScreen(
    state: JarvisUiState,
    onSelectSubTab: (PhoneSubTab) -> Unit,
    onToggleTorch: () -> Unit,
    onSetVolume: (Int, Int) -> Unit,
    onSetBrightness: (Float) -> Unit,
    onResetBrightness: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onSearchContacts: (String) -> Unit,
    onQuickDialChange: (String) -> Unit,
    onDial: (String, String?) -> Unit,
    onSms: (String, String?) -> Unit,
    onWhatsApp: (String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            SectionHeader(title = stringResource(R.string.phone_title))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                val tabs = listOf(
                    PhoneSubTab.CONTROLS to stringResource(R.string.tab_controls),
                    PhoneSubTab.CONTACTS to stringResource(R.string.tab_contacts)
                )
                tabs.forEachIndexed { index, (tab, label) ->
                    SegmentedButton(
                        selected = state.phoneSubTab == tab,
                        onClick = { onSelectSubTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ReactorCyan.copy(alpha = 0.2f),
                            activeContentColor = ReactorCyan,
                            inactiveContainerColor = CyberPanel,
                            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeBorderColor = ReactorCyan,
                            inactiveBorderColor = HudBorder
                        ),
                        modifier = Modifier.testTag("phone_tab_${tab.name.lowercase()}")
                    ) {
                        Text(text = label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            when (state.phoneSubTab) {
                PhoneSubTab.CONTROLS -> ControlsTabContent(
                    state = state,
                    onToggleTorch = onToggleTorch,
                    onSetVolume = onSetVolume,
                    onSetBrightness = onSetBrightness,
                    onResetBrightness = onResetBrightness,
                    onLaunchApp = onLaunchApp,
                    onRefreshTelemetry = onRefreshTelemetry
                )
                PhoneSubTab.CONTACTS -> ContactsTabContent(
                    state = state,
                    onRequestPermission = onRequestContactsPermission,
                    onSearchChange = onSearchContacts,
                    onQuickDialChange = onQuickDialChange,
                    onDial = onDial,
                    onSms = onSms,
                    onWhatsApp = onWhatsApp
                )
            }
        }
    }
}

@Composable
private fun ControlsTabContent(
    state: JarvisUiState,
    onToggleTorch: () -> Unit,
    onSetVolume: (Int, Int) -> Unit,
    onSetBrightness: (Float) -> Unit,
    onResetBrightness: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onRefreshTelemetry: () -> Unit
) {
    val t = state.telemetry
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Flashlight Hero Card
        Surface(
            onClick = onToggleTorch,
            shape = RoundedCornerShape(18.dp),
            color = if (t.torchOn) ReactorCyan.copy(alpha = 0.22f) else CyberPanelElevated,
            border = BorderStroke(1.2.dp, if (t.torchOn) ReactorCyan else HudBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("phone_torch_card")
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (t.torchOn) ReactorCyan else CyberPanel),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (t.torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                            contentDescription = "Flashlight",
                            tint = if (t.torchOn) DeepOnCyan else ReactorCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = if (t.torchOn) "FLASHLIGHT ACTIVE" else "FLASHLIGHT / TORCH",
                            style = MaterialTheme.typography.titleSmall,
                            color = ReactorCyan
                        )
                        Text(
                            text = if (!t.torchAvailable) "No flash hardware detected"
                            else if (t.torchOn) "Tap to turn OFF rear torch"
                            else "Tap to turn ON rear torch",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = if (t.torchOn) "ON" else "OFF",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (t.torchOn) MintOnline else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Volume & Brightness Controls
        HudPanel {
            Text(
                text = "AUDIO & DISPLAY",
                style = MaterialTheme.typography.titleSmall,
                color = ReactorCyan
            )
            Spacer(modifier = Modifier.height(10.dp))

            VolumeSliderRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                label = "Media Volume",
                percent = t.mediaVolumePercent,
                onChange = { onSetVolume(AudioManager.STREAM_MUSIC, it) }
            )
            VolumeSliderRow(
                icon = Icons.Filled.NotificationsActive,
                label = "Ring Volume",
                percent = t.ringVolumePercent,
                onChange = { onSetVolume(AudioManager.STREAM_RING, it) }
            )
            VolumeSliderRow(
                icon = Icons.Filled.Alarm,
                label = "Alarm Volume",
                percent = t.alarmVolumePercent,
                onChange = { onSetVolume(AudioManager.STREAM_ALARM, it) }
            )

            HorizontalDivider(
                color = HudBorder.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.BrightnessHigh,
                        contentDescription = null,
                        tint = ReactorCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "App Brightness",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.windowBrightness >= 0f) {
                        TextButton(onClick = onResetBrightness) {
                            Text("Auto", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    TextButton(onClick = { onLaunchApp("display") }) {
                        Text("System", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Slider(
                value = if (state.windowBrightness < 0f) 0.65f else state.windowBrightness,
                onValueChange = onSetBrightness,
                valueRange = 0.08f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = ReactorCyan,
                    activeTrackColor = ReactorCyan,
                    inactiveTrackColor = HudBorder
                ),
                modifier = Modifier.testTag("phone_brightness_slider")
            )
        }

        // App Launcher & System Shortcuts Grid (3 columns)
        Text(
            text = "APPS & SYSTEM SHORTCUTS",
            style = MaterialTheme.typography.titleSmall,
            color = ReactorCyan,
            modifier = Modifier.padding(top = 4.dp)
        )

        val shortcuts = remember {
            listOf(
                ShortcutItem("camera", "Camera", Icons.Filled.CameraAlt, ReactorCyan),
                ShortcutItem("whatsapp", "WhatsApp", Icons.AutoMirrored.Filled.Chat, MintOnline),
                ShortcutItem("youtube", "YouTube", Icons.Filled.PlayCircle, Color(0xFFFF6B81)),
                ShortcutItem("maps", "Maps", Icons.Filled.Map, ElectricBlue),
                ShortcutItem("chrome", "Browser", Icons.Filled.Language, ReactorCyan),
                ShortcutItem("dialer", "Phone", Icons.Filled.Call, MintOnline),
                ShortcutItem("sms", "Messages", Icons.Filled.Sms, ElectricBlue),
                ShortcutItem("clock", "Alarms", Icons.Filled.Alarm, ReactorCyan),
                ShortcutItem("wifi", "Wi-Fi", Icons.Filled.Wifi, MintOnline),
                ShortcutItem("bluetooth", "Bluetooth", Icons.Filled.Bluetooth, ElectricBlue),
                ShortcutItem("calculator", "Calculator", Icons.Filled.Calculate, ReactorCyan),
                ShortcutItem("calendar", "Calendar", Icons.Filled.CalendarMonth, MintOnline),
                ShortcutItem("settings", "Settings", Icons.Filled.Settings, MaterialThemeColorPlaceholder)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            shortcuts.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    row.forEach { item ->
                        val iconTint = if (item.key == "settings") ReactorCyan else item.tint
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(86.dp)
                                .testTag("shortcut_${item.key}")
                                .clickable { onLaunchApp(item.key) },
                            shape = RoundedCornerShape(14.dp),
                            color = CyberPanelElevated.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, HudBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Device Diagnostics Card
        HudPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DEVICE DIAGNOSTICS",
                    style = MaterialTheme.typography.titleSmall,
                    color = ReactorCyan
                )
                TextButton(onClick = onRefreshTelemetry) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh", style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            DiagnosticRow("Model", t.deviceModel.ifBlank { "Android Device" })
            DiagnosticRow("OS Version", t.androidVersion)
            DiagnosticRow("Battery", "${t.batteryPercent}% • ${if (t.isCharging) "Charging" else "Discharging"} (${t.batteryTempC}°C)")
            DiagnosticRow("Network", "${t.connectionType} (${if (t.isOnline) "Online" else "Offline"})")
            DiagnosticRow("RAM", "${t.availableRamMb} MB free / ${t.totalRamMb} MB total")
            DiagnosticRow(
                "Storage",
                String.format("%.1f GB free / %.1f GB total", t.freeStorageGb, t.totalStorageGb)
            )
        }

        Spacer(modifier = Modifier.height(84.dp))
    }
}

private val MaterialThemeColorPlaceholder = Color(0xFF35E5FF)

private data class ShortcutItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
private fun VolumeSliderRow(
    icon: ImageVector,
    label: String,
    percent: Int,
    onChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = ReactorCyan, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelMedium,
                color = ReactorCyan
            )
        }
        Slider(
            value = percent.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = ReactorCyan,
                activeTrackColor = ReactorCyan,
                inactiveTrackColor = HudBorder
            )
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ContactsTabContent(
    state: JarvisUiState,
    onRequestPermission: () -> Unit,
    onSearchChange: (String) -> Unit,
    onQuickDialChange: (String) -> Unit,
    onDial: (String, String?) -> Unit,
    onSms: (String, String?) -> Unit,
    onWhatsApp: (String, String?) -> Unit
) {
    val filteredContacts = remember(state.contacts, state.contactSearchQuery) {
        val q = state.contactSearchQuery.trim().lowercase()
        if (q.isBlank()) state.contacts
        else state.contacts.filter {
            it.name.lowercase().contains(q) || it.phoneNumber.replace(" ", "").contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick Direct Number Dial / SMS / WhatsApp
        HudPanel(modifier = Modifier.padding(bottom = 12.dp)) {
            Text(
                text = "QUICK CONTACT BY NUMBER",
                style = MaterialTheme.typography.titleSmall,
                color = ReactorCyan
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = state.quickDialNumber,
                onValueChange = onQuickDialChange,
                placeholder = { Text(stringResource(R.string.quick_dial_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ReactorCyan,
                    unfocusedBorderColor = HudBorder,
                    focusedContainerColor = CyberPanel,
                    unfocusedContainerColor = CyberPanel
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_dial_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onDial(state.quickDialNumber, null) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MintOnline, contentColor = DeepOnCyan),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_dial_call_button")
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Call", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { onSms(state.quickDialNumber, null) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_dial_sms_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SMS", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                }
                OutlinedButton(
                    onClick = { onWhatsApp(state.quickDialNumber, null) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ReactorCyan),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_dial_wa_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = ReactorCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WA", style = MaterialTheme.typography.labelLarge, color = ReactorCyan)
                }
            }
        }

        if (!state.hasContactsPermission) {
            HudPanel(borderColor = ReactorCyan.copy(alpha = 0.6f)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.Contacts,
                        contentDescription = null,
                        tint = ReactorCyan,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.contacts_permission_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.contacts_permission_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onRequestPermission,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ReactorCyan,
                            contentColor = DeepOnCyan
                        ),
                        modifier = Modifier.testTag("grant_contacts_button")
                    ) {
                        Text(
                            text = stringResource(R.string.btn_grant_contacts),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = state.contactSearchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = ReactorCyan) },
                placeholder = { Text(stringResource(R.string.contacts_search_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ReactorCyan,
                    unfocusedBorderColor = HudBorder,
                    focusedContainerColor = CyberPanel,
                    unfocusedContainerColor = CyberPanel
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("contacts_search_input")
            )

            if (state.contactsLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ReactorCyan)
                }
            } else if (filteredContacts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.contacts.isEmpty()) "No saved contacts found on this device."
                        else "No contacts match \"${state.contactSearchQuery}\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredContacts, key = { it.id }) { contact ->
                        ContactRowCard(
                            contact = contact,
                            onDial = { onDial(contact.phoneNumber, contact.name) },
                            onSms = { onSms(contact.phoneNumber, contact.name) },
                            onWhatsApp = { onWhatsApp(contact.phoneNumber, contact.name) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRowCard(
    contact: DeviceContact,
    onDial: () -> Unit,
    onSms: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val initial = contact.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CyberPanelElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, HudBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ReactorCyan.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = ReactorCyan
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalIconButton(
                onClick = onDial,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MintOnline.copy(alpha = 0.18f),
                    contentColor = MintOnline
                ),
                modifier = Modifier.size(42.dp)
            ) {
                Icon(Icons.Filled.Call, contentDescription = "Call ${contact.name}", modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(4.dp))
            FilledTonalIconButton(
                onClick = onSms,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = ElectricBlue.copy(alpha = 0.18f),
                    contentColor = ElectricBlue
                ),
                modifier = Modifier.size(42.dp)
            ) {
                Icon(Icons.Filled.Sms, contentDescription = "SMS ${contact.name}", modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(4.dp))
            FilledTonalIconButton(
                onClick = onWhatsApp,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = ReactorCyan.copy(alpha = 0.18f),
                    contentColor = ReactorCyan
                ),
                modifier = Modifier.size(42.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "WhatsApp ${contact.name}", modifier = Modifier.size(18.dp))
            }
        }
    }
}
