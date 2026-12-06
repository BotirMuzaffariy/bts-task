package uz.muzaffariy.btstask.yandex

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import uz.muzaffariy.btstask.bridge.BridgeAddress
import uz.muzaffariy.btstask.bridge.BridgePoint
import uz.muzaffariy.btstask.bridge.CancellableRequest
import uz.muzaffariy.btstask.bridge.GeocodingBridge
import uz.muzaffariy.btstask.bridge.GeocodingCallback
import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.service.Geocoder
import uz.muzaffariy.btstask.domain.service.MapServiceException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** [Geocoder] that adapts the Swift callback [GeocodingBridge] to suspend functions. */
internal class IosGeocoder(
    private val bridge: GeocodingBridge,
) : Geocoder {
    override suspend fun reverseGeocode(point: DomainGeoPointM): DomainAddressM? =
        request { callback -> bridge.reverseGeocode(point.latitude, point.longitude, callback) }

    override suspend fun geocode(
        query: String,
        near: DomainGeoPointM?,
    ): DomainAddressM? =
        request { callback ->
            bridge.geocode(query, near?.let { BridgePoint(it.latitude, it.longitude) }, callback)
        }

    private suspend fun request(start: (GeocodingCallback) -> CancellableRequest): DomainAddressM? =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                val request =
                    start(
                        object : GeocodingCallback {
                            override fun onSuccess(address: BridgeAddress?) {
                                continuation.resume(address?.toDomain())
                            }

                            override fun onError(message: String) {
                                continuation.resumeWithException(MapServiceException(message))
                            }
                        },
                    )
                continuation.invokeOnCancellation { request.cancel() }
            }
        }

    private fun BridgeAddress.toDomain() =
        DomainAddressM(title, subtitle, DomainGeoPointM(point.latitude, point.longitude))
}
