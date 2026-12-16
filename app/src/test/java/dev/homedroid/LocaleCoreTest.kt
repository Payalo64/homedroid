package dev.homedroid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LocaleCoreTest {
    @Test fun normalizesStoredAndTypedValues() {
        assertEquals(LocaleCore.SYSTEM, LocaleCore.normalize(null))
        assertEquals(LocaleCore.SYSTEM, LocaleCore.normalize(""))
        assertEquals(LocaleCore.SYSTEM, LocaleCore.normalize(" auto "))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.normalize("en"))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.normalize("en-GB"))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.normalize("EN_us"))
        assertEquals(LocaleCore.UKRAINIAN, LocaleCore.normalize("uk"))
        assertEquals(LocaleCore.UKRAINIAN, LocaleCore.normalize("uk-UA"))
        assertEquals(LocaleCore.UKRAINIAN, LocaleCore.normalize("uk_UA"))
        assertEquals(LocaleCore.UKRAINIAN, LocaleCore.normalize("ua"))
        assertEquals(LocaleCore.UKRAINIAN, LocaleCore.normalize(" Українська "))
        assertEquals(LocaleCore.SYSTEM, LocaleCore.normalize("arm"))
    }

    @Test fun languagesThisBuildNoLongerShipsFollowThePhone() {
        // An older version could have saved one of these; the app must not crash or pin a missing catalogue.
        for (old in listOf("pt-BR", "ar", "zh-TW", "es", "ru")) {
            assertEquals(old, LocaleCore.SYSTEM, LocaleCore.normalize(old))
            assertNull(old, LocaleCore.tag(old))
        }
    }

    @Test fun systemFollowsThePhone() {
        assertNull(LocaleCore.tag(LocaleCore.SYSTEM))
        assertFalse(LocaleCore.pinned(LocaleCore.SYSTEM))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.effective(LocaleCore.SYSTEM, Locale.ENGLISH))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.effective(LocaleCore.SYSTEM, Locale.GERMAN))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.effective(LocaleCore.SYSTEM, Locale.forLanguageTag("ru-RU")))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.effective(LocaleCore.SYSTEM, Locale.forLanguageTag("pt-BR")))
        assertEquals(LocaleCore.UKRAINIAN, LocaleCore.effective(LocaleCore.SYSTEM, Locale.forLanguageTag("uk-UA")))
        assertEquals(LocaleCore.UKRAINIAN, LocaleCore.effective(LocaleCore.SYSTEM, Locale.forLanguageTag("uk")))
    }

    @Test fun pinnedLanguagesWin() {
        assertEquals("en", LocaleCore.tag(LocaleCore.ENGLISH))
        assertTrue(LocaleCore.pinned(LocaleCore.ENGLISH))
        assertEquals(LocaleCore.ENGLISH, LocaleCore.effective(LocaleCore.ENGLISH, Locale.forLanguageTag("uk-UA")))
        assertEquals("uk", LocaleCore.tag(LocaleCore.UKRAINIAN))
        assertTrue(LocaleCore.pinned(LocaleCore.UKRAINIAN))
        assertEquals(LocaleCore.UKRAINIAN, LocaleCore.effective(LocaleCore.UKRAINIAN, Locale.ENGLISH))
        assertEquals("uk", LocaleCore.locale(LocaleCore.tag(LocaleCore.UKRAINIAN))!!.language)
        assertNull(LocaleCore.locale(null))
    }

    @Test fun onlyShippedCataloguesAreSupported() {
        assertTrue(LocaleCore.supported("en"))
        assertTrue(LocaleCore.supported("en-GB"))
        assertTrue(LocaleCore.supported("uk"))
        assertTrue(LocaleCore.supported("uk-UA"))
        for (tag in listOf("pt-BR", "ar", "zh-TW", "es-419", "ru", "fr")) assertFalse(tag, LocaleCore.supported(tag))
        assertFalse(LocaleCore.supported(null))
    }

    @Test fun offeredKeepsAStableOrder() {
        assertEquals(listOf(LocaleCore.SYSTEM, LocaleCore.ENGLISH, LocaleCore.UKRAINIAN), LocaleCore.offered)
    }

    @Test fun englishIsTheDefault() {
        assertEquals(LocaleCore.ENGLISH, LocaleCore.DEFAULT)
        assertEquals("en", LocaleCore.tag(LocaleCore.DEFAULT))
    }
}
