package com.jksalcedo.passvault

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import com.jksalcedo.passvault.core.backup.BackupScheduler
import com.jksalcedo.passvault.core.backup.BackupStorage
import com.jksalcedo.passvault.core.ui.base.BaseActivity
import com.jksalcedo.passvault.core.util.PassVaultCrashHandler
import com.jksalcedo.passvault.core.util.SessionManager
import com.jksalcedo.passvault.core.worker.BackupWorkerFactory
import com.jksalcedo.passvault.data.AppContainer
import com.jksalcedo.passvault.data.repository.PasswordRepository
import com.jksalcedo.passvault.data.repository.PreferenceRepository
import com.jksalcedo.passvault.presentation.auth.UnlockActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PassVaultApplication : Application(),
    Configuration.Provider {

    lateinit var container: AppContainer
        private set

    private lateinit var passwordRepository: PasswordRepository
    private lateinit var preferenceRepository: PreferenceRepository
    private lateinit var workerFactory: BackupWorkerFactory
    private var lastInteractionTime: Long = 0

    companion object {
        // Removed fixed timeout
    }

    override fun onCreate() {
        super.onCreate()

        container = AppContainer(this.applicationContext)
        passwordRepository = container.passwordRepository
        preferenceRepository = container.preferenceRepository
        workerFactory = BackupWorkerFactory(passwordRepository, preferenceRepository)

        // Initialize WorkManager eagerly and restore the periodic backup job if it was
        // enabled previously. Without this, auto backups only start after the user
        // toggles the switch again.
        try {
            BackupScheduler.sync(this, preferenceRepository, ExistingPeriodicWorkPolicy.KEEP)
        } catch (e: Exception) {
            android.util.Log.e("PassVaultApplication", "Failed to sync backup scheduler", e)
        }

        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(
            PassVaultCrashHandler(
                this,
                preferenceRepository,
                defaultHandler
            )
        )

        // Initialize default categories
        CoroutineScope(Dispatchers.IO).launch {
            if (preferenceRepository.isFirstLaunch()) {
                container.categoryRepository.initializeDefaultCategories()
            }

            // Older releases wrote a fake "last backup" timestamp without creating a
            // file. Clear it so the settings screen no longer shows a false date.
            if (preferenceRepository.getLastBackupTime() > 0 &&
                BackupStorage.listBackups(this@PassVaultApplication, preferenceRepository).isEmpty()
            ) {
                preferenceRepository.setLastBackupTime(0L)
            }
        }

        // Apply Dynamic Colors if enabled
        if (preferenceRepository.getUseDynamicColors()) {
            com.google.android.material.color.DynamicColors.applyToActivitiesIfAvailable(this)
        }

        // Initialize interaction time from prefs to handle process death
        lastInteractionTime = preferenceRepository.getLastInteractionTime()
        if (lastInteractionTime == 0L) {
            lastInteractionTime = System.currentTimeMillis()
            preferenceRepository.setLastInteractionTime(lastInteractionTime)
        }

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                // Check if app should be locked due to inactivity
                val timeout = preferenceRepository.getAutoLockTimeout()

                if (timeout != -1L && lastInteractionTime > 0 &&
                    System.currentTimeMillis() - lastInteractionTime >= timeout &&
                    activity !is UnlockActivity &&
                    !activity.isFinishing &&
                    !activity.isDestroyed
                ) {
                    SessionManager.isUnlocked = false
                    // Lock the app by launching UnlockActivity. Reuse the activity's
                    // intent so screens that must preserve an in-progress operation can
                    // opt into being reopened after unlock.
                    val intent = if (activity is BaseActivity) {
                        activity.buildUnlockIntent()
                    } else {
                        Intent(activity, UnlockActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                    }
                    activity.startActivity(intent)
                }
            }

            override fun onActivityPaused(activity: Activity) {
                // Record the time when user leaves the app
                recordInteraction()
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    /**
     * Refreshes the inactivity timer after a user interaction that happens outside the
     * normal activity lifecycle, such as returning from the system file picker.
     *
     * Without this, a picker that stays open longer than the configured auto-lock timeout
     * would cause the app to lock the moment the result is returned, discarding in-progress
     * work such as restoring a backup.
     */
    fun recordInteraction() {
        lastInteractionTime = System.currentTimeMillis()
        preferenceRepository.setLastInteractionTime(lastInteractionTime)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
