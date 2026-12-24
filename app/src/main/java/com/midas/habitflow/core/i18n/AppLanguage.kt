package com.midas.habitflow.core.i18n

import java.util.Locale

enum class AppLanguage(val code: String, val englishName: String, val nativeName: String) {
    SYSTEM("", "Default language", "Device language"),
    ENGLISH("en", "English", "English"),
    SPANISH("es", "Spanish", "Español"),
    GERMAN("de", "German", "Deutsch"),
    PORTUGUESE("pt", "Portuguese", "Português"),
    HINDI("hi", "Hindi", "हिन्दी"),
    VIETNAMESE("vi", "Vietnamese", "Tiếng Việt"),
    ARABIC("ar", "Arabic", "العربية"),
    FRENCH("fr", "French", "Français"),
    INDONESIAN("id", "Indonesian", "Bahasa Indonesia"),
    FILIPINO("fil", "Filipino", "Filipino"),
    THAI("th", "Thai", "ไทย"),
    CHINESE("zh", "Chinese", "中文"),
    JAPANESE("ja", "Japanese", "日本語"),
    KOREAN("ko", "Korean", "한국어"),
    ITALIAN("it", "Italian", "Italiano"),
    DUTCH("nl", "Dutch", "Nederlands"),
    TURKISH("tr", "Turkish", "Türkçe"),
    ;

    companion object {
        const val DEFAULT_CODE = "en"

        fun fromCode(code: String?): AppLanguage? = entries.firstOrNull { it.code == code }

        fun resolve(storedCode: String?, deviceLocale: Locale): String {
            if (storedCode == null) return DEFAULT_CODE
            if (storedCode.isNotEmpty()) return storedCode
            val language = deviceLocale.language.lowercase(Locale.ROOT)
            // Android reports legacy "in" for Indonesian on some API levels.
            val normalized = if (language == "in") "id" else language
            return if (fromCode(normalized) != null && normalized != SYSTEM.code) normalized else DEFAULT_CODE
        }
    }
}
