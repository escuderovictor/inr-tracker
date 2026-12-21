package io.github.escuderovictor.inrtracker.food

import org.junit.Assert.assertEquals
import org.junit.Test

class InfluenceTest {

    private fun food(name: String) = FoodTable.byName(name)!!
    private fun parse(s: String) = FoodParser.parse(s)

    @Test
    fun vitaminKThresholds() {
        assertEquals(Influence.LOW, Influence.fromVitK(9.9))
        assertEquals(Influence.MEDIUM, Influence.fromVitK(10.0))
        assertEquals(Influence.MEDIUM, Influence.fromVitK(100.0))
        assertEquals(Influence.HIGH, Influence.fromVitK(100.1))
    }

    @Test
    fun typicalFoods() {
        listOf("Espinacas", "Acelgas", "Brócoli", "Perejil", "Lechuga", "Coles de Bruselas", "Grelos / nabizas").forEach {
            assertEquals(it, Influence.HIGH, food(it).influence)
        }
        listOf("Kiwi", "Aguacate", "Judías verdes", "Aceite de oliva", "Pomelo", "Arándano rojo", "Vino").forEach {
            assertEquals(it, Influence.MEDIUM, food(it).influence)
        }
        listOf("Manzana", "Arroz", "Pollo", "Leche", "Lentejas", "Patata").forEach {
            assertEquals(it, Influence.LOW, food(it).influence)
        }
    }

    @Test
    fun alcoholDependsOnHowMuch() {
        assertEquals(Influence.MEDIUM, parse("una copa de vino").influence)
        assertEquals(Influence.MEDIUM, parse("dos cervezas").influence)
        assertEquals(Influence.HIGH, parse("tres copas de vino").influence)
        assertEquals(Influence.HIGH, parse("dos cubatas").influence)          // 2 × 2 UBE
        assertEquals(3.0, parse("tres copas de vino").items.single().ube, 0.01)
    }

    @Test
    fun bareCopasIsAlcohol() {
        val r = parse("me he tomado tres copas")
        assertEquals(listOf("Bebida alcohólica"), r.items.map { it.food.name })
        assertEquals(3.0, r.items.single().ube, 0.01)
        assertEquals(Influence.HIGH, r.influence)
    }

    @Test
    fun alcoholAddsUpAcrossDrinks() {
        // 1 cerveza + 1 copa de vino + 1 chupito = 3 UBE → alta en el conjunto
        val r = parse("una cerveza una copa de vino y un chupito")
        assertEquals(3, r.items.size)
        assertEquals(Influence.HIGH, r.influence)
    }

    @Test
    fun mealInfluenceIsTheHighest() {
        assertEquals(Influence.HIGH, parse("arroz con espinacas").influence)
        assertEquals(Influence.LOW, parse("arroz con pollo").influence)
    }
}
