package uz.muzaffariy.btstask.presentation.feature.orderlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import uz.muzaffariy.btstask.core.base.CollectEvents

/** Wires [OrderListViewModel] to [OrderListScreen] and translates events into navigation callbacks. */
@Composable
internal fun OrderListRoute(
    onOpenOrder: (Long) -> Unit,
    viewModel: OrderListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEvents(viewModel.events) { event ->
        when (event) {
            is OrderListEvent.NavigateToOrderDetails -> onOpenOrder(event.orderId)
        }
    }
    OrderListScreen(state = state, onIntent = viewModel::onIntent)
}
