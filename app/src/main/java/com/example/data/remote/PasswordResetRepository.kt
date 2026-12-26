package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed interface ResetRequestResult {
    data class Success(
        val message: String,
        val cooldownSeconds: Int,
        val expiresInSeconds: Int
    ) : ResetRequestResult

    data class RateLimited(
        val message: String,
        val retryAfterSeconds: Int
    ) : ResetRequestResult

    data class NotConfigured(
        val message: String
    ) : ResetRequestResult

    data class Error(
        val message: String
    ) : ResetRequestResult
}

sealed interface ResetConfirmResult {
    data class Success(val message: String) : ResetConfirmResult
    data class InvalidOrExpiredCode(val message: String) : ResetConfirmResult
    data class TooManyAttempts(val message: String) : ResetConfirmResult
    data class NotConfigured(val message: String) : ResetConfirmResult
    data class Error(val message: String) : ResetConfirmResult
}

interface PasswordResetRepository {
    suspend fun requestReset(email: String): ResetRequestResult
    suspend fun confirmReset(email: String, code: String, newPassword: String): ResetConfirmResult
}

object PasswordResetValidator {
    private val emailRegex = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")
    private val otpRegex = Regex("^\\d{6}$")

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun isValidEmail(email: String): Boolean =
        email.length in 5..254 && emailRegex.matches(email)

    fun isValidOtpCode(code: String): Boolean = otpRegex.matches(code.trim())

    fun sanitizeBaseUrl(raw: String): String = raw.trim().trimEnd('/')

    fun isHttpsBaseUrl(raw: String): Boolean {
        val cleaned = sanitizeBaseUrl(raw)
        if (cleaned.isEmpty()) return false
        return runCatching {
            val uri = URI(cleaned)
            uri.scheme.equals("https", ignoreCase = true) &&
                !uri.host.isNullOrBlank() &&
                uri.userInfo == null
        }.getOrDefault(false)
    }
}

class RemotePasswordResetRepository(
    private val baseUrl: String = BuildConfig.PASSWORD_RESET_BASE_URL,
    private val client: OkHttpClient = defaultClient
) : PasswordResetRepository {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun requestReset(email: String): ResetRequestResult = withContext(Dispatchers.IO) {
        val normalizedEmail = PasswordResetValidator.normalizeEmail(email)
        if (!PasswordResetValidator.isValidEmail(normalizedEmail)) {
            return@withContext ResetRequestResult.Error("Ingresa un correo electrónico válido.")
        }

        val cleanBase = PasswordResetValidator.sanitizeBaseUrl(baseUrl)
        if (cleanBase.isEmpty()) {
            return@withContext ResetRequestResult.NotConfigured(
                "El servicio de envío por correo aún no está conectado en esta compilación. Configura la URL de tus Cloud Functions para activar códigos reales."
            )
        }
        if (!PasswordResetValidator.isHttpsBaseUrl(cleanBase)) {
            return@withContext ResetRequestResult.NotConfigured(
                "La URL del servicio de recuperación debe usar HTTPS válido."
            )
        }

        val payload = JSONObject().put("email", normalizedEmail).toString()
        val request = Request.Builder()
            .url("$cleanBase/requestPasswordReset")
            .post(payload.toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = parseJsonOrNull(rawBody)
                val serverMessage = json?.optString("message")?.takeIf { it.isNotBlank() }

                when {
                    response.isSuccessful -> {
                        val cooldown = (json?.optInt("cooldownSeconds", DEFAULT_COOLDOWN_SECONDS)
                            ?: DEFAULT_COOLDOWN_SECONDS).coerceIn(15, 600)
                        val expiresIn = (json?.optInt("expiresInSeconds", DEFAULT_EXPIRES_IN_SECONDS)
                            ?: DEFAULT_EXPIRES_IN_SECONDS).coerceIn(60, 3600)
                        ResetRequestResult.Success(
                            message = serverMessage
                                ?: "Si hay una cuenta asociada a $normalizedEmail, enviamos un código de 6 dígitos.",
                            cooldownSeconds = cooldown,
                            expiresInSeconds = expiresIn
                        )
                    }
                    response.code == 429 -> {
                        val headerRetry = response.header("Retry-After")?.toIntOrNull()
                        val bodyRetry = json?.optInt("retryAfterSeconds", 0)?.takeIf { it > 0 }
                        val retrySeconds = (bodyRetry ?: headerRetry ?: DEFAULT_COOLDOWN_SECONDS).coerceIn(10, 3600)
                        ResetRequestResult.RateLimited(
                            message = serverMessage
                                ?: "Demasiadas solicitudes seguidas. Espera $retrySeconds s antes de volver a intentarlo.",
                            retryAfterSeconds = retrySeconds
                        )
                    }
                    response.code in 400..499 -> {
                        ResetRequestResult.Error(
                            serverMessage ?: "No se pudo procesar la solicitud. Revisa el correo e inténtalo nuevamente."
                        )
                    }
                    else -> {
                        ResetRequestResult.Error(
                            serverMessage ?: "El servicio de correo no está disponible en este momento. Intenta más tarde."
                        )
                    }
                }
            }
        } catch (_: UnknownHostException) {
            ResetRequestResult.Error("Sin conexión a internet o no se pudo resolver el servidor.")
        } catch (_: SocketTimeoutException) {
            ResetRequestResult.Error("El servidor tardó demasiado en responder. Inténtalo de nuevo.")
        } catch (_: IOException) {
            ResetRequestResult.Error("No pudimos conectar con el servicio de recuperación. Revisa tu red.")
        }
    }

    override suspend fun confirmReset(
        email: String,
        code: String,
        newPassword: String
    ): ResetConfirmResult = withContext(Dispatchers.IO) {
        val normalizedEmail = PasswordResetValidator.normalizeEmail(email)
        val cleanCode = code.trim()

        if (!PasswordResetValidator.isValidEmail(normalizedEmail)) {
            return@withContext ResetConfirmResult.Error("Ingresa un correo electrónico válido.")
        }
        if (!PasswordResetValidator.isValidOtpCode(cleanCode)) {
            return@withContext ResetConfirmResult.InvalidOrExpiredCode("Ingresa el código exacto de 6 dígitos.")
        }
        if (newPassword.length < 6) {
            return@withContext ResetConfirmResult.Error("La nueva contraseña debe tener al menos 6 caracteres.")
        }

        val cleanBase = PasswordResetValidator.sanitizeBaseUrl(baseUrl)
        if (cleanBase.isEmpty()) {
            return@withContext ResetConfirmResult.NotConfigured(
                "El servicio de verificación por correo aún no está conectado en esta compilación."
            )
        }
        if (!PasswordResetValidator.isHttpsBaseUrl(cleanBase)) {
            return@withContext ResetConfirmResult.NotConfigured(
                "La URL del servicio de recuperación debe usar HTTPS válido."
            )
        }

        val payload = JSONObject()
            .put("email", normalizedEmail)
            .put("code", cleanCode)
            .put("newPassword", newPassword)
            .toString()

        val request = Request.Builder()
            .url("$cleanBase/confirmPasswordReset")
            .post(payload.toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = parseJsonOrNull(rawBody)
                val serverMessage = json?.optString("message")?.takeIf { it.isNotBlank() }

                when {
                    response.isSuccessful -> {
                        ResetConfirmResult.Success(
                            message = serverMessage ?: "Contraseña actualizada. Ya puedes iniciar sesión."
                        )
                    }
                    response.code == 429 -> {
                        ResetConfirmResult.TooManyAttempts(
                            message = serverMessage
                                ?: "Superaste el máximo de intentos permitidos. Solicita un nuevo código."
                        )
                    }
                    response.code == 400 || response.code == 401 || response.code == 404 || response.code == 410 -> {
                        ResetConfirmResult.InvalidOrExpiredCode(
                            message = serverMessage
                                ?: "El código es incorrecto o ya venció. Solicita uno nuevo."
                        )
                    }
                    else -> {
                        ResetConfirmResult.Error(
                            serverMessage ?: "No se pudo actualizar la contraseña en este momento. Intenta más tarde."
                        )
                    }
                }
            }
        } catch (_: UnknownHostException) {
            ResetConfirmResult.Error("Sin conexión a internet o no se pudo resolver el servidor.")
        } catch (_: SocketTimeoutException) {
            ResetConfirmResult.Error("El servidor tardó demasiado en responder. Inténtalo de nuevo.")
        } catch (_: IOException) {
            ResetConfirmResult.Error("No pudimos verificar el código. Revisa tu conexión.")
        }
    }

    private fun parseJsonOrNull(raw: String): JSONObject? {
        if (raw.isBlank()) return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    companion object {
        const val DEFAULT_COOLDOWN_SECONDS = 60
        const val DEFAULT_EXPIRES_IN_SECONDS = 600

        private val defaultClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(false)
                .build()
        }
    }
}
