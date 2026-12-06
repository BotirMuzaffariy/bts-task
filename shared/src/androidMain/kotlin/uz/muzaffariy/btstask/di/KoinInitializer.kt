package uz.muzaffariy.btstask.di

import android.content.Context
import org.koin.android.ext.koin.androidContext

/** Android entry point; call once from `Application.onCreate`. */
object KoinInitializer {
    fun start(context: Context) {
        initKoin { androidContext(context.applicationContext) }
    }
}
