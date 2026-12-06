package uz.muzaffariy.btstask.di

import org.koin.dsl.module
import uz.muzaffariy.btstask.data.local.AppDatabase
import uz.muzaffariy.btstask.data.local.buildAppDatabase
import uz.muzaffariy.btstask.data.repository.OrderRepositoryImpl
import uz.muzaffariy.btstask.domain.repository.OrderRepository

/** Persistence: Room database (platform builder comes from [platformModule]), DAO and repository. */
internal val dataModule =
    module {
        single<AppDatabase> { buildAppDatabase(get()) }
        single { get<AppDatabase>().orderDao() }
        single<OrderRepository> { OrderRepositoryImpl(get()) }
    }
