package com.example.data

import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class AuthProfile(
    val activated: Boolean = false,
    val loggedIn: Boolean = false,
    val isDemo: Boolean = false,
    val demoExpiresAt: Long = 0L,
    val fullName: String = "",
    val email: String = "",
    val username: String = "",
    val pinHash: String = "",
    val activationKey: String = ""
) {
    fun isSessionActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!loggedIn) return false
        if (isDemo) return nowMs < demoExpiresAt
        return activated && username.isNotBlank()
    }

    fun activeUserSignature(): String = when {
        isDemo -> "MODO DEMO (2h)"
        username.isNotBlank() -> if (fullName.isNotBlank()) "$fullName ($username)" else username
        else -> "Alberto Macal"
    }

    fun demoRemainingMinutes(nowMs: Long = System.currentTimeMillis()): Int {
        if (!isDemo || !loggedIn) return 0
        val remMs = (demoExpiresAt - nowMs).coerceAtLeast(0L)
        return ((remMs + 59_999L) / 60_000L).toInt()
    }
}

object AuthSecurityManager {
    const val ADMIN_MASTER_USER = "AMACAL"
    const val ADMIN_MASTER_PIN = "9937"
    const val ADMIN_MASTER_KEY = "MD-ADMIN-9937"
    const val ADMIN_CONTACT_WA = "5219616996331"
    const val ADMIN_CONTACT_EMAIL = "alberto.macalb@gmail.com"
    const val DEMO_DURATION_MS = 2L * 60L * 60L * 1000L

    private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val PBKDF2_KEY_BITS = 256
    private const val SALT_BYTES = 16

    private val secureRandom = SecureRandom()

    fun normalizeMdUserCode(raw: String?): String {
        val s = (raw ?: "").trim().uppercase(Locale.ROOT)
        if (s.isEmpty()) return ""
        if (s == ADMIN_MASTER_USER || s == "DEMO") return s
        val mFull = Regex("^MDUS[-_\\s]*(\\d+)$").matchEntire(s)
        if (mFull != null) {
            val num = (mFull.groupValues[1].toIntOrNull() ?: 1).coerceAtLeast(1)
            return "MDUS-${num.toString().padStart(3, '0')}"
        }
        val mNum = Regex("^(\\d+)$").matchEntire(s)
        if (mNum != null) {
            val num = (mNum.groupValues[1].toIntOrNull() ?: 1).coerceAtLeast(1)
            return "MDUS-${num.toString().padStart(3, '0')}"
        }
        return s
    }

    fun formatMdusCode(seq: Int): String = "MDUS-${seq.coerceAtLeast(1).toString().padStart(3, '0')}"

    fun extractMdusNumber(code: String?): Int? {
        val m = Regex("^MDUS-(\\d+)$").matchEntire((code ?: "").trim().uppercase(Locale.ROOT))
        return m?.groupValues?.get(1)?.toIntOrNull()
    }

    /**
     * Deterministic activation key compatible with the MD SUITE MCL V5.0 administrator generator.
     */
    fun computeUserActivationKey(fullName: String, email: String, username: String): String {
        val normUser = normalizeMdUserCode(username)
        val seed = "${TextFormatters.norm(fullName)}|${TextFormatters.norm(email)}|$normUser|REFACCIONES_MD_2026"
        val raw = legacyCompatHash(seed)
        return "MD-${raw.substring(0, 4)}-${raw.substring(4, 8)}"
    }

    fun isValidActivationKey(enteredKey: String, fullName: String, email: String, username: String): Boolean {
        val clean = enteredKey.trim().uppercase(Locale.ROOT)
        if (clean.isEmpty()) return false
        val expected = computeUserActivationKey(fullName, email, username)
        return constantTimeEquals(clean, expected) || constantTimeEquals(clean, ADMIN_MASTER_KEY)
    }

    fun isValidPinFormat(pin: String): Boolean = Regex("^\\d{4,8}$").matches(pin.trim())

    fun isMasterAdminPin(pin: String): Boolean = constantTimeEquals(pin.trim(), ADMIN_MASTER_PIN)

    fun isMasterLogin(username: String, pin: String): Boolean =
        normalizeMdUserCode(username) == ADMIN_MASTER_USER && constantTimeEquals(pin.trim(), ADMIN_MASTER_PIN)

    /**
     * Strong salted PBKDF2-HMAC-SHA256 hash for local PIN verification.
     */
    fun hashPinSecure(pin: String): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val derived = derivePbkdf2(pin.trim().toCharArray(), salt)
        return "PBKDF2$${toHex(salt)}$${toHex(derived)}"
    }

    fun verifyPinSecure(pin: String, storedHash: String): Boolean {
        val cleanPin = pin.trim()
        if (cleanPin.isEmpty() || storedHash.isBlank()) return false
        val parts = storedHash.split('$')
        if (parts.size == 3 && parts[0] == "PBKDF2") {
            val salt = fromHex(parts[1]) ?: return false
            val expected = fromHex(parts[2]) ?: return false
            val actual = derivePbkdf2(cleanPin.toCharArray(), salt)
            return MessageDigest.isEqual(actual, expected)
        }
        return false
    }

    fun buildActivationRequestMessage(fullName: String, email: String, username: String): String {
        val normUser = normalizeMdUserCode(username)
        val expectedKey = computeUserActivationKey(fullName, email, normUser)
        return listOf(
            "*Solicitud de Llave de Activación · Refacciones MD*",
            "Nombre completo: *${fullName.trim()}*",
            "Correo electrónico: *${email.trim()}*",
            "Usuario solicitado: *$normUser*",
            "Referencia de registro: $expectedKey"
        ).joinToString("\n")
    }

    fun buildGeneratedKeyShareMessage(fullName: String, email: String, username: String, key: String): String {
        val normUser = normalizeMdUserCode(username)
        return listOf(
            "*Llave de Activación · Refacciones MD*",
            "Usuario: *$normUser*",
            "Nombre: ${fullName.trim()}",
            "Correo: ${email.trim()}",
            "Llave de Activación: *$key*"
        ).joinToString("\n")
    }

    fun serializeProfile(profile: AuthProfile): String {
        return JSONObject().apply {
            put("activated", profile.activated)
            put("loggedIn", profile.loggedIn)
            put("isDemo", profile.isDemo)
            put("demoExpiresAt", profile.demoExpiresAt)
            put("fullName", profile.fullName)
            put("email", profile.email)
            put("username", profile.username)
            put("pinHash", profile.pinHash)
            put("activationKey", profile.activationKey)
        }.toString()
    }

    fun deserializeProfile(raw: String?): AuthProfile {
        if (raw.isNullOrBlank()) return AuthProfile()
        return runCatching {
            val obj = JSONObject(raw)
            AuthProfile(
                activated = obj.optBoolean("activated", false),
                loggedIn = obj.optBoolean("loggedIn", false),
                isDemo = obj.optBoolean("isDemo", false),
                demoExpiresAt = obj.optLong("demoExpiresAt", 0L),
                fullName = obj.optString("fullName", ""),
                email = obj.optString("email", ""),
                username = obj.optString("username", ""),
                pinHash = obj.optString("pinHash", ""),
                activationKey = obj.optString("activationKey", "")
            )
        }.getOrDefault(AuthProfile())
    }

    private fun derivePbkdf2(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGO).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun legacyCompatHash(str: String): String {
        var h1 = 0x811c9dc5u
        var h2 = 0x01000193u
        for (i in str.indices) {
            val ch = str[i].code.toUInt()
            h1 = (h1 xor ch) * 0x01000193u
            h2 = h2 * 31u + ch + (i * 17).toUInt()
        }
        val p1 = h1.toString(16).padStart(8, '0').uppercase(Locale.ROOT)
        val p2 = h2.toString(16).padStart(8, '0').uppercase(Locale.ROOT)
        return p1 + p2
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(StandardCharsets.UTF_8)
        val bBytes = b.toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(aBytes, bBytes)
    }

    private fun toHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b.toInt() and 0xFF))
        }
        return sb.toString()
    }

    private fun fromHex(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        return runCatching {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}
