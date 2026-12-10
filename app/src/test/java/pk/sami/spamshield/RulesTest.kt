package pk.sami.spamshield

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {

    private fun settings(
        block: List<String> = emptyList(),
        allow: List<String> = emptyList(),
        shortCodes: Boolean = true,
        shortMax: Int = 6,
        strict: Boolean = false,
    ) = RuleSettings(block, allow, shortCodes, shortMax, strict)

    @Test fun normalizesPakistaniFormats() {
        assertEquals("3001234567", Numbers.normalize("03001234567"))
        assertEquals("3001234567", Numbers.normalize("+923001234567"))
        assertEquals("3001234567", Numbers.normalize("00923001234567"))
        assertEquals("3001234567", Numbers.normalize("0300-1234567"))
        assertEquals("516017949", Numbers.normalize("(051) 6017949"))
        assertEquals("4444", Numbers.normalize("4444"))
        assertEquals("3001234567", Numbers.normalize("923001234567"))
        assertEquals("3001234567", Numbers.normalize("+92 03001234567"))
        assertEquals("516017949", Numbers.normalize("0516017949"))
        assertEquals("516017949", Numbers.normalize("+92516017949"))
        assertEquals("516017949", Numbers.normalize("+92 0516017949"))
    }

    @Test fun seriesPrefixesMatchAcrossFormats() {
        assertTrue(Numbers.matches("0300123*", "3001234567"))
        assertTrue(Numbers.matches("+92300123*", "3001234567"))
        assertTrue(Numbers.matches("92300123*", "3001234567"))
        assertTrue(Numbers.matches("0092300123*", "3001234567"))
        assertTrue(Numbers.matches("+92 0300123*", "3001234567"))
        assertTrue(Numbers.matches("+92 03001234567", "3001234567"))
        assertTrue(Numbers.matches("051601*", "516017949"))
        assertFalse(Numbers.matches("0300124*", "3001234567"))
    }

    @Test fun validatesEntries() {
        assertTrue(Numbers.isValidEntry("03001234567"))
        assertTrue(Numbers.isValidEntry("0300123*"))
        assertTrue(Numbers.isValidEntry("4444"))
        assertFalse(Numbers.isValidEntry("03*"))        // too broad
        assertFalse(Numbers.isValidEntry("03*00"))      // * not at end
        assertFalse(Numbers.isValidEntry("abc"))
        assertFalse(Numbers.isValidEntry(""))
    }

    @Test fun blocksShortCodesButNotLandlines() {
        assertTrue(Rules.decide(settings(), "4444").block)
        assertFalse(Rules.decide(settings(), "0516017949").block)          // 9 digits after normalising
        assertFalse(Rules.decide(settings(shortMax = 9), "0516017949").block) // cap holds even if stored higher
        assertFalse(Rules.decide(settings(), "111222333").block)           // UAN numbers
    }

    @Test fun emergencyNumbersNeverBlocked() {
        for (n in listOf("911", "15", "16", "115", "1122", "130", "1915")) {
            assertFalse(n, Rules.decide(settings(block = listOf(n), strict = true), n).block)
        }
        assertTrue(Rules.decide(settings(), "4444").block)
    }

    @Test fun shortCodesOffMeansNoLengthBlocking() {
        assertFalse(Rules.decide(settings(shortCodes = false), "4444").block)
    }

    @Test fun allowListBeatsEverything() {
        val s = settings(block = listOf("4444"), allow = listOf("4444"), strict = true)
        assertFalse(Rules.decide(s, "4444").block)
    }

    @Test fun blockListAndStrictMode() {
        assertTrue(Rules.decide(settings(block = listOf("0516017949")), "+92516017949").block)
        assertFalse(Rules.decide(settings(), "03001234567").block)
        assertTrue(Rules.decide(settings(strict = true), "03001234567").block)
    }

    @Test fun failsOpenWithoutNumber() {
        assertFalse(Rules.decide(settings(strict = true), null).block)
        assertFalse(Rules.decide(settings(strict = true), "").block)
    }
}
