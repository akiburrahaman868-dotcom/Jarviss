package com.example.data

import java.util.UUID

enum class NavTab(val route: String) {
    HOME("home"),
    CHAT("chat"),
    PHONE("phone"),
    TOOLS("tools"),
    SETTINGS("settings")
}

enum class PhoneSubTab {
    CONTROLS,
    CONTACTS
}

enum class ToolsSubTab {
    TRANSLATOR,
    EMAIL,
    SEARCH
}

enum class VoiceLanguage(
    val code: String,
    val label: String,
    val shortLabel: String,
    val promptName: String
) {
    BENGALI_BD("bn-BD", "বাংলা • Bangladesh", "বাংলা (BD)", "Bengali"),
    BENGALI_IN("bn-IN", "বাংলা • India", "বাংলা (IN)", "Bengali"),
    ENGLISH_IN("en-IN", "English • India", "EN (IN)", "English"),
    ENGLISH_US("en-US", "English • US", "EN (US)", "English"),
    HINDI_IN("hi-IN", "हिन्दी • Hindi", "हिन्दी", "Hindi");

    companion object {
        fun fromCode(code: String): VoiceLanguage =
            entries.firstOrNull { it.code == code } ?: BENGALI_BD
    }
}

enum class AssistantStatus {
    READY,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

enum class PhoneActionType {
    NONE,
    TORCH_ON,
    TORCH_OFF,
    TORCH_TOGGLE,
    CALL_CONTACT,
    SMS_CONTACT,
    WHATSAPP_CONTACT,
    OPEN_APP,
    WEB_SEARCH,
    SET_ALARM,
    SET_TIMER,
    VOLUME_UP,
    VOLUME_DOWN,
    VOLUME_MUTE,
    OPEN_WIFI_SETTINGS,
    OPEN_BLUETOOTH_SETTINGS,
    OPEN_DISPLAY_SETTINGS,
    OPEN_DEVICE_SETTINGS,
    CHECK_BATTERY,
    CHECK_TIME,
    CHECK_DATE,
    OPEN_TRANSLATOR,
    OPEN_EMAIL_STUDIO,
    OPEN_CONTACTS
}

data class ParsedAssistantResponse(
    val reply: String,
    val action: PhoneActionType = PhoneActionType.NONE,
    val target: String = "",
    val query: String = "",
    val messageBody: String = "",
    val hour: Int = -1,
    val minute: Int = 0,
    val durationSeconds: Int = 0
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val actionBadge: String? = null,
    val isError: Boolean = false
)

data class ActionLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val detail: String,
    val isSuccess: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

data class DeviceContact(
    val id: String,
    val name: String,
    val phoneNumber: String
)

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 0f,
    val isOnline: Boolean = true,
    val connectionType: String = "Unknown",
    val deviceModel: String = "",
    val androidVersion: String = "",
    val availableRamMb: Long = 0L,
    val totalRamMb: Long = 0L,
    val freeStorageGb: Float = 0f,
    val totalStorageGb: Float = 0f,
    val mediaVolumePercent: Int = 50,
    val ringVolumePercent: Int = 50,
    val alarmVolumePercent: Int = 70,
    val torchOn: Boolean = false,
    val torchAvailable: Boolean = true
)

data class JarvisSettings(
    val voiceLanguageCode: String = VoiceLanguage.BENGALI_BD.code,
    val replyLanguageCode: String = "auto",
    val speechRate: Float = 0.98f,
    val speechPitch: Float = 1.0f,
    val autoSpeakReplies: Boolean = true,
    val showFloatingHud: Boolean = true
) {
    val voiceLanguage: VoiceLanguage
        get() = VoiceLanguage.fromCode(voiceLanguageCode)

    val effectiveReplyLanguage: VoiceLanguage
        get() = if (replyLanguageCode == "auto") voiceLanguage else VoiceLanguage.fromCode(replyLanguageCode)
}

sealed interface ToolResultState {
    data object Idle : ToolResultState
    data object Loading : ToolResultState
    data class Streaming(val text: String) : ToolResultState
    data class Success(val text: String) : ToolResultState
    data class Error(val message: String) : ToolResultState
}
