package uz.muzaffariy.btstask.di

import org.koin.core.module.Module

/** Bindings that only a platform can provide (e.g. the Room database builder). */
internal expect val platformModule: Module
