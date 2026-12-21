package io.github.escuderovictor.inrtracker.food

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtraFoodsTest {
    private fun names(text: String) = FoodParser.parse(text).items.map { it.food.name }

    @Test
    fun supplementsWithInteractions() {
        // Antes la hierba de San Juan se confundía con un licor de hierbas
        assertEquals(listOf("Hierba de San Juan"), names("cápsulas de hierba de san juan"))
        assertEquals(Influence.HIGH, FoodTable.byName("Hierba de San Juan")!!.influence)
        assertEquals(listOf("Ginkgo"), names("ginkgo biloba"))
        assertEquals(listOf("Ginseng"), names("una pastilla de ginseng"))
        assertEquals(listOf("Glucosamina"), names("glucosamina"))
    }

    @Test
    fun looseFoods() {
        assertEquals(listOf("Té matcha"), names("un té matcha"))
        assertEquals(listOf("Castañas"), names("castañas asadas"))
        assertEquals(listOf("Ajo"), names("ajo negro"))
        assertEquals(listOf("Zanahoria"), names("zanahoria rallada"))
        assertTrue(FoodParser.parse("zanahoria rallada").unknown.isEmpty())
        assertEquals(listOf("Bollería"), names("roscón de reyes"))
        assertEquals(listOf("Vino"), names("una copa de oporto"))
    }

    @Test
    fun usdaVitaminKReview() {
        assertEquals(listOf("Clavo"), names("un clavo de olor"))
        assertEquals(Influence.HIGH, FoodTable.byName("Clavo")!!.influence)
        assertEquals(listOf("Salsas de ensalada (césar, ranch, mil islas)"), names("ensalada con salsa césar").drop(1))
        assertEquals(listOf("Margarina"), names("tostada con margarina").drop(1))
        assertEquals(listOf("Natto"), names("natto"))
        assertEquals(Influence.HIGH, FoodTable.byName("Natto")!!.influence)
        assertEquals(listOf("Pasta de espinacas"), names("un plato de pasta de espinacas"))
        assertEquals(listOf("Tomate concentrado"), names("una cucharada de pasta de tomate"))
        assertEquals(listOf("Batido nutricional (Ensure, Fortimel…)"), names("un ensure"))
        assertEquals(listOf("Salvia"), names("infusión de salvia").filter { it == "Salvia" })
        assertEquals(listOf("Hojas de amaranto / bledos"), names("bledos"))
        assertEquals(Influence.MEDIUM, FoodTable.byName("Hummus")!!.influence)
    }

    @Test
    fun everyExtraSynonymTargetExists() {
        ExtraFoods.synonyms.keys.forEach { name -> assertTrue(name, FoodTable.byName(name) != null) }
    }
}
