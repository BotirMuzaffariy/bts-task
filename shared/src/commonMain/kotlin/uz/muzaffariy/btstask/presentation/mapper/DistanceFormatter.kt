package uz.muzaffariy.btstask.presentation.mapper

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.distance_kilometers
import uz.muzaffariy.btstask.resources.distance_meters
import kotlin.math.roundToInt

private const val METERS_IN_KILOMETER = 1000
private const val METERS_IN_TENTH_OF_KILOMETER = 100
private const val TENTHS_IN_KILOMETER = 10
private const val WHOLE_KILOMETERS_THRESHOLD_TENTHS = 100

/** Unit a distance is shown in; its label comes from string resources. */
internal enum class DistanceUnit { Meters, Kilometers }

/** A distance rounded for display: [amount] is the number part (`850`, `2.4`, `20`). */
internal data class FormattedDistance(
    val amount: String,
    val unit: DistanceUnit,
)

/**
 * Rounds a distance for display: meters below 1 km, kilometers with one decimal below 10 km, whole
 * kilometers above.
 *
 * Formatted manually because `String.format` is not available in common code; the decimal separator is
 * always a dot.
 */
internal fun formatDistance(meters: Double): FormattedDistance {
    val safeMeters = if (meters.isNaN()) 0.0 else meters.coerceAtLeast(0.0)
    val roundedMeters = safeMeters.roundToInt()
    val tenthsOfKilometer = (safeMeters / METERS_IN_TENTH_OF_KILOMETER).roundToInt()
    return when {
        roundedMeters < METERS_IN_KILOMETER -> FormattedDistance("$roundedMeters", DistanceUnit.Meters)
        tenthsOfKilometer >= WHOLE_KILOMETERS_THRESHOLD_TENTHS -> {
            FormattedDistance("${(safeMeters / METERS_IN_KILOMETER).roundToInt()}", DistanceUnit.Kilometers)
        }
        else -> {
            FormattedDistance(
                "${tenthsOfKilometer / TENTHS_IN_KILOMETER}.${tenthsOfKilometer % TENTHS_IN_KILOMETER}",
                DistanceUnit.Kilometers,
            )
        }
    }
}

/** Distance text with its unit from string resources: `850 M`, `2.4 KM`, `20 KM`. */
@Composable
internal fun distanceText(meters: Double): String {
    val distance = formatDistance(meters)
    val unit =
        when (distance.unit) {
            DistanceUnit.Meters -> Res.string.distance_meters
            DistanceUnit.Kilometers -> Res.string.distance_kilometers
        }
    return stringResource(unit, distance.amount)
}
