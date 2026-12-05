package uz.muzaffariy.btstask.fake

import uz.muzaffariy.btstask.domain.model.DomainOrderNumberM
import uz.muzaffariy.btstask.domain.service.OrderNumberGenerator

/** Returns the scripted numbers in order and repeats the last one when the script is exhausted. */
class FakeOrderNumberGenerator(
    private val numbers: List<DomainOrderNumberM>,
) : OrderNumberGenerator {
    var generateCallCount = 0
        private set

    override fun generate(): DomainOrderNumberM {
        val number = numbers[minOf(generateCallCount, numbers.lastIndex)]
        generateCallCount++
        return number
    }
}
