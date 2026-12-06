package uz.muzaffariy.btstask.presentation.feature.orderdetails

import org.jetbrains.compose.resources.StringResource
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.order_details_route_failed
import uz.muzaffariy.btstask.resources.order_details_route_not_found

/** String resource of an order details message. */
internal fun OrderDetailsMessage.toStringResource(): StringResource =
    when (this) {
        OrderDetailsMessage.RouteNotFound -> Res.string.order_details_route_not_found
        OrderDetailsMessage.RouteFailed -> Res.string.order_details_route_failed
    }
