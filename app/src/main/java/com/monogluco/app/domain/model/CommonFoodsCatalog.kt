package com.monogluco.app.domain.model

import java.text.Normalizer

enum class FoodCategory(val label: String) {
    ALL("Todos"),
    BREAD_BAKERY("Pan y facturas"),
    GRAINS_MEALS("Cereales y comidas"),
    VEGETABLES("Vegetales"),
    FRUITS("Frutas"),
    DAIRY("Lácteos"),
    SWEETS_DRINKS("Dulces y bebidas")
}

data class CommonFoodItem(
    val id: String,
    val name: String,
    val emoji: String,
    val servingDescription: String,
    val carbsGramsPerServing: Double,
    val category: FoodCategory = FoodCategory.GRAINS_MEALS,
    val searchAliases: String = "",
    val isHighFat: Boolean = false
)

object CommonFoodsCatalog {
    val all: List<CommonFoodItem> = listOf(
        // LÁCTEOS
        CommonFoodItem("cf_leche", "Leche entera o descremada", "🥛", "1 taza (200 cc)", 10.0, FoodCategory.DAIRY),
        CommonFoodItem("cf_yogur_cereales", "Yogur descremado con cereales", "🥣", "1 pote (200 g)", 22.0, FoodCategory.DAIRY),
        CommonFoodItem("cf_yogur_frutas", "Yogur descremado con frutas", "🍓", "1 pote", 18.0, FoodCategory.DAIRY),
        CommonFoodItem("cf_yogur_saborizado", "Yogur descremado saborizado", "🥛", "1 pote", 10.0, FoodCategory.DAIRY),
        CommonFoodItem("cf_yogur_ser", "Yogur SER descremado", "🥛", "1 pote", 12.0, FoodCategory.DAIRY),
        CommonFoodItem("cf_postre_ser_choco", "Postre Ser de chocolate", "🍫", "1 pote (160 g)", 15.2, FoodCategory.DAIRY),
        CommonFoodItem("cf_postre_ser_vainilla", "Postre Ser de vainilla", "🍮", "1 pote (160 g)", 13.6, FoodCategory.DAIRY),

        // VEGETALES
        CommonFoodItem("cf_verdes_crudos", "Verdes crudos (lechuga, apio, repollo...)", "🥗", "1 plato hondo", 3.5, FoodCategory.VEGETABLES, searchAliases = "lechuga apio berro repollo radicheta ensalada"),
        CommonFoodItem("cf_verdes_cocidos", "Verdes cocidos (zapallitos, acelga, brócoli...)", "🥦", "1 taza cocidos", 10.0, FoodCategory.VEGETABLES, searchAliases = "zapallitos acelga brocoli coliflor chauchas espinaca"),
        CommonFoodItem("cf_tomate", "Tomate", "🍅", "1 unidad mediana (150–200 g)", 8.0, FoodCategory.VEGETABLES),
        CommonFoodItem("cf_otras_verduras", "Otras verduras (calabaza, zanahoria, cebolla...)", "🥕", "1 taza cocidos", 14.0, FoodCategory.VEGETABLES, searchAliases = "calabaza zanahoria remolacha cebolla zapallo"),
        CommonFoodItem("cf_papa_chica", "Papa, batata, choclo o mandioca (chica)", "🥔", "1 unidad chica (100 g)", 20.0, FoodCategory.VEGETABLES, searchAliases = "papa batata choclo mandioca pure"),
        CommonFoodItem("cf_papa_mediana", "Papa, batata, choclo o mandioca (mediana)", "🍠", "1 unidad mediana (200 g)", 40.0, FoodCategory.VEGETABLES, searchAliases = "papa batata choclo mandioca pure"),
        CommonFoodItem("cf_mandioca_100", "Mandioca (100 g)", "🥔", "100 g", 38.0, FoodCategory.VEGETABLES, searchAliases = "yuca mandioca"),

        // CEREALES, LEGUMBRES Y COMIDAS
        CommonFoodItem("cf_arroz", "Arroz blanco cocido", "🍚", "1 plato cocido (200 g / 70 g crudo)", 50.0, FoodCategory.GRAINS_MEALS, searchAliases = "arroz pocillo cafe"),
        CommonFoodItem("cf_fideos", "Fideos cocidos", "🍝", "≈ 200 g cocidos (70 g crudos)", 50.0, FoodCategory.GRAINS_MEALS, searchAliases = "pasta fideos tallarines"),
        CommonFoodItem("cf_ravioles", "Ravioles", "🥟", "1 plato playo (200 g / 24 u.)", 60.0, FoodCategory.GRAINS_MEALS, searchAliases = "media plancha pasta"),
        CommonFoodItem("cf_noquis", "Ñoquis", "🍝", "1 plato normal", 55.0, FoodCategory.GRAINS_MEALS, searchAliases = "pasta noquis"),
        CommonFoodItem("cf_polenta", "Polenta cocida", "🍲", "1 plato playo (280 g cocida / 70 g cruda)", 50.0, FoodCategory.GRAINS_MEALS),
        CommonFoodItem("cf_lentejas_legumbres", "Lentejas, porotos o garbanzos", "🫘", "½ plato playo", 30.0, FoodCategory.GRAINS_MEALS, searchAliases = "legumbres guiso lenteja poroto garbanzo"),
        CommonFoodItem("cf_tarta", "Masa de tarta", "🥧", "1 porción 2 tapas (40 g)", 18.0, FoodCategory.GRAINS_MEALS, searchAliases = "porcion de tarta pascualina"),
        CommonFoodItem("cf_empanada", "Masa de empanada", "🥟", "1 unidad", 13.5, FoodCategory.GRAINS_MEALS, searchAliases = "empanada empanadas tapa"),
        CommonFoodItem("cf_pizza_piedra", "Pizza a la piedra", "🍕", "2 porciones (50 g)", 22.5, FoodCategory.GRAINS_MEALS, searchAliases = "pizza fina", isHighFat = true),
        CommonFoodItem("cf_pizza_comun", "Pizza común", "🍕", "2 porciones (100 g)", 47.0, FoodCategory.GRAINS_MEALS, searchAliases = "pizza molde media masa", isHighFat = true),
        CommonFoodItem("cf_harina_mandioca", "Harina de mandioca", "🌾", "100 g", 86.0, FoodCategory.GRAINS_MEALS, searchAliases = "farina farofa almidon"),
        CommonFoodItem("cf_carne_asado", "Carne / Asado (sin guarnición)", "🥩", "1 porción (~180 g) · 0 g HC (alta en grasa)", 0.0, FoodCategory.GRAINS_MEALS, searchAliases = "asado bife vacio costilla chorizo pollo parrilla", isHighFat = true),
        CommonFoodItem("cf_miga", "Sándwich de miga", "🥪", "1 triple", 18.0, FoodCategory.GRAINS_MEALS, searchAliases = "sandwich miga"),
        CommonFoodItem("cf_hamburguesa", "Hamburguesa con pan", "🍔", "1 unidad simple", 32.0, FoodCategory.GRAINS_MEALS, isHighFat = true),
        CommonFoodItem("cf_pancho", "Pancho con pan", "🌭", "1 unidad (pan 50 g)", 31.0, FoodCategory.GRAINS_MEALS, searchAliases = "perro caliente salchicha", isHighFat = true),
        CommonFoodItem("cf_sushi", "Sushi", "🍣", "8 piezas", 42.0, FoodCategory.GRAINS_MEALS),
        CommonFoodItem("cf_taco", "Taco / Fajita", "🌮", "1 unidad", 22.0, FoodCategory.GRAINS_MEALS),

        // FRUTAS
        CommonFoodItem("cf_melon_sandia", "Melón o sandía", "🍉", "4 cubos (100 g)", 7.0, FoodCategory.FRUITS, searchAliases = "melon sandia"),
        CommonFoodItem("cf_fruta_chica", "Fruta chica (mandarina, kiwi, durazno)", "🍊", "1 unidad (100–120 g)", 10.0, FoodCategory.FRUITS, searchAliases = "mandarina kiwi durazno"),
        CommonFoodItem("cf_fruta_mediana", "Fruta mediana (pera, manzana, naranja)", "🍎", "1 unidad (200 g)", 20.0, FoodCategory.FRUITS, searchAliases = "pera manzana naranja"),
        CommonFoodItem("cf_manzana_grande", "Manzana grande", "🍎", "1 unidad (250 g)", 25.0, FoodCategory.FRUITS, searchAliases = "fruta grande"),
        CommonFoodItem("cf_banana", "Banana, uva (12 u.) o higo", "🍌", "1 unidad chica (90–100 g)", 24.0, FoodCategory.FRUITS, searchAliases = "banana uva uvas higo"),
        CommonFoodItem("cf_guayaba", "Guayaba chica", "🍈", "100 g", 12.0, FoodCategory.FRUITS),
        CommonFoodItem("cf_frutillas", "Frutillas frescas", "🍓", "15 unidades (150 g)", 18.0, FoodCategory.FRUITS, searchAliases = "fresas"),
        CommonFoodItem("cf_anana_diet", "Ananá en lata diet", "🍍", "2 unidades (150 g)", 13.2, FoodCategory.FRUITS, searchAliases = "pina anana"),
        CommonFoodItem("cf_durazno_diet", "Durazno en lata diet", "🍑", "2 mitades (150 g)", 7.95, FoodCategory.FRUITS),

        // PAN, GALLETITAS Y FACTURAS
        CommonFoodItem("cf_bizcochito", "Bizcochito", "🥐", "1 unidad (18–20 g HC)", 19.0, FoodCategory.BREAD_BAKERY, searchAliases = "bizcochitos bizcocho bizcochos don satur grasa", isHighFat = true),
        CommonFoodItem("cf_galletita_agua_chica", "Galletita de agua común o diet chica", "🍘", "1 unidad (4 g)", 2.5, FoodCategory.BREAD_BAKERY, searchAliases = "galletitas agua diet"),
        CommonFoodItem("cf_galletita_agua", "Galletita de agua", "🍘", "1 unidad (6 g)", 4.5, FoodCategory.BREAD_BAKERY, searchAliases = "galletitas agua criollitas"),
        CommonFoodItem("cf_galletita_salvado", "Galletita de salvado o agua grande", "🍘", "1 unidad (7 g)", 5.0, FoodCategory.BREAD_BAKERY, searchAliases = "galletitas salvado grandes"),
        CommonFoodItem("cf_galleta_marinera", "Galleta marinera chica", "🥨", "1 unidad (10 g)", 7.6, FoodCategory.BREAD_BAKERY, searchAliases = "marinera"),
        CommonFoodItem("cf_galleta_dulce_chica", "Galleta dulce chica", "🍪", "1 unidad (5 g)", 4.0, FoodCategory.BREAD_BAKERY, searchAliases = "galletitas dulces"),
        CommonFoodItem("cf_galleta_dulce_rellena", "Galleta dulce doble con relleno", "🍪", "1 unidad (14 g)", 10.0, FoodCategory.BREAD_BAKERY, searchAliases = "galletitas rellenas oreo"),
        CommonFoodItem("cf_galleta_arroz", "Galleta Tosti de arroz", "🍘", "2 unidades (10 g)", 7.8, FoodCategory.BREAD_BAKERY, searchAliases = "tosti arroz galletas de arroz"),
        CommonFoodItem("cf_pan_lactal", "Pan lactal", "🍞", "2 rebanadas (50 g)", 26.5, FoodCategory.BREAD_BAKERY, searchAliases = "pan de molde lactal"),
        CommonFoodItem("cf_pan_lactal_integral", "Pan lactal integral", "🍞", "2 rebanadas (50 g)", 25.5, FoodCategory.BREAD_BAKERY, searchAliases = "pan integral salvado molde"),
        CommonFoodItem("cf_pan", "Pan francés (miñón)", "🥖", "1 miñón (30 g)", 18.0, FoodCategory.BREAD_BAKERY, searchAliases = "pan frances minon rodaja"),
        CommonFoodItem("cf_pancito_salvado", "Pancito de salvado", "🥖", "1 unidad (30 g)", 15.0, FoodCategory.BREAD_BAKERY, searchAliases = "pan salvado"),
        CommonFoodItem("cf_pan_arabe", "Pan árabe", "🫓", "1 unidad (36 g)", 24.0, FoodCategory.BREAD_BAKERY, searchAliases = "pan arabe pita"),
        CommonFoodItem("cf_pan_panchos", "Pan de panchos", "🌭", "1 unidad (50 g)", 31.0, FoodCategory.BREAD_BAKERY),
        CommonFoodItem("cf_chipa", "Chipa redondas", "🧀", "3 unidades (50 g)", 31.0, FoodCategory.BREAD_BAKERY, searchAliases = "chipa chipas chipacito", isHighFat = true),
        CommonFoodItem("cf_medialuna_grasa", "Medialuna de grasa", "🥐", "1 unidad (30 g)", 14.0, FoodCategory.BREAD_BAKERY, searchAliases = "medialuna facturas", isHighFat = true),
        CommonFoodItem("cf_medialuna_manteca", "Medialuna de manteca", "🥐", "1 unidad (40 g)", 22.0, FoodCategory.BREAD_BAKERY, searchAliases = "medialuna facturas", isHighFat = true),
        CommonFoodItem("cf_factura", "Factura con dulce de leche", "🥐", "1 unidad", 19.0, FoodCategory.BREAD_BAKERY, searchAliases = "facturas panaderia", isHighFat = true),
        CommonFoodItem("cf_bay_biscuit", "Bay-biscuit / Vainilla", "🍪", "2 unidades", 20.0, FoodCategory.BREAD_BAKERY, searchAliases = "bay biscuit vainillas"),
        CommonFoodItem("cf_budin_ingles", "Budín Inglés", "🍰", "2 rebanadas (60 g)", 34.0, FoodCategory.BREAD_BAKERY, searchAliases = "budin"),
        CommonFoodItem("cf_pan_dulce", "Pan dulce", "🍞", "1 porción (70 g)", 40.0, FoodCategory.BREAD_BAKERY),

        // DULCES, POSTRES Y BEBIDAS
        CommonFoodItem("cf_mermelada_diet", "Mermelada Diet (Canale o Arco)", "🍓", "1 cucharadita de té (10 g)", 3.0, FoodCategory.SWEETS_DRINKS, searchAliases = "mermelada light diet"),
        CommonFoodItem("cf_dulce_batata", "Dulce de batata", "🍠", "1 porción (~50 g)", 38.0, FoodCategory.SWEETS_DRINKS),
        CommonFoodItem("cf_dulce_batata_diet", "Dulce de batata diet", "🍠", "1 porción (~50 g)", 25.2, FoodCategory.SWEETS_DRINKS),
        CommonFoodItem("cf_dulce_guayaba", "Dulce de guayaba", "🍬", "1 porción (50 g · 35–40 g HC)", 37.5, FoodCategory.SWEETS_DRINKS, searchAliases = "guayabada"),
        CommonFoodItem("cf_dulce_membrillo_diet", "Dulce de membrillo diet", "🍬", "1 porción", 18.0, FoodCategory.SWEETS_DRINKS),
        CommonFoodItem("cf_miel", "Miel", "🍯", "1 cucharadita de té (10 g)", 8.5, FoodCategory.SWEETS_DRINKS),
        CommonFoodItem("cf_alfajor_simple", "Alfajor de dulce de leche y chocolate", "🍪", "1 unidad (50 g)", 30.0, FoodCategory.SWEETS_DRINKS, searchAliases = "alfajor simple ddl", isHighFat = true),
        CommonFoodItem("cf_alfajor_ser", "Alfajor SER", "🍪", "1 unidad (48 g)", 31.8, FoodCategory.SWEETS_DRINKS, searchAliases = "alfajor diet ser"),
        CommonFoodItem("cf_alfajor_triple", "Alfajor triple", "🍫", "1 alfajor triple", 45.0, FoodCategory.SWEETS_DRINKS, isHighFat = true),
        CommonFoodItem("cf_chocolate_taza", "Chocolate de taza", "🍫", "1 barrita (25 g)", 15.0, FoodCategory.SWEETS_DRINKS, isHighFat = true),
        CommonFoodItem("cf_flan", "Flan casero", "🍮", "1 compotera", 25.0, FoodCategory.SWEETS_DRINKS, searchAliases = "flan"),
        CommonFoodItem("cf_flan_choco_diet", "Flan Royal Chocolate diet", "🍮", "1 compotera", 9.9, FoodCategory.SWEETS_DRINKS),
        CommonFoodItem("cf_flan_vainilla_diet", "Flan Royal diet de vainilla", "🍮", "1 compotera", 15.92, FoodCategory.SWEETS_DRINKS),
        CommonFoodItem("cf_helado_agua", "Helado de agua", "🍧", "1 palito", 19.0, FoodCategory.SWEETS_DRINKS, searchAliases = "palito helado"),
        CommonFoodItem("cf_helado", "Helado de crema", "🍨", "2 bochas chicas (100 g · 20–22 g HC)", 21.0, FoodCategory.SWEETS_DRINKS, searchAliases = "helado bochas crema", isHighFat = true),
        CommonFoodItem("cf_cono_vainilla", "Cono de vainilla", "🍦", "1 unidad (115 g)", 30.2, FoodCategory.SWEETS_DRINKS, searchAliases = "helado cono cucurucho", isHighFat = true),
        CommonFoodItem("cf_panqueque", "Panqueque", "🥞", "25 g (1 unidad)", 7.0, FoodCategory.SWEETS_DRINKS),
        CommonFoodItem("cf_torta", "Porción de torta", "🍰", "1 porción mediana", 45.0, FoodCategory.SWEETS_DRINKS, isHighFat = true),
        CommonFoodItem("cf_chizitos", "Chizitos Kellogs", "🧀", "1 taza (30 g)", 16.8, FoodCategory.SWEETS_DRINKS, searchAliases = "snacks chizitos", isHighFat = true),
        CommonFoodItem("cf_nueces", "Nueces", "🥜", "5 unidades", 7.5, FoodCategory.SWEETS_DRINKS, searchAliases = "frutos secos", isHighFat = true),
        CommonFoodItem("cf_gaseosa", "Gaseosa común", "🥤", "1 vaso grande (200 cc)", 20.0, FoodCategory.SWEETS_DRINKS, searchAliases = "coca sprite fanta bebida"),
        CommonFoodItem("cf_gaseosa_diet", "Gaseosa diet / zero", "🥤", "1 vaso grande (0 g HC)", 0.0, FoodCategory.SWEETS_DRINKS, searchAliases = "coca zero light diet"),
        CommonFoodItem("cf_jugo", "Jugo exprimido", "🍊", "1 vaso (250 ml)", 25.0, FoodCategory.SWEETS_DRINKS),
        CommonFoodItem("cf_cerveza", "Cerveza", "🍺", "1 pinta (450 ml)", 18.0, FoodCategory.SWEETS_DRINKS)
    )

    private val DIACRITICS_REGEX = Regex("\\p{Mn}+")

    private fun normalize(value: String): String =
        Normalizer.normalize(value.trim().lowercase(), Normalizer.Form.NFD)
            .replace(DIACRITICS_REGEX, "")

    fun search(query: String, category: FoodCategory = FoodCategory.ALL): List<CommonFoodItem> {
        val clean = normalize(query)
        val byCategory = if (category == FoodCategory.ALL) all else all.filter { it.category == category }
        if (clean.isEmpty()) return byCategory
        return byCategory.filter {
            normalize(it.name).contains(clean) ||
                normalize(it.servingDescription).contains(clean) ||
                normalize(it.searchAliases).contains(clean)
        }
    }
}
