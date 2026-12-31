package com.markq.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkQSecretMigrationTest {
    @Test
    fun copiesPlaintextWhenEncryptedStoreIsEmpty() {
        val result = MarkQSecretMigration.migrate(
            plainShared = "shared-pass",
            plainPrivate = "private-pass",
            encryptedShared = "",
            encryptedPrivate = "",
        )
        assertEquals("shared-pass", result.sharedPassword)
        assertEquals("private-pass", result.privatePassword)
        assertTrue(result.clearSharedPlain)
        assertTrue(result.clearPrivatePlain)
    }

    @Test
    fun keepsEncryptedPasswordAndStillClearsPlaintext() {
        val result = MarkQSecretMigration.migrate(
            plainShared = "old-plain",
            plainPrivate = null,
            encryptedShared = "already-encrypted",
            encryptedPrivate = "",
        )
        assertEquals("already-encrypted", result.sharedPassword)
        assertEquals("", result.privatePassword)
        assertTrue(result.clearSharedPlain)
        assertFalse(result.clearPrivatePlain)
    }
}
