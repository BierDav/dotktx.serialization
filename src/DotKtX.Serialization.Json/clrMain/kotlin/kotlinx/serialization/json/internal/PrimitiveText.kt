package kotlinx.serialization.json.internal

import System.Convert
import System.Globalization.CultureInfo

internal actual fun Double.toKotlinText(): String = when {
    isNaN() -> "NaN"
    isInfinite() -> if (this > 0) "Infinity" else "-Infinity"
    else -> kotlinDecimalText(this < 0 || (this == 0.0 && 1.0 / this < 0), Convert.ToString(kotlin.math.abs(this), CultureInfo.InvariantCulture))
}

internal actual fun Float.toKotlinText(): String = when {
    isNaN() -> "NaN"
    isInfinite() -> if (this > 0) "Infinity" else "-Infinity"
    else -> kotlinDecimalText(this < 0 || (this == 0.0f && 1.0f / this < 0), Convert.ToString(kotlin.math.abs(this), CultureInfo.InvariantCulture))
}

// Rebuilds the CLR's shortest round-trip digits ("12340000", "1E-07", "1.7976931348623157E+308") in Kotlin's layout:
// plain decimal when 1e-3 <= |x| < 1e7, otherwise "d.dddE<exp>", always with at least one fraction digit.
private fun kotlinDecimalText(negative: Boolean, invariant: String): String {
    val e = invariant.indexOfFirst { it == 'E' || it == 'e' }
    val mantissa = if (e < 0) invariant else invariant.substring(0, e)
    val exponent = if (e < 0) 0 else invariant.substring(e + 1).removePrefix("+").toInt()
    val dot = mantissa.indexOf('.')
    val intPart = if (dot < 0) mantissa else mantissa.substring(0, dot)
    val fracPart = if (dot < 0) "" else mantissa.substring(dot + 1)
    var digits = intPart + fracPart
    var point = intPart.length + exponent
    val leading = digits.indexOfFirst { it != '0' }
    if (leading < 0) return if (negative) "-0.0" else "0.0"
    digits = digits.substring(leading).trimEnd('0')
    point -= leading
    val scientific = point - 1
    val body = if (scientific >= -3 && scientific < 7) {
        when {
            point <= 0 -> "0." + "0".repeat(-point) + digits
            point >= digits.length -> digits + "0".repeat(point - digits.length) + ".0"
            else -> digits.substring(0, point) + "." + digits.substring(point)
        }
    } else {
        digits.substring(0, 1) + "." + (if (digits.length > 1) digits.substring(1) else "0") + "E" + scientific
    }
    return if (negative) "-$body" else body
}
