package app.simple.inure.preferences

import app.simple.inure.BuildConfig

/** Compatibility with existing feature callers and exported preferences, not a licensing check. */
@Suppress("UNUSED_PARAMETER")
object TrialPreferences {
    fun getFirstLaunchDate(): Long = 0L
    fun getMaxDays(): Int = 0
    fun setFirstLaunchDate(date: Long) = Unit
    fun isAppFullVersionEnabled(): Boolean = BuildConfig.JOSELOFARIAS_UNLOCKED
    fun isWithinTrialPeriod(): Boolean = isAppFullVersionEnabled()
    fun isFullVersion(): Boolean = isAppFullVersionEnabled()
    fun migrateLegacy() = Unit
    fun setLegacyMigrated(value: Boolean) = Unit
}
