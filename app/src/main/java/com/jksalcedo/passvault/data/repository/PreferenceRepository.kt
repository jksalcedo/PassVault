package com.jksalcedo.passvault.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Repository for managing app preferences.
 * @param context The application context.
 */
class PreferenceRepository(context: Context) {

    companion object {
        private const val KEY_HAS_AUTHENTICATED_BEFORE = "has_authenticated_before"
        private const val KEY_BACKUP_FILENAME_FORMAT = "backup_filename_format"
        private const val KEY_BACKUP_FILENAME_HISTORY = "backup_filename_format_history"
        private const val MAX_FILENAME_HISTORY = 25
        private const val DEFAULT_BACKUP_FILENAME_FORMAT = "passvault_backup_{timestamp}"
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val authPrefs: SharedPreferences =
        context.getSharedPreferences("auth", Context.MODE_PRIVATE)

    /**
     * Gets the max failed PIN attempts allowed.
     * @return The max attempts. Default is 5.
     */
    fun getMaxFailedAttempts(): Int {
        return try {
            prefs.getString("max_failed_attempts", "5")?.toInt() ?: 5
        } catch (_: Exception) {
            5
        }
    }

    /**
     * Gets the lockout duration in milliseconds.
     * @return The duration in milliseconds. Default is 30000 (30 seconds).
     */
    fun getLockoutDuration(): Long {
        return try {
            prefs.getString("lockout_duration", "30000")?.toLong() ?: 30000L
        } catch (_: Exception) {
            30000L
        }
    }

    /**
     * Gets the current number of failed PIN attempts.
     * @return The number of failed attempts.
     */
    fun getFailedPinAttempts(): Int {
        return authPrefs.getInt("failed_pin_attempts", 0)
    }

    /**
     * Sets the number of failed PIN attempts.
     * @param count The number of failed attempts.
     */
    fun setFailedPinAttempts(count: Int) {
        authPrefs.edit { putInt("failed_pin_attempts", count) }
    }

    /**
     * Increments the failed PIN attempts counter.
     * @return The new count.
     */
    fun incrementFailedPinAttempts(): Int {
        val current = getFailedPinAttempts()
        val newCount = current + 1
        setFailedPinAttempts(newCount)
        return newCount
    }

    /**
     * Gets the time when the PIN lockout ends.
     * @return The timestamp in milliseconds.
     */
    fun getPinLockoutEndTime(): Long {
        return authPrefs.getLong("pin_lockout_end_time", 0L)
    }

    /**
     * Sets the time when the PIN lockout ends.
     * @param time The timestamp in milliseconds.
     */
    fun setPinLockoutEndTime(time: Long) {
        authPrefs.edit { putLong("pin_lockout_end_time", time) }
    }

    /**
     * Checks if the PIN is currently locked out.
     * @return True if locked out, false otherwise.
     */
    fun isPinLockedOut(): Boolean {
        return System.currentTimeMillis() < getPinLockoutEndTime()
    }

    /**
     * Gets the remaining lockout time in milliseconds.
     * @return The remaining time, or 0 if not locked out.
     */
    fun getRemainingLockoutTime(): Long {
        val remaining = getPinLockoutEndTime() - System.currentTimeMillis()
        return if (remaining > 0) remaining else 0L
    }

    /**
     * Sets the export format.
     * @param format The export format to set.
     */
    fun setExportFormat(format: String) {
        prefs.edit { putString("export_format", format) }
    }

    /**
     * Gets the export format.
     * @return The export format.
     */
    fun getExportFormat(): String {
        return prefs.getString("export_format", "json") ?: "json"
    }

    /**
     * Sets whether auto backups are enabled.
     * @param enabled True to enable, false to disable.
     */
    fun setAutoBackups(enabled: Boolean) {
        prefs.edit { putBoolean("auto_backups", enabled) }
    }

    /**
     * Gets whether auto backups are enabled.
     * @return True if enabled, false otherwise.
     */
    fun getAutoBackups(): Boolean {
        return prefs.getBoolean("auto_backups", false)
    }

    /**
     * Updates the last backup time to the current time.
     */
    fun updateLastBackupTime() {
        setLastBackupTime(System.currentTimeMillis())
    }

    /**
     * Sets the last backup time.
     * @param time The timestamp in milliseconds. Use 0 to clear it.
     */
    fun setLastBackupTime(time: Long) {
        prefs.edit { putLong("last_backup_time", time) }
    }

    /**
     * Gets the last backup time.
     * @return The last backup time in milliseconds.
     */
    fun getLastBackupTime(): Long {
        return prefs.getLong("last_backup_time", 0L)
    }

    /**
     * Sets whether authentication is required for export.
     * @param enabled True to enable, false to disable.
     */
    fun setRequireAuthForExport(enabled: Boolean) {
        prefs.edit { putBoolean("require_auth_export", enabled) }
    }

    /**
     * Gets whether authentication is required for export.
     * @return True if enabled, false otherwise.
     */
    fun getRequireAuthForExport(): Boolean {
        return prefs.getBoolean("require_auth_export", true)
    }

    /**
     * Sets whether backups should be encrypted.
     * @param enabled True to enable, false to disable.
     */
    fun setEncryptBackups(enabled: Boolean) {
        prefs.edit { putBoolean("encrypt_backups", enabled) }
    }

    /**
     * Gets whether backups should be encrypted.
     * @return True if enabled, false otherwise.
     */
    fun getEncryptBackups(): Boolean {
        return prefs.getBoolean("encrypt_backups", true)
    }

    /**
     * Gets the password for auto backups.
     * @return The password, or null if not set.
     */
    fun getPasswordForAutoBackups(): String? {
        return prefs.getString("auto_backup_password", null)
    }

    /**
     * Sets the password for auto backups.
     * @param password The password to set.
     */
    fun setPasswordForAutoBackups(password: String) {
        prefs.edit { putString("auto_backup_password", password) }
    }

    /**
     * Whether auto backups are enabled but cannot run because encryption is enabled and
     * no backup password has been configured yet.
     *
     * This happens for installs that enabled auto backups before the password prompt
     * existed. The UI prompts for a password immediately when this returns true.
     */
    fun isAutoBackupSetupRequired(): Boolean {
        if (!getAutoBackups()) return false
        if (!getEncryptBackups()) return false
        return getPasswordForAutoBackups().isNullOrEmpty()
    }

    /**
     * Gets the current sort option for the password list.
     * @return The current sort option as a String.
     */
    fun getSortOption(): String {
        return prefs.getString("sort_option", "NAME_ASC") ?: "NAME_ASC"
    }

    fun setSortOption(sortOption: String) {
        prefs.edit { putString("sort_option", sortOption) }
    }

    /**
     * Sets whether screenshots should be blocked.
     * @param enabled True to block, false to allow.
     */
    fun setBlockScreenshots(enabled: Boolean) {
        prefs.edit { putBoolean("block_screenshots", enabled) }
    }

    /**
     * Gets whether screenshots should be blocked.
     * @return True if screenshots are blocked, false otherwise.
     */
    fun getBlockScreenshots(): Boolean {
        return prefs.getBoolean("block_screenshots", true)
    }

    fun setBiometricLoginEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("biometric_login_enabled", enabled) }
    }

    fun getBiometricLoginEnabled(): Boolean {
        return prefs.getBoolean("biometric_login_enabled", true)
    }

    /**
     * Sets the backup location URI string.
     * @param uri The URI string of the backup directory.
     */
    fun setBackupLocation(uri: String?) {
        prefs.edit { putString("backup_location", uri) }
    }

    /**
     * Gets the backup location URI string.
     * @return The URI string, or null if not set (default internal storage).
     */
    fun getBackupLocation(): String? {
        return prefs.getString("backup_location", null)
    }

    /**
     * Sets the max number of backups to keep.
     * @param count The number of backups. -1 for unlimited.
     */
    fun setBackupRetention(count: Int) {
        prefs.edit { putInt("backup_retention", count) }
    }

    /**
     * Gets the max number of backups to keep.
     * @return The number of backups. Default is 10.
     */
    fun getBackupRetention(): Int {
        return prefs.getInt("backup_retention", 10)
    }

    /**
     * Sets the number of backup copies to keep.
     * @param count The number of backup copies.
     */
    fun setBackupCopies(count: Int) {
        prefs.edit { putInt("backup_copies", count) }
    }

    /**
     * Gets the number of backup copies to keep.
     * @return The number of backup copies. Default is 1.
     */
    fun getBackupCopies(): Int {
        return prefs.getInt("backup_copies", 1)
    }

    /**
     * Sets whether to use the bottom app bar.
     * @param enabled True to use bottom app bar, false for top toolbar.
     */
    fun setUseBottomAppBar(enabled: Boolean) {
        prefs.edit { putBoolean("use_bottom_app_bar", enabled) }
    }

    /**
     * Gets whether to use the bottom app bar.
     * @return True if using bottom app bar, false otherwise.
     */
    fun getUseBottomAppBar(): Boolean {
        return prefs.getBoolean("use_bottom_app_bar", false)
    }

    /**
     * Sets the app theme.
     * @param theme The theme to set (system, light, dark, oled).
     */
    fun setTheme(theme: String) {
        prefs.edit { putString("app_theme", theme) }
    }

    /**
     * Gets the app theme.
     * @return The app theme (system, light, dark, oled).
     */
    fun getTheme(): String {
        return prefs.getString("app_theme", "system") ?: "system"
    }

    /**
     * Sets whether to use dynamic colors (Material You).
     * @param enabled True to enable dynamic colors, false otherwise.
     */
    fun setUseDynamicColors(enabled: Boolean) {
        prefs.edit { putBoolean("use_dynamic_colors", enabled) }
    }

    /**
     * Gets whether to use dynamic colors (Material You).
     * @return True if dynamic colors are enabled, false otherwise.
     */
    fun getUseDynamicColors(): Boolean {
        return prefs.getBoolean("use_dynamic_colors", true)
    }

    /**
     * Sets the auto-lock timeout in milliseconds.
     * @param timeout The timeout in milliseconds. -1 for never.
     */
    fun setAutoLockTimeout(timeout: Long) {
        prefs.edit { putString("auto_lock_timeout", timeout.toString()) }
    }

    /**
     * Gets the auto-lock timeout in milliseconds.
     * @return The timeout in milliseconds. Default is 60000 (1 minute).
     */
    fun getAutoLockTimeout(): Long {
        return try {
            prefs.getString("auto_lock_timeout", "60000")?.toLong() ?: 60000L
        } catch (_: Exception) {
            60000L
        }
    }

    /**
     * Sets the last interaction time.
     * @param time The timestamp in milliseconds.
     */
    fun setLastInteractionTime(time: Long) {
        prefs.edit { putLong("last_interaction_time", time) }
    }

    /**
     * Gets the last interaction time.
     * @return The timestamp in milliseconds.
     */
    fun getLastInteractionTime(): Long {
        return prefs.getLong("last_interaction_time", 0L)
    }

    /**
     * Sets the backup filename format.
     *
     * The format is also appended to a history so that backups created with an older
     * pattern remain visible in Manage Backups and eligible for retention.
     * @param format The format string.
     */
    fun setBackupFileNameFormat(format: String) {
        // Keep the pattern that was used before this change (and the default pattern,
        // which is what older installs used) so existing backups stay visible to
        // listing and retention.
        val previousFormat = getBackupFileNameFormat()
        val history = (prefs.getStringSet(KEY_BACKUP_FILENAME_HISTORY, emptySet()) ?: emptySet())
            .toMutableSet()
            .apply {
                add(DEFAULT_BACKUP_FILENAME_FORMAT)
                if (previousFormat.isNotBlank()) add(previousFormat)
                add(format)
            }
        val trimmedHistory = history.take(MAX_FILENAME_HISTORY).toSet()

        prefs.edit {
            putString(KEY_BACKUP_FILENAME_FORMAT, format)
            putStringSet(KEY_BACKUP_FILENAME_HISTORY, trimmedHistory)
        }
    }

    /**
     * Gets the backup filename format.
     * @return The format string. Default is "passvault_backup_{timestamp}".
     */
    fun getBackupFileNameFormat(): String {
        return prefs.getString(KEY_BACKUP_FILENAME_FORMAT, DEFAULT_BACKUP_FILENAME_FORMAT)
            ?: DEFAULT_BACKUP_FILENAME_FORMAT
    }

    /**
     * Gets every filename format used so far, including the current one.
     *
     * This is what backup listing and retention should match against.
     */
    fun getBackupFileNameFormats(): Set<String> {
        val history = prefs.getStringSet(KEY_BACKUP_FILENAME_HISTORY, emptySet()) ?: emptySet()
        // Always include the default pattern: older installs changed the format before
        // the history existed, so their backups were created with this name even though
        // it may no longer be stored anywhere.
        return history + getBackupFileNameFormat() + DEFAULT_BACKUP_FILENAME_FORMAT
    }

    /**
     * Sets the backup timestamp format.
     * @param format The format string.
     */
    fun setBackupTimestampFormat(format: String) {
        prefs.edit { putString("backup_timestamp_format", format) }
    }

    /**
     * Gets the backup timestamp format.
     * @return The format string. Default is "yyyy-MM-dd_HH-mm-ss".
     */
    fun getBackupTimestampFormat(): String {
        return prefs.getString("backup_timestamp_format", "yyyy-MM-dd_HH-mm-ss")
            ?: "yyyy-MM-dd_HH-mm-ss"
    }

    fun setLanguage(language: String) {
        prefs.edit { putString("app_language", language) }
    }

    fun getLanguage(): String {
        return prefs.getString("app_language", "system") ?: "system"
    }

    /**
     * Clears all preferences.
     */
    fun clear() {
        prefs.edit { clear().apply() }
    }

    fun setCrashLogsLocation(uri: String?) {
        prefs.edit { putString("crash_logs_location", uri) }
    }

    fun getCrashLogsLocation(): String? {
        return prefs.getString("crash_logs_location", null)
    }

    /**
     * Checks if this is the first launch of the app.
     * @return True if it is the first launch, false otherwise.
     */
    fun isFirstLaunch(): Boolean {
        return prefs.getBoolean("first_launch", true)
    }

    /**
     * Sets whether this is the first launch of the app.
     * @param isFirstLaunch True if it is the first launch, false otherwise.
     */
    fun setFirstLaunch(isFirstLaunch: Boolean) {
        prefs.edit { putBoolean("first_launch", isFirstLaunch) }
    }

    fun hasAuthenticatedBefore(): Boolean =
        prefs.getBoolean(KEY_HAS_AUTHENTICATED_BEFORE, false)

    fun setHasAuthenticatedBefore(value: Boolean) {
        prefs.edit { putBoolean(KEY_HAS_AUTHENTICATED_BEFORE, value) }
    }

    /**
     * Checks whether a master PIN has been configured.
     * @return True if both the encrypted PIN and its IV are stored.
     */
    fun hasPinConfigured(): Boolean =
        !authPrefs.getString("pin_cipher", null).isNullOrEmpty() &&
                !authPrefs.getString("pin_iv", null).isNullOrEmpty()

    /**
     * Gets the encrypted master PIN.
     */
    fun getPinCipher(): String? = authPrefs.getString("pin_cipher", null)

    /**
     * Gets the IV used to encrypt the master PIN.
     */
    fun getPinIv(): String? = authPrefs.getString("pin_iv", null)

    /**
     * Stores the encrypted master PIN and its IV.
     */
    fun setPin(cipher: String, iv: String) {
        authPrefs.edit {
            putString("pin_cipher", cipher)
            putString("pin_iv", iv)
        }
    }

    /**
     * Clears all authentication-related preferences.
     */
    fun clearAuthData() {
        authPrefs.edit { clear() }
    }
}
