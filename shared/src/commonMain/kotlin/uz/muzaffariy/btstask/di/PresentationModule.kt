package uz.muzaffariy.btstask.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import uz.muzaffariy.btstask.presentation.feature.createorder.CreateOrderUiMapper
import uz.muzaffariy.btstask.presentation.feature.createorder.CreateOrderViewModel
import uz.muzaffariy.btstask.presentation.feature.orderdetails.OrderDetailsViewModel
import uz.muzaffariy.btstask.presentation.feature.orderlist.OrderListViewModel
import uz.muzaffariy.btstask.presentation.mapper.OrderUiMapper

/** ViewModels and UI mappers. */
internal val presentationModule =
    module {
        factory { OrderUiMapper() }
        viewModelOf(::OrderListViewModel)
        factory { CreateOrderUiMapper() }
        viewModelOf(::CreateOrderViewModel)
        viewModel { params ->
            OrderDetailsViewModel(
                orderId = params.get(),
                orderRepository = get(),
                routeProvider = get(),
                locationTracker = get(),
                locationAvailability = get(),
                trackRouteToDestination = get(),
                uiMapper = get(),
            )
        }
    }
