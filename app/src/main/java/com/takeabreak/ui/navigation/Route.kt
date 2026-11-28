package com.takeabreak.ui.navigation

import kotlinx.serialization.Serializable

// Destinos de la app: primer uso, acceso, permisos, tres pestañas, detalle, canje y perfil
sealed interface Route {
    @Serializable data object Onboarding : Route
    @Serializable data object Access : Route
    @Serializable data object Permissions : Route
    @Serializable data object PermissionDenied : Route
    @Serializable data object Home : Route
    @Serializable data object Explore : Route
    @Serializable data object Activity : Route
    @Serializable data object Profile : Route
    @Serializable data object Redemptions : Route
    @Serializable data class RewardDetail(val id: String) : Route
    @Serializable data class Redeem(val id: String) : Route
    @Serializable data class Deliver(val id: String) : Route
    // Un canje ya hecho, abierto desde Mis canjes
    @Serializable data class Code(val id: String) : Route
}
