package uz.muzaffariy.btstask.domain.model

import kotlin.jvm.JvmInline

/** Order number: [PREFIX] followed by exactly [DIGIT_COUNT] digits, e.g. `F15306`. */
@JvmInline
value class DomainOrderNumberM(
    val value: String,
) {
    init {
        require(
            value.length == PREFIX.length + DIGIT_COUNT &&
                value.startsWith(PREFIX) &&
                value.drop(PREFIX.length).all { it in '0'..'9' },
        ) { "Order number must be '$PREFIX' followed by $DIGIT_COUNT digits: $value" }
    }

    companion object {
        const val PREFIX = "F"
        const val DIGIT_COUNT = 5
    }
}
