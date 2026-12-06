package uz.muzaffariy.btstask.yandex

import com.yandex.mapkit.GeoObject
import com.yandex.mapkit.search.Address
import com.yandex.mapkit.search.ToponymObjectMetadata
import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.domain.model.DomainGeoPointM

/** Maps a search result to a domain address; null when the result has no coordinates. */
internal fun GeoObject.toDomainAddress(): DomainAddressM? {
    val point = geometry.firstNotNullOfOrNull { it.point } ?: return null
    val components =
        metadataContainer
            .getItem(ToponymObjectMetadata::class.java)
            ?.address
            ?.components
            .orEmpty()

    fun nameOf(kind: Address.Component.Kind): String? =
        components.firstOrNull { kind in it.kinds }?.name?.takeIf { it.isNotBlank() }

    val title =
        listOfNotNull(nameOf(Address.Component.Kind.STREET), nameOf(Address.Component.Kind.HOUSE))
            .joinToString(" ")
            .ifBlank { name.orEmpty() }
    val subtitle =
        listOfNotNull(nameOf(Address.Component.Kind.LOCALITY), nameOf(Address.Component.Kind.PROVINCE))
            .distinct()
            .joinToString(", ")
            .ifBlank { descriptionText.orEmpty() }

    return DomainAddressM(
        title = title,
        subtitle = subtitle,
        point = DomainGeoPointM(point.latitude, point.longitude),
    )
}
