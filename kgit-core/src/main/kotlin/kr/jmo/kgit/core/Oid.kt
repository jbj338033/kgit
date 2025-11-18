package kr.jmo.kgit.core

import java.security.MessageDigest

@JvmInline
value class Oid(val sha: String) {
    init {
        require(sha.length == 40 && sha.all { it in '0'..'9' || it in 'a'..'f' }) {
            "Invalid SHA-1 hash: $sha. Must be 40 hexadecimal characters."
        }
    }

    companion object {
        fun compute(data: ByteArray): Oid {
            val digest = MessageDigest.getInstance("SHA-1")
            val hashBytes = digest.digest(data)
            val hexString = hashBytes.joinToString("") { "%02x".format(it) }
            return Oid(hexString)
        }

        fun computeFromParts(vararg parts: ByteArray): Oid {
            val digest = MessageDigest.getInstance("SHA-1")
            parts.forEach { digest.update(it) }
            val hashBytes = digest.digest()
            val hexString = hashBytes.joinToString("") { "%02x".format(it) }
            return Oid(hexString)
        }
    }
}
