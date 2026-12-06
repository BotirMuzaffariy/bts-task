package uz.muzaffariy.btstask.presentation.feature.createorder

import org.jetbrains.compose.resources.StringResource
import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.presentation.mapper.formatDistance
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.create_order_message_address_not_found
import uz.muzaffariy.btstask.resources.create_order_message_fill_both_fields
import uz.muzaffariy.btstask.resources.create_order_message_geocoding_failed
import uz.muzaffariy.btstask.resources.create_order_message_location_timeout
import uz.muzaffariy.btstask.resources.create_order_message_route_failed
import uz.muzaffariy.btstask.resources.create_order_message_route_missing
import uz.muzaffariy.btstask.resources.create_order_message_route_not_found
import uz.muzaffariy.btstask.resources.create_order_message_save_failed

/** Translates between the domain and the create-order form. */
internal class CreateOrderUiMapper {
    fun mapDistance(route: DomainRouteM): String = formatDistance(route.distanceMeters)

    /** Text typed or resolved for a field becomes the address title; blank fields have no address. */
    fun toDomainAddress(field: AddressFieldState): DomainAddressM? {
        val point = field.point
        return if (point == null || field.text.isBlank()) {
            null
        } else {
            DomainAddressM(title = field.text.trim(), subtitle = field.subtitle, point = point)
        }
    }
}

internal fun CreateOrderMessage.toStringResource(): StringResource =
    when (this) {
        CreateOrderMessage.LocationTimeout -> Res.string.create_order_message_location_timeout
        CreateOrderMessage.AddressNotFound -> Res.string.create_order_message_address_not_found
        CreateOrderMessage.GeocodingFailed -> Res.string.create_order_message_geocoding_failed
        CreateOrderMessage.RouteNotFound -> Res.string.create_order_message_route_not_found
        CreateOrderMessage.RouteFailed -> Res.string.create_order_message_route_failed
        CreateOrderMessage.FillBothFields -> Res.string.create_order_message_fill_both_fields
        CreateOrderMessage.RouteMissing -> Res.string.create_order_message_route_missing
        CreateOrderMessage.SaveFailed -> Res.string.create_order_message_save_failed
    }
