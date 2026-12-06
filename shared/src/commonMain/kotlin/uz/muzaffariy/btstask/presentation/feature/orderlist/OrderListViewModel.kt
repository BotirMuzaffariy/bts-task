package uz.muzaffariy.btstask.presentation.feature.orderlist

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import uz.muzaffariy.btstask.core.base.BaseViewModel
import uz.muzaffariy.btstask.domain.repository.OrderRepository
import uz.muzaffariy.btstask.presentation.mapper.OrderUiMapper

private const val SEARCH_DEBOUNCE_MILLIS = 300L

internal class OrderListViewModel(
    private val orderRepository: OrderRepository,
    private val uiMapper: OrderUiMapper,
) : BaseViewModel<OrderListState, OrderListIntent, OrderListEvent>(OrderListState()) {
    private var observeOrdersJob: Job? = null

    init {
        observeOrders()
    }

    override fun onIntent(intent: OrderListIntent) {
        when (intent) {
            OrderListIntent.SearchOpened -> updateState { copy(isSearchActive = true) }
            is OrderListIntent.SearchQueryChanged -> updateState { copy(query = intent.query) }
            OrderListIntent.SearchClosed -> updateState { copy(isSearchActive = false, query = "") }
            is OrderListIntent.OrderClicked -> sendEvent(OrderListEvent.NavigateToOrderDetails(intent.orderId))
            OrderListIntent.RetryClicked -> {
                updateState { copy(isLoading = true, hasError = false) }
                observeOrders()
            }
        }
    }

    /** (Re)starts the reactive query pipeline; the query itself lives only in [state]. */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun observeOrders() {
        observeOrdersJob?.cancel()
        observeOrdersJob =
            state
                .map { it.query }
                .distinctUntilChanged()
                // Typing is debounced; clearing the query applies immediately.
                .debounce { query -> if (query.isBlank()) 0L else SEARCH_DEBOUNCE_MILLIS }
                .flatMapLatest { query -> orderRepository.observeOrders(query) }
                .map(uiMapper::map)
                .onEach { orders -> updateState { copy(orders = orders, isLoading = false, hasError = false) } }
                .catch { updateState { copy(isLoading = false, hasError = true) } }
                .launchIn(viewModelScope)
    }
}
