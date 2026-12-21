package io.github.escuderovictor.inrtracker.food

/**
 * Influencia ORIENTATIVA que un alimento o bebida puede tener en el INR.
 *
 * Es información general (como una tabla nutricional), no una predicción del INR de nadie
 * ni una recomendación de dosis.
 */
enum class Influence(val label: String) {
    LOW("baja"), MEDIUM("media"), HIGH("alta");

    companion object {
        /** Vitamina K por debajo de esto (µg/100 g): influencia baja. */
        const val VITK_LOW_MAX = 10.0
        /** Vitamina K por encima de esto (µg/100 g): influencia alta. */
        const val VITK_HIGH_MIN = 100.0
        /** A partir de estas unidades de bebida estándar (UBE) el alcohol se marca como influencia alta. */
        const val ALCOHOL_HIGH_UBE = 3.0

        /** Clasificación habitual de las guías de dieta con anticoagulantes según la vitamina K. */
        fun fromVitK(vitKPer100g: Double): Influence = when {
            vitKPer100g > VITK_HIGH_MIN -> HIGH
            vitKPer100g >= VITK_LOW_MAX -> MEDIUM
            else -> LOW
        }
    }
}

/** Por qué un alimento puede influir en el INR (se muestra siempre junto al nivel). */
enum class Factor(val label: String, val effect: String) {
    VITAMIN_K("vitamina K", "puede bajar el INR"),
    ALCOHOL("alcohol", "puede alterar el INR"),
    INTERACTION("interacción descrita", "puede alterar el INR")
}

/**
 * Alimento o bebida de la tabla local.
 *
 * @param vitK      µg de vitamina K1 por 100 g. Solo se usa internamente para clasificar la influencia.
 * @param portion   gramos de una ración / plato habitual.
 * @param unit      gramos de una unidad ("una manzana", "un huevo", "una copa de vino").
 * @param synonyms  formas de nombrarlo (en minúsculas y sin tildes). Se comparan palabra a palabra
 *                  admitiendo singular y plural, y gana siempre la forma más larga
 *                  ("coles de bruselas" antes que "col").
 * @param factor    por qué puede influir en el INR.
 * @param ube       en bebidas alcohólicas, unidades de bebida estándar por [unit] (caña/copa = 1, cubata = 2).
 */
data class Food(
    val name: String,
    val vitK: Double,
    val portion: Double,
    val unit: Double? = null,
    val synonyms: List<String>,
    /** true para platos compuestos: su vitamina K es una estimación a partir de sus ingredientes. */
    val estimated: Boolean = false,
    val factor: Factor = Factor.VITAMIN_K,
    val ube: Double = 0.0,
    /** Bebida: la lata o la botella son de bebida (330 ml / 750 ml), no de conserva. */
    val drink: Boolean = factor == Factor.ALCOHOL,
    /** Interacción importante y bien descrita (p. ej. hierba de San Juan): influencia alta. */
    val strong: Boolean = false
) {
    /** Influencia del alimento en sí (sin tener en cuenta la cantidad). */
    val influence: Influence
        get() = when (factor) {
            Factor.VITAMIN_K -> Influence.fromVitK(vitK)
            Factor.INTERACTION -> if (strong) Influence.HIGH else Influence.MEDIUM
            Factor.ALCOHOL -> Influence.MEDIUM
        }

    /** Unidades de bebida estándar en [grams] (0 si no es alcohol). */
    fun ubeIn(grams: Double): Double =
        if (factor == Factor.ALCOHOL && unit != null && unit > 0) grams / unit * ube else 0.0

    /** Influencia de una cantidad concreta: en el alcohol cuenta cuánto se bebe (3 UBE o más: alta). */
    fun influenceFor(grams: Double): Influence =
        if (factor == Factor.ALCOHOL && ubeIn(grams) >= Influence.ALCOHOL_HIGH_UBE - 1e-9) Influence.HIGH else influence

    /** ¿Merece la pena explicar el motivo? (en influencia baja por vitamina K no). */
    val relevant: Boolean get() = factor != Factor.VITAMIN_K || influence != Influence.LOW
}

/**
 * Tabla de alimentos habituales con su vitamina K.
 *
 * Valores APROXIMADOS por 100 g tomados de tablas de composición de referencia (USDA FoodData Central),
 * redondeados. Para verduras se usa el valor del alimento tal como se suele comer en España
 * (p. ej. acelgas y brócoli cocidos). Las raciones son orientativas.
 */
object FoodTable {

    /** Tabla completa: la base, con sus formas de nombrarlo ampliadas, más los alimentos añadidos. */
    val foods: List<Food> by lazy {
        (base + MoreFoods.foods + BarFoods.foods + ExtraFoods.foods).map { f ->
            val more = MoreFoods.synonyms[f.name].orEmpty() + BarFoods.synonyms[f.name].orEmpty() +
                ExtraFoods.synonyms[f.name].orEmpty()
            val drink = f.drink || f.name in MoreFoods.drinks
            if (more.isEmpty() && drink == f.drink) f else f.copy(synonyms = f.synonyms + more, drink = drink)
        }
    }

    private val base: List<Food> = listOf(
        // --- Verduras de hoja (las más ricas en vitamina K) ---
        Food("Espinacas", 490.0, 150.0, synonyms = listOf("espinaca")),
        Food("Acelgas", 330.0, 200.0, synonyms = listOf("acelga", "acelgas cocidas", "acelgas hervidas")),
        Food("Acelgas crudas", 830.0, 50.0, synonyms = listOf("acelgas crudas", "acelga cruda")),
        Food("Col rizada (kale)", 420.0, 100.0, synonyms = listOf("col rizada", "kale", "berza")),
        Food("Lechuga", 105.0, 60.0, unit = 300.0, synonyms = listOf("lechuga", "lechuga romana", "cogollo")),
        Food("Lechuga iceberg", 24.0, 60.0, synonyms = listOf("lechuga iceberg", "iceberg")),
        Food("Ensalada verde", 100.0, 100.0, synonyms = listOf("ensalada", "ensalada verde", "ensalada mixta")),
        Food("Rúcula", 110.0, 30.0, synonyms = listOf("rucula", "rucola")),
        Food("Berros", 250.0, 30.0, synonyms = listOf("berro")),
        Food("Escarola", 230.0, 60.0, synonyms = listOf("escarola")),
        Food("Perejil", 1640.0, 5.0, synonyms = listOf("perejil")),
        Food("Cilantro", 310.0, 5.0, synonyms = listOf("cilantro")),
        Food("Albahaca", 415.0, 3.0, synonyms = listOf("albahaca")),

        // --- Crucíferas ---
        Food("Coles de Bruselas", 140.0, 150.0, unit = 15.0, synonyms = listOf("coles de bruselas", "col de bruselas")),
        Food("Brócoli", 140.0, 150.0, synonyms = listOf("brocoli", "brecol", "broculi")),
        Food("Repollo / col", 110.0, 150.0, synonyms = listOf("repollo", "col")),
        Food("Lombarda", 38.0, 150.0, synonyms = listOf("lombarda", "col lombarda")),
        Food("Coliflor", 14.0, 150.0, synonyms = listOf("coliflor")),

        // --- Otras verduras y hortalizas ---
        Food("Judías verdes", 48.0, 150.0, synonyms = listOf("judia verde", "judia", "vaina", "habichuela")),
        Food("Guisantes", 25.0, 100.0, synonyms = listOf("guisante")),
        Food("Espárragos verdes", 50.0, 100.0, unit = 16.0, synonyms = listOf("esparrago", "esparrago verde", "esparrago triguero")),
        Food("Pepino", 16.0, 100.0, unit = 200.0, synonyms = listOf("pepino")),
        Food("Apio", 29.0, 50.0, synonyms = listOf("apio")),
        Food("Puerro", 47.0, 100.0, unit = 100.0, synonyms = listOf("puerro")),
        Food("Cebolleta", 207.0, 15.0, unit = 15.0, synonyms = listOf("cebolleta", "cebollino", "cebolla tierna")),
        Food("Cebolla", 0.4, 50.0, unit = 110.0, synonyms = listOf("cebolla")),
        Food("Calabacín", 4.3, 200.0, unit = 200.0, synonyms = listOf("calabacin")),
        Food("Berenjena", 3.5, 150.0, unit = 250.0, synonyms = listOf("berenjena")),
        Food("Tomate", 7.9, 120.0, unit = 120.0, synonyms = listOf("tomate")),
        Food("Pimiento", 7.0, 100.0, unit = 150.0, synonyms = listOf("pimiento")),
        Food("Zanahoria", 13.0, 80.0, unit = 70.0, synonyms = listOf("zanahoria")),
        Food("Patata", 2.0, 200.0, unit = 170.0, synonyms = listOf("patata", "papa")),
        Food("Calabaza", 1.1, 150.0, synonyms = listOf("calabaza")),
        Food("Alcachofa", 15.0, 120.0, unit = 120.0, synonyms = listOf("alcachofa")),
        Food("Champiñones / setas", 0.0, 100.0, synonyms = listOf("champinon", "seta")),
        Food("Maíz", 0.3, 100.0, synonyms = listOf("maiz")),
        Food("Aguacate", 21.0, 100.0, unit = 150.0, synonyms = listOf("aguacate")),
        Food("Aceitunas", 1.4, 30.0, unit = 4.0, synonyms = listOf("aceituna", "oliva")),

        // --- Fruta ---
        Food("Kiwi", 40.0, 75.0, unit = 75.0, synonyms = listOf("kiwi")),
        Food("Uvas", 14.6, 100.0, unit = 5.0, synonyms = listOf("uva")),
        Food("Arándanos", 19.3, 100.0, synonyms = listOf("arandano")),
        Food("Frambuesas", 7.8, 100.0, synonyms = listOf("frambuesa")),
        Food("Moras", 19.8, 100.0, synonyms = listOf("mora")),
        Food("Ciruelas", 6.4, 65.0, unit = 65.0, synonyms = listOf("ciruela")),
        Food("Ciruelas pasas", 59.5, 40.0, unit = 10.0, synonyms = listOf("ciruela pasa", "ciruela seca")),
        Food("Higos", 4.7, 50.0, unit = 50.0, synonyms = listOf("higo")),
        Food("Higos secos", 15.6, 40.0, unit = 20.0, synonyms = listOf("higo seco")),
        Food("Granada", 16.4, 100.0, unit = 280.0, synonyms = listOf("granada")),
        Food("Manzana", 2.2, 180.0, unit = 180.0, synonyms = listOf("manzana")),
        Food("Pera", 4.4, 180.0, unit = 180.0, synonyms = listOf("pera")),
        Food("Plátano", 0.5, 120.0, unit = 120.0, synonyms = listOf("platano", "banana")),
        Food("Naranja", 0.0, 150.0, unit = 150.0, synonyms = listOf("naranja")),
        Food("Mandarina", 0.0, 80.0, unit = 80.0, synonyms = listOf("mandarina")),
        Food("Fresas", 2.2, 150.0, unit = 12.0, synonyms = listOf("fresa", "freson")),
        Food("Melocotón", 2.6, 150.0, unit = 150.0, synonyms = listOf("melocoton")),
        Food("Melón", 2.5, 200.0, synonyms = listOf("melon")),
        Food("Sandía", 0.1, 300.0, synonyms = listOf("sandia")),
        Food("Piña", 0.7, 150.0, synonyms = listOf("pina")),
        Food("Mango", 4.2, 150.0, unit = 200.0, synonyms = listOf("mango")),
        Food("Cerezas", 2.1, 100.0, unit = 8.0, synonyms = listOf("cereza")),

        // --- Legumbres (cocidas) ---
        Food("Lentejas", 1.7, 250.0, synonyms = listOf("lenteja")),
        Food("Garbanzos", 4.0, 250.0, synonyms = listOf("garbanzo")),
        Food("Alubias", 5.0, 250.0, synonyms = listOf("alubia", "judia blanca", "judia pinta", "frijol", "fabada")),
        Food("Habas", 2.9, 150.0, synonyms = listOf("haba")),
        Food("Soja / edamame", 27.0, 100.0, synonyms = listOf("soja", "edamame")),

        // --- Cereales ---
        Food("Arroz", 0.0, 200.0, synonyms = listOf("arroz", "risotto")),
        Food("Quinoa / cuscús", 0.0, 150.0, synonyms = listOf("quinoa", "quinua", "cuscus")),
        Food("Pasta", 0.1, 200.0, synonyms = listOf("pasta", "macarron", "espagueti", "spaghetti", "fideo", "tallarin")),
        Food("Pan", 2.0, 60.0, unit = 60.0, synonyms = listOf("pan", "barra de pan", "bocadillo", "tostada")),
        Food("Pan integral", 7.8, 60.0, unit = 60.0, synonyms = listOf("pan integral", "tostada integral")),
        Food("Pan de molde", 2.0, 60.0, unit = 30.0, synonyms = listOf("pan de molde", "pan bimbo", "bimbo", "pan blanco de molde")),
        Food("Avena", 2.0, 40.0, synonyms = listOf("avena", "copos de avena")),
        Food("Cereales", 1.0, 40.0, synonyms = listOf("cereal")),

        // --- Proteínas ---
        Food("Huevo", 0.3, 60.0, unit = 60.0, synonyms = listOf("huevo", "tortilla francesa")),
        Food("Pollo", 2.0, 150.0, unit = 150.0, synonyms = listOf("pollo", "pechuga")),
        Food("Pavo", 1.0, 150.0, unit = 150.0, synonyms = listOf("pavo")),
        Food("Ternera", 1.5, 150.0, unit = 150.0, synonyms = listOf("ternera", "carne", "hamburguesa")),
        Food("Cerdo", 0.0, 150.0, unit = 150.0, synonyms = listOf("cerdo", "lomo", "chuleta")),
        Food("Jamón", 0.0, 50.0, synonyms = listOf("jamon")),
        Food("Pescado blanco", 0.1, 150.0, unit = 150.0, synonyms = listOf("pescado", "merluza", "bacalao", "lubina", "dorada", "lenguado", "rape", "gallo", "pescadilla")),
        Food("Salmón", 0.5, 150.0, unit = 150.0, synonyms = listOf("salmon", "trucha")),
        Food("Pescado azul", 0.5, 120.0, unit = 30.0, synonyms = listOf("sardina", "boqueron", "caballa", "jurel", "anchoa", "chicharro")),
        Food("Atún", 3.0, 80.0, unit = 80.0, synonyms = listOf("atun", "bonito")),
        Food("Gambas / marisco", 0.0, 100.0, synonyms = listOf("gamba", "langostino", "marisco", "mejillon", "calamar", "pulpo", "sepia", "chipiron", "almeja")),
        Food("Embutido", 2.0, 50.0, synonyms = listOf(
            "embutido", "chorizo", "salchichon", "salami", "fuet", "mortadela", "salchicha", "longaniza",
            "morcilla", "beicon", "bacon", "lomo embuchado", "sobrasada", "pate"
        ), estimated = true),

        // --- Lácteos ---
        Food("Leche", 0.3, 250.0, synonyms = listOf("leche")),
        Food("Yogur", 0.2, 125.0, unit = 125.0, synonyms = listOf("yogur", "yogurt")),
        Food("Queso", 2.5, 40.0, synonyms = listOf("queso", "requeson")),
        Food("Postre lácteo", 0.2, 125.0, unit = 125.0, synonyms = listOf("natilla", "flan", "cuajada", "arroz con leche", "postre lacteo")),
        Food("Helado", 0.3, 100.0, synonyms = listOf("helado")),

        // --- Grasas ---
        Food("Aceite de oliva", 60.0, 10.0, synonyms = listOf("aceite", "aceite de oliva")),
        Food("Aceite de girasol", 5.4, 10.0, synonyms = listOf("aceite de girasol")),
        Food("Aceite de soja", 184.0, 10.0, synonyms = listOf("aceite de soja")),
        Food("Aceite de colza", 71.0, 10.0, synonyms = listOf("aceite de colza")),
        Food("Mantequilla", 7.0, 10.0, synonyms = listOf("mantequilla")),

        // --- Frutos secos ---
        Food("Nueces", 2.7, 30.0, unit = 5.0, synonyms = listOf("nuez", "nueces")),
        Food("Almendras", 0.0, 30.0, unit = 1.2, synonyms = listOf("almendra")),
        Food("Anacardos", 34.0, 30.0, synonyms = listOf("anacardo")),
        Food("Pistachos", 13.0, 30.0, synonyms = listOf("pistacho")),
        Food("Piñones", 54.0, 15.0, synonyms = listOf("pinon")),
        Food("Avellanas", 14.0, 30.0, synonyms = listOf("avellana")),

        // --- Bebidas ---
        Food("Café", 0.1, 150.0, synonyms = listOf("cafe", "cafe solo", "expreso")),
        Food("Café con leche", 0.2, 200.0, unit = 200.0, synonyms = listOf("cafe con leche", "cortado", "manchado", "capuchino", "cafe manchado"), estimated = true),
        Food("Cacao soluble", 2.0, 20.0, synonyms = listOf("cola cao", "colacao", "nesquik", "cacao"), estimated = true),
        Food("Zumo", 0.1, 200.0, synonyms = listOf("zumo", "zumo de naranja", "zumo de frutas")),
        Food("Agua / infusión", 0.0, 250.0, synonyms = listOf("agua", "infusion", "manzanilla", "poleo", "tila", "te", "te verde", "te negro")),
        Food("Refresco", 0.0, 330.0, synonyms = listOf("refresco", "coca cola", "cocacola", "fanta", "gaseosa", "tonica")),
        // --- Alcohol (UBE = unidad de bebida estándar, ~10 g de alcohol) ---
        Food("Vino", 0.4, 100.0, unit = 100.0, synonyms = listOf("vino", "vino tinto", "vino blanco", "rosado", "tinto"), factor = Factor.ALCOHOL, ube = 1.0),
        Food("Cerveza", 0.0, 200.0, unit = 200.0, synonyms = listOf("cerveza", "cana", "tercio", "jarra"), factor = Factor.ALCOHOL, ube = 1.0),
        Food("Cava / sidra", 0.0, 100.0, unit = 100.0, synonyms = listOf("cava", "champan", "sidra"), factor = Factor.ALCOHOL, ube = 1.0),
        Food("Vermut / tinto de verano", 0.0, 100.0, unit = 100.0, synonyms = listOf("vermut", "vermu", "tinto de verano", "sangria", "calimocho"), factor = Factor.ALCOHOL, ube = 1.0),
        Food("Cubata / destilado", 0.0, 50.0, unit = 50.0, synonyms = listOf(
            "cubata", "combinado", "gin tonic", "whisky", "gisqui", "ron", "ginebra", "vodka", "brandy", "conac", "ron cola"
        ), factor = Factor.ALCOHOL, ube = 2.0),
        Food("Chupito / licor", 0.0, 30.0, unit = 30.0, synonyms = listOf("chupito", "licor", "orujo", "pacharan", "aguardiente", "tequila"), factor = Factor.ALCOHOL, ube = 1.0),
        Food("Bebida alcohólica", 0.0, 100.0, unit = 100.0, synonyms = listOf("alcohol", "bebida alcoholica"), factor = Factor.ALCOHOL, ube = 1.0),

        // --- Interacciones descritas con los anticoagulantes ---
        Food("Pomelo", 0.0, 250.0, unit = 250.0, synonyms = listOf("pomelo", "zumo de pomelo", "toronja"), factor = Factor.INTERACTION),
        Food("Arándano rojo", 5.0, 150.0, synonyms = listOf("arandano rojo", "zumo de arandano", "zumo de arandanos", "cranberry"), factor = Factor.INTERACTION),

        // --- Dulces ---
        Food("Miel", 0.0, 20.0, synonyms = listOf("miel")),
        Food("Azúcar", 0.0, 8.0, synonyms = listOf("azucar", "sacarina", "edulcorante")),
        Food("Mermelada", 0.0, 20.0, synonyms = listOf("mermelada", "confitura")),
        Food("Chocolate negro", 7.3, 20.0, synonyms = listOf("chocolate", "chocolate negro")),
        Food("Galletas", 5.0, 30.0, unit = 8.0, synonyms = listOf("galleta"), estimated = true),
        Food("Bollería", 5.0, 60.0, unit = 60.0, synonyms = listOf(
            "bolleria", "magdalena", "bizcocho", "croissant", "cruasan", "donut", "churro", "porra", "napolitana", "palmera", "tarta", "pastel"
        ), estimated = true),

        // --- Condimentos (cantidades pequeñas) ---
        Food("Ajo", 1.7, 5.0, unit = 5.0, synonyms = listOf("ajo")),
        Food("Orégano seco", 622.0, 1.0, synonyms = listOf("oregano")),
        Food("Pimienta negra", 164.0, 1.0, synonyms = listOf("pimienta")),
        Food("Sal / vinagre", 0.0, 2.0, synonyms = listOf("sal", "vinagre")),
        Food("Mayonesa", 20.0, 15.0, synonyms = listOf("mayonesa", "alioli", "salsa rosa"), estimated = true),
        Food("Tomate frito / ketchup", 4.0, 30.0, synonyms = listOf("tomate frito", "ketchup", "salsa de tomate"), estimated = true),

        // --- Platos habituales (estimación a partir de sus ingredientes) ---
        Food("Verduras variadas", 50.0, 150.0, synonyms = listOf("verdura", "verduras variadas", "verduras salteadas", "parrillada de verduras"), estimated = true),
        Food("Menestra de verduras", 40.0, 250.0, synonyms = listOf("menestra", "menestra de verduras"), estimated = true),
        Food("Crema / puré de verduras", 15.0, 250.0, synonyms = listOf("crema de verduras", "pure de verduras", "pure"), estimated = true),
        Food("Pisto", 8.0, 200.0, synonyms = listOf("pisto", "samfaina", "ratatouille"), estimated = true),
        Food("Gazpacho", 8.0, 250.0, synonyms = listOf("gazpacho"), estimated = true),
        Food("Salmorejo", 10.0, 200.0, synonyms = listOf("salmorejo"), estimated = true),
        Food("Tortilla de patatas", 7.0, 150.0, synonyms = listOf("tortilla", "tortilla de patatas", "tortilla de patata", "tortilla espanola"), estimated = true),
        Food("Paella", 8.0, 300.0, synonyms = listOf("paella", "arroz con verduras", "arroz a la cubana"), estimated = true),
        Food("Cocido", 10.0, 400.0, synonyms = listOf("cocido", "cocido madrileno", "puchero"), estimated = true),
        Food("Sopa / caldo", 1.0, 300.0, synonyms = listOf("sopa", "caldo", "consome"), estimated = true),
        Food("Berenjena rellena", 6.0, 250.0, unit = 250.0, synonyms = listOf("berenjena rellena", "berenjenas rellenas"), estimated = true),
        Food("Croquetas", 3.0, 120.0, unit = 30.0, synonyms = listOf("croqueta"), estimated = true),
        Food("Empanada", 5.0, 150.0, unit = 60.0, synonyms = listOf("empanada", "empanadilla"), estimated = true),
        Food("Ensaladilla rusa", 15.0, 150.0, synonyms = listOf("ensaladilla", "ensaladilla rusa"), estimated = true),
        Food("Patatas fritas", 5.0, 150.0, synonyms = listOf("patatas fritas", "patata frita", "patatas bravas"), estimated = true),
        Food("Pizza", 5.0, 200.0, synonyms = listOf("pizza"), estimated = true),
        Food("Lasaña / canelones", 4.0, 300.0, synonyms = listOf("lasana", "canelones", "canelon"), estimated = true),
        Food("Hummus", 23.0, 50.0, synonyms = listOf("hummus", "humus"), estimated = true),
        Food("Guacamole", 20.0, 50.0, synonyms = listOf("guacamole"), estimated = true),
        Food("Fruta variada", 3.0, 150.0, synonyms = listOf("fruta", "macedonia"), estimated = true),
        Food("Grelos / nabizas", 368.0, 150.0, synonyms = listOf("grelo", "nabiza", "hojas de nabo"))
    )

    private val byName: Map<String, Food> by lazy { foods.associateBy { it.name } }

    /** Busca un alimento por su nombre visible (el que se guarda en el diario). */
    fun byName(name: String): Food? = byName[name]
}
