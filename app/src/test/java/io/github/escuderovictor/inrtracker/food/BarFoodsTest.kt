package io.github.escuderovictor.inrtracker.food

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Carta de bar y cocina típica española: cada frase debe entenderse entera. */
class BarFoodsTest {

    private fun check(text: String, vararg expected: String) {
        val r = FoodParser.parse(text)
        assertEquals("«$text»", expected.toList(), r.items.map { it.food.name })
        assertTrue("«$text» no reconocido: ${r.unknown}", r.unknown.isEmpty())
    }

    @Test
    fun tapas() {
        check("una ración de calamares a la romana y unas bravas", "Gambas / marisco", "Patatas fritas")
        check("media de pescaíto frito y una de boquerones en vinagre", "Pescado blanco", "Pescado azul")
        check("pulpo a la gallega y pimientos del padrón", "Gambas / marisco", "Pimiento")
        check("unas gildas y unas aceitunas", "Aceitunas", "Aceitunas")
        check("croquetas de jamón y ensaladilla", "Croquetas", "Ensaladilla rusa")
        check("un pincho moruno y una tapa de oreja a la plancha", "Cerdo", "Casquería")
        check("chopitos, zamburiñas y navajas a la plancha", "Gambas / marisco", "Gambas / marisco", "Gambas / marisco")
        check("una tabla de ibéricos y queso manchego", "Embutido", "Queso")
        check("unos torreznos y unas mollejas", "Cerdo", "Casquería")
        check("huevos rotos con jamón", "Huevos rotos", "Jamón")
        check("un serranito y una caña", "Bocadillo de carne", "Cerveza")
        check("un bocata de calamares", "Gambas / marisco")
        check("tortillitas de camarones y cazón en adobo", "Gambas / marisco", "Pescado blanco")
        check("un plato combinado y un tinto de verano", "Plato combinado", "Vermut / tinto de verano")
    }

    @Test
    fun cookingWithAlcoholIsNotDrinking() {
        check("chorizo a la sidra", "Embutido")
        check("carrilleras al vino tinto con puré", "Ternera", "Crema / puré de verduras")
        check("solomillo al whisky", "Ternera")
        check("dorada a la sal", "Pescado blanco")
        check("pollo a la cerveza", "Pollo")
        check("riñones al jerez", "Casquería")
        // Pero sí cuenta cuando se bebe
        check("pollo asado y una copa de vino", "Pollo", "Vino")
        check("pollo con una cerveza", "Pollo", "Cerveza")
    }

    @Test
    fun regionalDishes() {
        check("fabada asturiana", "Alubias")
        check("lacón con grelos", "Lacón con grelos")
        check("caldo gallego y empanada gallega", "Caldo gallego", "Empanada")
        check("cocido madrileño con su pringá", "Cocido", "Cocido")
        check("migas extremeñas con uvas", "Migas", "Uvas")
        check("gazpacho manchego", "Migas")
        check("papas arrugadas con mojo picón", "Patata", "Mojo rojo")
        check("calçots con salsa romesco", "Calçots", "Tomate frito / ketchup")
        check("pa amb tomàquet con fuet", "Pan", "Embutido")
        check("marmitako y pimientos del piquillo", "Guiso de pescado", "Pimiento")
        check("menestra de verduras y cogollos de tudela", "Menestra de verduras", "Lechuga")
        check("pisto manchego con huevo frito", "Pisto", "Huevo")
        check("arroz a banda con alioli", "Paella", "Mayonesa")
        check("rabo de toro y flamenquín", "Rabo de toro", "Rebozados (escalope, san jacobo…)")
        check("salmorejo cordobés y ajoblanco", "Salmorejo", "Ajoblanco")
        check("callos a la madrileña y gallinejas", "Casquería", "Casquería")
        check("cochinillo asado y lechazo", "Cerdo", "Cordero")
        check("patatas a la riojana", "Patata")
        check("kokotxas al pil pil", "Pescado blanco")
        check("perdiz escabechada", "Caza (perdiz, codorniz…)")
    }

    @Test
    fun dessertsAndDrinks() {
        check("tarta de santiago y un café cortado", "Bollería", "Café con leche")
        check("filloas y una queimada", "Bollería", "Chupito / licor")
        check("tocino de cielo", "Bollería")
        check("tarta de whisky", "Bollería")
        check("un zurito y un chato", "Cerveza", "Vino")
        check("un txakoli y una gilda", "Vino", "Aceitunas")
        check("un ron con cola y un chupito de hierbas", "Cubata / destilado", "Chupito / licor")
        check("un sol y sombra y un barraquito", "Chupito / licor", "Café con leche")
        check("una mahou y una de cruzcampo", "Cerveza", "Cerveza")
        check("un poleo menta y un bitter kas", "Agua / infusión", "Refresco")
    }

    @Test
    fun everySynonymTargetExists() {
        val names = FoodTable.foods.map { it.name }.toSet()
        (MoreFoods.synonyms.keys + BarFoods.synonyms.keys).forEach { assertTrue("no existe: $it", it in names) }
        assertTrue(FoodTable.foods.all { it.synonyms.isNotEmpty() })
    }
}
