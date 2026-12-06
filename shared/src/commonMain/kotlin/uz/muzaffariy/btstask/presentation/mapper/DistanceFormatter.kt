package uz.muzaffariy.btstask.presentation.mapper

import kotlin.math.roundToInt

private const val METERS_IN_KILOMETER = 1000
private const val METERS_IN_TENTH_OF_KILOMETER = 100
private const val TENTHS_IN_KILOMETER = 10
private const val WHOLE_KILOMETERS_THRESHOLD_TENTHS = 100

/**
 * Formats a distance for display: `850 M`, `2.4 KM` (one decimal below 10 km) or `20 KM`.
 *
 * Formatted manually because `String.format` is not available in common code; the decimal separator is
 * always a dot.
 */
internal fun formatDistance(meters: Double): String {
    val safeMeters = if (meters.isNaN()) 0.0 else meters.coerceAtLeast(0.0)
    val roundedMeters = safeMeters.roundToInt()
    val tenthsOfKilometer = (safeMeters / METERS_IN_TENTH_OF_KILOMETER).roundToInt()
    return when {
        roundedMeters < METERS_IN_KILOMETER -> "$roundedMeters M"
        tenthsOfKilometer >= WHOLE_KILOMETERS_THRESHOLD_TENTHS -> {
            "${(safeMeters / METERS_IN_KILOMETER).roundToInt()} KM"
        }
        else -> "${tenthsOfKilometer / TENTHS_IN_KILOMETER}.${tenthsOfKilometer % TENTHS_IN_KILOMETER} KM"
    }
}
