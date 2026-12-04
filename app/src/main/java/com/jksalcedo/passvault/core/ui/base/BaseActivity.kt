package com.jksalcedo.passvault.core.ui.base

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.jksalcedo.passvault.PassVaultApplication
import com.jksalcedo.passvault.R
import com.jksalcedo.passvault.core.util.SessionManager
import com.jksalcedo.passvault.presentation.auth.UnlockActivity

/**
 * Base activity that applies common security settings like screenshot blocking.
 * All activities in the app should extend this class.
 */
abstract class BaseActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_REDIRECT_INTENT = "EXTRA_REDIRECT_INTENT"

        /**
         * Builds the intent used to show the unlock screen.
         *
         * When [redirect] is true the current screen is added as a redirect target so the
         * user can continue an in-progress operation (for example importing a backup)
         * after unlocking.
         */
        fun createUnlockIntent(
            context: Context,
            targetActivity: Class<out Activity>?,
            redirect: Boolean
        ): Intent {
            val intent = Intent(context, UnlockActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            if (redirect && targetActivity != null) {
                intent.putExtra(
                    EXTRA_REDIRECT_INTENT,
                    Intent(context, targetActivity).apply { flags = 0 }
                )
            }

            return intent
        }
    }

    private val preferenceRepository by lazy {
        (application as PassVaultApplication).container.preferenceRepository
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyTheme()
        val theme = preferenceRepository.getTheme()
        if (theme == "oled") {
            setTheme(R.style.Theme_PassVault_OLED)
        }
        super.onCreate(savedInstanceState)
        applySecuritySettings()
    }

    override fun onResume() {
        super.onResume()
        checkLockStatus()
    }

    private fun checkLockStatus() {
        if (this is UnlockActivity) return

        if (!SessionManager.isUnlocked) {
            goToUnlockScreen()
            return
        }

        val timeout = preferenceRepository.getAutoLockTimeout()
        val lastInteraction = preferenceRepository.getLastInteractionTime()

        if (timeout != -1L && lastInteraction > 0) {
            val elapsedTime = System.currentTimeMillis() - lastInteraction
            if (elapsedTime >= timeout) {
                SessionManager.isUnlocked = false
                goToUnlockScreen()
            }
        }
    }

    /**
     * Records a user interaction with the app.
     *
     * Activities and fragments that return from an external screen (for example the system
     * file picker) should call this so the inactivity timer does not expire while that
     * external screen was open.
     */
    fun recordInteraction() {
        (application as PassVaultApplication).recordInteraction()
    }

    /**
     * Whether this screen should be reopened after the user unlocks the app.
     *
     * Defaults to false so an auto-lock returns to the main vault list. Screens that
     * must not lose an in-progress operation can opt in.
     */
    protected open fun shouldRedirectAfterUnlock(): Boolean = false

    /**
     * Builds the unlock intent for this screen, including the redirect target when the
     * screen opted in via [shouldRedirectAfterUnlock].
     */
    internal fun buildUnlockIntent(): Intent {
        val redirect = shouldRedirectAfterUnlock()
        return createUnlockIntent(
            context = this,
            targetActivity = if (redirect) this::class.java else null,
            redirect = redirect
        )
    }

    private fun goToUnlockScreen() {
        startActivity(buildUnlockIntent())
        finish()
    }

    private fun applyTheme() {
        val theme = preferenceRepository.getTheme()
        val mode = when (theme) {
            "light" -> androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
            "dark", "oled" -> androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
            else -> androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(mode)
    }

    /**
     * Applies security settings like screenshot blocking based on user preferences.
     */
    private fun applySecuritySettings() {
        if (preferenceRepository.getBlockScreenshots()) {
            // Block screenshots and screen recording
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            // Allow screenshots
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
