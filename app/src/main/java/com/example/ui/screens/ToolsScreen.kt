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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ToolResultState
import com.example.data.ToolsSubTab
import com.example.ui.components.HudPanel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberPanel
import com.example.ui.theme.DeepOnCyan
import com.example.ui.theme.HudBorder
import com.example.ui.theme.ReactorCyan
import com.example.viewmodel.JarvisUiState

@Composable
fun ToolsScreen(
    state: JarvisUiState,
    onSelectSubTab: (ToolsSubTab) -> Unit,
    // Translator
    onTranslatorInputChange: (String) -> Unit,
    onSetTranslatorLangs: (String, String) -> Unit,
    onSwapTranslatorLangs: () -> Unit,
    onSpeakToTranslate: () -> Unit,
    onTranslateNow: () -> Unit,
    // Email Studio
    onEmailTopicChange: (String) -> Unit,
    onEmailDetailsChange: (String) -> Unit,
    onEmailToneChange: (String) -> Unit,
    onEmailLanguageChange: (String) -> Unit,
    onGenerateEmail: () -> Unit,
    onOpenInEmailApp: (String) -> Unit,
    // Smart Search
    onSearchQueryChange: (String) -> Unit,
    onRunAiSearch: () -> Unit,
    onOpenGoogleSearch: () -> Unit,
    // Shared
    onCopyText: (String, String) -> Unit,
    onSpeakText: (String, String?) -> Unit,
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
            SectionHeader(title = stringResource(R.string.tools_title))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                val tabs = listOf(
                    ToolsSubTab.TRANSLATOR to stringResource(R.string.tab_translator),
                    ToolsSubTab.EMAIL to stringResource(R.string.tab_email),
                    ToolsSubTab.SEARCH to stringResource(R.string.tab_search)
                )
                tabs.forEachIndexed { idx, (tab, label) ->
                    SegmentedButton(
                        selected = state.toolsSubTab == tab,
                        onClick = { onSelectSubTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ReactorCyan.copy(alpha = 0.2f),
                            activeContentColor = ReactorCyan,
                            inactiveContainerColor = CyberPanel,
                            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeBorderColor = ReactorCyan,
                            inactiveBorderColor = HudBorder
                        ),
                        modifier = Modifier.testTag("tools_tab_${tab.name.lowercase()}")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                when (state.toolsSubTab) {
                    ToolsSubTab.TRANSLATOR -> TranslatorToolCard(
                        state = state,
                        onInputChange = onTranslatorInputChange,
                        onSetLangs = onSetTranslatorLangs,
                        onSwapLangs = onSwapTranslatorLangs,
                        onSpeakToTranslate = onSpeakToTranslate,
                        onTranslateNow = onTranslateNow,
                        onCopy = { onCopyText("Translation", it) },
                        onSpeak = { text ->
                            val code = when (state.translatorTargetLang) {
                                "Bengali" -> "bn-BD"
                                "Hindi" -> "hi-IN"
                                "Arabic" -> "ar-SA"
                                "Spanish" -> "es-ES"
                                else -> "en-US"
                            }
                            onSpeakText(text, code)
                        }
                    )
                    ToolsSubTab.EMAIL -> EmailStudioCard(
                        state = state,
                        onTopicChange = onEmailTopicChange,
                        onDetailsChange = onEmailDetailsChange,
                        onToneChange = onEmailToneChange,
                        onLanguageChange = onEmailLanguageChange,
                        onGenerate = onGenerateEmail,
                        onCopy = { onCopyText("Email Draft", it) },
                        onSpeak = { onSpeakText(it, if (state.emailLanguage == "Bengali") "bn-BD" else "en-US") },
                        onOpenEmailApp = onOpenInEmailApp
                    )
                    ToolsSubTab.SEARCH -> SmartSearchCard(
                        state = state,
                        onQueryChange = onSearchQueryChange,
                        onRunAiSearch = onRunAiSearch,
                        onOpenGoogle = onOpenGoogleSearch,
                        onCopy = { onCopyText("AI Search", it) },
                        onSpeak = { onSpeakText(it, null) }
                    )
                }
                Spacer(modifier = Modifier.height(92.dp))
            }
        }
    }
}

@Composable
private fun TranslatorToolCard(
    state: JarvisUiState,
    onInputChange: (String) -> Unit,
    onSetLangs: (String, String) -> Unit,
    onSwapLangs: () -> Unit,
    onSpeakToTranslate: () -> Unit,
    onTranslateNow: () -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit
) {
    val languages = remember { listOf("Bengali", "English", "Hindi", "Arabic", "Spanish") }
    HudPanel {
        Text(
            text = "GEMINI VOICE & TEXT TRANSLATOR",
            style = MaterialTheme.typography.titleSmall,
            color = ReactorCyan
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "FROM: ${state.translatorSourceLang.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onSwapLangs,
                modifier = Modifier.testTag("translator_swap_button")
            ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap languages", tint = ReactorCyan)
            }
            Text(
                text = "TO: ${state.translatorTargetLang.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = ReactorCyan
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            languages.forEach { target ->
                if (target != state.translatorSourceLang) {
                    val selected = state.translatorTargetLang == target
                    FilterChip(
                        selected = selected,
                        onClick = { onSetLangs(state.translatorSourceLang, target) },
                        label = { Text("→ $target", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ReactorCyan.copy(alpha = 0.2f),
                            selectedLabelColor = ReactorCyan,
                            containerColor = CyberPanel
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = state.translatorInput,
            onValueChange = onInputChange,
            placeholder = { Text("বাংলায় লিখুন বা মাইক্রোফোন দিয়ে বলুন…") },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ReactorCyan,
                unfocusedBorderColor = HudBorder,
                focusedContainerColor = CyberPanel,
                unfocusedContainerColor = CyberPanel
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("translator_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onSpeakToTranslate,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ReactorCyan),
                modifier = Modifier
                    .weight(1f)
                    .testTag("translator_mic_button")
            ) {
                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("SPEAK", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onTranslateNow,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ReactorCyan, contentColor = DeepOnCyan),
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("translator_run_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("TRANSLATE", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        ToolResultBox(
            label = "${state.translatorTargetLang.uppercase()} RESULT",
            resultState = state.translatorState,
            emptyHint = "Translation will appear here with streaming Gemini AI.",
            onCopy = onCopy,
            onSpeak = onSpeak
        )
    }
}

@Composable
private fun EmailStudioCard(
    state: JarvisUiState,
    onTopicChange: (String) -> Unit,
    onDetailsChange: (String) -> Unit,
    onToneChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onGenerate: () -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onOpenEmailApp: (String) -> Unit
) {
    val tones = remember { listOf("Professional", "Formal", "Polite", "Short", "Follow-up") }
    val langs = remember { listOf("English", "Bengali") }

    HudPanel {
        Text(
            text = "SMART EMAIL STUDIO",
            style = MaterialTheme.typography.titleSmall,
            color = ReactorCyan
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = state.emailTopic,
            onValueChange = onTopicChange,
            label = { Text("Subject / Topic") },
            placeholder = { Text("Example: Leave request for tomorrow") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ReactorCyan,
                unfocusedBorderColor = HudBorder,
                focusedContainerColor = CyberPanel,
                unfocusedContainerColor = CyberPanel
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("email_topic_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = state.emailDetails,
            onValueChange = onDetailsChange,
            label = { Text("Key Details") },
            placeholder = { Text("Write bullet points or short notes in Bengali or English…") },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ReactorCyan,
                unfocusedBorderColor = HudBorder,
                focusedContainerColor = CyberPanel,
                unfocusedContainerColor = CyberPanel
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("email_details_input")
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text("TONE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tones.forEach { tone ->
                FilterChip(
                    selected = state.emailTone == tone,
                    onClick = { onToneChange(tone) },
                    label = { Text(tone, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ReactorCyan.copy(alpha = 0.2f),
                        selectedLabelColor = ReactorCyan,
                        containerColor = CyberPanel
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            langs.forEach { lang ->
                FilterChip(
                    selected = state.emailLanguage == lang,
                    onClick = { onLanguageChange(lang) },
                    label = { Text(lang, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ReactorCyan.copy(alpha = 0.2f),
                        selectedLabelColor = ReactorCyan,
                        containerColor = CyberPanel
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onGenerate,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ReactorCyan, contentColor = DeepOnCyan),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("email_generate_button")
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("GENERATE WITH GEMINI", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(14.dp))

        ToolResultBox(
            label = "GENERATED EMAIL",
            resultState = state.emailState,
            emptyHint = "Your drafted email will appear here ready to copy or open in Gmail.",
            onCopy = onCopy,
            onSpeak = onSpeak,
            extraActionLabel = "OPEN MAIL",
            extraActionIcon = Icons.Filled.Email,
            onExtraAction = onOpenEmailApp
        )
    }
}

@Composable
private fun SmartSearchCard(
    state: JarvisUiState,
    onQueryChange: (String) -> Unit,
    onRunAiSearch: () -> Unit,
    onOpenGoogle: () -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit
) {
    HudPanel {
        Text(
            text = "SMART AI & WEB SEARCH",
            style = MaterialTheme.typography.titleSmall,
            color = ReactorCyan
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text("Ask anything or search Google…") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ReactorCyan,
                unfocusedBorderColor = HudBorder,
                focusedContainerColor = CyberPanel,
                unfocusedContainerColor = CyberPanel
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onRunAiSearch() }),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("smart_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onRunAiSearch,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ReactorCyan, contentColor = DeepOnCyan),
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("smart_search_ai_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("AI ANSWER", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onOpenGoogle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ReactorCyan),
                modifier = Modifier
                    .weight(1f)
                    .testTag("smart_search_google_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("GOOGLE", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        ToolResultBox(
            label = "GEMINI BRIEF",
            resultState = state.searchState,
            emptyHint = "Get a fast AI summary here or tap Google to browse live web pages.",
            onCopy = onCopy,
            onSpeak = onSpeak,
            extraActionLabel = "WEB",
            extraActionIcon = Icons.Filled.Search,
            onExtraAction = { onOpenGoogle() }
        )
    }
}

@Composable
private fun ToolResultBox(
    label: String,
    resultState: ToolResultState,
    emptyHint: String,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit,
    extraActionLabel: String? = null,
    extraActionIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onExtraAction: ((String) -> Unit)? = null
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(6.dp))

    when (resultState) {
        ToolResultState.Idle -> {
            Text(
                text = emptyHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.padding(vertical = 10.dp)
            )
        }
        ToolResultState.Loading -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 14.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = ReactorCyan
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Generating with Gemini…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ReactorCyan
                )
            }
        }
        is ToolResultState.Streaming -> {
            Text(
                text = resultState.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }
        is ToolResultState.Success -> {
            Text(
                text = resultState.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 6.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onCopy(resultState.text) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HudBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.cd_copy), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("COPY", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { onSpeak(resultState.text) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HudBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = stringResource(R.string.cd_listen), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("LISTEN", style = MaterialTheme.typography.labelSmall)
                }
                if (extraActionLabel != null && extraActionIcon != null && onExtraAction != null) {
                    OutlinedButton(
                        onClick = { onExtraAction(resultState.text) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ReactorCyan),
                        modifier = Modifier.weight(1.1f)
                    ) {
                        Icon(extraActionIcon, contentDescription = null, modifier = Modifier.size(16.dp), tint = ReactorCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(extraActionLabel, style = MaterialTheme.typography.labelSmall, color = ReactorCyan)
                    }
                }
            }
        }
        is ToolResultState.Error -> {
            Text(
                text = resultState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = CoralAlert,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}
