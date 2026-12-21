package io.github.escuderovictor.inrtracker.food

import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min

/** Un alimento reconocido en lo dictado, con su cantidad y vitamina K. */
data class ParsedFood(
    val food: Food,
    val grams: Double,
    /** µg de vitamina K de esta cantidad. */
    val vitaminK: Double,
    /** Cómo se interpretó la cantidad, p. ej. "2 cucharada" o "1 ración". */
    val quantityLabel: String,
    /**
     * Lo que se oyó, cuando no coincide exactamente con el nombre del alimento
     * (parecido o palabra aprendida), p. ej. "asegas". Null si coincidió tal cual.
     */
    val heard: String? = null
) {
    /** Influencia orientativa en el INR de esta cantidad. */
    val influence: Influence get() = food.influenceFor(grams)

    /** Unidades de bebida estándar (solo alcohol). */
    val ube: Double get() = food.ubeIn(grams)
}

/** Resultado de analizar una frase: alimentos reconocidos y trozos que no se han entendido. */
data class ParseResult(val items: List<ParsedFood>, val unknown: List<String>) {
    val totalVitaminK: Double get() = items.sumOf { it.vitaminK }

    /** La mayor influencia de lo dictado (el alcohol suma entre bebidas). */
    val influence: Influence?
        get() = if (items.isEmpty()) null else maxOf(
            items.maxOf { it.influence },
            if (items.sumOf { it.ube } >= Influence.ALCOHOL_HIGH_UBE - 1e-9) Influence.HIGH else Influence.LOW
        )

    /** Calidad de la interpretación, para elegir entre varias transcripciones posibles del dictado. */
    val score: Int get() = items.size * 10 - unknown.sumOf { it.split(" ").size } * 3 - items.count { it.heard != null } * 2
}

/**
 * Analizador local (sin IA) de comidas dictadas en español.
 *
 * Funciona palabra a palabra, porque el dictado por voz casi nunca trae comas:
 * "200 gramos de espinacas un plato de lentejas y dos cucharadas de aceite".
 *  1. Busca los alimentos de [FoodTable] (gana el nombre más largo: "café con leche" antes que "café").
 *     Compara por cómo SUENA (b/v, ll/y, c/z/s, h muda…), admite singular/plural, pequeños errores
 *     del dictado ("brocolis", "espinacs") y palabras partidas ("a celgas"). También usa las palabras
 *     que el usuario ha enseñado (alias).
 *  2. Para cada alimento busca la cantidad ("200", "dos", "media", "un poco") y la unidad
 *     ("gramos", "plato", "cucharada"…) entre el alimento anterior y este, o justo detrás.
 *  3. Sin cantidad: una unidad si se cuenta por piezas ("una manzana"), si no una ración.
 *  4. Lo que no es alimento, cantidad ni relleno ("he comido", "para cenar") se devuelve como
 *     no reconocido para que el usuario lo vea y pueda enseñárselo a la app.
 */
object FoodParser {

    private enum class Unit {
        GRAM, KILO, PORTION, CUP, SPOON, TEASPOON, SLICE, HANDFUL, GLASS, CAN, BOTTLE, PIECE
    }

    private val unitWords: Map<String, Unit> = mapOf(
        "gramo" to Unit.GRAM, "gr" to Unit.GRAM, "g" to Unit.GRAM, "grs" to Unit.GRAM,
        "kilo" to Unit.KILO, "kg" to Unit.KILO, "kilogramo" to Unit.KILO,
        "plato" to Unit.PORTION, "racion" to Unit.PORTION, "bol" to Unit.PORTION, "cuenco" to Unit.PORTION,
        "taza" to Unit.CUP, "tazon" to Unit.CUP,
        "cucharada" to Unit.SPOON, "cuchara" to Unit.SPOON, "cucharon" to Unit.SPOON,
        "cucharadita" to Unit.TEASPOON,
        "rebanada" to Unit.SLICE, "loncha" to Unit.SLICE,
        "punado" to Unit.HANDFUL, "manojo" to Unit.HANDFUL,
        "vaso" to Unit.GLASS, "copa" to Unit.GLASS,
        "lata" to Unit.CAN, "botella" to Unit.BOTTLE,
        "pieza" to Unit.PIECE, "unidad" to Unit.PIECE, "filete" to Unit.PIECE, "trozo" to Unit.PIECE
    )

    private val numberWords: Map<String, Double> = mapOf(
        "un" to 1.0, "una" to 1.0, "uno" to 1.0, "dos" to 2.0, "tres" to 3.0, "cuatro" to 4.0, "cinco" to 5.0,
        "seis" to 6.0, "siete" to 7.0, "ocho" to 8.0, "nueve" to 9.0, "diez" to 10.0, "once" to 11.0,
        "doce" to 12.0, "quince" to 15.0, "veinte" to 20.0, "treinta" to 30.0, "cuarenta" to 40.0,
        "cincuenta" to 50.0, "cien" to 100.0, "ciento" to 100.0, "doscientos" to 200.0, "doscientas" to 200.0,
        "trescientos" to 300.0, "trescientas" to 300.0, "cuatrocientos" to 400.0, "cuatrocientas" to 400.0,
        "quinientos" to 500.0, "quinientas" to 500.0, "medio" to 0.5, "media" to 0.5, "cuarto" to 0.25
    )

    /** Palabras de relleno que no son ni alimento ni cantidad y no deben marcarse como desconocidas. */
    private val fillers: Set<String> = setOf(
        "de", "del", "el", "la", "los", "las", "lo", "y", "e", "o", "u", "con", "sin", "en", "a", "al", "para", "por",
        "mas", "tambien", "ademas", "luego", "despues", "antes", "hoy", "ayer", "esta", "este", "manana", "tarde",
        "noche", "mediodia", "me", "he", "hemos", "ha", "comido", "comi", "como", "cenado", "cene", "ceno",
        "desayunado", "desayune", "desayuno", "almorzado", "almorce", "almuerzo", "merendado", "merende", "merienda",
        "comida", "cena", "tomado", "tome", "bebido", "bebi", "unos", "unas", "algo", "poco", "poquito", "mucho",
        "bastante", "cocido", "cocida", "cocidos", "cocidas", "hervido", "hervida", "crudo", "cruda", "frito", "frita",
        "asado", "asada", "plancha", "horno", "vapor", "salteado", "salteada", "natural", "fresco", "fresca", "grande",
        "pequeno", "pequena", "mediano", "mediana", "entero", "entera", "mixto", "mixta", "casero", "casera",
        "rehogado", "rehogada", "alinado", "alinada", "un", "una", "uno", "eso", "que", "ya", "tipo", "mi", "su",
        "relleno", "rellena", "rellenos", "rellenas", "guisado", "guisada", "estofado", "estofada", "gratinado",
        "gratinada", "rebozado", "rebozada", "empanado", "empanada", "ajillo", "solo", "sola", "doble", "normal",
        "desnatada", "desnatado", "semidesnatada", "semidesnatado", "semi", "light", "sin", "lactosa", "azucar",
        "integral", "blanco", "blanca", "tostado", "tostada", "caliente", "fria", "frio", "templado", "templada",
        "rodaja", "rodajas", "trocito", "trocitos", "aproximadamente", "casi", "mas", "menos", "otro", "otra",
        "nada", "bien", "muy", "acompanado", "acompanada", "guarnicion", "primero", "segundo", "postre", "picar",
        "aperitivo", "tapa", "tapas", "racioncita", "pincho", "pinchito", "plancha", "salsa", "sus", "nuestro",
        // Carta de bar y menú del día: cómo se prepara, de dónde es, tamaño…
        "pintxo", "montado", "brocheta", "romana", "vizcaina", "riojana", "gallega", "bilbaina", "brasa", "parrilla",
        "piedra", "chilindron", "tinta", "escabeche", "escabechado", "escabechada", "adobo", "adobado", "adobada",
        "encebollado", "encebollada", "cazuela", "barro", "carbon", "lena", "sarten", "papillote", "andaluza",
        "madrilena", "catalana", "vasca", "asturiana", "castellana", "manchego", "manchega", "cordobes", "cordobesa",
        "extremena", "extremeno", "murciano", "murciana", "valenciana", "serrano", "serrana", "iberico", "iberica",
        "casa", "abuela", "temporada", "tiempo", "almibar", "alino", "picante", "ahumado", "ahumada", "curado",
        "curada", "tierno", "tierna", "dulce", "salado", "salada", "crujiente", "confitado", "confitada", "lacado",
        "marinado", "marinada", "pochado", "pochada", "cremoso", "cremosa", "variado", "variada", "surtido", "surtida",
        "menu", "dia", "bebida", "pil", "cazadora", "sarmiento", "lechal", "tempura", "gratinados", "entrante",
        "principal", "racion", "aperitivos", "picoteo", "compartir",
        "rallado", "rallada", "picado", "picada", "troceado", "troceada", "laminado", "laminada", "pelado", "pelada",
        "capsula", "capsulas", "pastilla", "pastillas", "comprimido", "comprimidos", "suplemento", "extracto", "gota", "gotas"
    )

    /** Palabras entre un plato y la bebida o la sal con que se cocina: "al", "a la", "en salsa de". */
    private val cookingWords = setOf("al", "a", "la", "en", "salsa", "de")

    /** Quita tildes, pasa a minúsculas. */
    fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    /** Raíz muy simple para casar singular y plural: "espinacas"→"espinaca", "verdes"→"verd", "coles"→"col". */
    private fun stem(w: String): String {
        var s = w
        if (s.length > 3 && s.endsWith("s")) s = s.dropLast(1)
        if (s.length > 3 && s.endsWith("e")) s = s.dropLast(1)
        return s
    }

    private val reCeCi = Regex("c(?=[ei])")
    private val reHardC = Regex("c(?![eih])")
    private val reSilentH = Regex("(?<!c)h")
    private val reDouble = Regex("(.)\\1")

    /**
     * Clave fonética en español: igual para palabras que suenan igual aunque se escriban distinto
     * (b/v, ll/y, z/ce/ci/s, qu/c/k, h muda, letras dobles) + singular/plural.
     */
    fun key(word: String): String {
        var s = word
        s = s.replace("ll", "y").replace('v', 'b').replace('z', 's').replace('w', 'u')
        s = reCeCi.replace(s, "s")
        s = s.replace("qu", "k")
        s = reHardC.replace(s, "k")
        s = reSilentH.replace(s, "")
        s = reDouble.replace(s, "$1")
        return stem(s)
    }

    /** Distancia de edición (Levenshtein) entre dos palabras cortas. */
    private fun distance(a: String, b: String): Int {
        if (a == b) return 0
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = min(min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[b.length]
    }

    /** ¿Se parecen lo bastante como para ser un error del dictado? Solo en palabras largas, para no inventar. */
    private fun similar(heard: String, expected: String): Boolean {
        val len = min(heard.length, expected.length)
        if (len < 5 || kotlin.math.abs(heard.length - expected.length) > 2) return false
        val allowed = if (max(heard.length, expected.length) >= 8) 2 else 1
        return distance(heard, expected) <= allowed
    }

    private class Synonym(val food: Food, val keys: List<String>)

    // Sinónimos ya troceados y ordenados del más largo al más corto
    private val synonyms: List<Synonym> by lazy {
        FoodTable.foods.flatMap { f -> f.synonyms.map { syn -> Synonym(f, keysOf(syn)) } }
            .sortedByDescending { it.keys.size }
    }

    private fun keysOf(phrase: String): List<String> =
        tokenRegex.findAll(normalize(phrase)).map { key(it.value) }.toList()

    private val tokenRegex = Regex("""\d+(?:[.,]\d+)?|[a-zñ]+""")

    private val fillerKeys: Set<String> by lazy { fillers.map(::key).toSet() }
    private val unitByKey: Map<String, Unit> by lazy { unitWords.mapKeys { key(it.key) } }

    private fun unitOf(t: String): Unit? = unitWords[t] ?: unitByKey[key(t)]
    private fun toNumber(token: String): Double? = token.replace(',', '.').toDoubleOrNull() ?: numberWords[token]
    private fun isFiller(t: String) = t in fillers || key(t) in fillerKeys

    /**
     * Analiza una frase.
     * @param aliases palabras enseñadas por el usuario: frase oída (normalizada) → alimento.
     */
    fun parse(text: String, aliases: Map<String, Food> = emptyMap()): ParseResult {
        val tokens = tokenRegex.findAll(normalize(text)).map { it.value }.toList().map(::undiminish)
        val keys = tokens.map(::key)
        // Solo pueden ser alimento "parecido" las palabras que no son relleno, unidad ni número
        val content = BooleanArray(tokens.size) { k -> !isFiller(tokens[k]) && unitOf(tokens[k]) == null && toNumber(tokens[k]) == null }

        val aliasSyns = aliases.map { (phrase, food) -> Synonym(food, keysOf(phrase)) }
            .filter { it.keys.isNotEmpty() }.sortedByDescending { it.keys.size }

        // 1. Alimentos mencionados
        data class Mention(val start: Int, val end: Int, val food: Food, val heard: String?)
        val mentions = mutableListOf<Mention>()

        fun exactAt(i: Int, list: List<Synonym>) = list.firstOrNull { syn ->
            i + syn.keys.size <= tokens.size && syn.keys.indices.all { k -> keys[i + k] == syn.keys[k] }
        }

        // "Tres copas" sin decir de qué: bebida alcohólica. "Tres copas de vino": la copa es la unidad del vino.
        val genericAlcohol = FoodTable.byName("Bebida alcohólica")
        fun isBareCopa(i: Int): Boolean {
            if (key(tokens[i]) != key("copa")) return false
            var j = i + 1
            while (j < tokens.size && (tokens[j] == "de" || tokens[j] == "del")) j++
            return j >= tokens.size || exactAt(j, synonyms) == null
        }

        // "chorizo a la sidra", "carrilleras al vino", "dorada a la sal": es cómo se cocina, no algo que se bebe o se añade
        val cooking = mutableSetOf<Int>()
        fun cookedIn(food: Food, at: Int): Boolean {
            if (food.factor != Factor.ALCOHOL && food.name != "Sal / vinagre") return false
            val prevEnd = mentions.lastOrNull()?.end ?: return false
            if (prevEnd >= at || at - prevEnd > 3) return false
            val between = tokens.subList(prevEnd, at)
            return between.all { it in cookingWords } &&
                ("al" in between || "salsa" in between || between.takeLast(2) == listOf("a", "la"))
        }

        var i = 0
        while (i < tokens.size) {
            if (genericAlcohol != null && isBareCopa(i)) {
                mentions += Mention(i, i + 1, genericAlcohol, null)
                i++; continue
            }
            // a) Palabras aprendidas
            val alias = exactAt(i, aliasSyns)
            if (alias != null) {
                mentions += Mention(i, i + alias.keys.size, alias.food, tokens.subList(i, i + alias.keys.size).joinToString(" "))
                i += alias.keys.size; continue
            }
            // b) Coincidencia exacta (por sonido), la más larga.
            //    Una palabra que también es adjetivo ("cocidos", "empanada") justo detrás de otro alimento
            //    se toma como adjetivo: "garbanzos cocidos" no es un plato de cocido.
            val exact = exactAt(i, synonyms)?.takeUnless { syn ->
                syn.keys.size == 1 && isFiller(tokens[i]) && mentions.lastOrNull()?.end == i
            }
            if (exact != null && cookedIn(exact.food, i)) {
                for (k in i until i + exact.keys.size) cooking += k
                i += exact.keys.size; continue
            }
            if (exact != null) {
                mentions += Mention(i, i + exact.keys.size, exact.food, null)
                i += exact.keys.size; continue
            }
            // c) Palabra partida por el dictado: "a celgas" → "acelgas"
            if (i + 1 < tokens.size && content[i + 1] && (content[i] || tokens[i].length <= 2) &&
                exactAt(i + 1, synonyms) == null
            ) {
                val joined = key(tokens[i] + tokens[i + 1])
                val syn = synonyms.firstOrNull { it.keys.size == 1 && (it.keys[0] == joined || similar(joined, it.keys[0])) }
                if (syn != null) {
                    mentions += Mention(i, i + 2, syn.food, tokens[i] + " " + tokens[i + 1])
                    i += 2; continue
                }
            }
            if (content[i]) {
                // d) Parecido (error del dictado): "brocolis", "espinacs"; se respeta "nombre largo primero"
                val syn = synonyms.firstOrNull { s ->
                    i + s.keys.size <= tokens.size && s.keys.indices.all { k ->
                        val kk = keys[i + k]
                        kk == s.keys[k] || (content[i + k] && similar(kk, s.keys[k]))
                    }
                }
                if (syn != null) {
                    mentions += Mention(i, i + syn.keys.size, syn.food, tokens.subList(i, i + syn.keys.size).joinToString(" "))
                    i += syn.keys.size; continue
                }
            }
            i++
        }

        val consumed = BooleanArray(tokens.size)
        mentions.forEach { m -> for (k in m.start until m.end) consumed[k] = true }
        cooking.forEach { consumed[it] = true }

        // 2. Cantidad y unidad de cada alimento
        val items = mentions.mapIndexed { idx, m ->
            val from = if (idx == 0) 0 else mentions[idx - 1].end
            var q = findQuantity(tokens, from, m.start, consumed)
            if (q == null) {
                val to = if (idx + 1 < mentions.size) mentions[idx + 1].start else tokens.size
                q = findQuantity(tokens, m.end, to, consumed, requireUnit = true)
            }
            toParsed(m.food, q, m.heard)
        }

        // 3. Lo que queda sin entender (ni relleno, ni unidad, ni número)
        val unknown = mutableListOf<String>()
        var run = mutableListOf<String>()
        tokens.forEachIndexed { k, t ->
            if (consumed[k] || !content[k]) {
                if (run.isNotEmpty()) { unknown += run.joinToString(" "); run = mutableListOf() }
            } else run += t
        }
        if (run.isNotEmpty()) unknown += run.joinToString(" ")

        return ParseResult(items, unknown)
    }

    /** Claves de todas las palabras que forman nombres de alimentos y unidades. */
    private val knownKeys: Set<String> by lazy { synonyms.flatMap { it.keys }.toSet() + unitByKey.keys }

    private val reDiminutive = Regex("""^(.{2,}?)(c?)(it|ic|ill)([oa])(s?)$""")

    /**
     * Diminutivo → palabra normal, solo si así se convierte en un alimento o unidad conocidos:
     * "lentejitas" → "lentejas", "cervecita" → "cerveza", "tomatitos" → "tomates", "copita" → "copa".
     */
    private fun undiminish(t: String): String {
        if (t.length < 6 || key(t) in knownKeys || isFiller(t)) return t
        val m = reDiminutive.matchEntire(t) ?: return t
        val (root0, c, _, ending, plural) = m.destructured
        val root = root0.replace(Regex("qu$"), "c").replace(Regex("gu$"), "g")
        val candidates = buildList {
            if (c.isEmpty()) {
                add(root + ending); add(root + "e"); add(root + (if (ending == "a") "o" else "a"))
            } else {
                add(root); add(root + "za"); add(root + "zo"); add(root + "e"); add(root + ending); add(root + c + ending)
            }
        }
        return candidates.firstOrNull { key(it) in knownKeys }?.plus(plural) ?: t
    }

    private class Quantity(val amount: Double, val unit: Unit?)

    /**
     * Busca en tokens[from, to) la ÚLTIMA cantidad (número o "un poco") y la unidad que la sigue.
     * Marca como consumidas las palabras usadas.
     */
    private fun findQuantity(
        tokens: List<String>, from: Int, to: Int, consumed: BooleanArray, requireUnit: Boolean = false
    ): Quantity? {
        if (from >= to) return null
        // "un poco de" → media ración
        if (!requireUnit) for (k in to - 1 downTo from) {
            if (tokens[k] == "poco" || tokens[k] == "poquito") { consumed[k] = true; return Quantity(0.5, Unit.PORTION) }
        }
        for (k in to - 1 downTo from) {
            if (consumed[k]) continue
            // En "un kilo y medio" el "medio" se suma a la cantidad anterior, no es una cantidad aparte
            if ((tokens[k] == "medio" || tokens[k] == "media") && k - 2 >= from && tokens[k - 1] == "y" &&
                (unitOf(tokens[k - 2]) != null || toNumber(tokens[k - 2]) != null)
            ) continue
            val n = toNumber(tokens[k]) ?: continue
            var amount = n
            consumed[k] = true
            var unit: Unit? = null
            var j = k + 1
            while (j < to) {
                val t = tokens[j]
                val u = unitOf(t)
                if (u != null) { unit = u; consumed[j] = true; j++; break }
                if (t == "de" || t == "del") { j++; continue }
                if (t == "media" || t == "medio") { amount *= 0.5; consumed[j] = true; j++; continue }
                break
            }
            if (j + 1 < to && tokens[j] == "y" && (tokens[j + 1] == "medio" || tokens[j + 1] == "media")) {
                amount += 0.5; consumed[j + 1] = true
            }
            if (requireUnit && unit == null) { consumed[k] = false; return null }
            return Quantity(amount, unit)
        }
        return null
    }

    private fun fmt(v: Double) = if (v == Math.floor(v)) v.toLong().toString() else "%.1f".format(v).replace('.', ',')

    private fun plural(n: Double, one: String, many: String) = "${fmt(n)} ${if (n == 1.0) one else many}"

    private fun toParsed(food: Food, q: Quantity?, heard: String?): ParsedFood {
        val (grams, label) = when {
            q == null -> if (food.unit != null) food.unit to "1 unidad" else food.portion to "1 ración"
            else -> when (q.unit) {
                Unit.GRAM -> q.amount to "${fmt(q.amount)} g"
                Unit.KILO -> q.amount * 1000 to "${fmt(q.amount)} kg"
                Unit.PORTION, Unit.CUP -> q.amount * food.portion to plural(q.amount, "ración", "raciones")
                Unit.SPOON -> q.amount * 14 to plural(q.amount, "cucharada", "cucharadas")
                Unit.TEASPOON -> q.amount * 5 to plural(q.amount, "cucharadita", "cucharaditas")
                Unit.SLICE -> q.amount * (food.unit?.takeIf { it <= 40 } ?: 30.0) to plural(q.amount, "rebanada", "rebanadas")
                Unit.HANDFUL -> q.amount * 30 to plural(q.amount, "puñado", "puñados")
                // En bebidas alcohólicas el vaso/copa es su ración propia (copa de vino, caña…)
                Unit.GLASS -> q.amount * (if (food.factor == Factor.ALCOHOL) food.unit ?: 200.0 else 200.0) to
                    plural(q.amount, if (food.factor == Factor.ALCOHOL) "copa" else "vaso", if (food.factor == Factor.ALCOHOL) "copas" else "vasos")
                Unit.CAN -> q.amount * (if (food.drink) 330.0 else 80.0) to plural(q.amount, "lata", "latas")
                Unit.BOTTLE -> q.amount * when {
                    food.name == "Cerveza" -> 330.0
                    food.factor == Factor.ALCOHOL -> 750.0
                    food.drink -> 500.0
                    else -> food.portion
                } to plural(q.amount, "botella", "botellas")
                Unit.PIECE -> q.amount * (food.unit ?: food.portion) to plural(q.amount, "unidad", "unidades")
                // Número sin unidad: "dos manzanas" → piezas; "200 de espinacas" → gramos; "una de lentejas" → raciones
                null -> when {
                    food.unit != null && q.amount < 10 -> q.amount * food.unit to plural(q.amount, "unidad", "unidades")
                    q.amount >= 10 -> q.amount to "${fmt(q.amount)} g"
                    else -> q.amount * food.portion to plural(q.amount, "ración", "raciones")
                }
            }
        }
        return ParsedFood(food, grams, grams * food.vitK / 100.0, label, heard)
    }

    /** Busca alimentos por nombre para el selector manual (tolerante a tildes y errores). */
    fun search(query: String): List<Food> {
        val q = normalize(query).trim()
        if (q.isEmpty()) return FoodTable.foods.sortedBy { it.name }
        val qk = key(q)
        return FoodTable.foods.filter { f ->
            normalize(f.name).contains(q) ||
                f.synonyms.any { s -> normalize(s).contains(q) || keysOf(s).any { it.startsWith(qk) || similar(qk, it) } }
        }.sortedBy { if (normalize(it.name).startsWith(q)) 0 else 1 }
    }
}
