package com.takeabreak.domain.model

data class Coordinates(val lat: Double, val lng: Double)

data class Business(
    val id: String,
    val name: String,
    val address: String,
    val neighborhood: String,
    val location: Coordinates,
    val openingHours: String,
    val category: BusinessCategory = BusinessCategory.OTHER,
)

// Tipo de comercio: define el ícono del premio y los filtros de Explorar
enum class BusinessCategory {
    COFFEE, BOOKS, ICE_CREAM, WELLNESS, BAKERY, GROCERY, OTHER;

    companion object {
        // Una categoría nueva del servidor que esta versión no conoce se muestra como OTHER
        fun fromName(name: String?): BusinessCategory = entries.firstOrNull { it.name == name } ?: OTHER
    }
}
