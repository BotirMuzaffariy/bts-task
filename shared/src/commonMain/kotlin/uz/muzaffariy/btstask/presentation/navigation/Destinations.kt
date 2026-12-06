package uz.muzaffariy.btstask.presentation.navigation

import kotlinx.serialization.Serializable

/** Type-safe navigation keys. `*Route` names are reserved for the screen composables that wire ViewModels. */
@Serializable
internal data object OrderListDestination

@Serializable
internal data object CreateOrderDestination

@Serializable
internal data class OrderDetailsDestination(
    val orderId: Long,
)
