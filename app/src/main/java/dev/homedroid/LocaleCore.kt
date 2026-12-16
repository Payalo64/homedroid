package dev.homedroid

import java.util.Locale

/**
 * The language preference, kept free of Android so it can be unit tested.
 *
 * The app ships two catalogues: English (the source and fallback) and Ukrainian. "system"
 * follows the phone: a Ukrainian phone gets Ukrainian, every other phone gets English. The
 * other values pin the app language. [tag] returns the BCP-47 tag to apply, or null when the
 * phone's own locale should be used.
 */
object LocaleCore {
    const val SYSTEM = "system"
    const val ENGLISH = "en"
    const val UKRAINIAN = "uk"
    const val DEFAULT = ENGLISH

    /** Values stored in [Config.language], in the order the Settings sheet shows them. */
    val offered = listOf(SYSTEM, ENGLISH, UKRAINIAN)

    /** Maps stored or hand-typed values to one of [offered]; anything unknown follows the phone. */
    fun normalize(pref: String?): String {
        val value = pref?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when {
            value.isEmpty() || value == "system" || value == "auto" || value == "default" -> SYSTEM
            value == "en" || value.startsWith("en-") || value.startsWith("en_") || value == "english" -> ENGLISH
            value == "uk" || value.startsWith("uk-") || value.startsWith("uk_") ||
                // "ua" is the country code, but people type it for the language too.
                value == "ua" || value == "ukrainian" || value == "українська" -> UKRAINIAN
            // A language this build no longer ships (for example "ru" saved by an older version) follows the phone.
            else -> SYSTEM
        }
    }

    /** The language tag to apply over the phone's own locale, or null to follow the phone. */
    fun tag(pref: String?): String? = when (normalize(pref)) {
        ENGLISH -> "en"
        UKRAINIAN -> "uk"
        else -> null
    }

    /** True when [pref] pins a language, false when it follows the phone. */
    fun pinned(pref: String?): Boolean = normalize(pref) != SYSTEM

    /** Whether [tag] is a language this app ships a catalogue for. */
    fun supported(tag: String?): Boolean {
        val language = tag?.substringBefore('-')?.lowercase(Locale.ROOT) ?: return false
        return language == "en" || language == "uk"
    }

    /**
     * The catalogue Android will end up using for [pref] on a phone set to [system].
     * Used by settings and tests to explain what "System" means on this phone.
     */
    fun effective(pref: String?, system: Locale): String {
        val normalized = normalize(pref)
        if (normalized != SYSTEM) return normalized
        return if (system.language.equals("uk", ignoreCase = true)) UKRAINIAN else ENGLISH
    }

    /** A Locale for [tag], or null when following the phone. */
    fun locale(tag: String?): Locale? = tag?.let(Locale::forLanguageTag)
}
