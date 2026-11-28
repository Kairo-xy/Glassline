package app.glassline.core.data

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

data class ConversionMatch(
    val formattedOutput: String,
    val categoryLabel: String,
)

object UnitConverter {

    private val pattern = Regex(
        pattern = """^\s*(-?\d+(?:\.\d+)?)\s*([a-zA-Z°]+)\s+(?:to|in|->|=)\s+([a-zA-Z°]+)\s*$""",
        options = setOf(RegexOption.IGNORE_CASE),
    )

    private data class LinearUnit(
        val category: String,
        val displaySymbol: String,
        val factorToBase: Double,
    )

    private val linearUnits: Map<String, LinearUnit> = buildMap {
        fun add(category: String, symbol: String, factor: Double, vararg aliases: String) {
            val unit = LinearUnit(category, symbol, factor)
            put(symbol.lowercase(), unit)
            aliases.forEach { put(it.lowercase(), unit) }
        }
        // Length (base: meter)
        add("Length", "m", 1.0, "meter", "meters", "metre", "metres")
        add("Length", "km", 1000.0, "kilometer", "kilometers", "kilometre", "kilometres")
        add("Length", "cm", 0.01, "centimeter", "centimeters")
        add("Length", "mm", 0.001, "millimeter", "millimeters")
        add("Length", "mi", 1609.344, "mile", "miles")
        add("Length", "yd", 0.9144, "yard", "yards")
        add("Length", "ft", 0.3048, "foot", "feet")
        add("Length", "in", 0.0254, "inch", "inches")

        // Mass (base: gram)
        add("Mass", "g", 1.0, "gram", "grams")
        add("Mass", "kg", 1000.0, "kilogram", "kilograms")
        add("Mass", "mg", 0.001, "milligram", "milligrams")
        add("Mass", "lb", 453.59237, "lbs", "pound", "pounds")
        add("Mass", "oz", 28.349523125, "ounce", "ounces")

        // Data (base: byte, binary IEC/common launcher expectation 1024)
        add("Data", "B", 1.0, "byte", "bytes")
        add("Data", "KB", 1024.0, "kib")
        add("Data", "MB", 1024.0 * 1024.0, "mib")
        add("Data", "GB", 1024.0 * 1024.0 * 1024.0, "gib")
        add("Data", "TB", 1024.0 * 1024.0 * 1024.0 * 1024.0, "tib")

        // Speed (base: m/s)
        add("Speed", "m/s", 1.0, "ms", "mps")
        add("Speed", "km/h", 1.0 / 3.6, "kmh", "kph")
        add("Speed", "mph", 0.44704)

        // Time (base: second)
        add("Time", "s", 1.0, "sec", "secs", "second", "seconds")
        add("Time", "min", 60.0, "mins", "minute", "minutes")
        add("Time", "h", 3600.0, "hr", "hrs", "hour", "hours")
        add("Time", "d", 86400.0, "day", "days")
    }

    fun convert(query: String): ConversionMatch? {
        val match = pattern.matchEntire(query) ?: return null
        val rawValue = match.groupValues[1].toDoubleOrNull() ?: return null
        val fromKey = normalizeTempOrUnit(match.groupValues[2])
        val toKey = normalizeTempOrUnit(match.groupValues[3])

        convertTemperature(rawValue, fromKey, toKey)?.let { return it }

        val fromUnit = linearUnits[fromKey] ?: return null
        val toUnit = linearUnits[toKey] ?: return null
        if (fromUnit.category != toUnit.category) return null

        val converted = (rawValue * fromUnit.factorToBase) / toUnit.factorToBase
        val formatted = "${formatValue(converted)} ${toUnit.displaySymbol}"
        return ConversionMatch(formattedOutput = formatted, categoryLabel = fromUnit.category)
    }

    private fun normalizeTempOrUnit(raw: String): String =
        raw.trim().removePrefix("°").lowercase()

    private fun convertTemperature(value: Double, from: String, to: String): ConversionMatch? {
        val tempAliases = mapOf(
            "c" to "°C", "celsius" to "°C", "centigrade" to "°C",
            "f" to "°F", "fahrenheit" to "°F",
            "k" to "K", "kelvin" to "K",
        )
        val fromSymbol = tempAliases[from] ?: return null
        val toSymbol = tempAliases[to] ?: return null

        val celsius = when (fromSymbol) {
            "°C" -> value
            "°F" -> (value - 32.0) * 5.0 / 9.0
            "K" -> value - 273.15
            else -> return null
        }
        val result = when (toSymbol) {
            "°C" -> celsius
            "°F" -> celsius * 9.0 / 5.0 + 32.0
            "K" -> celsius + 273.15
            else -> return null
        }
        return ConversionMatch(
            formattedOutput = "${formatValue(result)} $toSymbol",
            categoryLabel = "Temperature",
        )
    }

    private fun formatValue(value: Double): String {
        val roundedLong = value.toLong()
        if (abs(value - roundedLong.toDouble()) < 1e-8 && abs(value) < 1e14) {
            return roundedLong.toString()
        }
        return BigDecimal.valueOf(value)
            .setScale(4, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }
}
