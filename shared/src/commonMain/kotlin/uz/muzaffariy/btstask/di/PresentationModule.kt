package uz.muzaffariy.btstask.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import uz.muzaffariy.btstask.presentation.feature.createorder.CreateOrderUiMapper
import uz.muzaffariy.btstask.presentation.feature.createorder.CreateOrderViewModel
import uz.muzaffariy.btstask.presentation.feature.orderlist.OrderListUiMapper
import uz.muzaffariy.btstask.presentation.feature.orderlist.OrderListViewModel

/** ViewModels and UI mappers. */
internal val presentationModule =
    module {
        factory { OrderListUiMapper() }
        viewModelOf(::OrderListViewModel)
        factory { CreateOrderUiMapper() }
        viewModelOf(::CreateOrderViewModel)
    }
