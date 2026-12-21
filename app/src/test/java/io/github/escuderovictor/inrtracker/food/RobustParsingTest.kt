package io.github.escuderovictor.inrtracker.food

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Errores típicos del dictado por voz que el analizador debe tolerar. */
class RobustParsingTest {

    private fun names(s: String, aliases: Map<String, Food> = emptyMap()) =
        FoodParser.parse(s, aliases).items.map { it.food.name }

    @Test
    fun soundsAlike_bv_llY_cz_h() {
        assertEquals(listOf("Acelgas"), names("aselgas"))
        assertEquals(listOf("Calabacín"), names("calavacin"))
        assertEquals(listOf("Cebolleta"), names("ceboyeta"))
        assertEquals(listOf("Zanahoria"), names("sanaoria"))
        assertEquals(listOf("Alcachofa"), names("alcachofas"))
    }

    @Test
    fun smallTranscriptionErrors() {
        assertEquals(listOf("Brócoli"), names("brocolis"))
        assertEquals(listOf("Espinacas"), names("espinacs"))
        assertEquals(listOf("Lentejas"), names("lentajas"))
        // Lo oído se conserva para enseñarlo en pantalla
        assertEquals("espinacs", FoodParser.parse("espinacs").items[0].heard)
    }

    @Test
    fun wordsSplitByDictation() {
        assertEquals(listOf("Acelgas"), names("200 gramos de a celgas"))
        assertEquals(200.0, FoodParser.parse("200 gramos de a celgas").items[0].grams, 0.01)
    }

    @Test
    fun adjectiveAfterFoodIsNotADish() {
        assertEquals(listOf("Garbanzos"), names("garbanzos cocidos"))
        assertEquals(listOf("Pollo"), names("pechuga empanada"))
        assertEquals(listOf("Cocido"), names("un plato de cocido"))
    }

    @Test
    fun shortCommonWordsAreNotGuessed() {
        // Palabras cortas o de relleno nunca se "adivinan" como alimentos
        assertTrue(names("he tomado para comer").isEmpty())
        assertTrue(names("perros").isEmpty())
    }

    @Test
    fun learnedAliasesWin() {
        val acelgas = FoodTable.byName("Acelgas")
        assertNotNull(acelgas)
        val r = FoodParser.parse("un plato de asegas raras", mapOf("asegas raras" to acelgas!!))
        assertEquals(listOf("Acelgas"), r.items.map { it.food.name })
        assertEquals(200.0, r.items[0].grams, 0.01)
        assertTrue(r.unknown.isEmpty())
    }

    @Test
    fun bestOfSeveralTranscriptions() {
        val candidates = listOf("un plato de lenguas con chorizo", "un plato de lentejas con chorizo")
        val best = candidates.maxBy { FoodParser.parse(it).score }
        assertEquals("un plato de lentejas con chorizo", best)
    }

    @Test
    fun searchForManualPicker() {
        assertEquals("Espinacas", FoodParser.search("espin").first().name)
        assertTrue(FoodParser.search("brocoli").any { it.name == "Brócoli" })
    }
}
