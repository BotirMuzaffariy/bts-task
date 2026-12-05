package uz.muzaffariy.btstask.domain.service

import uz.muzaffariy.btstask.domain.model.DomainOrderNumberM
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class RandomOrderNumberGeneratorTest {
    private class FixedRandom(
        private val value: Int,
    ) : Random() {
        override fun nextBits(bitCount: Int): Int = value

        override fun nextInt(until: Int): Int = value
    }

    @Test
    fun `seeded random produces valid order numbers`() {
        val generator = RandomOrderNumberGenerator(Random(seed = 1234))

        val numbers = List(SAMPLE_SIZE) { generator.generate() }

        assertEquals(SAMPLE_SIZE, numbers.map(DomainOrderNumberM::value).count { it.length == 6 })
    }

    @Test
    fun `small values are zero padded`() {
        val generator = RandomOrderNumberGenerator(FixedRandom(42))

        assertEquals(DomainOrderNumberM("F00042"), generator.generate())
    }

    @Test
    fun `zero is padded to all zero digits`() {
        val generator = RandomOrderNumberGenerator(FixedRandom(0))

        assertEquals(DomainOrderNumberM("F00000"), generator.generate())
    }

    private companion object {
        const val SAMPLE_SIZE = 100
    }
}
