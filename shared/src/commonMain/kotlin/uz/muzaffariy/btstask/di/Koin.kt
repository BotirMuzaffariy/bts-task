package uz.muzaffariy.btstask.di

import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

/** Modules that contain no platform code; tests can build a graph from these plus fakes. */
internal val sharedModules: List<Module> = listOf(dataModule, domainModule, presentationModule)

/** Starts Koin once for the process; [platformDeclaration] adds platform setup such as the Android context. */
internal fun initKoin(platformDeclaration: KoinAppDeclaration = {}): KoinApplication =
    startKoin {
        platformDeclaration()
        modules(listOf(platformModule) + sharedModules)
    }
