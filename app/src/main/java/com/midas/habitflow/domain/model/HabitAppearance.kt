package com.midas.habitflow.domain.model

object HabitAppearance {
    val COLOR_KEYS: List<String> = listOf(
        "forest", "sky", "amber", "coral", "violet", "rose", "teal", "indigo",
    )

    val ICON_KEYS: List<String> = listOf(
        "sparkle", "water", "walk", "book", "stretch", "journal",
        "no_phone", "sun", "heart", "bolt", "leaf", "bed",
    )

    private data class Preset(val keywords: List<String>, val iconKey: String, val colorKey: String)

    private val PRESETS = listOf(
        Preset(listOf("water", "hydrate"), "water", "sky"),
        Preset(listOf("walk", "step"), "walk", "forest"),
        Preset(listOf("read", "book"), "book", "amber"),
        Preset(listOf("stretch", "yoga"), "stretch", "violet"),
        Preset(listOf("journal", "write"), "journal", "rose"),
        Preset(listOf("doomscroll", "screen", "phone"), "no_phone", "coral"),
        Preset(listOf("skincare", "skin"), "sparkle", "rose"),
        Preset(listOf("bed", "sleep"), "bed", "indigo"),
        Preset(listOf("run", "cardio", "gym", "workout"), "bolt", "coral"),
        Preset(listOf("meditat", "breathe", "mindful", "gratitude"), "leaf", "teal"),
        Preset(listOf("sun", "morning", "wake", "outside"), "sun", "amber"),
    )

    fun suggestIconKey(name: String): String {
        val normalized = name.trim().lowercase()
        PRESETS.firstOrNull { preset -> preset.keywords.any { normalized.contains(it) } }
            ?.let { return it.iconKey }
        return ICON_KEYS[(normalized.hashCode() and Int.MAX_VALUE) % ICON_KEYS.size]
    }

    fun suggestColorKey(name: String): String {
        val normalized = name.trim().lowercase()
        PRESETS.firstOrNull { preset -> preset.keywords.any { normalized.contains(it) } }
            ?.let { return it.colorKey }
        return COLOR_KEYS[(normalized.hashCode() and Int.MAX_VALUE) % COLOR_KEYS.size]
    }

    fun isValidIconKey(key: String?): Boolean = key != null && key in ICON_KEYS

    fun isValidColorKey(key: String?): Boolean = key != null && key in COLOR_KEYS

    fun resolveIconKey(requested: String?, name: String): String =
        if (isValidIconKey(requested)) requested!! else suggestIconKey(name)

    fun resolveColorKey(requested: String?, name: String): String =
        if (isValidColorKey(requested)) requested!! else suggestColorKey(name)
}
