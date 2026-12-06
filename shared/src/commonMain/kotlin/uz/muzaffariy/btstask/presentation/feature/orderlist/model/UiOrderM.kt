package uz.muzaffariy.btstask.presentation.feature.orderlist.model

import uz.muzaffariy.btstask.presentation.model.UiAddressM

/** Display-ready order row. */
internal data class UiOrderM(
    val id: Long,
    val numberText: String,
    val distanceText: String,
    val pickup: UiAddressM,
    val dropoff: UiAddressM,
)
