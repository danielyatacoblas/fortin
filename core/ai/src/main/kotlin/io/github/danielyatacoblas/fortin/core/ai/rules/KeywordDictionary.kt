package io.github.danielyatacoblas.fortin.core.ai.rules

import io.github.danielyatacoblas.fortin.core.model.SystemCategories

/**
 * Hand-written keyword table for Peru (brands + generic words). Own work, not copied from any
 * reference project. Order matters: the first category with a hit wins.
 */
object KeywordDictionary {
    val entries: List<Pair<String, Set<String>>> = listOf(
        SystemCategories.HEALTH to setOf(
            "inkafarma", "mifarma", "botica", "boticas", "farmacia", "clinica", "sanna", "auna", "dentista",
            "laboratorio", "medico", "consulta", "oncosalud", "salud", "hospital", "optica", "pacifico",
        ),
        SystemCategories.EDUCATION to setOf(
            "universidad", "upc", "pucp", "ulima", "utec", "colegio", "instituto", "curso", "udemy",
            "coursera", "platzi", "libreria", "crisol", "matricula", "pension", "academia", "taller",
        ),
        SystemCategories.UTILITIES to setOf(
            "enel", "sedapal", "calidda", "movistar", "claro", "entel", "bitel", "alquiler", "internet",
            "agua", "luz", "gas", "mantenimiento", "condominio", "recibo", "telefono",
        ),
        SystemCategories.TRANSPORT to setOf(
            "uber", "cabify", "didi", "indriver", "taxi", "metropolitano", "corredor", "bus", "combi",
            "grifo", "primax", "repsol", "pecsa", "petroperu", "gasolina", "estacionamiento", "peaje",
            "pasaje", "colectivo", "linea", "tren",
        ),
        SystemCategories.GROCERIES to setOf(
            "wong", "vea", "plazavea", "tottus", "vivanda", "makro", "mass", "mercado", "bodega",
            "minimarket", "supermercado", "oxxo", "tambo", "mayorsa", "abarrotes", "verduras", "frutas",
        ),
        SystemCategories.FOOD to setOf(
            "restaurante", "rest", "cafe", "cafeteria", "pollo", "polleria", "chifa", "cevicheria",
            "ceviche", "sangucheria", "bembos", "kfc", "mcdonalds", "burger", "pizza", "pizzeria",
            "starbucks", "rappi", "pedidosya", "menu", "almuerzo", "cena", "desayuno", "popeyes",
            "dunkin", "norkys", "lucha", "juane", "anticuchos", "helados",
        ),
        SystemCategories.ENTERTAINMENT to setOf(
            "cineplanet", "cinemark", "cine", "netflix", "spotify", "disney", "hbo", "steam",
            "playstation", "xbox", "teleticket", "joinnus", "concierto", "bar", "discoteca", "karaoke",
            "juego", "teatro",
        ),
        SystemCategories.SHOPPING to setOf(
            "falabella", "saga", "ripley", "oechsle", "zara", "mercadolibre", "amazon", "aliexpress",
            "promart", "sodimac", "maestro", "coolbox", "hiraoka", "tienda", "ropa", "zapatillas",
            "regalo", "hm", "shein", "temu",
        ),
    )

    fun match(tokens: List<String>): Pair<String, String>? {
        for ((category, words) in entries) {
            tokens.firstOrNull { it in words }?.let { return category to it }
        }
        return null
    }
}
