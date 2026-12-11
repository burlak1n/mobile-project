package ru.ingroupsts.porog.domain

/**
 * Маленький детерминированный генератор (64-битный LCG) для симуляций и bootstrap.
 * Одинаковая последовательность на JVM и в тестах, не зависит от версии kotlin.random.
 */
class SeededRandom(seed: Long) {
    private var state: Long = seed * MULTIPLIER + INCREMENT

    fun nextDouble(): Double {
        state = state * MULTIPLIER + INCREMENT
        val bits = state ushr 11
        return bits.toDouble() / DOUBLE_UNIT
    }

    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive" }
        return (nextDouble() * bound).toInt().coerceIn(0, bound - 1)
    }

    fun nextBoolean(): Boolean = nextDouble() < 0.5

    private companion object {
        const val MULTIPLIER = 6364136223846793005L
        const val INCREMENT = 1442695040888963407L
        const val DOUBLE_UNIT = 9007199254740992.0 // 2^53
    }
}
