package com.example.mustika.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {
    @Test
    fun `verifies the right password only`() {
        val hash = PasswordHasher.hash("rahasia123")
        assertTrue(PasswordHasher.verify("rahasia123", hash))
        assertFalse(PasswordHasher.verify("rahasia124", hash))
        assertFalse(hash.contains("rahasia123"))
    }

    @Test
    fun `same password gets a different salt each time`() {
        assertNotEquals(PasswordHasher.hash("password"), PasswordHasher.hash("password"))
    }

    @Test
    fun `malformed hashes are rejected`() {
        assertFalse(PasswordHasher.verify("password", "password"))
        assertFalse(PasswordHasher.verify("password", "pbkdf2_sha256\$x\$y\$z"))
    }
}
