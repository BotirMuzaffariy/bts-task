package uz.muzaffariy.btstask.presentation.mapper

import kotlin.test.Test
import kotlin.test.assertEquals

class DistanceFormatterTest {
    @Test
    fun `zero meters is formatted as 0 M`() = assertEquals("0 M", formatDistance(0.0))

    @Test
    fun `below one kilometer is formatted in meters`() = assertEquals("850 M", formatDistance(850.0))

    @Test
    fun `rounding up to a thousand meters switches to kilometers`() = assertEquals("1.0 KM", formatDistance(999.6))

    @Test
    fun `kilometers use one decimal`() = assertEquals("2.4 KM", formatDistance(2400.0))

    @Test
    fun `rounding to ten kilometers drops the decimal`() = assertEquals("10 KM", formatDistance(9960.0))

    @Test
    fun `twenty kilometers is formatted without decimal`() = assertEquals("20 KM", formatDistance(20000.0))

    @Test
    fun `negative distance is formatted as 0 M`() = assertEquals("0 M", formatDistance(-5.0))

    @Test
    fun `NaN is formatted as 0 M`() = assertEquals("0 M", formatDistance(Double.NaN))
}
