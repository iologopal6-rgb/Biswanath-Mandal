package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom

object AuthSecurity {
    private const val ADMIN_SALT = "ff_arena_admin_v1"
    private const val ADMIN_HASH_HEX =
        "ea3bbf433b5c032e4b14dc7c49f04e8e2ef91a5efe3c5aa3bf83e486f2d9b443"

    private val random = SecureRandom()

    fun generateSaltHex(byteCount: Int = 16): String {
        val bytes = ByteArray(byteCount)
        random.nextBytes(bytes)
        return bytes.toHexString()
    }

    fun hashPassword(salt: String, password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return digest.toHexString()
    }

    fun verifyPassword(salt: String, password: String, expectedHashHex: String): Boolean {
        val candidateBytes = hashPassword(salt, password).toByteArray(Charsets.UTF_8)
        val expectedBytes = expectedHashHex.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(candidateBytes, expectedBytes)
    }

    fun verifyAdminPassword(passwordInput: String): Boolean {
        return verifyPassword(ADMIN_SALT, passwordInput, ADMIN_HASH_HEX)
    }

    fun generateFourDigitOtp(): String {
        val code = 1000 + random.nextInt(9000)
        return code.toString()
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte) }
}
