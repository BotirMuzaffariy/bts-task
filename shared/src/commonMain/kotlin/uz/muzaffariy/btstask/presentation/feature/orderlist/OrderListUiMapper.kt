package uz.muzaffariy.btstask.presentation.feature.orderlist

import uz.muzaffariy.btstask.domain.model.DomainOrderM
import uz.muzaffariy.btstask.presentation.feature.orderlist.model.UiOrderM
import uz.muzaffariy.btstask.presentation.mapper.formatDistance
import uz.muzaffariy.btstask.presentation.mapper.toUi

/** Maps stored orders to the rows of the order list. */
internal class OrderListUiMapper {
    fun map(order: DomainOrderM): UiOrderM =
        UiOrderM(
            id = order.id,
            numberText = "$NUMBER_PREFIX${order.number.value}",
            distanceText = formatDistance(order.distanceMeters),
            pickup = order.pickup.toUi(),
            dropoff = order.dropoff.toUi(),
        )

    fun map(orders: List<DomainOrderM>): List<UiOrderM> = orders.map(::map)

    private companion object {
        const val NUMBER_PREFIX = "No. "
    }
}
