package com.midas.habitflow.core.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Runtime string table loaded from `assets/i18n/<code>.json`. English is the key language, so a
 * missing key or a missing table simply falls back to the English source string.
 */
@Immutable
class AppStrings(val languageCode: String, private val values: Map<String, String>) {
    val locale: Locale = Locale.forLanguageTag(languageCode)
    val isRtl: Boolean get() = languageCode == "ar"

    fun lookup(key: String): String = values[key] ?: key

    fun format(key: String, args: List<Any?>): String {
        var result = lookup(key)
        args.forEachIndexed { index, arg ->
            result = result.replace("{${index}}", arg?.toString() ?: "")
        }
        return result
    }

    companion object {
        fun load(context: Context, languageCode: String): AppStrings {
            if (languageCode == AppLanguage.DEFAULT_CODE) {
                return AppStrings(languageCode, emptyMap())
            }
            val values = runCatching {
                val json = context.assets.open("i18n/$languageCode.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                val root = org.json.JSONObject(json)
                buildMap {
                    val keys = root.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, root.getString(key))
                    }
                }
            }.getOrDefault(emptyMap())
            return AppStrings(languageCode, values)
        }
    }
}

val LocalStrings = staticCompositionLocalOf { AppStrings(AppLanguage.DEFAULT_CODE, emptyMap()) }

fun tr(strings: AppStrings, key: String, vararg args: Any?): String =
    if (args.isEmpty()) strings.lookup(key) else strings.format(key, args.toList())

@Composable
fun tr(key: String, vararg args: Any?): String = tr(LocalStrings.current, key, *args)

@Composable
fun rememberDateFormatter(pattern: String): DateTimeFormatter {
    val locale = LocalStrings.current.locale
    return remember(locale, pattern) { DateTimeFormatter.ofPattern(pattern, locale) }
}

@Composable
fun ProvideAppLanguage(storedCode: String?, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val deviceLocale = remember(configuration) { configuration.locales[0] }
    val effectiveCode = remember(storedCode, deviceLocale) {
        AppLanguage.resolve(storedCode, deviceLocale)
    }
    val strings = remember(context, effectiveCode) {
        AppStrings.load(context.applicationContext, effectiveCode)
    }
    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLayoutDirection provides if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        content()
    }
}
