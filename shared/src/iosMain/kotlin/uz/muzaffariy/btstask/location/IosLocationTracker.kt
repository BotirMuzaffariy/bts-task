package uz.muzaffariy.btstask.location

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLLocationAccuracyBest
import platform.Foundation.NSError
import platform.darwin.NSObject
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.service.LocationTracker

/**
 * [LocationTracker] on top of CoreLocation. The manager is created and driven on the main thread
 * (`flowOn(Dispatchers.Main)`), and the delegate is held by the flow body because
 * `CLLocationManager.delegate` is a weak reference.
 */
@OptIn(ExperimentalForeignApi::class)
internal class IosLocationTracker : LocationTracker {
    override fun observeLocation(): Flow<DomainGeoPointM> =
        callbackFlow {
            val delegate = LocationDelegate(this)
            val manager = CLLocationManager()
            manager.delegate = delegate
            manager.desiredAccuracy = kCLLocationAccuracyBest
            manager.location?.let { trySend(it.toDomain()) }
            manager.startUpdatingLocation()
            awaitClose {
                manager.stopUpdatingLocation()
                // Referencing the delegate here keeps it in the coroutine frame until the flow closes;
                // a local that is unused after the suspension point could be garbage-collected.
                if (manager.delegate === delegate) manager.delegate = null
            }
        }.flowOn(Dispatchers.Main)
}

@OptIn(ExperimentalForeignApi::class)
private class LocationDelegate(
    private val producer: ProducerScope<DomainGeoPointM>,
) : NSObject(),
    CLLocationManagerDelegateProtocol {
    override fun locationManager(
        manager: CLLocationManager,
        didUpdateLocations: List<*>,
    ) {
        (didUpdateLocations.lastOrNull() as? CLLocation)?.let { producer.trySend(it.toDomain()) }
    }

    override fun locationManager(
        manager: CLLocationManager,
        didFailWithError: NSError,
    ) {
        // Errors such as a transient "location unknown" are recoverable; the manager keeps trying.
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun CLLocation.toDomain(): DomainGeoPointM =
    coordinate.useContents { DomainGeoPointM(latitude = latitude, longitude = longitude) }
