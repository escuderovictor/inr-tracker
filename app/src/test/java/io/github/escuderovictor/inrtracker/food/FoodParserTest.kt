package io.github.escuderovictor.inrtracker.food

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodParserTest {

    private fun parse(s: String) = FoodParser.parse(s)
    private fun ParseResult.names() = items.map { it.food.name }
    private fun ParseResult.grams(name: String) = items.first { it.food.name == name }.grams

    @Test
    fun dictationWithoutCommas_findsEveryFoodAndQuantity() {
        val r = parse("He comido 200 gramos de espinacas un plato de lentejas y dos cucharadas de aceite de oliva")
        assertEquals(listOf("Espinacas", "Lentejas", "Aceite de oliva"), r.names())
        assertEquals(200.0, r.grams("Espinacas"), 0.01)
        assertEquals(250.0, r.grams("Lentejas"), 0.01)
        assertEquals(28.0, r.grams("Aceite de oliva"), 0.01)
        // 200 g espinacas (980 µg) + 250 g lentejas (4,25) + 28 g aceite (16,8)
        assertEquals(1001.05, r.totalVitaminK, 0.1)
        assertTrue(r.unknown.isEmpty())
    }

    @Test
    fun countsPiecesAndDefaultsToOneUnitOrPortion() {
        val r = parse("dos kiwis, una manzana y brócoli")
        assertEquals(150.0, r.grams("Kiwi"), 0.01)          // 2 × 75 g
        assertEquals(180.0, r.grams("Manzana"), 0.01)       // 1 unidad
        assertEquals(150.0, r.grams("Brócoli"), 0.01)       // sin cantidad → 1 ración
    }

    @Test
    fun longestNameWins() {
        assertEquals(listOf("Coles de Bruselas"), parse("coles de bruselas").names())
        assertEquals(listOf("Aceite de girasol"), parse("un poco de aceite de girasol").names())
        assertEquals(listOf("Pan integral"), parse("una tostada integral").names())
        assertEquals(listOf("Alubias"), parse("judías blancas").names())
        assertEquals(listOf("Judías verdes"), parse("judías verdes").names())
    }

    @Test
    fun accentsPluralsAndWordNumbers() {
        val r = parse("Doscientos gramos de ACELGAS y medio kilo de patatas")
        assertEquals(200.0, r.grams("Acelgas"), 0.01)
        assertEquals(500.0, r.grams("Patata"), 0.01)
    }

    @Test
    fun halfPortionsAndKiloAndAHalf() {
        assertEquals(125.0, parse("media ración de lentejas").grams("Lentejas"), 0.01)
        assertEquals(1500.0, parse("un kilo y medio de sandía").grams("Sandía"), 0.01)
        assertEquals(2.5, parse("un poco de perejil").grams("Perejil"), 0.01)   // media ración de 5 g
    }

    @Test
    fun quantityAfterTheFood() {
        assertEquals(150.0, parse("espinacas 150 gramos").grams("Espinacas"), 0.01)
    }

    @Test
    fun pluralUnits() {
        assertEquals(300.0, parse("dos filetes de pollo").grams("Pollo"), 0.01)
        assertEquals(500.0, parse("dos raciones de garbanzos").grams("Garbanzos"), 0.01)
    }

    @Test
    fun unknownWordsAreReported() {
        val r = parse("lentejas con tropezones")
        assertEquals(listOf("Lentejas"), r.names())
        assertEquals(listOf("tropezones"), r.unknown)
    }

    @Test
    fun nothingRecognised() {
        val r = parse("")
        assertTrue(r.items.isEmpty())
        assertTrue(r.unknown.isEmpty())
    }
}
