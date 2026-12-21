package kotlinx.serialization.json.internal

// The CLR spells Boolean, Double and Float values differently from Kotlin (`True`, `2`, `1E+21`),
// so the Json format writes these values with Kotlin's spelling itself.

internal expect fun Double.toKotlinText(): String

internal expect fun Float.toKotlinText(): String

internal fun Boolean.toKotlinText(): String = if (this) "true" else "false"

internal fun primitiveText(value: Any): String = when (value) {
    is Boolean -> value.toKotlinText()
    is Double -> value.toKotlinText()
    is Float -> value.toKotlinText()
    else -> value.toString()
}
