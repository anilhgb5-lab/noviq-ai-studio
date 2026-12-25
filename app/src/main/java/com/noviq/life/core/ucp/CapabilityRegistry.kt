package com.noviq.life.core.ucp

/** In-process registry; capability IDs must be unique. */
class CapabilityRegistry {
    private val capabilities = linkedMapOf<String, NOVIQCapability>()

    @Synchronized
    fun register(capability: NOVIQCapability) {
        require(capability.descriptor.id.isNotBlank()) { "Capability ID cannot be blank" }
        require(capability.descriptor.id !in capabilities) {
            "Capability already registered: ${capability.descriptor.id}"
        }
        capabilities[capability.descriptor.id] = capability
    }

    @Synchronized
    fun findById(id: String): NOVIQCapability? = capabilities[id]

    @Synchronized
    fun findByCategory(category: String): List<NOVIQCapability> =
        capabilities.values.filter { it.descriptor.category.equals(category, ignoreCase = true) }

    @Synchronized
    fun all(): List<CapabilityDescriptor> = capabilities.values.map { it.descriptor }
}
