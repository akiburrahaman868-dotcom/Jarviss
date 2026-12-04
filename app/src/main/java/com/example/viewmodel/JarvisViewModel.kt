package com.example.viewmodel

import android.app.Application
import android.media.AudioManager
import android.provider.Settings
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.GeminiRepository
import com.example.data.ActionLogEntry
import com.example.data.AssistantStatus
import com.example.data.ChatMessage
import com.example.data.DeviceContact
import com.example.data.DeviceTelemetry
import com.example.data.JarvisSettings
import com.example.data.NavTab
import com.example.data.ParsedAssistantResponse
import com.example.data.PhoneActionType
import com.example.data.PhoneSubTab
import com.example.data.SettingsRepository
import com.example.data.ToolResultState
import com.example.data.ToolsSubTab
import com.example.data.VoiceLanguage
import com.example.device.ActionResult
import com.example.device.PhoneControlManager
import com.example.voice.VoiceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "JarvisViewModel"

data class JarvisUiState(
    val currentTab: NavTab = NavTab.HOME,
    val phoneSubTab: PhoneSubTab = PhoneSubTab.CONTROLS,
    val toolsSubTab: ToolsSubTab = ToolsSubTab.TRANSLATOR,
    val status: AssistantStatus = AssistantStatus.READY,
    val isLiveConversationActive: Boolean = false,
    val voiceCaption: String = "YOUR PERSONAL ASSISTANT IS READY",
    val partialTranscript: String = "",
    val lastHeardCommand: String = "",
    val lastAssistantReply: String = "",
    val audioLevel: Float = 0f,
    val isFloatingHudExpanded: Boolean = false,
    val settings: JarvisSettings = JarvisSettings(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val formattedClock: String = "--:--:--",
    val formattedDate: String = "",
    val windowBrightness: Float = -1f, // -1f means system default
    val hasMicPermission: Boolean = false,
    val hasContactsPermission: Boolean = false,
    val contacts: List<DeviceContact> = emptyList(),
    val contactsLoading: Boolean = false,
    val contactSearchQuery: String = "",
    val quickDialNumber: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val isChatProcessing: Boolean = false,
    val actionLogs: List<ActionLogEntry> = emptyList(),
    val toastMessage: String? = null,
    // Translator tool state
    val translatorInput: String = "",
    val translatorSourceLang: String = "Bengali",
    val translatorTargetLang: String = "English",
    val translatorState: ToolResultState = ToolResultState.Idle,
    // Email Studio state
    val emailTopic: String = "",
    val emailDetails: String = "",
    val emailTone: String = "Professional",
    val emailLanguage: String = "English",
    val emailState: ToolResultState = ToolResultState.Idle,
    // Smart Search state
    val searchQuery: String = "",
    val searchState: ToolResultState = ToolResultState.Idle
)

private enum class VoiceCaptureTarget {
    ASSISTANT,
    TRANSLATOR
}

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val settingsRepository = SettingsRepository(appContext)
    private val geminiRepository = GeminiRepository()
    private val phoneControl = PhoneControlManager(appContext)

    private var voiceCaptureTarget: VoiceCaptureTarget = VoiceCaptureTarget.ASSISTANT
    private var liveRelistenJob: Job? = null
    private var commandJob: Job? = null
    private var toolJob: Job? = null

    private val _uiState = MutableStateFlow(
        JarvisUiState(
            messages = listOf(
                ChatMessage(
                    text = appContext.getString(R.string.chat_welcome),
                    isUser = false
                )
            ),
            hasMicPermission = phoneControl.hasRecordAudioPermission(),
            hasContactsPermission = phoneControl.hasContactsPermission(),
            telemetry = phoneControl.readTelemetry()
        )
    )
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    private val voiceEngine = VoiceEngine(
        context = appContext,
        onListeningStarted = {
            _uiState.update {
                it.copy(
                    status = AssistantStatus.LISTENING,
                    partialTranscript = "",
                    voiceCaption = if (it.isLiveConversationActive) {
                        "LIVE MODE • LISTENING..."
                    } else {
                        "LISTENING... SPEAK NOW"
                    }
                )
            }
        },
        onPartialResult = { partial ->
            _uiState.update {
                it.copy(
                    partialTranscript = partial,
                    voiceCaption = partial
                )
            }
        },
        onFinalResult = { transcript ->
            val target = voiceCaptureTarget
            voiceCaptureTarget = VoiceCaptureTarget.ASSISTANT
            when (target) {
                VoiceCaptureTarget.TRANSLATOR -> {
                    _uiState.update {
                        it.copy(
                            status = AssistantStatus.READY,
                            partialTranscript = "",
                            translatorInput = transcript,
                            voiceCaption = "VOICE CAPTURED FOR TRANSLATION"
                        )
                    }
                    translateNow()
                }
                VoiceCaptureTarget.ASSISTANT -> {
                    _uiState.update {
                        it.copy(
                            partialTranscript = "",
                            lastHeardCommand = transcript,
                            voiceCaption = "YOU: $transcript"
                        )
                    }
                    processUserMessage(transcript, fromVoice = true)
                }
            }
        },
        onRmsLevelChanged = { rms ->
            _uiState.update { it.copy(audioLevel = rms) }
        },
        onSpeechError = { message, isTimeout ->
            val target = voiceCaptureTarget
            voiceCaptureTarget = VoiceCaptureTarget.ASSISTANT
            val liveActive = _uiState.value.isLiveConversationActive && target == VoiceCaptureTarget.ASSISTANT
            if (liveActive && isTimeout) {
                // Keep live conversation smoothly pulsing and ready to re-listen
                _uiState.update {
                    it.copy(
                        status = AssistantStatus.READY,
                        partialTranscript = "",
                        voiceCaption = "LIVE MODE • WAITING FOR YOUR VOICE..."
                    )
                }
                scheduleLiveRelisten(700L)
            } else {
                _uiState.update {
                    it.copy(
                        status = if (isTimeout) AssistantStatus.READY else AssistantStatus.ERROR,
                        isLiveConversationActive = false,
                        partialTranscript = "",
                        voiceCaption = message
                    )
                }
            }
        },
        onSpeakingStarted = {
            _uiState.update {
                it.copy(
                    status = AssistantStatus.SPEAKING,
                    voiceCaption = if (it.isLiveConversationActive) {
                        "LIVE MODE • JARVIS SPEAKING..."
                    } else {
                        "SPEAKING RESPONSE..."
                    }
                )
            }
        },
        onSpeakingFinished = {
            val shouldContinueLive = _uiState.value.isLiveConversationActive
            _uiState.update {
                it.copy(
                    status = AssistantStatus.READY,
                    voiceCaption = if (shouldContinueLive) {
                        "LIVE MODE • YOUR TURN TO SPEAK"
                    } else {
                        appContext.getString(R.string.home_voice_ready)
                    }
                )
            }
            if (shouldContinueLive) {
                scheduleLiveRelisten(450L)
            }
        }
    )

    init {
        observeSettings()
        startClockTicker()
        if (_uiState.value.hasContactsPermission) {
            loadDeviceContacts()
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { saved ->
                _uiState.update { it.copy(settings = saved) }
            }
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            val timeFmt = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
            val dateFmt = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
            while (isActive) {
                val now = Date()
                _uiState.update {
                    it.copy(
                        formattedClock = timeFmt.format(now),
                        formattedDate = dateFmt.format(now)
                    )
                }
                delay(1000L)
            }
        }
    }

    fun selectTab(tab: NavTab) {
        _uiState.update { it.copy(currentTab = tab) }
        if (tab == NavTab.PHONE) {
            refreshTelemetry()
        }
    }

    fun selectPhoneSubTab(subTab: PhoneSubTab) {
        _uiState.update { it.copy(phoneSubTab = subTab) }
        if (subTab == PhoneSubTab.CONTACTS && _uiState.value.hasContactsPermission && _uiState.value.contacts.isEmpty()) {
            loadDeviceContacts()
        }
    }

    fun selectToolsSubTab(subTab: ToolsSubTab) {
        _uiState.update { it.copy(currentTab = NavTab.TOOLS, toolsSubTab = subTab) }
    }

    fun toggleFloatingHudExpanded(expanded: Boolean? = null) {
        _uiState.update {
            it.copy(isFloatingHudExpanded = expanded ?: !it.isFloatingHudExpanded)
        }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun onMicPermissionResult(granted: Boolean, startLiveModeAfter: Boolean = false, forTranslator: Boolean = false) {
        _uiState.update { it.copy(hasMicPermission = granted) }
        if (!granted) {
            showToast("Microphone permission denied. Enable it to use voice commands.")
            _uiState.update { it.copy(voiceCaption = "MICROPHONE PERMISSION NEEDED") }
            return
        }
        when {
            forTranslator -> startTranslatorVoiceCapture()
            startLiveModeAfter -> startLiveConversation()
            else -> startSingleVoiceCapture()
        }
    }

    fun onContactsPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasContactsPermission = granted) }
        if (granted) {
            loadDeviceContacts()
            addActionLog("Contacts Connected", "Device contacts loaded for voice & quick actions.", true)
        } else {
            showToast("Contacts permission denied. You can still enter phone numbers manually.")
        }
    }

    fun refreshPermissionsAndTelemetry() {
        val hasMic = phoneControl.hasRecordAudioPermission()
        val hasContacts = phoneControl.hasContactsPermission()
        _uiState.update {
            it.copy(
                hasMicPermission = hasMic,
                hasContactsPermission = hasContacts,
                telemetry = phoneControl.readTelemetry()
            )
        }
        if (hasContacts && _uiState.value.contacts.isEmpty()) {
            loadDeviceContacts()
        }
    }

    fun refreshTelemetry() {
        _uiState.update { it.copy(telemetry = phoneControl.readTelemetry()) }
    }

    fun loadDeviceContacts() {
        if (!phoneControl.hasContactsPermission()) return
        viewModelScope.launch {
            _uiState.update { it.copy(contactsLoading = true) }
            val loaded = withContext(Dispatchers.IO) { phoneControl.loadContacts() }
            _uiState.update {
                it.copy(
                    contacts = loaded,
                    contactsLoading = false
                )
            }
        }
    }

    fun updateContactSearch(query: String) {
        _uiState.update { it.copy(contactSearchQuery = query) }
    }

    fun updateQuickDialNumber(number: String) {
        _uiState.update { it.copy(quickDialNumber = number) }
    }

    // --- Voice Controls ---

    fun startSingleVoiceCapture() {
        if (!phoneControl.hasRecordAudioPermission()) {
            _uiState.update { it.copy(voiceCaption = "GRANT MICROPHONE PERMISSION") }
            return
        }
        liveRelistenJob?.cancel()
        voiceCaptureTarget = VoiceCaptureTarget.ASSISTANT
        _uiState.update { it.copy(isLiveConversationActive = false) }
        voiceEngine.startListening(_uiState.value.settings.voiceLanguageCode)
    }

    fun startLiveConversation() {
        if (!phoneControl.hasRecordAudioPermission()) {
            _uiState.update { it.copy(voiceCaption = "GRANT MICROPHONE PERMISSION") }
            return
        }
        liveRelistenJob?.cancel()
        voiceCaptureTarget = VoiceCaptureTarget.ASSISTANT
        _uiState.update {
            it.copy(
                isLiveConversationActive = true,
                voiceCaption = "LIVE TALK ACTIVATED • LISTENING..."
            )
        }
        addActionLog("Live Talk Started", "Real-time two-way voice loop active.", true)
        voiceEngine.startListening(_uiState.value.settings.voiceLanguageCode)
    }

    fun startTranslatorVoiceCapture() {
        if (!phoneControl.hasRecordAudioPermission()) return
        liveRelistenJob?.cancel()
        voiceCaptureTarget = VoiceCaptureTarget.TRANSLATOR
        val langCode = when (_uiState.value.translatorSourceLang) {
            "Bengali" -> "bn-BD"
            "Hindi" -> "hi-IN"
            "Arabic" -> "ar-SA"
            "Spanish" -> "es-ES"
            else -> "en-US"
        }
        _uiState.update { it.copy(isLiveConversationActive = false) }
        voiceEngine.startListening(langCode)
    }

    fun stopAllVoice() {
        liveRelistenJob?.cancel()
        commandJob?.cancel()
        voiceEngine.stopAll()
        _uiState.update {
            it.copy(
                status = AssistantStatus.READY,
                isLiveConversationActive = false,
                isChatProcessing = false,
                partialTranscript = "",
                audioLevel = 0f,
                voiceCaption = "VOICE STOPPED"
            )
        }
    }

    private fun scheduleLiveRelisten(delayMs: Long) {
        liveRelistenJob?.cancel()
        liveRelistenJob = viewModelScope.launch {
            delay(delayMs)
            if (_uiState.value.isLiveConversationActive &&
                _uiState.value.status == AssistantStatus.READY &&
                !_uiState.value.isChatProcessing
            ) {
                voiceCaptureTarget = VoiceCaptureTarget.ASSISTANT
                voiceEngine.startListening(_uiState.value.settings.voiceLanguageCode)
            }
        }
    }

    fun speakOut(text: String, languageCode: String? = null) {
        val settings = _uiState.value.settings
        voiceEngine.speak(
            text = text,
            languageCode = languageCode ?: settings.effectiveReplyLanguage.code,
            rate = settings.speechRate,
            pitch = settings.speechPitch
        )
    }

    // --- Assistant AI Command Processing ---

    fun processUserMessage(rawText: String, fromVoice: Boolean = false) {
        val text = rawText.trim()
        if (text.isBlank()) return

        liveRelistenJob?.cancel()
        commandJob?.cancel()

        val userMsg = ChatMessage(text = text, isUser = true)
        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                isChatProcessing = true,
                status = AssistantStatus.THINKING,
                lastHeardCommand = text,
                voiceCaption = "GEMINI THINKING..."
            )
        }

        commandJob = viewModelScope.launch {
            try {
                val stateSnapshot = _uiState.value
                val telemetry = phoneControl.readTelemetry()
                val batterySummary = "${telemetry.batteryPercent}% (${if (telemetry.isCharging) "charging" else "on battery"})"
                val timeSummary = "${stateSnapshot.formattedClock}, ${stateSnapshot.formattedDate}"
                val replyLang = stateSnapshot.settings.effectiveReplyLanguage

                val parsed = geminiRepository.sendAssistantCommand(
                    userMessage = text,
                    recentHistory = stateSnapshot.messages.dropLast(1),
                    replyLanguage = replyLang,
                    contactHints = stateSnapshot.contacts.map { it.name },
                    batterySummary = batterySummary,
                    currentTimeSummary = timeSummary
                )

                val actionResult = executeParsedAction(parsed)
                val finalReply = if (actionResult != null && !actionResult.success) {
                    "${parsed.reply} (${actionResult.detail})"
                } else {
                    parsed.reply
                }

                val botMsg = ChatMessage(
                    text = finalReply,
                    isUser = false,
                    actionBadge = actionResult?.title
                )

                _uiState.update {
                    it.copy(
                        messages = it.messages + botMsg,
                        isChatProcessing = false,
                        lastAssistantReply = finalReply,
                        telemetry = phoneControl.readTelemetry(),
                        status = AssistantStatus.READY,
                        voiceCaption = finalReply
                    )
                }

                val shouldSpeak = fromVoice ||
                    _uiState.value.isLiveConversationActive ||
                    _uiState.value.settings.autoSpeakReplies
                if (shouldSpeak) {
                    speakOut(finalReply, replyLang.code)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini command timed out", e)
                handleAiFailure("Request timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini command failed", e)
                handleAiFailure(e.localizedMessage ?: "Gemini could not complete that request.")
            }
        }
    }

    private fun handleAiFailure(errorText: String) {
        _uiState.update {
            it.copy(
                messages = it.messages + ChatMessage(
                    text = errorText,
                    isUser = false,
                    isError = true
                ),
                isChatProcessing = false,
                status = AssistantStatus.ERROR,
                isLiveConversationActive = false,
                voiceCaption = errorText
            )
        }
        addActionLog("AI Notice", errorText, false)
    }

    private fun executeParsedAction(parsed: ParsedAssistantResponse): ActionResult? {
        val result: ActionResult? = when (parsed.action) {
            PhoneActionType.NONE -> null
            PhoneActionType.TORCH_ON -> phoneControl.setTorch(true)
            PhoneActionType.TORCH_OFF -> phoneControl.setTorch(false)
            PhoneActionType.TORCH_TOGGLE -> phoneControl.toggleTorch()
            PhoneActionType.CALL_CONTACT -> {
                val match = phoneControl.findBestContact(parsed.target, _uiState.value.contacts)
                when {
                    match != null -> phoneControl.dialNumber(match.phoneNumber, match.name)
                    parsed.target.any { it.isDigit() } -> phoneControl.dialNumber(parsed.target)
                    !_uiState.value.hasContactsPermission -> {
                        _uiState.update {
                            it.copy(currentTab = NavTab.PHONE, phoneSubTab = PhoneSubTab.CONTACTS)
                        }
                        ActionResult(false, "Contacts Needed", "Grant Contacts permission to call ${parsed.target}.")
                    }
                    else -> {
                        _uiState.update {
                            it.copy(
                                currentTab = NavTab.PHONE,
                                phoneSubTab = PhoneSubTab.CONTACTS,
                                contactSearchQuery = parsed.target
                            )
                        }
                        ActionResult(false, "Contact Not Found", "Showing contacts search for \"${parsed.target}\".")
                    }
                }
            }
            PhoneActionType.SMS_CONTACT -> {
                val match = phoneControl.findBestContact(parsed.target, _uiState.value.contacts)
                when {
                    match != null -> phoneControl.openSms(match.phoneNumber, parsed.messageBody, match.name)
                    parsed.target.any { it.isDigit() } -> phoneControl.openSms(parsed.target, parsed.messageBody)
                    else -> phoneControl.openSms("", parsed.messageBody)
                }
            }
            PhoneActionType.WHATSAPP_CONTACT -> {
                val match = phoneControl.findBestContact(parsed.target, _uiState.value.contacts)
                when {
                    match != null -> phoneControl.openWhatsApp(match.phoneNumber, parsed.messageBody, match.name)
                    parsed.target.any { it.isDigit() } -> phoneControl.openWhatsApp(parsed.target, parsed.messageBody)
                    else -> phoneControl.openWhatsApp("", parsed.messageBody)
                }
            }
            PhoneActionType.OPEN_APP -> phoneControl.launchAppShortcut(parsed.target.ifBlank { parsed.query })
            PhoneActionType.WEB_SEARCH -> {
                val q = parsed.query.ifBlank { parsed.target }
                _uiState.update { it.copy(searchQuery = q) }
                phoneControl.webSearch(q)
            }
            PhoneActionType.SET_ALARM -> {
                if (parsed.hour in 0..23) {
                    phoneControl.setAlarm(parsed.hour, parsed.minute, parsed.query)
                } else {
                    phoneControl.launchAppShortcut("clock")
                }
            }
            PhoneActionType.SET_TIMER -> {
                if (parsed.durationSeconds > 0) {
                    phoneControl.setTimer(parsed.durationSeconds, parsed.query)
                } else {
                    phoneControl.launchAppShortcut("clock")
                }
            }
            PhoneActionType.VOLUME_UP -> phoneControl.stepMediaVolume(20)
            PhoneActionType.VOLUME_DOWN -> phoneControl.stepMediaVolume(-20)
            PhoneActionType.VOLUME_MUTE -> phoneControl.setStreamVolumePercent(AudioManager.STREAM_MUSIC, 0)
            PhoneActionType.OPEN_WIFI_SETTINGS -> phoneControl.openSettingsScreen(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi Settings")
            PhoneActionType.OPEN_BLUETOOTH_SETTINGS -> phoneControl.openSettingsScreen(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth Settings")
            PhoneActionType.OPEN_DISPLAY_SETTINGS -> phoneControl.openSettingsScreen(Settings.ACTION_DISPLAY_SETTINGS, "Display Settings")
            PhoneActionType.OPEN_DEVICE_SETTINGS -> phoneControl.openSettingsScreen(Settings.ACTION_SETTINGS, "Device Settings")
            PhoneActionType.CHECK_BATTERY -> {
                val t = phoneControl.readTelemetry()
                ActionResult(
                    true,
                    "Battery ${t.batteryPercent}%",
                    "${if (t.isCharging) "Charging" else "Not charging"} • ${t.batteryTempC}°C"
                )
            }
            PhoneActionType.CHECK_TIME -> ActionResult(true, "Local Time", _uiState.value.formattedClock)
            PhoneActionType.CHECK_DATE -> ActionResult(true, "Today's Date", _uiState.value.formattedDate)
            PhoneActionType.OPEN_TRANSLATOR -> {
                _uiState.update { it.copy(currentTab = NavTab.TOOLS, toolsSubTab = ToolsSubTab.TRANSLATOR) }
                ActionResult(true, "AI Translator", "Opened Translator workspace.")
            }
            PhoneActionType.OPEN_EMAIL_STUDIO -> {
                _uiState.update { it.copy(currentTab = NavTab.TOOLS, toolsSubTab = ToolsSubTab.EMAIL) }
                ActionResult(true, "Email Studio", "Opened Smart Email Studio.")
            }
            PhoneActionType.OPEN_CONTACTS -> {
                _uiState.update { it.copy(currentTab = NavTab.PHONE, phoneSubTab = PhoneSubTab.CONTACTS) }
                ActionResult(true, "Contacts Hub", "Opened device contacts.")
            }
        }

        if (result != null) {
            addActionLog(result.title, result.detail, result.success)
        }
        return result
    }

    private fun addActionLog(title: String, detail: String, success: Boolean) {
        _uiState.update { state ->
            val updated = (listOf(ActionLogEntry(title = title, detail = detail, isSuccess = success)) + state.actionLogs)
                .take(15)
            state.copy(actionLogs = updated)
        }
    }

    fun clearChat() {
        _uiState.update {
            it.copy(
                messages = listOf(
                    ChatMessage(
                        text = "Chat cleared. আমি আবার সাহায্য করতে প্রস্তুত।",
                        isUser = false
                    )
                )
            )
        }
    }

    // --- Direct Phone Controls ---

    fun toggleTorchDirect() {
        val result = phoneControl.toggleTorch()
        addActionLog(result.title, result.detail, result.success)
        refreshTelemetry()
        showToast("${result.title}: ${result.detail}")
    }

    fun setVolumeDirect(streamType: Int, percent: Int) {
        val result = phoneControl.setStreamVolumePercent(streamType, percent)
        if (!result.success) showToast(result.detail)
        refreshTelemetry()
    }

    fun setWindowBrightness(value: Float) {
        _uiState.update { it.copy(windowBrightness = value.coerceIn(0.08f, 1f)) }
    }

    fun resetWindowBrightness() {
        _uiState.update { it.copy(windowBrightness = -1f) }
    }

    fun launchAppDirect(appKey: String) {
        val result = phoneControl.launchAppShortcut(appKey)
        addActionLog(result.title, result.detail, result.success)
        if (!result.success) showToast(result.detail)
    }

    fun dialDirect(number: String, name: String? = null) {
        val result = phoneControl.dialNumber(number, name)
        addActionLog(result.title, result.detail, result.success)
        if (!result.success) showToast(result.detail)
    }

    fun smsDirect(number: String, name: String? = null) {
        val result = phoneControl.openSms(number, "", name)
        addActionLog(result.title, result.detail, result.success)
        if (!result.success) showToast(result.detail)
    }

    fun whatsappDirect(number: String, name: String? = null) {
        val result = phoneControl.openWhatsApp(number, "", name)
        addActionLog(result.title, result.detail, result.success)
        if (!result.success) showToast(result.detail)
    }

    fun copyText(label: String, text: String) {
        if (text.isBlank()) {
            showToast("Nothing to copy.")
            return
        }
        val ok = phoneControl.copyToClipboard(label, text)
        showToast(if (ok) "Copied to clipboard." else "Copy failed.")
    }

    // --- Translator Tool ---

    fun updateTranslatorInput(text: String) {
        _uiState.update { it.copy(translatorInput = text) }
    }

    fun setTranslatorLanguages(source: String, target: String) {
        _uiState.update { it.copy(translatorSourceLang = source, translatorTargetLang = target) }
    }

    fun swapTranslatorLanguages() {
        _uiState.update { state ->
            val currentOut = when (val s = state.translatorState) {
                is ToolResultState.Success -> s.text
                else -> ""
            }
            state.copy(
                translatorSourceLang = state.translatorTargetLang,
                translatorTargetLang = state.translatorSourceLang,
                translatorInput = if (currentOut.isNotBlank()) currentOut else state.translatorInput,
                translatorState = ToolResultState.Idle
            )
        }
    }

    fun translateNow() {
        val input = _uiState.value.translatorInput.trim()
        if (input.isBlank()) {
            showToast("Enter or speak text to translate.")
            return
        }
        toolJob?.cancel()
        toolJob = viewModelScope.launch {
            _uiState.update { it.copy(translatorState = ToolResultState.Loading) }
            try {
                val src = _uiState.value.translatorSourceLang
                val tgt = _uiState.value.translatorTargetLang
                val result = geminiRepository.translateStream(input, src, tgt) { partial ->
                    _uiState.update { it.copy(translatorState = ToolResultState.Streaming(partial)) }
                }
                if (result.isNotBlank()) {
                    _uiState.update { it.copy(translatorState = ToolResultState.Success(result)) }
                    addActionLog("Translated", "$src → $tgt", true)
                } else {
                    _uiState.update { it.copy(translatorState = ToolResultState.Error("Empty translation returned.")) }
                }
            } catch (e: TimeoutCancellationException) {
                _uiState.update { it.copy(translatorState = ToolResultState.Error("Translation timed out. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translation error", e)
                _uiState.update {
                    it.copy(translatorState = ToolResultState.Error(e.localizedMessage ?: "Translation failed."))
                }
            }
        }
    }

    // --- Email Studio Tool ---

    fun updateEmailTopic(value: String) {
        _uiState.update { it.copy(emailTopic = value) }
    }

    fun updateEmailDetails(value: String) {
        _uiState.update { it.copy(emailDetails = value) }
    }

    fun updateEmailTone(value: String) {
        _uiState.update { it.copy(emailTone = value) }
    }

    fun updateEmailLanguage(value: String) {
        _uiState.update { it.copy(emailLanguage = value) }
    }

    fun generateEmailNow() {
        val topic = _uiState.value.emailTopic.trim()
        val details = _uiState.value.emailDetails.trim()
        if (topic.isBlank() && details.isBlank()) {
            showToast("Enter an email topic or details.")
            return
        }
        toolJob?.cancel()
        toolJob = viewModelScope.launch {
            _uiState.update { it.copy(emailState = ToolResultState.Loading) }
            try {
                val tone = _uiState.value.emailTone
                val lang = _uiState.value.emailLanguage
                val result = geminiRepository.generateEmailStream(topic, details, tone, lang) { partial ->
                    _uiState.update { it.copy(emailState = ToolResultState.Streaming(partial)) }
                }
                if (result.isNotBlank()) {
                    _uiState.update { it.copy(emailState = ToolResultState.Success(result)) }
                    addActionLog("Email Drafted", topic.ifBlank { tone }, true)
                } else {
                    _uiState.update { it.copy(emailState = ToolResultState.Error("Empty email draft returned.")) }
                }
            } catch (e: TimeoutCancellationException) {
                _uiState.update { it.copy(emailState = ToolResultState.Error("Email generation timed out. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Email generation error", e)
                _uiState.update {
                    it.copy(emailState = ToolResultState.Error(e.localizedMessage ?: "Email generation failed."))
                }
            }
        }
    }

    fun openDraftInEmailApp(draft: String) {
        val lines = draft.lines()
        val subjectLine = lines.firstOrNull { it.startsWith("Subject:", ignoreCase = true) }
        val subject = subjectLine?.substringAfter(":")?.trim() ?: _uiState.value.emailTopic
        val body = if (subjectLine != null) {
            lines.drop(lines.indexOf(subjectLine) + 1).joinToString("\n").trim()
        } else {
            draft
        }
        val res = phoneControl.openEmailComposer(subject, body)
        addActionLog(res.title, res.detail, res.success)
        if (!res.success) showToast(res.detail)
    }

    // --- Smart Search Tool ---

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun runAiSmartSearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isBlank()) {
            showToast("Enter something to search.")
            return
        }
        toolJob?.cancel()
        toolJob = viewModelScope.launch {
            _uiState.update { it.copy(searchState = ToolResultState.Loading) }
            try {
                val lang = _uiState.value.settings.effectiveReplyLanguage
                val result = geminiRepository.smartSearchStream(query, lang) { partial ->
                    _uiState.update { it.copy(searchState = ToolResultState.Streaming(partial)) }
                }
                if (result.isNotBlank()) {
                    _uiState.update { it.copy(searchState = ToolResultState.Success(result)) }
                    addActionLog("Smart Search", query, true)
                } else {
                    _uiState.update { it.copy(searchState = ToolResultState.Error("No answer generated.")) }
                }
            } catch (e: TimeoutCancellationException) {
                _uiState.update { it.copy(searchState = ToolResultState.Error("Search timed out. Try Google Search below.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart search error", e)
                _uiState.update {
                    it.copy(searchState = ToolResultState.Error(e.localizedMessage ?: "Smart search failed."))
                }
            }
        }
    }

    fun openGoogleSearchDirect(query: String = _uiState.value.searchQuery) {
        val q = query.trim()
        if (q.isBlank()) {
            showToast("Enter something to search.")
            return
        }
        val res = phoneControl.webSearch(q)
        addActionLog(res.title, res.detail, res.success)
    }

    // --- Settings ---

    fun setVoiceLanguage(language: VoiceLanguage) {
        viewModelScope.launch { settingsRepository.updateVoiceLanguage(language.code) }
    }

    fun setReplyLanguageCode(code: String) {
        viewModelScope.launch { settingsRepository.updateReplyLanguage(code) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { settingsRepository.updateSpeechRate(rate) }
    }

    fun setSpeechPitch(pitch: Float) {
        viewModelScope.launch { settingsRepository.updateSpeechPitch(pitch) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAutoSpeak(enabled) }
    }

    fun setShowFloatingHud(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowFloatingHud(enabled) }
        if (!enabled) {
            _uiState.update { it.copy(isFloatingHudExpanded = false) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        liveRelistenJob?.cancel()
        commandJob?.cancel()
        toolJob?.cancel()
        voiceEngine.release()
    }
}
