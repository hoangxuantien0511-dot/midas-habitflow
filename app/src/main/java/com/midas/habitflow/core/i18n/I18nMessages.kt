package com.midas.habitflow.core.i18n

/** Non-composable lookup for semantics/lambda scopes. */
fun AppStrings.t(key: String, vararg args: Any?): String =
    if (args.isEmpty()) lookup(key) else format(key, args.toList())

private val BonusSlotRegex = Regex("^Bonus slot unlocked — (.+) added!$")
private val PickLimitRegex = Regex("^You can pick up to (\\d+) habits for now\\.$")

/**
 * ViewModels keep emitting English messages so unit tests stay locale-independent; the UI maps the
 * few dynamic ones to templates and looks up static ones directly.
 */
fun AppStrings.localizedMessage(message: String): String {
    BonusSlotRegex.find(message)?.let { match ->
        return format("Bonus slot unlocked — {0} added!", listOf(lookup(match.groupValues[1])))
    }
    PickLimitRegex.find(message)?.let { match ->
        return format("You can pick up to {0} habits for now.", listOf(match.groupValues[1]))
    }
    return lookup(message)
}
