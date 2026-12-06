package uz.muzaffariy.btstask.di

import org.koin.core.module.Module
import org.koin.dsl.module
import uz.muzaffariy.btstask.data.local.createAppDatabaseBuilder
import uz.muzaffariy.btstask.domain.service.LocationAvailability
import uz.muzaffariy.btstask.domain.service.LocationTracker
import uz.muzaffariy.btstask.location.IosLocationTracker
import uz.muzaffariy.btstask.permission.IosLocationAvailability

internal actual val platformModule: Module =
    module {
        single { createAppDatabaseBuilder() }
        single<LocationTracker> { IosLocationTracker() }
        single<LocationAvailability> { IosLocationAvailability() }
    }
