package uz.muzaffariy.btstask.presentation.mapper

import kotlin.test.Test
import kotlin.test.assertEquals

class DistanceFormatterTest {
    @Test
    fun `zero meters is formatted as 0 M`() =
        assertEquals(FormattedDistance("0", DistanceUnit.Meters), formatDistance(0.0))

    @Test
    fun `below one kilometer is formatted in meters`() =
        assertEquals(FormattedDistance("850", DistanceUnit.Meters), formatDistance(850.0))

    @Test
    fun `rounding up to a thousand meters switches to kilometers`() =
        assertEquals(FormattedDistance("1.0", DistanceUnit.Kilometers), formatDistance(999.6))

    @Test
    fun `kilometers use one decimal`() =
        assertEquals(FormattedDistance("2.4", DistanceUnit.Kilometers), formatDistance(2400.0))

    @Test
    fun `rounding to ten kilometers drops the decimal`() =
        assertEquals(FormattedDistance("10", DistanceUnit.Kilometers), formatDistance(9960.0))

    @Test
    fun `twenty kilometers is formatted without decimal`() =
        assertEquals(FormattedDistance("20", DistanceUnit.Kilometers), formatDistance(20000.0))

    @Test
    fun `negative distance is formatted as 0 M`() =
        assertEquals(FormattedDistance("0", DistanceUnit.Meters), formatDistance(-5.0))

    @Test
    fun `NaN is formatted as 0 M`() =
        assertEquals(FormattedDistance("0", DistanceUnit.Meters), formatDistance(Double.NaN))
}
