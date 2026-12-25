package com.noviq.life.core.ucp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CapabilityRegistryTest {
    private val sample = object : NOVIQCapability {
        override val descriptor = CapabilityDescriptor(
            id = "noviq.test.sample",
            name = "Sample",
            version = "1.0.0",
            category = "test",
            description = "Registry test capability"
        )
        override suspend fun execute(input: Map<String, String>) =
            CapabilityResult.Success("ok")
    }

    @Test fun registerAndFindCapability() {
        val registry = CapabilityRegistry()
        registry.register(sample)
        assertNotNull(registry.findById("noviq.test.sample"))
        assertEquals(1, registry.findByCategory("test").size)
        assertEquals(1, registry.all().size)
    }

    @Test fun unknownCapabilityReturnsNull() {
        assertNull(CapabilityRegistry().findById("missing"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun duplicateIdIsRejected() {
        val registry = CapabilityRegistry()
        registry.register(sample)
        registry.register(sample)
    }
}
