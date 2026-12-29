package com.example.btcbot

enum class Signal { BUY, SELL, NONE }

object Strategy {
    const val FAST = 9
    const val SLOW = 21
    const val TREND = 200

    fun ema(values: List<Double>, period: Int): List<Double> {
        val k = 2.0 / (period + 1)
        val out = ArrayList<Double>(values.size)
        var prev = values.first()
        for (v in values) {
            prev = v * k + prev * (1 - k)
            out.add(prev)
        }
        return out
    }

    fun evaluate(closes: List<Double>): Signal {
        if (closes.size < TREND + 5) return Signal.NONE
        val c = closes.dropLast(1)
        val fast = ema(c, FAST)
        val slow = ema(c, SLOW)
        val trend = ema(c, TREND)
        val n = c.size - 1

        val crossUp = fast[n - 1] <= slow[n - 1] && fast[n] > slow[n]
        val crossDown = fast[n - 1] >= slow[n - 1] && fast[n] < slow[n]

        return when {
            crossUp && c[n] > trend[n] -> Signal.BUY
            crossDown && c[n] < trend[n] -> Signal.SELL
            else -> Signal.NONE
        }
    }
}
