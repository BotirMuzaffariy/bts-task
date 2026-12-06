package uz.muzaffariy.btstask.di

import org.koin.dsl.module
import uz.muzaffariy.btstask.domain.service.OrderNumberGenerator
import uz.muzaffariy.btstask.domain.service.RandomOrderNumberGenerator
import uz.muzaffariy.btstask.domain.usecase.CreateOrderUseCase
import uz.muzaffariy.btstask.domain.usecase.TrackRouteToDestinationUseCase
import kotlin.random.Random
import kotlin.time.Clock

/** Platform-independent domain services and use cases. */
internal val domainModule =
    module {
        single<Clock> { Clock.System }
        single<OrderNumberGenerator> { RandomOrderNumberGenerator(Random.Default) }
        factory { CreateOrderUseCase(get(), get(), get()) }
        factory { TrackRouteToDestinationUseCase(get()) }
    }
