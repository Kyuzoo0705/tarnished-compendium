package com.kyuzoo.tarnishedcompendium.domain

fun formatNumber(value: Long): String {
    val negative = value < 0
    val digits = kotlin.math.abs(value).toString()
    val out = StringBuilder()
    for ((i, c) in digits.withIndex()) {
        if (i > 0 && (digits.length - i) % 3 == 0) out.append(',')
        out.append(c)
    }
    return if (negative) "-$out" else out.toString()
}

fun formatNumber(value: Int): String = formatNumber(value.toLong())

fun formatStat(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return if (rounded == kotlin.math.floor(rounded) && kotlin.math.abs(rounded) < 1e15) {
        rounded.toLong().toString()
    } else {
        rounded.toString()
    }
}
