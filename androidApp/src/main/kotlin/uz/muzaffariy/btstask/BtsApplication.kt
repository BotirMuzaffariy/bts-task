package uz.muzaffariy.btstask

import android.app.Application
import uz.muzaffariy.btstask.di.KoinInitializer
import uz.muzaffariy.btstask.yandex.YandexMapKitInitializer

class BtsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        YandexMapKitInitializer.initialize(this, BuildConfig.YANDEX_MAPKIT_API_KEY)
        KoinInitializer.start(this)
    }
}
