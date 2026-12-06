package uz.muzaffariy.btstask.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.service.LocationTracker

/**
 * Silent until [emit] is called ("never" emits); set [failure] to make the flow throw on collection.
 * The last emitted point is replayed to new collectors.
 */
class FakeLocationTracker : LocationTracker {
    private val locations = MutableSharedFlow<DomainGeoPointM>(replay = 1)

    var failure: Throwable? = null
    var observeCallCount = 0
        private set

    /** Number of collectors currently subscribed; 0 means the location provider is released. */
    var activeCollectorCount = 0
        private set

    fun emit(point: DomainGeoPointM) {
        locations.tryEmit(point)
    }

    override fun observeLocation(): Flow<DomainGeoPointM> =
        flow {
            observeCallCount++
            failure?.let { throw it }
            emitAll(locations.onStart { activeCollectorCount++ }.onCompletion { activeCollectorCount-- })
        }
}
