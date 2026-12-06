package uz.muzaffariy.btstask.presentation.feature.orderlist

import uz.muzaffariy.btstask.core.base.BaseEvent
import uz.muzaffariy.btstask.core.base.BaseIntent
import uz.muzaffariy.btstask.core.base.BaseState
import uz.muzaffariy.btstask.presentation.feature.orderlist.model.UiOrderM

internal data class OrderListState(
    val query: String = "",
    val isSearchActive: Boolean = false,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val orders: List<UiOrderM> = emptyList(),
) : BaseState {
    private val isContentEmpty: Boolean
        get() = !isLoading && !hasError && orders.isEmpty()

    /** No orders exist at all. */
    val isEmptyList: Boolean
        get() = isContentEmpty && query.isBlank()

    /** A search produced no matches. */
    val isNothingFound: Boolean
        get() = isContentEmpty && query.isNotBlank()
}

internal sealed interface OrderListIntent : BaseIntent {
    data object SearchOpened : OrderListIntent

    data class SearchQueryChanged(
        val query: String,
    ) : OrderListIntent

    data object SearchClosed : OrderListIntent

    data class OrderClicked(
        val orderId: Long,
    ) : OrderListIntent

    data object RetryClicked : OrderListIntent
}

internal sealed interface OrderListEvent : BaseEvent {
    data class NavigateToOrderDetails(
        val orderId: Long,
    ) : OrderListEvent
}
