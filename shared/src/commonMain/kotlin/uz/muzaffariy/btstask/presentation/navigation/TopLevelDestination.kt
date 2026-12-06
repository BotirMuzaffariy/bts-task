package uz.muzaffariy.btstask.presentation.navigation

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.ic_tab_create_order
import uz.muzaffariy.btstask.resources.ic_tab_home
import uz.muzaffariy.btstask.resources.tab_create_order
import uz.muzaffariy.btstask.resources.tab_home

/** Destinations reachable from the bottom bar. */
internal enum class TopLevelDestination(
    val destination: Any,
    val label: StringResource,
    val icon: DrawableResource,
) {
    HOME(OrderListDestination, Res.string.tab_home, Res.drawable.ic_tab_home),
    CREATE_ORDER(CreateOrderDestination, Res.string.tab_create_order, Res.drawable.ic_tab_create_order),
}
