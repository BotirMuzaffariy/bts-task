package uz.muzaffariy.btstask.domain.service

import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM

/** Converts between coordinates and addresses. */
interface Geocoder {
    /**
     * Address at [point], or null when nothing was found.
     *
     * @throws MapServiceException on network or service failure.
     */
    suspend fun reverseGeocode(point: DomainGeoPointM): DomainAddressM?

    /**
     * Best match for the free-text [query], or null when nothing was found.
     * Results near [near] are preferred; null searches the whole country.
     *
     * @throws MapServiceException on network or service failure.
     */
    suspend fun geocode(
        query: String,
        near: DomainGeoPointM?,
    ): DomainAddressM?
}
