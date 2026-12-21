package io.github.escuderovictor.inrtracker.food

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Frases reales dictadas por el usuario en el móvil: todo debe entenderse, sin palabras sueltas. */
class RealDictationTest {

    @Test
    fun breakfast() {
        val r = FoodParser.parse(
            "por la mañana me he tomado un café con leche y una cucharada de miel y dos huevos " +
                "con dos rebanadas de pan bimbo y un vaso de leche"
        )
        assertEquals(
            listOf("Café con leche", "Miel", "Huevo", "Pan de molde", "Leche"),
            r.items.map { it.food.name }
        )
        assertEquals(120.0, r.items.first { it.food.name == "Huevo" }.grams, 0.01)       // 2 huevos
        assertEquals(60.0, r.items.first { it.food.name == "Pan de molde" }.grams, 0.01) // 2 rebanadas
        assertEquals(200.0, r.items.first { it.food.name == "Leche" }.grams, 0.01)       // 1 vaso
        assertTrue("no reconocido: ${r.unknown}", r.unknown.isEmpty())
    }

    @Test
    fun stuffedAubergine() {
        val r = FoodParser.parse("he comido media berenjena rellena con un poco de arroz")
        assertEquals(listOf("Berenjena rellena", "Arroz"), r.items.map { it.food.name })
        assertEquals(0.5, r.items[0].grams / r.items[0].food.unit!!, 0.01)   // media berenjena
        assertTrue("no reconocido: ${r.unknown}", r.unknown.isEmpty())
    }
}
