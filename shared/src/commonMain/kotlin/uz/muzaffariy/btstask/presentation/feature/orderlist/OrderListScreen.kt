package uz.muzaffariy.btstask.presentation.feature.orderlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.presentation.designsystem.BtsSpacing
import uz.muzaffariy.btstask.presentation.designsystem.BtsTheme
import uz.muzaffariy.btstask.presentation.designsystem.component.BtsLoadingView
import uz.muzaffariy.btstask.presentation.designsystem.component.BtsMessageView
import uz.muzaffariy.btstask.presentation.feature.orderlist.component.OrderCard
import uz.muzaffariy.btstask.presentation.feature.orderlist.component.OrderListTopBar
import uz.muzaffariy.btstask.presentation.model.UiAddressM
import uz.muzaffariy.btstask.presentation.model.UiOrderM
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.common_retry
import uz.muzaffariy.btstask.resources.order_list_empty_message
import uz.muzaffariy.btstask.resources.order_list_empty_title
import uz.muzaffariy.btstask.resources.order_list_error_title
import uz.muzaffariy.btstask.resources.order_list_nothing_found

@Composable
internal fun OrderListScreen(
    state: OrderListState,
    onIntent: (OrderListIntent) -> Unit,
) {
    // Insets: the top bar handles the status bar; the root scaffold already reserves the bottom bar.
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            OrderListTopBar(
                query = state.query,
                isSearchActive = state.isSearchActive,
                onSearchOpen = { onIntent(OrderListIntent.SearchOpened) },
                onQueryChange = { onIntent(OrderListIntent.SearchQueryChanged(it)) },
                onSearchClose = { onIntent(OrderListIntent.SearchClosed) },
            )
        },
    ) { innerPadding ->
        OrderListContent(state = state, onIntent = onIntent, modifier = Modifier.padding(innerPadding))
    }
}

@Composable
private fun OrderListContent(
    state: OrderListState,
    onIntent: (OrderListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> BtsLoadingView(modifier)
        state.hasError ->
            BtsMessageView(
                title = stringResource(Res.string.order_list_error_title),
                modifier = modifier,
                actionLabel = stringResource(Res.string.common_retry),
                onAction = { onIntent(OrderListIntent.RetryClicked) },
            )
        state.isEmptyList ->
            BtsMessageView(
                title = stringResource(Res.string.order_list_empty_title),
                modifier = modifier,
                message = stringResource(Res.string.order_list_empty_message),
            )
        state.isNothingFound ->
            BtsMessageView(title = stringResource(Res.string.order_list_nothing_found), modifier = modifier)
        else ->
            LazyColumn(
                modifier = modifier,
                contentPadding = PaddingValues(horizontal = BtsSpacing.Space16, vertical = BtsSpacing.Space12),
                verticalArrangement = Arrangement.spacedBy(BtsSpacing.Space12),
            ) {
                items(state.orders, key = { it.id }) { order ->
                    OrderCard(order = order, onClick = { onIntent(OrderListIntent.OrderClicked(order.id)) })
                }
            }
    }
}

private val previewPoint = DomainGeoPointM(41.31, 69.28)

private val previewOrders =
    listOf(
        UiOrderM(
            id = 1,
            number = "F15306",
            distanceMeters = 20_000.0,
            pickup = UiAddressM("Amir Temur ko'chasi, 12", "Toshkent, Yunusobod", previewPoint),
            dropoff = UiAddressM("Navoiy ko'chasi, 5", "Toshkent, Mirzo Ulug'bek", previewPoint),
        ),
        UiOrderM(
            id = 2,
            number = "F48210",
            distanceMeters = 2_400.0,
            pickup = UiAddressM("Chilonzor, 7-kvartal", "Toshkent, Chilonzor", previewPoint),
            dropoff = UiAddressM("Bunyodkor shoh ko'chasi, 30", "Toshkent, Chilonzor", previewPoint),
        ),
    )

@Preview
@Composable
private fun OrderListScreenPreview() {
    BtsTheme { OrderListScreen(state = OrderListState(isLoading = false, orders = previewOrders), onIntent = {}) }
}

@Preview
@Composable
private fun OrderListScreenEmptyPreview() {
    BtsTheme { OrderListScreen(state = OrderListState(isLoading = false), onIntent = {}) }
}
