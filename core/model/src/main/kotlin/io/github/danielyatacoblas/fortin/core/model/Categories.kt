package io.github.danielyatacoblas.fortin.core.model

/** Built-in categories. Ids are stable: rules, Nano prompts and backups refer to them. */
object SystemCategories {
    const val FOOD = "food"
    const val GROCERIES = "groceries"
    const val TRANSPORT = "transport"
    const val UTILITIES = "utilities"
    const val HEALTH = "health"
    const val ENTERTAINMENT = "entertainment"
    const val SHOPPING = "shopping"
    const val EDUCATION = "education"
    const val OTHER = "other"

    val all: List<Category> = listOf(
        Category(FOOD, "Comida y restaurantes", "restaurant", 0xFFE57373, isSystem = true),
        Category(GROCERIES, "Supermercado", "shopping_cart", 0xFF81C784, isSystem = true),
        Category(TRANSPORT, "Transporte", "directions_bus", 0xFF64B5F6, isSystem = true),
        Category(UTILITIES, "Vivienda y servicios", "home", 0xFFFFB74D, isSystem = true),
        Category(HEALTH, "Salud", "local_hospital", 0xFFF06292, isSystem = true),
        Category(ENTERTAINMENT, "Ocio", "movie", 0xFFBA68C8, isSystem = true),
        Category(SHOPPING, "Compras", "shopping_bag", 0xFF4DB6AC, isSystem = true),
        Category(EDUCATION, "Educación", "school", 0xFF7986CB, isSystem = true),
        Category(OTHER, "Otros", "category", 0xFF90A4AE, isSystem = true),
    )

    val ids: Set<String> = all.mapTo(linkedSetOf()) { it.id }

    fun byId(id: String): Category = all.firstOrNull { it.id == id } ?: all.last()
}
