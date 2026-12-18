package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.IdRules.Type
import org.apwlabs.krypton.crypto.ItemCrypto
import org.apwlabs.krypton.data.IdSecret
import org.apwlabs.krypton.data.IdTemplates
import org.apwlabs.krypton.data.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import javax.crypto.AEADBadTagException

class IdSecretTest {
    private val vmk = ByteArray(32) { it.toByte() }

    @Test
    fun roundTripThroughEncryption() {
        val values = linkedMapOf(
            "name" to "रवि कुमार", "number" to "234567890124", "address" to "12, MG Road\nPune"
        )
        val blob = ItemCrypto.encrypt(
            vmk, Kind.Identity.ordinal, 4L, IdSecret(Type.AADHAAR, values).pack()
        )
        val back = IdSecret.unpack(ItemCrypto.decrypt(vmk, Kind.Identity.ordinal, 4L, blob))
        assertEquals(Type.AADHAAR, back.type)
        assertEquals(values, back.values)
    }

    @Test
    fun cannotBeOpenedAsAnotherKindOrItem() {
        val blob = ItemCrypto.encrypt(
            vmk, Kind.Identity.ordinal, 4L, IdSecret(Type.PAN, mapOf("name" to "A")).pack()
        )
        assertThrows(AEADBadTagException::class.java) {
            ItemCrypto.decrypt(
                vmk, Kind.Card.ordinal, 4L, blob
            )
        }
        assertThrows(AEADBadTagException::class.java) {
            ItemCrypto.decrypt(
                vmk, Kind.Identity.ordinal, 5L, blob
            )
        }
    }

    @Test
    fun everyTemplateIsWellFormed() {
        Type.entries.forEach { type ->
            val keys = IdTemplates.fields(type).map { it.key }
            assertEquals("name", keys[0])
            assertEquals("number", keys[1])
            assertEquals("notes", keys.last())
            assertEquals("$type has repeated keys", keys.size, keys.toSet().size)
        }
    }
}