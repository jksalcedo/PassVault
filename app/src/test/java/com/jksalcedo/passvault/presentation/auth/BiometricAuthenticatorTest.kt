package com.jksalcedo.passvault.presentation.auth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BiometricAuthenticatorTest {

    @Test
    fun `automatic prompt is skipped when biometrics are unavailable`() {
        assertFalse(
            BiometricAuthenticator.shouldShowAutomaticPrompt(
                biometricLoginEnabled = true,
                canAuthenticate = false
            )
        )
    }

    @Test
    fun `automatic prompt is shown when enabled and available`() {
        assertTrue(
            BiometricAuthenticator.shouldShowAutomaticPrompt(
                biometricLoginEnabled = true,
                canAuthenticate = true
            )
        )
    }

    @Test
    fun `automatic prompt is skipped when biometric login is disabled`() {
        assertFalse(
            BiometricAuthenticator.shouldShowAutomaticPrompt(
                biometricLoginEnabled = false,
                canAuthenticate = true
            )
        )
    }
}
