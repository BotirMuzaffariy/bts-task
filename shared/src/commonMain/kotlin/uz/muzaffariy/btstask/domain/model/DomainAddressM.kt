package uz.muzaffariy.btstask.domain.model

/**
 * A human-readable place.
 *
 * @property title street and house number.
 * @property subtitle locality / region, shown as the second line of an address card.
 */
data class DomainAddressM(
    val title: String,
    val subtitle: String,
    val point: DomainGeoPointM,
)
