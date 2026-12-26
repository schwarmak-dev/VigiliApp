package com.example

import com.example.data.remote.PasswordResetValidator
import com.example.data.remote.RemotePasswordResetRepository
import com.example.data.remote.ResetConfirmResult
import com.example.data.remote.ResetRequestResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordResetTest {

    @Test
    fun validator_normalizesAndChecksEmail() {
        assertEquals("bruja@vigilia.cl", PasswordResetValidator.normalizeEmail("  BRUJA@Vigilia.cl  "))
        assertTrue(PasswordResetValidator.isValidEmail("bruja@vigilia.cl"))
        assertFalse(PasswordResetValidator.isValidEmail("sin-arroba.cl"))
        assertFalse(PasswordResetValidator.isValidEmail("a@b"))
        assertFalse(PasswordResetValidator.isValidEmail(""))
    }

    @Test
    fun validator_acceptsOnlySixDigitOtp() {
        assertTrue(PasswordResetValidator.isValidOtpCode("042819"))
        assertTrue(PasswordResetValidator.isValidOtpCode(" 123456 "))
        assertFalse(PasswordResetValidator.isValidOtpCode("12345"))
        assertFalse(PasswordResetValidator.isValidOtpCode("1234567"))
        assertFalse(PasswordResetValidator.isValidOtpCode("12ab56"))
    }

    @Test
    fun validator_requiresHttpsBaseUrl() {
        assertTrue(PasswordResetValidator.isHttpsBaseUrl("https://us-central1-vigilia.cloudfunctions.net/"))
        assertFalse(PasswordResetValidator.isHttpsBaseUrl("http://us-central1-vigilia.cloudfunctions.net"))
        assertFalse(PasswordResetValidator.isHttpsBaseUrl("https://user:pass@example.com"))
        assertFalse(PasswordResetValidator.isHttpsBaseUrl(""))
        assertEquals(
            "https://us-central1-vigilia.cloudfunctions.net",
            PasswordResetValidator.sanitizeBaseUrl(" https://us-central1-vigilia.cloudfunctions.net/// ")
        )
    }

    @Test
    fun repository_returnsNotConfiguredWhenBaseUrlBlank() = runTest {
        val repo = RemotePasswordResetRepository(baseUrl = "")
        val requestResult = repo.requestReset("bruja@vigilia.cl")
        val confirmResult = repo.confirmReset("bruja@vigilia.cl", "123456", "nuevaclave123")

        assertTrue(requestResult is ResetRequestResult.NotConfigured)
        assertTrue(confirmResult is ResetConfirmResult.NotConfigured)
    }

    @Test
    fun repository_rejectsInsecureHttpBaseUrl() = runTest {
        val repo = RemotePasswordResetRepository(baseUrl = "http://inseguro.ejemplo.com")
        val requestResult = repo.requestReset("bruja@vigilia.cl")
        assertTrue(requestResult is ResetRequestResult.NotConfigured)
    }

    @Test
    fun repository_rejectsInvalidEmailAndOtpBeforeNetworkCall() = runTest {
        val repo = RemotePasswordResetRepository(baseUrl = "https://us-central1-vigilia.cloudfunctions.net")
        assertTrue(repo.requestReset("correo-invalido") is ResetRequestResult.Error)
        assertTrue(repo.confirmReset("bruja@vigilia.cl", "123", "nuevaclave") is ResetConfirmResult.InvalidOrExpiredCode)
        assertTrue(repo.confirmReset("bruja@vigilia.cl", "123456", "123") is ResetConfirmResult.Error)
    }
}
