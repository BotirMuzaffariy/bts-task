package uz.muzaffariy.btstask.di

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import uz.muzaffariy.btstask.data.local.createAppDatabaseBuilder

internal actual val platformModule: Module =
    module {
        single { createAppDatabaseBuilder(androidContext()) }
    }
