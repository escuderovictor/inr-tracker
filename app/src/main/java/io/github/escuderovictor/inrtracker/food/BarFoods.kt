package io.github.escuderovictor.inrtracker.food

/**
 * Carta de bar y cocina típica española: tapas, raciones, bocadillos, menú del día, platos
 * regionales, postres caseros y bebidas de barra.
 *
 * Casi todo son formas de nombrar alimentos que ya están en la tabla; lo nuevo va al final.
 * Vitamina K por 100 g APROXIMADA; los platos son estimaciones a partir de sus ingredientes.
 */
internal object BarFoods {

    val synonyms: Map<String, List<String>> = mapOf(
        // --- Pan, bocadillos y tostas ---
        "Pan" to listOf(
            "bocata", "pulga", "flauta", "pitufo", "telera", "hogaza", "pan gallego", "pan de pueblo", "canape",
            "talo", "pa amb tomaquet", "pan amb tomaquet", "pan con aceite", "rosquilletas", "pan de payes"
        ),
        "Bocadillo de carne" to listOf(
            "serranito", "pepito", "pepito de ternera", "chivito", "brascada", "campero", "montado de lomo",
            "bocadillo de lomo", "bocata de lomo", "pepito de lomo"
        ),
        "Plato combinado" to listOf("plato combinado", "combinado de huevo", "platos combinados"),

        // --- Patatas ---
        "Patata" to listOf(
            "patatas a la riojana", "patatas a la importancia", "patatas meneas", "patatas revolconas",
            "papas arrugadas", "patatas guisadas", "patatas con costillas"
        ),
        "Patatas fritas" to listOf("bravas", "patatas alioli", "patatas al alioli", "patatas deluxe", "patatas gajo", "patatillas", "patatas de churreria"),

        // --- Pescado y marisco ---
        "Pescado blanco" to listOf(
            "pescaito", "pescaito frito", "fritura de pescado", "fritura malaguena", "pescado frito", "cazon",
            "kokotxas", "cocochas", "ajoarriero", "ajo arriero", "atascaburras", "esqueixada", "sancocho",
            "all i pebre", "anguila", "rape alangostado", "pijota", "japuta", "urta", "rosada",
            "soldaditos de pavia", "brotola", "bacaladitos", "bacalao rebozado", "merluza rebozada"
        ),
        "Pescado azul" to listOf(
            "espeto", "espeto de sardinas", "boquerones fritos", "sardinas asadas", "verdel", "xarda",
            "matrimonio", "hueva", "huevas de merluza", "anchoas del cantabrico"
        ),
        "Atún" to listOf("mojama", "salazones", "tataki de atun", "atun rojo", "bonito del norte"),
        "Gambas / marisco" to listOf(
            "tigre", "mejillones tigre", "camaron", "quisquilla", "galera", "txangurro", "pulpo a feira",
            "coquina", "chirla", "tellina", "langosta", "bogavante", "canailla", "ortiguilla", "erizo",
            "erizos de mar", "bigaro", "angula", "mariscada", "salpicon de marisco", "salpicon",
            "tortillitas de camarones", "tortillita de camarones", "centollo", "caldereta de langosta",
            "bocadillo de calamares", "bocata de calamares", "calamares fritos", "chipirones a la plancha",
            "mejillones a la marinera", "almejas a la marinera", "gambas a la plancha", "gambas cocidas", "carabineros", "mejillones al vapor"
        ),

        // --- Carne y embutido ---
        "Embutido" to listOf(
            "chorizo criollo", "morcilla de burgos", "botillo", "zorza", "chicharron", "tabla de embutidos",
            "tabla de ibericos", "surtido de ibericos", "farinato", "androlla", "patatera", "morcon",
            "chorizo a la plancha", "choricitos", "salchichas"
        ),
        "Queso" to listOf(
            "tabla de quesos", "idiazabal", "tetilla", "queso de tetilla", "torta del casar", "mahon",
            "queso de mahon", "queso viejo", "queso semicurado", "queso tierno", "queso frito", "queso de oveja",
            "zamorano", "majorero", "san simon", "mato", "mel i mato", "queso asado", "queso a la plancha",
            "provolone", "queso fundido"
        ),
        "Cerdo" to listOf(
            "pincho moruno", "pinchos morunos", "moruno", "solomillo de cerdo", "magro", "magro con tomate",
            "carcamusas", "cochifrito", "lagarto", "abanico", "costillar", "carne de cerdo", "corteza",
            "cortezas de cerdo", "carne adobada", "lomo adobado", "cerdo iberico", "pluma iberica", "secreto iberico",
            "presa iberica", "chuleta de cerdo"
        ),
        "Ternera" to listOf(
            "carne mechada", "carne en salsa", "carne con tomate", "fricando", "estofado de ternera", "estofado",
            "ternera guisada", "churrasco", "picana", "steak tartar", "tartar", "carpaccio",
            "carne a la piedra", "lomo de vaca", "chuleta de vaca", "carne de ternera", "escalopines"
        ),
        "Pollo" to listOf("pepitoria", "pollo en pepitoria", "pollo al ast", "gallina", "pollo de corral", "capon", "pularda", "pollo asado con patatas"),
        "Cordero" to listOf("ternasco", "caldereta de cordero", "frite", "cabra", "carne de cabra", "chuletas de cordero", "pierna de cordero"),
        "Conejo" to listOf("conejo en salmorejo", "conejo con caracoles"),
        "Casquería" to listOf(
            "zarajos", "gallinejas", "entresijos", "criadillas", "lengua estofada", "lengua de ternera", "pata de cerdo", "manos de cerdo",
            "patitas de cerdo", "asadura", "chanfaina", "sangre encebollada", "sangre", "oreja a la plancha",
            "callos a la madrilena"
        ),
        "Hígado" to listOf("morteruelo", "higado encebollado"),
        "Huevo" to listOf("huevos rellenos", "duelos y quebrantos", "huevos con jamon", "huevos estrellados con jamon", "huevo a la plancha con patatas"),
        "Tortilla de patatas" to listOf("pincho de tortilla", "tortilla de patata con cebolla", "tortilla paisana", "tortilla sacromonte", "tortilla de bacalao", "tortilla de chorizo"),

        // --- Guisos, cuchara y arroces ---
        "Cocido" to listOf(
            "olla podrida", "cocido maragato", "cocido lebaniego", "cocido gallego", "olla gitana", "pringa",
            "ropa vieja", "puchero de garbanzos", "olla de garbanzos"
        ),
        "Alubias" to listOf(
            "fabes", "fabes con almejas", "alubias de tolosa", "caparrones", "mongetes", "empedrat",
            "olla ferroviaria", "alubias estofadas"
        ),
        "Habas" to listOf("michirones", "habitas", "habas con jamon", "habas a la catalana"),
        "Lentejas" to listOf("lentejas estofadas", "lentejas guisadas"),
        "Garbanzos" to listOf("garbanzos con bacalao", "garbanzos con callos", "garbanzos guisados"),
        "Paella" to listOf(
            "arroz a banda", "arroz del senyoret", "arroz del senorito", "arroz con bogavante", "arroz con conejo",
            "arroz con almejas", "arroz con setas", "arroz brut", "rossejat", "caldero", "paella mixta",
            "arroz con pollo y verduras", "arroz con marisco"
        ),
        "Pasta" to listOf("fideos a la cazuela", "galets", "macarrones gratinados", "espaguetis bolonesa", "espaguetis a la bolonesa"),
        "Lasaña / canelones" to listOf("canelons", "lasana de carne", "canelones de carne"),
        "Sopa / caldo" to listOf(
            "sopa de picadillo", "gazpachuelo", "sopa de cebolla", "sopa juliana", "caldo de pescado",
            "sopa de galets", "sopa de almendras", "sopa de arroz", "sopa de estrellitas", "sopa de letras"
        ),
        "Pisto" to listOf(
            "tumbet", "frit mallorqui", "piperrada", "zarangollo", "alboronia", "mojete", "titaina", "pericana",
            "esgarraet", "asadillo", "zorongollo", "pisto murciano", "pisto con huevo"
        ),
        "Migas" to listOf("gazpacho manchego", "gazpachos manchegos", "migas extremenas", "migas con huevo"),
        "Ensalada de tomate" to listOf("moje", "ensalada murciana", "remojon", "tomate alinado", "tomate con ventresca"),
        "Ensalada de pasta / arroz" to listOf("papas alinas", "ensalada malaguena", "ensalada de garbanzos", "ensalada de lentejas"),
        "Ensalada verde" to listOf("ensalada mediterranea", "ensalada completa", "ensalada de atun"),

        // --- Verduras ---
        "Pimiento" to listOf(
            "pimientos del padron", "pimientos de gernika", "gernika", "pimientos de lodosa", "piparra",
            "pimientos asados", "pimientos fritos", "pimientos del piquillo"
        ),
        "Lechuga" to listOf("cogollos de tudela", "cogollos con anchoas", "cogollo de tudela"),
        "Endivias" to listOf("xato", "endivias con roquefort"),
        "Champiñones / setas" to listOf("champi", "trompetas de la muerte", "colmenilla", "senderuela", "setas variadas", "parrillada de setas", "champinones al ajillo"),
        "Berenjena" to listOf("berenjenas con miel", "berenjenas fritas", "berenjena frita"),
        "Alcachofa" to listOf("alcachofas con jamon", "alcachofas fritas", "corazones de alcachofa"),
        "Aceitunas" to listOf("gilda", "gordal", "aceitunas gordales", "aceitunas alinadas", "aceitunas machacadas"),
        "Puerro" to listOf("puerros con vinagreta", "puerros gratinados"),

        // --- Salsas ---
        "Tomate frito / ketchup" to listOf("romesco", "salsa romesco", "salvitxada", "salsa americana", "salsa vizcaina"),
        "Sal / vinagre" to listOf("vinagreta"),

        // --- Postres y dulces ---
        "Bollería" to listOf(
            "tarta de santiago", "tocino de cielo", "tarta de la abuela", "tarta de whisky", "goxua", "pantxineta",
            "quesada", "quesada pasiega", "filloas", "frixuelos", "casadielles", "carbayones", "panellets",
            "coca de llanda", "coca de llardons", "fartons", "tortas de aceite", "torta de aceite", "yemas de santa teresa",
            "yemas de avila", "borrachuelos", "bizcocho borracho", "bartolillos", "frangollo", "frutas de aragon",
            "miguelitos", "pan de calatrava", "cocadas", "huesos de santo", "bunuelos de viento", "roscos",
            "roscos de vino", "pastel de cierva", "tarta de tres chocolates", "tarta de zanahoria", "flan de huevo casero",
            "carolinas", "bienmesabe", "alfajores", "pasteles", "pastelito", "bizcocho casero"
        ),
        "Galletas" to listOf("barquillo", "pastas de te", "pastas caseras"),
        "Postre lácteo" to listOf("flan de queso", "crema pastelera", "natillas caseras", "flan casero", "yogur casero"),
        "Helado" to listOf("tarta helada", "leche merengada", "copa de helado", "bola de helado"),
        "Empanada" to listOf(
            "hornazo", "pastel de carne", "volovanes", "vol au vent", "bollo prenao", "empanada de atun",
            "empanada de carne", "empanada de bonito", "empanada de zamburinas", "empanadillas de atun",
            "empanadilla de atun", "empanada de pollo", "empanada de bacalao"
        ),
        "Croquetas" to listOf(
            "croquetas de jamon", "croquetas de pollo", "croquetas de bacalao", "croquetas de cocido",
            "croquetas de boletus", "croquetas de setas", "croquetas de queso", "croquetas de marisco",
            "croquetas de gambas", "croquetas de chipirones", "croquetas de morcilla", "croquetas de rabo de toro",
            "croquetas caseras", "croquetas de la abuela"
        ),
        "Ensaladilla rusa" to listOf("marinera", "marineras", "ensaladilla de gambas", "ensaladilla de marisco"),

        // --- Bebidas de barra ---
        "Café" to listOf("cafe largo", "cafe corto", "cafe del tiempo", "cafe con hielo largo"),
        "Café con leche" to listOf("cafe cortado", "leche y leche", "cafe leche y leche", "barraquito", "lagrima", "cafe con leche de avena", "cafe con leche de soja"),
        "Agua / infusión" to listOf("poleo menta", "agua del grifo", "agua sin gas", "te helado"),
        "Refresco" to listOf("cola", "bitter kas", "bitter", "zarzaparrilla", "agua de cebada", "naranjada", "fanta de naranja", "fanta de limon", "seven up", "schweppes"),
        "Cerveza" to listOf(
            "zurito", "quinto", "pinta", "tubo", "cerveza de barril", "estrella galicia", "estrella damm", "mahou",
            "cruzcampo", "san miguel", "alhambra", "amstel", "heineken", "voll damm", "keler", "moritz", "ambar",
            "cerveza negra", "cerveza artesana", "cana de cerveza", "doble de cerveza"
        ),
        "Vino" to listOf(
            "chato", "txakoli", "chacoli", "ribeiro", "godello", "mencia", "tempranillo", "garnacha", "priorat",
            "valdepenas", "somontano", "rueda", "jumilla", "oloroso", "amontillado", "pedro ximenez", "palo cortado",
            "vino rancio", "vino de la casa", "vino de mesa", "vino espumoso"
        ),
        "Cubata / destilado" to listOf(
            "agua de valencia", "ron con cola", "ron con coca cola", "whisky con cola", "whisky con coca cola",
            "ginebra con tonica", "vodka con limon", "vodka con naranja", "copa de balon", "gin", "whisky con hielo"
        ),
        "Chupito / licor" to listOf(
            "sol y sombra", "licor de bellota", "ratafia", "hierbas ibicencas", "orujo de hierbas", "chupito de orujo",
            "chupito de hierbas", "chupito de tequila", "chupito de whisky", "chupito de ron", "chupito de vodka",
            "chupito de licor", "chupito de pacharan", "chupito de anis", "jagermeister", "jager", "queimada",
            "licor de cafe", "patxaran", "chupito de jager", "licor de manzana", "chupito de manzana"
        )
    )

    val foods: List<Food> = listOf(
        Food("Bocadillo de carne", 5.0, 250.0, unit = 250.0, synonyms = emptyList(), estimated = true),
        Food("Plato combinado", 4.0, 400.0, unit = 400.0, synonyms = emptyList(), estimated = true),
        Food("Lacón con grelos", 150.0, 350.0, synonyms = listOf("lacon con grelos"), estimated = true),
        Food("Caracoles", 0.1, 150.0, synonyms = listOf("caracol", "cabrilla", "burgao", "caracoles en salsa")),
        Food("Espárragos blancos", 6.0, 100.0, unit = 20.0, synonyms = listOf(
            "esparragos blancos", "esparrago blanco", "esparragos de navarra", "esparragos en conserva", "esparragos de lata"
        ), estimated = true),
        Food("Calçots", 50.0, 200.0, unit = 30.0, synonyms = listOf("calcot", "calsot", "calcotada"), estimated = true),
        Food("Gofio", 2.0, 30.0, synonyms = listOf("gofio", "gofio escaldado", "escaldon"), estimated = true),
        Food("Kikos / maíz frito", 1.0, 30.0, synonyms = listOf("kikos", "quicos", "maiz frito", "maiz tostado"), estimated = true),
        Food("Altramuces", 0.0, 50.0, synonyms = listOf("altramuz", "chocho"), estimated = true),
        Food("Caza (perdiz, codorniz…)", 1.0, 150.0, synonyms = listOf(
            "perdiz", "codorniz", "codornices", "faisan", "pichon", "venado", "ciervo", "jabali", "corzo",
            "carne de caza", "perdiz escabechada"
        ), estimated = true)
    )
}
