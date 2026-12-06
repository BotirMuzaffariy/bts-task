package uz.muzaffariy.btstask.presentation.model

import uz.muzaffariy.btstask.domain.model.DomainGeoPointM

/** Address shown as a main line and a grey secondary line, plus where it is on the map. */
internal data class UiAddressM(
    val title: String,
    val subtitle: String,
    val point: DomainGeoPointM,
)
