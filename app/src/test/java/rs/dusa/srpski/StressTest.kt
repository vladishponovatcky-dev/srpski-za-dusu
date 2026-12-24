package rs.dusa.srpski

import org.junit.Assert.assertEquals
import org.junit.Test
import rs.dusa.srpski.data.StressDictionary
import rs.dusa.srpski.data.Translit

/** Ударения в ответах модели: метка встаёт на слог, а не на согласную. */
class StressTest {
    private fun check(expected: String, fromModel: String) = assertEquals(expected, Translit.normalizeStress(fromModel))

    @Test fun markGoesToTheVowel() {
        check("Gde mo'gu da ku'pim ka'rtu za a'utobus?", "Gde mo'gu da ku'pim kar'tu za a'utobus?")
        check("ka'rtu", "kaŕtu")
        check("Mo'že", "Móže")
    }

    @Test fun syllabicRKeepsItsMark() {
        check("Sr'bija", "Sr'bija")
        check("br'zo", "br'zo")
        check("sr'pski", "sr'pski")
    }

    @Test fun wrongMarksAreDropped() {
        check("grad", "gra'd")
        check("kupim", "kupim'")
        check("Be'ograd", "Be'ograd'")
        check("po'sao", "po'sa'o")
    }

    @Test fun courseStressWins() = assertEquals("ka'fa" to true, StressDictionary(listOf("je'dna ka'fa")).merge("kafa'"))
}
