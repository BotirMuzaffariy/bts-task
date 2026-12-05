package uz.muzaffariy.btstask.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DomainOrderNumberMTest {
    @Test
    fun `accepts prefix followed by five digits`() {
        assertEquals("F15306", DomainOrderNumberM("F15306").value)
    }

    @Test
    fun `accepts all zero digits`() {
        assertEquals("F00000", DomainOrderNumberM("F00000").value)
    }

    @Test
    fun `rejects wrong prefix`() {
        assertFailsWith<IllegalArgumentException> { DomainOrderNumberM("X15306") }
    }

    @Test
    fun `rejects four digits`() {
        assertFailsWith<IllegalArgumentException> { DomainOrderNumberM("F1530") }
    }

    @Test
    fun `rejects six digits`() {
        assertFailsWith<IllegalArgumentException> { DomainOrderNumberM("F153060") }
    }

    @Test
    fun `rejects non digit characters`() {
        assertFailsWith<IllegalArgumentException> { DomainOrderNumberM("F15A06") }
    }

    @Test
    fun `rejects lowercase prefix`() {
        assertFailsWith<IllegalArgumentException> { DomainOrderNumberM("f15306") }
    }
}
