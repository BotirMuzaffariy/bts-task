package uz.muzaffariy.btstask.presentation.mapper

import uz.muzaffariy.btstask.domain.model.DomainOrderM
import uz.muzaffariy.btstask.presentation.model.UiOrderM

/** Maps stored orders to [UiOrderM], used by the list and details screens. */
internal class OrderUiMapper {
    fun map(order: DomainOrderM): UiOrderM =
        UiOrderM(
            id = order.id,
            number = order.number.value,
            distanceMeters = order.distanceMeters,
            pickup = order.pickup.toUi(),
            dropoff = order.dropoff.toUi(),
        )

    fun map(orders: List<DomainOrderM>): List<UiOrderM> = orders.map(::map)
}
