package uz.muzaffariy.btstask.yandex

import android.content.Context
import com.yandex.mapkit.MapKitFactory

/** One-time MapKit setup; must run in `Application.onCreate` before any map, search or routing use. */
object YandexMapKitInitializer {
    fun initialize(
        context: Context,
        apiKey: String,
    ) {
        MapKitFactory.setApiKey(apiKey)
        MapKitFactory.initialize(context.applicationContext)
    }
}
