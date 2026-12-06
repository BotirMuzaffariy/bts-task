package uz.muzaffariy.btstask.yandex

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import uz.muzaffariy.btstask.bridge.BridgeRoute
import uz.muzaffariy.btstask.bridge.RoutingBridge
import uz.muzaffariy.btstask.bridge.RoutingCallback
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.model.DomainRouteM
import uz.muzaffariy.btstask.domain.service.MapServiceException
import uz.muzaffariy.btstask.domain.service.RouteProvider
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** [RouteProvider] that adapts the Swift callback [RoutingBridge] to a suspend function. */
internal class IosRouteProvider(
    private val bridge: RoutingBridge,
) : RouteProvider {
    override suspend fun buildRoute(
        from: DomainGeoPointM,
        to: DomainGeoPointM,
    ): DomainRouteM? =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                val request =
                    bridge.buildRoute(
                        from.latitude,
                        from.longitude,
                        to.latitude,
                        to.longitude,
                        object : RoutingCallback {
                            override fun onSuccess(route: BridgeRoute?) {
                                continuation.resume(route?.toDomain())
                            }

                            override fun onError(message: String) {
                                continuation.resumeWithException(MapServiceException(message))
                            }
                        },
                    )
                continuation.invokeOnCancellation { request.cancel() }
            }
        }

    private fun BridgeRoute.toDomain() =
        DomainRouteM(
            points = points.map { DomainGeoPointM(it.latitude, it.longitude) },
            distanceMeters = distanceMeters,
        )
}
