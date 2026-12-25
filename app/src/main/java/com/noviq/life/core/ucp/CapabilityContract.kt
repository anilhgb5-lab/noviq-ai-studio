package com.noviq.life.core.ucp

/** Stable metadata shared by built-in and connected NOVIQ capabilities. */
data class CapabilityDescriptor(
    val id: String,
    val name: String,
    val version: String,
    val category: String,
    val description: String,
    val requiresNetwork: Boolean = false,
    val requiresConfirmation: Boolean = false,
    val permissions: Set<String> = emptySet()
)

sealed interface CapabilityResult {
    data class Success(val message: String, val data: Map<String, String> = emptyMap()) : CapabilityResult
    data class Failure(val code: String, val safeMessage: String) : CapabilityResult
    data object Cancelled : CapabilityResult
}

interface NOVIQCapability {
    val descriptor: CapabilityDescriptor
    suspend fun execute(input: Map<String, String>): CapabilityResult
}
