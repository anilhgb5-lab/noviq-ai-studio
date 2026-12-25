package com.noviq.life.capability.converter

import com.noviq.life.core.ucp.CapabilityDescriptor
import com.noviq.life.core.ucp.CapabilityResult
import com.noviq.life.core.ucp.NOVIQCapability
import java.math.BigDecimal
import java.math.MathContext

/** Offline deterministic length conversion. Inputs: value, from, to. */
class LengthConverterCapability : NOVIQCapability {
    override val descriptor = CapabilityDescriptor(
        id = "noviq.convert.length",
        name = "Length Converter",
        version = "1.0.0",
        category = "calculate",
        description = "Convert common metric and imperial length units offline"
    )

    private val metersPerUnit = mapOf(
        "m" to BigDecimal("1"), "meter" to BigDecimal("1"), "meters" to BigDecimal("1"),
        "km" to BigDecimal("1000"), "kilometer" to BigDecimal("1000"), "kilometers" to BigDecimal("1000"),
        "cm" to BigDecimal("0.01"), "mm" to BigDecimal("0.001"),
        "mi" to BigDecimal("1609.344"), "mile" to BigDecimal("1609.344"), "miles" to BigDecimal("1609.344"),
        "ft" to BigDecimal("0.3048"), "foot" to BigDecimal("0.3048"), "feet" to BigDecimal("0.3048"),
        "in" to BigDecimal("0.0254"), "inch" to BigDecimal("0.0254"), "inches" to BigDecimal("0.0254")
    )

    override suspend fun execute(input: Map<String, String>): CapabilityResult {
        val value = input["value"]?.toBigDecimalOrNull()
            ?: return CapabilityResult.Failure("invalid_value", "Enter a valid numeric value.")
        val from = input["from"]?.trim()?.lowercase()
            ?: return CapabilityResult.Failure("missing_unit", "Choose the source unit.")
        val to = input["to"]?.trim()?.lowercase()
            ?: return CapabilityResult.Failure("missing_unit", "Choose the target unit.")
        val sourceFactor = metersPerUnit[from]
            ?: return CapabilityResult.Failure("unsupported_unit", "Source unit is not supported yet.")
        val targetFactor = metersPerUnit[to]
            ?: return CapabilityResult.Failure("unsupported_unit", "Target unit is not supported yet.")
        val result = value.multiply(sourceFactor).divide(targetFactor, MathContext.DECIMAL128)
            .stripTrailingZeros().toPlainString()
        return CapabilityResult.Success("$value $from = $result $to", mapOf("value" to result))
    }
}
