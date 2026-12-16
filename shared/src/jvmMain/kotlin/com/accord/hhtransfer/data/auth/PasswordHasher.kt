package com.accord.hhtransfer.data.auth

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** A stored password: its hash and what made it. Never the password itself. */
class PasswordHash(val salt: ByteArray, val hash: ByteArray, val iterations: Int)

/** Turns passwords into [PasswordHash]es and checks them. */
interface PasswordHasher {
    fun hash(password: String): PasswordHash

    /**
     * Whether [password] matches [stored]. With no [stored] hash (an unknown username) it still does
     * the work of a check and returns false, so a failure takes as long whatever its cause.
     */
    fun verify(password: String, stored: PasswordHash?): Boolean
}

/** PBKDF2 with HMAC-SHA256, a random salt per password, compared in constant time. */
class Pbkdf2PasswordHasher(
    private val iterations: Int = DEFAULT_ITERATIONS,
    private val random: SecureRandom = SecureRandom(),
) : PasswordHasher {

    override fun hash(password: String): PasswordHash {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        return PasswordHash(salt, derive(password, salt, iterations), iterations)
    }

    override fun verify(password: String, stored: PasswordHash?): Boolean {
        val target = stored ?: UNMATCHABLE
        val matches = MessageDigest.isEqual(derive(password, target.salt, target.iterations), target.hash)
        return stored != null && matches
    }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        const val DEFAULT_ITERATIONS = 210_000
        private const val SALT_BYTES = 16
        private const val KEY_BITS = 256

        /** Checked against when there is no account, so the work is the same; nothing matches it. */
        private val UNMATCHABLE = PasswordHash(ByteArray(SALT_BYTES), ByteArray(KEY_BITS / 8), DEFAULT_ITERATIONS)
    }
}
