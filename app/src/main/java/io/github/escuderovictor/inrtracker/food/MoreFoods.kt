package io.github.escuderovictor.inrtracker.food

/**
 * Ampliación de la tabla de alimentos: más formas de nombrar los que ya había y alimentos,
 * bebidas y platos habituales en España que no se reconocían.
 *
 * Vitamina K por 100 g APROXIMADA (USDA FoodData Central, redondeada). Los platos y los alimentos
 * sin dato de referencia van marcados como estimación a partir de sus ingredientes.
 */
internal object MoreFoods {

    /** Formas de nombrar alimentos que ya estaban en la tabla (por su nombre visible). */
    val synonyms: Map<String, List<String>> = mapOf(
        "Espinacas" to listOf("espinaca baby", "brotes de espinaca", "espinacas salteadas", "espinacas rehogadas"),
        "Acelgas" to listOf("acelgas rehogadas", "acelgas con patatas", "pencas"),
        "Lechuga" to listOf("lechuga hoja de roble", "hoja de roble", "lollo rosso", "cogollos"),
        "Ensalada verde" to listOf("ensalada de lechuga", "ensalada variada", "ensalada de la casa"),
        "Brócoli" to listOf("brocoli al vapor", "brecoles"),
        "Repollo / col" to listOf("col blanca", "col de milan", "col lisa"),
        "Judías verdes" to listOf("judias verdes", "judia plana", "vainas", "bajoques"),
        "Guisantes" to listOf("tirabeque", "tirabeques"),
        "Espárragos verdes" to listOf("esparragos trigueros"),
        "Pimiento" to listOf("pimiento rojo", "pimiento verde", "pimiento de padron", "pimientos de padron", "pimiento del piquillo", "piquillo", "padron"),
        "Cebolla" to listOf("chalota", "escalonia", "cebolla morada", "cebolla caramelizada"),
        "Tomate" to listOf("tomate cherry", "tomates cherry", "tumaca", "tomate natural", "tomate rallado"),
        "Patata" to listOf("patata cocida", "patata asada", "pure de patata", "pure de patatas", "patatas panaderas", "patatas a lo pobre", "patatas al horno", "patatas cocidas"),
        "Patatas fritas" to listOf("patatas de bolsa", "chips", "patatas chips"),
        "Champiñones / setas" to listOf("boletus", "niscalo", "rebozuelo", "shiitake", "portobello", "girgola", "seta de cardo", "hongo"),
        "Aceitunas" to listOf("olivas", "aceitunas rellenas", "aceitunas negras"),
        "Melocotón" to listOf("nectarina", "paraguayo", "platerina", "pavia"),
        "Mandarina" to listOf("clementina"),
        "Manzana" to listOf("manzana asada", "compota de manzana", "compota"),
        "Pera" to listOf("pera conferencia", "pera de agua"),
        "Plátano" to listOf("platano de canarias"),
        "Alubias" to listOf("judion", "judiones", "pochas", "garrofon", "alubias rojas", "alubias blancas", "frijoles"),
        "Garbanzos" to listOf("garbanzos cocidos"),
        "Soja / edamame" to listOf("soja texturizada", "habas de soja"),
        "Arroz" to listOf("arroz blanco", "arroz integral", "arroz hervido", "arroz basmati", "arroz cocido"),
        "Quinoa / cuscús" to listOf("trigo sarraceno", "bulgur", "mijo", "amaranto", "espelta", "cous cous"),
        "Pasta" to listOf("macarrones", "espaguetis", "tallarines", "fideos", "noquis", "gnocchi", "ravioli", "raviolis", "tortellini", "penne", "lacitos", "carbonara", "pasta carbonara", "espaguetis a la carbonara"),
        "Pan" to listOf(
            "pan blanco", "baguette", "chapata", "mollete", "panecillo", "bollo de pan", "pan de pita", "pan naan",
            "pan de hamburguesa", "pan de perrito", "picos", "colines", "regana", "biscote", "pan tostado", "tosta",
            "sandwich", "sandwich mixto", "bikini", "montadito", "wrap", "tortilla de trigo", "pan con tomate", "molletes"
        ),
        "Pan integral" to listOf("pan de centeno", "pan de semillas", "pan multicereales", "centeno"),
        "Cereales" to listOf("muesli", "granola", "cereales de desayuno", "copos de maiz", "corn flakes"),
        "Huevo" to listOf(
            "huevo frito", "huevos fritos", "huevo cocido", "huevo duro", "huevo pasado por agua", "huevo poche",
            "huevos revueltos", "revuelto", "clara de huevo", "claras de huevo", "yema", "huevo a la plancha"
        ),
        "Pollo" to listOf("pollo asado", "alitas", "alita", "muslo", "muslos de pollo", "contramuslo", "nuggets", "pollo empanado", "pollo frito", "pechuga de pollo", "pollo al limon", "pollo agridulce", "pollo a la plancha"),
        "Pavo" to listOf("pechuga de pavo", "pavo a la plancha"),
        "Ternera" to listOf("solomillo", "entrecot", "chuleton", "filete de ternera", "bistec", "carne picada", "carne guisada", "ragu", "bolonesa", "carrillada", "carrillera", "redondo", "aguja", "babilla", "vaca", "buey"),
        "Cerdo" to listOf("secreto", "presa", "pluma", "panceta", "costilla", "costillas", "cinta de lomo", "codillo", "lomo de cerdo", "chuletas de cerdo", "cerdo agridulce", "torrezno", "cochinillo"),
        "Jamón" to listOf("jamon serrano", "jamon iberico", "jamon york", "jamon cocido", "fiambre", "fiambre de pavo", "pavo fiambre", "cecina", "lacon"),
        "Pescado blanco" to listOf(
            "rodaballo", "besugo", "mero", "salmonete", "perca", "panga", "tilapia", "abadejo", "bacaladilla", "sargo",
            "corvina", "emperador", "pez espada", "cabracho", "san pedro", "pescado a la plancha", "bacalao al pil pil", "fletan", "acedia"
        ),
        "Salmón" to listOf("salmon ahumado"),
        "Pescado azul" to listOf("boquerones en vinagre", "arenque", "melva", "palometa", "sardinas en lata", "caballa en lata", "anchoas"),
        "Atún" to listOf("atun en aceite", "atun al natural", "atun en lata", "ventresca"),
        "Gambas / marisco" to listOf(
            "cigala", "necora", "centolla", "buey de mar", "berberecho", "navaja", "vieira", "zamburina", "ostra",
            "percebe", "carabinero", "cangrejo", "surimi", "gulas", "rabas", "calamares a la romana", "pulpo a la gallega",
            "gambas al ajillo", "chopitos", "puntillitas", "choco"
        ),
        "Embutido" to listOf("salchicha frankfurt", "butifarra", "chistorra", "foie", "jamon de pato", "lomo iberico", "cabeza de jabali"),
        "Leche" to listOf("batido", "batido de chocolate", "batido de fresa", "leche con cacao", "leche desnatada", "leche entera", "leche sin lactosa", "leche evaporada"),
        "Yogur" to listOf("kefir", "yogur griego", "actimel", "yogur natural", "yogur bebible", "skyr"),
        "Queso" to listOf(
            "queso fresco", "queso de burgos", "mozzarella", "parmesano", "queso rallado", "queso curado", "manchego",
            "queso de cabra", "brie", "camembert", "feta", "emmental", "gouda", "edam", "queso azul", "roquefort",
            "cabrales", "queso crema", "philadelphia", "queso en lonchas", "requeson", "ricotta", "mascarpone"
        ),
        "Postre lácteo" to listOf("natillas", "flan de huevo", "crema catalana", "arroz con leche", "panna cotta", "petit suisse", "danonino"),
        "Helado" to listOf("granizado", "sorbete", "polo helado", "tarrina de helado", "cucurucho"),
        "Café" to listOf("cafelito", "cafetito", "descafeinado", "cafe descafeinado", "americano", "cafe americano", "cafe con hielo", "cafe bombon", "ristretto", "cafe solo descafeinado"),
        "Café con leche" to listOf("descafeinado con leche", "latte", "cafe latte", "leche manchada", "cola cao con cafe"),
        "Zumo" to listOf("zumo de manzana", "zumo de pina", "zumo de melocoton", "zumo de tomate", "mosto", "smoothie", "licuado", "nectar"),
        "Agua / infusión" to listOf("agua con gas", "agua mineral", "soda", "rooibos", "menta poleo", "te con leche", "infusion de jengibre", "te rojo", "kombucha", "hierbabuena"),
        "Refresco" to listOf("bebida isotonica", "aquarius", "red bull", "bebida energetica", "limonada", "horchata", "nestea", "sprite", "pepsi", "cola zero", "coca cola zero", "trina", "kas"),
        "Vino" to listOf("verdejo", "albarino", "rioja", "ribera", "crianza", "lambrusco", "vino dulce", "moscatel", "vino fino", "manzanilla de sanlucar", "jerez"),
        "Cerveza" to listOf("clara", "clara de limon", "botellin", "tercio de cerveza", "cerveza con limon", "radler"),
        "Vermut / tinto de verano" to listOf("martini", "aperol", "spritz", "rebujito"),
        "Cubata / destilado" to listOf("mojito", "caipirinha", "coctel", "cocktail", "cubalibre", "cuba libre", "destornillador", "margarita", "pina colada", "daiquiri"),
        "Chupito / licor" to listOf("crema de orujo", "licor de hierbas", "hierbas", "limoncello", "anis", "baileys", "carajillo", "mistela"),
        "Pomelo" to listOf("pomelos"),
        "Azúcar" to listOf("chuche", "chuches", "gominola", "caramelo", "regaliz", "piruleta", "golosina", "azucar moreno", "panela", "sirope"),
        "Chocolate negro" to listOf("chocolate con leche", "chocolate blanco", "bombon", "bombones", "onza de chocolate", "chocolate a la taza", "kit kat", "kinder"),
        "Galletas" to listOf("galletas maria", "galleta maria", "galletas de chocolate", "oreo", "tostarica", "digestive"),
        "Bollería" to listOf(
            "tarta de queso", "cheesecake", "tiramisu", "brownie", "gofre", "crepe", "creps", "tortitas", "tortita",
            "turron", "polvoron", "mantecado", "roscon", "torrija", "rosquilla", "bunuelo", "ensaimada", "sobao",
            "mantecada", "muffin", "cupcake", "berlina", "cuerno", "milhojas", "profiterol", "suizo", "bollo",
            "bolleria industrial", "phoskito", "pantera rosa", "tarta de manzana", "tarta de chocolate", "coulant",
            "mazapan", "panettone", "pestino", "leche frita", "pionono", "teja", "carquinyoli", "carquinolis"
        ),
        "Mayonesa" to listOf("salsa tartara", "salsa de yogur", "tzatziki"),
        "Tomate frito / ketchup" to listOf("salsa brava", "salsa barbacoa", "tomate triturado", "salsa de tomate casera"),
        "Verduras variadas" to listOf("verduras al vapor", "verduras a la plancha", "verduras al horno", "verduras asadas", "salteado de verduras", "crudites"),
        "Crema / puré de verduras" to listOf("crema de zanahoria", "crema de champinones", "crema de marisco", "crema de verdura"),
        "Pisto" to listOf("escalivada", "pisto manchego"),
        "Salmorejo" to listOf("porra antequerana"),
        "Paella" to listOf("arroz negro", "arroz caldoso", "arroz meloso", "arroz con pollo", "arroz tres delicias", "arroz frito", "fideua", "arroz al horno", "arroz con costra", "arroz de marisco", "paella de marisco", "paella valenciana"),
        "Cocido" to listOf("escudella", "cocido montanes", "olla", "puchero andaluz"),
        "Sopa / caldo" to listOf("sopa de fideos", "sopa de pescado", "sopa de cocido", "caldo de pollo", "sopa de ajo", "sopa castellana", "sopa de marisco", "caldo de verduras"),
        "Berenjena rellena" to listOf("pimientos rellenos", "pimiento relleno", "calabacin relleno", "calabacines rellenos"),
        "Empanada" to listOf("samosa", "empanada gallega", "hojaldre"),
        "Lasaña / canelones" to listOf("musaka", "moussaka"),
        "Pizza" to listOf("calzone", "pizza margarita", "pizza barbacoa", "pizza cuatro quesos"),
        "Fruta variada" to listOf("frutas", "fruta de temporada", "fruta troceada"),
        "Cacao soluble" to listOf("nesquick", "cola-cao")
    )

    /** Bebidas de la tabla base (la lata o la botella son de bebida). */
    val drinks: Set<String> = setOf("Café", "Café con leche", "Zumo", "Agua / infusión", "Refresco", "Leche", "Pomelo", "Arándano rojo")

    val foods: List<Food> = listOf(
        // --- Verduras de hoja y hierbas (influencia alta o media) ---
        Food("Canónigos", 150.0, 50.0, synonyms = listOf("canonigo", "ensalada de canonigos", "valeriana"), estimated = true),
        Food("Endivias", 231.0, 80.0, unit = 80.0, synonyms = listOf("endivia")),
        Food("Radicchio / achicoria", 255.0, 50.0, synonyms = listOf("radicchio", "achicoria", "achicoria roja")),
        Food("Brotes tiernos / mezclum", 150.0, 50.0, synonyms = listOf("brotes tiernos", "mezclum", "mezclun", "brotes verdes", "ensalada de brotes"), estimated = true),
        Food("Borrajas", 150.0, 200.0, synonyms = listOf("borraja", "borrajas con patatas"), estimated = true),
        Food("Hojas de mostaza", 257.0, 100.0, synonyms = listOf("hojas de mostaza", "mostaza verde")),
        Food("Diente de león", 778.0, 50.0, synonyms = listOf("diente de leon")),
        Food("Ortigas", 498.0, 50.0, synonyms = listOf("ortiga")),
        Food("Hojas de remolacha", 400.0, 100.0, synonyms = listOf("hojas de remolacha")),
        Food("Bimi / brocolini", 140.0, 150.0, synonyms = listOf("bimi", "brocolini")),
        Food("Romanesco", 90.0, 150.0, synonyms = listOf("romanesco", "col romanesco"), estimated = true),
        Food("Col china / pak choi", 45.0, 150.0, synonyms = listOf("col china", "pak choi", "bok choy", "repollo chino")),
        Food("Tomillo seco", 1715.0, 1.0, synonyms = listOf("tomillo")),
        Food("Hierbas provenzales", 600.0, 1.0, synonyms = listOf("hierbas provenzales", "finas hierbas", "hierbas aromaticas"), estimated = true),
        Food("Pimentón", 80.0, 2.0, synonyms = listOf("pimenton", "paprika")),
        Food("Curry en polvo", 100.0, 2.0, synonyms = listOf("curry en polvo")),
        Food("Canela", 31.0, 1.0, synonyms = listOf("canela")),
        Food("Comino / especias", 5.0, 1.0, synonyms = listOf("comino", "nuez moscada", "jengibre", "azafran", "colorante")),
        Food("Mostaza", 1.4, 10.0, synonyms = listOf("mostaza", "mostaza de dijon")),

        // --- Otras hortalizas ---
        Food("Hinojo", 63.0, 100.0, synonyms = listOf("hinojo")),
        Food("Chirivía", 22.0, 100.0, synonyms = listOf("chirivia")),
        Food("Nabo", 0.1, 100.0, unit = 120.0, synonyms = listOf("nabo")),
        Food("Rábanos", 1.3, 30.0, unit = 10.0, synonyms = listOf("rabano", "rabanito")),
        Food("Remolacha", 0.2, 80.0, unit = 80.0, synonyms = listOf("remolacha")),
        Food("Boniato", 2.3, 200.0, unit = 200.0, synonyms = listOf("boniato", "batata", "moniato")),
        Food("Yuca", 1.9, 150.0, synonyms = listOf("yuca", "mandioca")),
        Food("Okra", 31.0, 100.0, synonyms = listOf("okra", "quimbombo")),
        Food("Cardo", 15.0, 200.0, synonyms = listOf("cardo"), estimated = true),
        Food("Ajetes / ajo tierno", 47.0, 30.0, synonyms = listOf("ajete", "ajo tierno", "ajos tiernos"), estimated = true),
        Food("Guindilla / chile", 14.0, 5.0, unit = 5.0, synonyms = listOf("guindilla", "chile", "jalapeno", "cayena")),
        Food("Germinados", 33.0, 30.0, synonyms = listOf("germinado", "brotes de soja", "soja germinada", "alfalfa", "brotes de alfalfa")),
        Food("Algas", 50.0, 10.0, synonyms = listOf("alga", "nori", "wakame", "kombu", "espirulina"), estimated = true),
        Food("Alcaparras", 25.0, 10.0, synonyms = listOf("alcaparra", "alcaparron")),
        Food("Pepinillos / encurtidos", 48.0, 30.0, unit = 10.0, synonyms = listOf("pepinillo", "encurtido", "banderilla", "cebolletas en vinagre")),
        Food("Chucrut / kimchi", 25.0, 50.0, synonyms = listOf("chucrut", "kimchi"), estimated = true),
        Food("Tofu / seitán", 2.4, 100.0, synonyms = listOf("tofu", "seitan", "tempeh")),

        // --- Fruta ---
        Food("Albaricoque", 3.3, 40.0, unit = 40.0, synonyms = listOf("albaricoque", "damasco")),
        Food("Chirimoya", 2.0, 200.0, unit = 250.0, synonyms = listOf("chirimoya"), estimated = true),
        Food("Papaya", 2.6, 150.0, synonyms = listOf("papaya")),
        Food("Maracuyá", 0.7, 30.0, unit = 30.0, synonyms = listOf("maracuya", "fruta de la pasion")),
        Food("Limón / lima", 0.0, 30.0, unit = 100.0, synonyms = listOf("limon", "lima", "zumo de limon")),
        Food("Coco", 0.2, 30.0, synonyms = listOf("coco", "leche de coco")),
        Food("Caqui", 2.6, 170.0, unit = 170.0, synonyms = listOf("caqui", "kaki", "persimon")),
        Food("Níspero", 0.0, 100.0, unit = 30.0, synonyms = listOf("nispero"), estimated = true),
        Food("Membrillo", 3.0, 30.0, synonyms = listOf("membrillo", "dulce de membrillo"), estimated = true),
        Food("Grosellas", 11.0, 50.0, synonyms = listOf("grosella")),
        Food("Frutos rojos", 15.0, 100.0, synonyms = listOf("frutos rojos", "frutos del bosque"), estimated = true),
        Food("Lichis / guayaba", 1.5, 100.0, synonyms = listOf("lichi", "guayaba", "pitahaya", "kumquat", "carambola"), estimated = true),
        Food("Dátiles", 2.7, 30.0, unit = 8.0, synonyms = listOf("datil")),
        Food("Pasas", 3.5, 30.0, synonyms = listOf("pasa", "uva pasa", "uvas pasas")),
        Food("Orejones", 3.1, 30.0, unit = 8.0, synonyms = listOf("orejon", "albaricoque seco")),
        Food("Fruta deshidratada", 10.0, 30.0, synonyms = listOf("fruta deshidratada", "fruta seca"), estimated = true),

        // --- Frutos secos y semillas ---
        Food("Cacahuetes", 0.3, 30.0, synonyms = listOf("cacahuete", "mani", "crema de cacahuete", "mantequilla de cacahuete")),
        Food("Frutos secos variados", 8.0, 30.0, synonyms = listOf("frutos secos", "frutos secos variados", "coctel de frutos secos"), estimated = true),
        Food("Pipas de girasol", 0.0, 30.0, synonyms = listOf("pipa", "pipas de girasol")),
        Food("Pipas de calabaza", 7.3, 30.0, synonyms = listOf("pipas de calabaza")),
        Food("Semillas", 4.0, 15.0, synonyms = listOf("semilla", "chia", "semillas de chia", "lino", "linaza", "sesamo", "ajonjoli", "tahini", "tahina"), estimated = true),

        // --- Cereales ---
        Food("Tortitas de arroz / maíz", 0.0, 10.0, unit = 10.0, synonyms = listOf("tortitas de arroz", "tortita de arroz", "tortitas de maiz", "tortita de maiz")),
        Food("Harina / sémola", 0.3, 50.0, synonyms = listOf("harina", "semola", "maicena")),
        Food("Palomitas", 4.0, 30.0, synonyms = listOf("palomitas", "palomita", "popcorn")),
        Food("Barrita de cereales", 5.0, 25.0, unit = 25.0, synonyms = listOf("barrita", "barrita de cereales", "barrita energetica", "barrita de proteinas"), estimated = true),
        Food("Crema de cacao", 5.0, 20.0, synonyms = listOf("crema de cacao", "nutella", "nocilla"), estimated = true),

        // --- Carnes ---
        Food("Cordero", 3.6, 150.0, unit = 150.0, synonyms = listOf("cordero", "lechazo", "chuletillas", "chuletilla", "cabrito", "paletilla")),
        Food("Conejo", 1.0, 150.0, synonyms = listOf("conejo", "liebre"), estimated = true),
        Food("Pato", 5.0, 150.0, synonyms = listOf("pato", "magret"), estimated = true),
        Food("Hígado", 3.0, 120.0, synonyms = listOf("higado", "higadillos", "higado de pollo", "higado de ternera")),
        Food("Casquería", 2.0, 200.0, synonyms = listOf("callos", "mollejas", "sesos", "riñones", "rinones", "oreja", "manitas", "morro"), estimated = true),
        Food("Rabo de toro", 3.0, 250.0, synonyms = listOf("rabo de toro", "rabo"), estimated = true),
        Food("Albóndigas", 4.0, 200.0, unit = 30.0, synonyms = listOf("albondiga", "albondigas en salsa"), estimated = true),
        Food("Rebozados (escalope, san jacobo…)", 3.0, 150.0, unit = 120.0, synonyms = listOf(
            "escalope", "san jacobo", "flamenquin", "cachopo", "filete ruso", "milanesa", "pollo rebozado", "fingers de pollo"
        ), estimated = true),

        // --- Lácteos y bebidas vegetales ---
        Food("Nata", 9.0, 30.0, synonyms = listOf("nata", "nata montada", "nata para cocinar", "crema de leche")),
        Food("Bebida vegetal", 1.0, 250.0, synonyms = listOf(
            "bebida vegetal", "leche de soja", "bebida de soja", "leche de avena", "bebida de avena", "leche de almendras",
            "bebida de almendras", "leche de arroz", "bebida de arroz"
        ), drink = true, estimated = true),

        // --- Bebidas ---
        Food("Batido verde", 150.0, 250.0, synonyms = listOf("batido verde", "smoothie verde", "zumo verde", "batido de espinacas", "batido detox"), drink = true, estimated = true),
        Food("Cerveza sin alcohol", 0.0, 330.0, unit = 330.0, synonyms = listOf("cerveza sin alcohol", "cerveza sin", "cerveza tostada sin alcohol"), drink = true),
        Food("Vino sin alcohol", 0.4, 100.0, unit = 100.0, synonyms = listOf("vino sin alcohol"), drink = true),

        // --- Salsas ---
        Food("Pesto", 150.0, 20.0, synonyms = listOf("pesto", "salsa pesto", "pasta al pesto"), estimated = true),
        Food("Salsa verde", 300.0, 20.0, synonyms = listOf("salsa verde", "merluza en salsa verde"), estimated = true),
        Food("Chimichurri", 400.0, 10.0, synonyms = listOf("chimichurri"), estimated = true),
        Food("Mojo verde", 250.0, 15.0, synonyms = listOf("mojo verde", "mojo de cilantro"), estimated = true),
        Food("Mojo rojo", 20.0, 15.0, synonyms = listOf("mojo", "mojo rojo", "mojo picon"), estimated = true),
        Food("Salsa de soja", 0.0, 10.0, synonyms = listOf("salsa de soja", "soja salada", "teriyaki")),
        Food("Bechamel", 2.0, 50.0, synonyms = listOf("bechamel", "besamel"), estimated = true),

        // --- Platos ---
        Food("Espinacas con garbanzos", 150.0, 250.0, synonyms = listOf("espinacas con garbanzos", "garbanzos con espinacas"), estimated = true),
        Food("Espinacas a la crema", 200.0, 200.0, synonyms = listOf("espinacas a la crema", "crema de espinacas", "espinacas con bechamel"), estimated = true),
        Food("Tortilla de espinacas", 120.0, 150.0, synonyms = listOf("tortilla de espinacas", "revuelto de espinacas"), estimated = true),
        Food("Caldo gallego", 80.0, 300.0, synonyms = listOf("caldo gallego", "caldo de grelos"), estimated = true),
        Food("Potaje", 40.0, 300.0, synonyms = listOf("potaje", "potaje de vigilia", "potaje de garbanzos"), estimated = true),
        Food("Pote / cocido de berza", 40.0, 350.0, synonyms = listOf("pote", "pote asturiano", "cocido de berza", "berza jerezana"), estimated = true),
        Food("Tabulé", 120.0, 150.0, synonyms = listOf("tabule", "tabbouleh"), estimated = true),
        Food("Ensalada césar", 60.0, 200.0, synonyms = listOf("ensalada cesar"), estimated = true),
        Food("Ensalada de tomate", 10.0, 150.0, synonyms = listOf("ensalada de tomate", "pipirrana", "ensalada de tomate y cebolla"), estimated = true),
        Food("Ensalada de pasta / arroz", 10.0, 200.0, synonyms = listOf("ensalada de pasta", "ensalada de arroz", "ensalada de patata", "patatas alinadas", "ensalada campera"), estimated = true),
        Food("Crema de calabaza / calabacín", 4.0, 250.0, synonyms = listOf("crema de calabaza", "crema de calabacin", "pure de calabaza", "pure de calabacin"), estimated = true),
        Food("Crema de puerros", 25.0, 250.0, synonyms = listOf("crema de puerros", "crema de puerro", "vichyssoise", "porrusalda"), estimated = true),
        Food("Ajoblanco", 1.0, 200.0, synonyms = listOf("ajoblanco"), estimated = true),
        Food("Huevos rotos", 4.0, 250.0, synonyms = listOf("huevos rotos", "huevos estrellados"), estimated = true),
        Food("Huevos a la flamenca", 10.0, 250.0, synonyms = listOf("huevos a la flamenca"), estimated = true),
        Food("Migas", 3.0, 200.0, synonyms = listOf("migas", "gachas"), estimated = true),
        Food("Guiso de pescado", 3.0, 300.0, synonyms = listOf("marmitako", "zarzuela", "zarzuela de pescado", "suquet", "caldereta", "bullabesa"), estimated = true),
        Food("Wok / salteado oriental", 15.0, 300.0, synonyms = listOf("wok", "wok de verduras", "yakisoba", "tallarines chinos", "fideos chinos", "rollito de primavera", "rollitos de primavera", "pad thai", "noodles"), estimated = true),
        Food("Sushi", 3.0, 200.0, unit = 30.0, synonyms = listOf("sushi", "maki", "nigiri", "sashimi", "uramaki", "california roll"), estimated = true),
        Food("Ramen", 5.0, 400.0, synonyms = listOf("ramen"), estimated = true),
        Food("Curry (plato)", 8.0, 300.0, synonyms = listOf("curry", "pollo al curry", "curry de pollo", "curry de verduras", "tikka masala"), estimated = true),
        Food("Poke", 15.0, 350.0, synonyms = listOf("poke", "poke bowl", "buddha bowl"), estimated = true),
        Food("Kebab", 10.0, 300.0, unit = 300.0, synonyms = listOf("kebab", "doner", "durum", "shawarma", "gyros"), estimated = true),
        Food("Comida mexicana", 6.0, 250.0, unit = 120.0, synonyms = listOf("burrito", "fajita", "taco", "quesadilla", "enchilada", "nachos", "chili con carne"), estimated = true),
        Food("Perrito caliente", 3.0, 150.0, unit = 150.0, synonyms = listOf("perrito caliente", "perrito", "hot dog"), estimated = true),
        Food("Falafel", 6.0, 100.0, unit = 20.0, synonyms = listOf("falafel"), estimated = true)
    )
}
