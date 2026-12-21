package io.github.escuderovictor.inrtracker.food

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comidas habituales que antes no se reconocían: cada frase debe entenderse entera. */
class MoreFoodsTest {

    private fun check(text: String, vararg expected: String) {
        val r = FoodParser.parse(text)
        assertEquals("«$text»", expected.toList(), r.items.map { it.food.name })
        assertTrue("«$text» no reconocido: ${r.unknown}", r.unknown.isEmpty())
    }

    @Test
    fun meals() {
        check("he comido macarrones con tomate y un filete de pollo", "Pasta", "Tomate", "Pollo")
        check("de cena huevos revueltos con champiñones y una tostada", "Huevo", "Champiñones / setas", "Pan")
        check("un plato de garbanzos con espinacas", "Espinacas con garbanzos")
        check("caldo gallego y un poco de pan", "Caldo gallego", "Pan")
        check("pechuga de pavo con canónigos y tomate cherry", "Pavo", "Canónigos", "Tomate")
        check("salmón a la plancha con espárragos trigueros", "Salmón", "Espárragos verdes")
        check("una ensalada de canónigos con nueces y queso de cabra", "Canónigos", "Nueces", "Queso")
        check("un bocadillo de jamón serrano y un zumo de naranja", "Pan", "Jamón", "Zumo")
        check("arroz tres delicias y rollitos de primavera", "Paella", "Wok / salteado oriental")
        check("cordero asado con patatas panaderas", "Cordero", "Patata")
        check("un kebab y una lata de coca cola", "Kebab", "Refresco")
        check("sushi y edamame", "Sushi", "Soja / edamame")
        check("crema de calabaza y merluza en salsa verde", "Crema de calabaza / calabacín", "Salsa verde")
        check("pasta al pesto con parmesano", "Pesto", "Queso")
        check("boniato al horno y tofu", "Boniato", "Tofu / seitán")
        check("lentejas con chorizo y una mandarina", "Lentejas", "Embutido", "Mandarina")
        check("un yogur griego con granola y frutos rojos", "Yogur", "Cereales", "Frutos rojos")
        check("tortitas de arroz con crema de cacahuete", "Tortitas de arroz / maíz", "Cacahuetes")
        check("un pincho de tortilla y una caña", "Tortilla de patatas", "Cerveza")
    }

    @Test
    fun breakfastAndDrinks() {
        check("un descafeinado con leche y dos galletas maría", "Café con leche", "Galletas")
        check("leche de avena con muesli", "Bebida vegetal", "Cereales")
        check("un batido verde de espinacas", "Batido verde", "Espinacas")
        check("un tercio y una cerveza sin alcohol", "Cerveza", "Cerveza sin alcohol")
        check("un mojito y un pacharán", "Cubata / destilado", "Chupito / licor")
    }

    @Test
    fun diminutives() {
        check("unas lentejitas con su chorizito", "Lentejas", "Embutido")
        check("una cervecita y unas aceitunitas", "Cerveza", "Aceitunas")
        check("un cafecito y un quesito", "Café", "Queso")
        check("unos tomatitos y una copita de vino", "Tomate", "Vino")
        check("una lechuguita con pollito", "Lechuga", "Pollo")
    }

    @Test
    fun drinksUseDrinkSizes() {
        assertEquals(330.0, FoodParser.parse("una lata de coca cola").items.single().grams, 0.01)
        assertEquals(80.0, FoodParser.parse("una lata de atún").items.single().grams, 0.01)
        val wine = FoodParser.parse("una botella de vino").items.single()
        assertEquals(750.0, wine.grams, 0.01)
        assertEquals(Influence.HIGH, wine.influence)
    }

    @Test
    fun leafyAdditionsAreFlagged() {
        listOf("canónigos", "endivias", "radicchio", "caldo gallego", "chimichurri", "pesto", "batido verde")
            .forEach { assertTrue(it, FoodParser.parse(it).items.single().food.influence != Influence.LOW) }
    }

    @Test
    fun noSynonymRepeatedAcrossFoods() {
        val owners = FoodTable.foods.flatMap { f -> f.synonyms.map { FoodParser.normalize(it) to f.name } }
            .groupBy({ it.first }, { it.second }).filterValues { it.toSet().size > 1 }
        assertTrue("sinónimos repetidos: $owners", owners.isEmpty())
    }
}
