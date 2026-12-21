package io.github.escuderovictor.inrtracker.food

/**
 * Lo que faltaba tras probar el analizador con cientos de frases: sobre todo plantas y suplementos
 * con interacciones descritas con los anticoagulantes (muy usados por personas mayores) y algunos
 * alimentos sueltos.
 *
 * Vitamina K por 100 g APROXIMADA (USDA FoodData Central cuando existe; si no, estimada).
 */
internal object ExtraFoods {

    val synonyms: Map<String, List<String>> = mapOf(
        "Queso" to listOf("cottage", "queso cottage"),
        "Vino" to listOf("oporto", "vino de oporto"),
        "Ajo" to listOf("ajo negro"),
        "Gambas / marisco" to listOf("palitos de cangrejo", "palito de cangrejo"),
        "Bollería" to listOf("roscon de reyes"),
        "Nueces" to listOf("bellota", "bellotas"),
        "Hierbas provenzales" to listOf("eneldo"),

        // Revisión completa con la base USDA SR Legacy (todo lo que tiene 10 µg/100 g o más)
        "Judías verdes" to listOf("judias amarillas", "judia amarilla"),
        "Bimi / brocolini" to listOf("gai lan", "kai lan", "brocoli chino"),
        "Orégano seco" to listOf("mejorana", "mejorana seca"),
        "Granada" to listOf("zumo de granada"),
        "Espinacas" to listOf("espinaca de nueva zelanda", "tetragonia"),
        "Aceite de soja" to listOf("lecitina de soja", "lecitina"),
        "Guindilla / chile" to listOf("chile en polvo", "guindilla molida"),
        "Algas" to listOf("spirulina")
    )

    val foods: List<Food> = listOf(
        // --- Plantas y suplementos con interacción descrita ---
        Food(
            "Hierba de San Juan", 0.0, 1.0,
            synonyms = listOf("hierba de san juan", "hiperico", "hipericum", "hypericum", "corazoncillo"),
            factor = Factor.INTERACTION, strong = true
        ),
        Food("Ginkgo", 0.0, 1.0, synonyms = listOf("ginkgo", "ginko", "ginkgo biloba", "ginko biloba"), factor = Factor.INTERACTION),
        Food("Ginseng", 0.0, 1.0, synonyms = listOf("ginseng", "jinseng", "yinseng"), factor = Factor.INTERACTION),
        Food("Harpagofito", 0.0, 1.0, synonyms = listOf("harpagofito", "garra del diablo"), factor = Factor.INTERACTION),
        Food("Glucosamina", 0.0, 1.0, synonyms = listOf("glucosamina", "condroitina"), factor = Factor.INTERACTION),
        Food("Coenzima Q10", 0.0, 1.0, synonyms = listOf("coenzima q10", "coenzima", "q10", "ubiquinona"), factor = Factor.INTERACTION),

        // --- Alimentos sueltos ---
        Food("Té matcha", 1400.0, 2.0, synonyms = listOf("matcha", "te matcha", "latte matcha"), estimated = true, drink = true),
        Food("Hojas de parra", 108.0, 50.0, synonyms = listOf("hojas de parra", "hoja de parra", "dolmas", "dolmades")),
        Food("Castañas", 7.8, 60.0, unit = 10.0, synonyms = listOf("castana", "castanas", "castanas asadas", "marron glace")),

        // --- Revisión con USDA SR Legacy: alimentos con 10 µg/100 g o más que faltaban ---
        // Hojas verdes poco habituales (influencia alta)
        Food("Hojas de amaranto / bledos", 1140.0, 100.0, synonyms = listOf("hojas de amaranto", "bledo", "bledos", "quelite", "quelites")),
        Food("Mastuerzo", 542.0, 30.0, synonyms = listOf("mastuerzo", "lepidio", "berro de jardin", "berro hortelano")),
        Food("Cenizo", 494.0, 100.0, synonyms = listOf("cenizo", "cenizos", "quenopodio")),
        Food("Crisantemo comestible", 350.0, 100.0, synonyms = listOf("shungiku", "crisantemo", "hojas de crisantemo")),
        Food("Hojas de boniato", 302.0, 100.0, synonyms = listOf("hojas de boniato", "hojas de batata", "hojas de camote")),
        Food("Moringa", 108.0, 30.0, synonyms = listOf("moringa", "hojas de moringa")),
        Food("Molokhia", 108.0, 100.0, synonyms = listOf("molokhia", "mulukhiya", "hojas de yute", "yute")),
        Food("Pasta de espinacas", 151.0, 80.0, synonyms = listOf("pasta de espinacas", "pasta verde", "espaguetis de espinacas", "tallarines de espinacas")),

        // Hierbas secas y especias
        Food("Salvia", 1714.0, 1.0, synonyms = listOf("salvia", "salvia seca")),
        Food("Albahaca seca", 1714.0, 1.0, synonyms = listOf("albahaca seca")),
        Food("Perejil seco", 1360.0, 1.0, synonyms = listOf("perejil seco")),
        Food("Cilantro seco", 1360.0, 1.0, synonyms = listOf("cilantro seco")),
        Food("Clavo", 142.0, 1.0, synonyms = listOf("clavo", "clavos", "clavo de olor")),
        Food("Cúrcuma", 13.4, 2.0, synonyms = listOf("curcuma")),

        // Verduras, frutas y otros
        Food("Apionabo", 41.0, 100.0, synonyms = listOf("apionabo", "apio nabo", "raiz de apio")),
        Food("Tomates secos", 43.0, 30.0, synonyms = listOf("tomate seco", "tomates secos", "tomates deshidratados")),
        Food("Tomate concentrado", 11.0, 15.0, synonyms = listOf("tomate concentrado", "concentrado de tomate", "pasta de tomate")),
        Food("Tomate verde", 10.0, 120.0, unit = 120.0, synonyms = listOf("tomate verde", "tomates verdes", "tomatillo")),
        Food("Ruibarbo", 29.3, 100.0, synonyms = listOf("ruibarbo")),
        Food("Plátano macho", 29.0, 150.0, unit = 200.0, synonyms = listOf("platano macho", "platanos machos", "tostones", "patacones")),
        Food("Arándanos deshidratados", 59.4, 30.0, synonyms = listOf("arandanos secos", "arandanos deshidratados")),
        Food("Escaramujo / rosa mosqueta", 25.9, 30.0, synonyms = listOf("escaramujo", "rosa mosqueta", "te de rosa mosqueta")),
        Food("Sirope de agave", 22.5, 15.0, synonyms = listOf("sirope de agave", "agave")),

        // Soja: el natto tiene sobre todo vitamina K2 (menaquinona-7), que también influye en el INR.
        // Su valor es una estimación de K total; la USDA solo mide la K1 (23 µg/100 g).
        Food("Natto", 900.0, 50.0, synonyms = listOf("natto"), estimated = true),
        Food("Miso", 29.3, 20.0, synonyms = listOf("miso", "sopa de miso")),
        Food("Harina de soja", 70.0, 30.0, synonyms = listOf("harina de soja")),
        Food("Soja tostada", 50.4, 30.0, synonyms = listOf("soja tostada", "habas de soja tostadas")),

        // Grasas y salsas: la margarina y los aliños industriales se hacen con aceite de soja o colza
        Food("Margarina", 93.0, 10.0, synonyms = listOf("margarina", "tulipan", "flora")),
        Food(
            "Salsas de ensalada (césar, ranch, mil islas)", 110.0, 15.0,
            synonyms = listOf("salsa cesar", "salsa ranch", "ranch", "salsa mil islas", "mil islas", "salsa francesa", "salsa de queso azul"),
            estimated = true
        ),

        // Batidos nutricionales (enriquecidos con vitamina K), frecuentes en personas mayores
        Food(
            "Batido nutricional (Ensure, Fortimel…)", 12.3, 200.0, unit = 200.0,
            synonyms = listOf("ensure", "fortimel", "meritene", "resource", "batido nutricional", "batido sustitutivo", "batido hiperproteico", "suplemento nutricional"),
            drink = true
        )
    )
}
