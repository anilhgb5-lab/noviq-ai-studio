package com.noviq.life.core.planner

/** Predictable starter router. AI-assisted planning can be added behind this contract later. */
sealed interface RoutedRequest {
    data class OpenCapability(val capabilityId: String, val userText: String) : RoutedRequest
    data class Explain(val message: String) : RoutedRequest
}

class BasicCommandRouter {
    fun route(text: String): RoutedRequest {
        val normalized = text.trim().lowercase()
        return when {
            normalized.startsWith("convert ") || normalized.contains(" to ") ->
                RoutedRequest.OpenCapability("noviq.convert.length", text)
            normalized.startsWith("calculate ") || normalized.startsWith("calc ") ->
                RoutedRequest.OpenCapability("noviq.calculate.basic", text)
            normalized.startsWith("translate ") ->
                RoutedRequest.OpenCapability("noviq.text.translate", text)
            else -> RoutedRequest.Explain(
                "I have received your request. Task planning is being built; this starter currently routes basic conversion, calculation, and translation intents only."
            )
        }
    }
}
