package uz.muzaffariy.btstask.presentation.model

import androidx.compose.runtime.Composable
import uz.muzaffariy.btstask.presentation.mapper.distanceText
import uz.muzaffariy.btstask.presentation.mapper.orderNumberText

/** An order as shown on the list and details screens. */
internal data class UiOrderM(
    val id: Long,
    val number: String,
    val distanceMeters: Double,
    val pickup: UiAddressM,
    val dropoff: UiAddressM,
) {
    val numberText: String
        @Composable get() = orderNumberText(number)

    val distanceText: String
        @Composable get() = distanceText(distanceMeters)
}
