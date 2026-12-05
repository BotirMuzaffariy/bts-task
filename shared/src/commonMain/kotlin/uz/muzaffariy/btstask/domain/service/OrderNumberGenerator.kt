package uz.muzaffariy.btstask.domain.service

import uz.muzaffariy.btstask.domain.model.DomainOrderNumberM
import kotlin.math.pow
import kotlin.random.Random

/** Produces candidate order numbers; uniqueness is enforced by the repository, not here. */
interface OrderNumberGenerator {
    fun generate(): DomainOrderNumberM
}

/** Generates [DomainOrderNumberM.PREFIX] plus zero-padded random digits. */
class RandomOrderNumberGenerator(
    private val random: Random = Random.Default,
) : OrderNumberGenerator {
    override fun generate(): DomainOrderNumberM {
        val digits = random.nextInt(UPPER_BOUND_EXCLUSIVE).toString().padStart(DomainOrderNumberM.DIGIT_COUNT, '0')
        return DomainOrderNumberM(DomainOrderNumberM.PREFIX + digits)
    }

    private companion object {
        const val DECIMAL_BASE = 10
        val UPPER_BOUND_EXCLUSIVE = DECIMAL_BASE.toDouble().pow(DomainOrderNumberM.DIGIT_COUNT).toInt()
    }
}
