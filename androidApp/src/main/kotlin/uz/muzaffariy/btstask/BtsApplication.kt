package uz.muzaffariy.btstask

import android.app.Application
import uz.muzaffariy.btstask.di.KoinInitializer

class BtsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        KoinInitializer.start(this)
    }
}
