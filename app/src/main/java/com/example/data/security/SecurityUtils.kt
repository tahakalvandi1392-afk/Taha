package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom

object SecurityUtils {
    private val secureRandom = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(Charsets.UTF_8)
        val hash = digest.digest(input)
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
        return hashPassword(password, salt) == expectedHash
    }

    fun generateOtpCode(): String {
        val code = 100000 + secureRandom.nextInt(900000)
        return code.toString()
    }

    fun generateE2eeFingerprint(chatId: String, userA: String, userB: String): String {
        val sorted = listOf(userA, userB).sorted().joinToString(":")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$chatId:$sorted:RASA_E2EE_V1".toByteArray(Charsets.UTF_8))
        return digest.take(16)
            .chunked(2)
            .joinToString(" ") { pair -> pair.joinToString("") { "%02X".format(it) } }
    }
}
