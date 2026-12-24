package com.midas.habitflow.core.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppLanguageTest {

    @Test
    fun resolve_returns_english_before_a_language_is_chosen() {
        assertEquals("en", AppLanguage.resolve(null, Locale.US))
        assertEquals("en", AppLanguage.resolve(null, Locale("vi")))
    }

    @Test
    fun resolve_follows_device_language_when_stored_code_is_empty() {
        assertEquals("vi", AppLanguage.resolve("", Locale("vi", "VN")))
        assertEquals("es", AppLanguage.resolve("", Locale("es", "MX")))
        assertEquals("id", AppLanguage.resolve("", Locale("in", "ID")))
    }

    @Test
    fun resolve_falls_back_to_english_for_unsupported_device_language() {
        assertEquals("en", AppLanguage.resolve("", Locale("ru", "RU")))
    }

    @Test
    fun resolve_keeps_explicit_choice_over_device_language() {
        assertEquals("ja", AppLanguage.resolve("ja", Locale.US))
        assertEquals("en", AppLanguage.resolve("", Locale.US))
    }

    @Test
    fun every_non_default_language_has_a_code_and_a_language_entry() {
        val codes = AppLanguage.entries.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
        assertEquals(AppLanguage.CHINESE, AppLanguage.fromCode("zh"))
    }

    @Test
    fun strings_lookup_falls_back_to_key_and_format_replaces_placeholders() {
        val strings = AppStrings("vi", mapOf("Hello {0}" to "Xin chào {0}", "Today" to "Hôm nay"))

        assertEquals("Hôm nay", strings.lookup("Today"))
        assertEquals("Missing key", strings.lookup("Missing key"))
        assertEquals("Xin chào Minh", strings.format("Hello {0}", listOf("Minh")))
        assertEquals("vi", strings.locale.language)
        assertFalse(strings.isRtl)
        assertTrue(AppStrings("ar", emptyMap()).isRtl)
        assertNull(AppLanguage.fromCode("xx"))
    }
}
