package uz.muzaffariy.btstask.domain.service

import kotlinx.coroutines.flow.Flow
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM

/** Source of the user's position. */
interface LocationTracker {
    /**
     * Continuous location updates while the flow is collected. The native location provider is stopped
     * when the collector is cancelled.
     */
    fun observeLocation(): Flow<DomainGeoPointM>
}
