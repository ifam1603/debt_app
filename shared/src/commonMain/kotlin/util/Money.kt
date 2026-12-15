package util

import kotlin.math.roundToInt

fun formatMoney(value: Double): String {
    val cents = (value * 100).roundToInt()
    val negative = cents < 0
    val abs = if (negative) -cents else cents
    val intPart = abs / 100
    val decPart = (abs % 100).toString().padStart(2, '0')
    val grouped = intPart.toString().reversed().chunked(3).joinToString(",").reversed()
    return (if (negative) "-" else "") + grouped + "." + decPart
}