package uz.muzaffariy.btstask.di

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import uz.muzaffariy.btstask.data.local.createAppDatabaseBuilder
import uz.muzaffariy.btstask.domain.service.Geocoder
import uz.muzaffariy.btstask.domain.service.LocationAvailability
import uz.muzaffariy.btstask.domain.service.LocationTracker
import uz.muzaffariy.btstask.domain.service.RouteProvider
import uz.muzaffariy.btstask.location.FusedLocationTracker
import uz.muzaffariy.btstask.permission.AndroidLocationAvailability
import uz.muzaffariy.btstask.yandex.YandexGeocoder
import uz.muzaffariy.btstask.yandex.YandexRouteProvider

internal actual val platformModule: Module =
    module {
        single { createAppDatabaseBuilder(androidContext()) }
        single<LocationTracker> { FusedLocationTracker(androidContext()) }
        single<LocationAvailability> { AndroidLocationAvailability(androidContext()) }
        single<Geocoder> { YandexGeocoder() }
        single<RouteProvider> { YandexRouteProvider() }
    }
