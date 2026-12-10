package com.example.pw1_tv_32_tymoshchenko.auth

import android.util.Base64
import org.json.JSONObject
import java.security.MessageDigest

enum class MicrogridRole(val title: String) {
    ADMIN("Адміністратор"),
    USER("Користувач")
}

data class AuthSession(
    val username: String,
    val displayName: String,
    val role: MicrogridRole
)

data class DecodedToken(
    val subject: String,
    val displayName: String,
    val role: MicrogridRole,
    val issuedAtMs: Long,
    val expiresAtMs: Long,
    val rawToken: String
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs >= expiresAtMs
}

fun formatCompactUserName(rawName: String, maxChars: Int = 12): String {
    val clean = rawName.trim()
    if (clean.isEmpty()) return "Оператор"
    if (clean.length <= maxChars) return clean
    val prefixLength = (maxChars - 3).coerceAtLeast(3)
    return clean.take(prefixLength).trimEnd() + "..."
}

object PasswordHasher {
    fun sha256(plainText: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(plainText.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

object MockJwtCodec {
    private const val HEADER_B64 = "eyJhbGciOiJOT05FIiwidHlwIjoiSldUIn0"
    private const val SIGNATURE = "microgrid_v19_sig"

    fun generateToken(
        username: String,
        displayName: String = username,
        role: MicrogridRole,
        ttlMillis: Long = 12 * 60 * 60 * 1000L,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val payloadJson = JSONObject().apply {
            put("sub", username)
            put("name", displayName)
            put("role", role.name)
            put("iat", nowMs)
            put("exp", nowMs + ttlMillis)
        }.toString()

        val payloadB64 = Base64.encodeToString(
            payloadJson.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return "$HEADER_B64.$payloadB64.$SIGNATURE"
    }

    fun decodeAndValidate(token: String?, nowMs: Long = System.currentTimeMillis()): Result<DecodedToken> {
        if (token.isNullOrBlank()) {
            return Result.failure(SecurityException("Токен сесії відсутній"))
        }
        val parts = token.split(".")
        if (parts.size != 3 || parts[2] != SIGNATURE) {
            return Result.failure(SecurityException("Некоректний формат або підпис токена"))
        }
        return try {
            val decodedBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP)
            val json = JSONObject(String(decodedBytes, Charsets.UTF_8))
            val sub = json.optString("sub", "")
            val name = json.optString("name", sub)
            val roleStr = json.optString("role", "")
            val iat = json.optLong("iat", 0L)
            val exp = json.optLong("exp", 0L)

            if (sub.isBlank() || roleStr.isBlank() || exp <= 0L) {
                return Result.failure(SecurityException("Пошкоджене корисне навантаження токена"))
            }

            val role = runCatching { MicrogridRole.valueOf(roleStr) }
                .getOrElse { return Result.failure(SecurityException("Невідома роль у токені: $roleStr")) }

            val decoded = DecodedToken(
                subject = sub,
                displayName = name.ifBlank { sub },
                role = role,
                issuedAtMs = iat,
                expiresAtMs = exp,
                rawToken = token
            )

            if (decoded.isExpired(nowMs)) {
                Result.failure(TokenExpiredException("Термін дії сесії вичерпано. Виконайте вхід знову."))
            } else {
                Result.success(decoded)
            }
        } catch (e: Exception) {
            Result.failure(SecurityException("Помилка перевірки токена: ${e.message}", e))
        }
    }
}

class TokenExpiredException(message: String) : RuntimeException(message)

class AccessForbiddenException(message: String) : RuntimeException(message)