package uz.muzaffariy.btstask.fake

import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM
import uz.muzaffariy.btstask.domain.service.Geocoder

/** Behaviour is scripted through [onReverse] / [onForward]; they may return null, an address or throw. */
class FakeGeocoder : Geocoder {
    var onReverse: suspend (DomainGeoPointM) -> DomainAddressM? = { null }
    var onForward: suspend (String) -> DomainAddressM? = { null }

    val reverseCalls = mutableListOf<DomainGeoPointM>()
    val forwardCalls = mutableListOf<String>()
    val forwardNearCalls = mutableListOf<DomainGeoPointM?>()

    override suspend fun reverseGeocode(point: DomainGeoPointM): DomainAddressM? {
        reverseCalls += point
        return onReverse(point)
    }

    override suspend fun geocode(
        query: String,
        near: DomainGeoPointM?,
    ): DomainAddressM? {
        forwardCalls += query
        forwardNearCalls += near
        return onForward(query)
    }
}
