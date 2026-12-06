package uz.muzaffariy.btstask.di

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import uz.muzaffariy.btstask.data.local.createAppDatabaseBuilder
import uz.muzaffariy.btstask.domain.service.LocationAvailability
import uz.muzaffariy.btstask.domain.service.LocationTracker
import uz.muzaffariy.btstask.location.FusedLocationTracker
import uz.muzaffariy.btstask.permission.AndroidLocationAvailability

internal actual val platformModule: Module =
    module {
        single { createAppDatabaseBuilder(androidContext()) }
        single<LocationTracker> { FusedLocationTracker(androidContext()) }
        single<LocationAvailability> { AndroidLocationAvailability(androidContext()) }
    }
