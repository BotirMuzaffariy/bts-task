package uz.muzaffariy.btstask.yandex

import com.yandex.mapkit.geometry.BoundingBox
import com.yandex.mapkit.geometry.Geometry
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.search.Response
import com.yandex.mapkit.search.SearchFactory
import com.yandex.mapkit.search.SearchManager
import com.yandex.mapkit.search.SearchManagerType
import com.yandex.mapkit.search.SearchOptions
import com.yandex.mapkit.search.SearchType
import com.yandex.mapkit.search.Session
import com.yandex.runtime.Error
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.service.Geocoder
import uz.muzaffariy.btstask.domain.service.MapServiceException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val REVERSE_GEOCODE_ZOOM = 18

// Rough bounds of Uzbekistan: biases free-text search towards the service area without restricting it.
private const val SEARCH_AREA_SOUTH = 37.1
private const val SEARCH_AREA_WEST = 55.9
private const val SEARCH_AREA_NORTH = 45.6
private const val SEARCH_AREA_EAST = 73.2

/** [Geocoder] backed by the MapKit search manager; MapKit must be used from the main thread. */
internal class YandexGeocoder : Geocoder {
    private val searchManager: SearchManager by lazy {
        SearchFactory.getInstance().createSearchManager(SearchManagerType.COMBINED)
    }

    override suspend fun reverseGeocode(point: DomainGeoPointM): DomainAddressM? =
        search { listener ->
            searchManager.submit(
                Point(point.latitude, point.longitude),
                REVERSE_GEOCODE_ZOOM,
                SearchOptions().setSearchTypes(SearchType.GEO.value).setResultPageSize(1),
                listener,
            )
        }

    override suspend fun geocode(query: String): DomainAddressM? =
        search { listener ->
            searchManager.submit(
                query,
                Geometry.fromBoundingBox(
                    BoundingBox(
                        Point(SEARCH_AREA_SOUTH, SEARCH_AREA_WEST),
                        Point(SEARCH_AREA_NORTH, SEARCH_AREA_EAST),
                    ),
                ),
                SearchOptions().setSearchTypes(SearchType.GEO.value).setResultPageSize(1),
                listener,
            )
        }

    private suspend fun search(submit: (Session.SearchListener) -> Session): DomainAddressM? =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                // MapKit holds listeners weakly; the cancellation handler below keeps this one (and the
                // session) strongly reachable until the request finishes or is cancelled.
                val listener = SingleResultListener(continuation)
                val session = submit(listener)
                continuation.invokeOnCancellation { session.cancel() }
            }
        }

    private class SingleResultListener(
        private val continuation: CancellableContinuation<DomainAddressM?>,
    ) : Session.SearchListener {
        override fun onSearchResponse(response: Response) {
            val address = response.collection.children.firstNotNullOfOrNull { it.obj?.toDomainAddress() }
            continuation.resume(address)
        }

        override fun onSearchError(error: Error) {
            continuation.resumeWithException(MapServiceException("Yandex search failed: $error"))
        }
    }
}
