package com.worldtech.util

import android.content.Context
import android.content.SharedPreferences

data class OfflineTrialStatus(
    val isSignedIn: Boolean = false,
    val userEmail: String = "",
    val hasStarted: Boolean = false,
    val startedAtMs: Long = 0L,
    val remainingMs: Long = OfflineTrialManager.TRIAL_DURATION_MS,
    val isExpired: Boolean = false
) {
    val isOfflineGateBlocked: Boolean
        get() = !isSignedIn && isExpired

    fun formattedRemaining(): String {
        if (isSignedIn) return "Unlimited"
        if (isExpired || remainingMs <= 0L) return "0m"
        val totalMinutes = remainingMs / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m"
            else -> "< 1m"
        }
    }
}

/**
 * Tracks the 1-day (24-hour) free offline AI Assistant trial for guest (unauthenticated) users.
 * Once 24 hours have elapsed from first AI use, email sign-in (Google account) is required.
 */
class OfflineTrialManager(
    context: Context,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun ensureStarted(): Long {
        val existing = prefs.getLong(KEY_TRIAL_STARTED_AT_MS, 0L)
        if (existing > 0L) return existing
        val now = clockMs()
        prefs.edit().putLong(KEY_TRIAL_STARTED_AT_MS, now).apply()
        return now
    }

    fun getStatus(
        isSignedIn: Boolean,
        userEmail: String = "",
        startIfUnstarted: Boolean = false
    ): OfflineTrialStatus {
        if (isSignedIn) {
            return OfflineTrialStatus(
                isSignedIn = true,
                userEmail = userEmail,
                hasStarted = false,
                startedAtMs = 0L,
                remainingMs = Long.MAX_VALUE,
                isExpired = false
            )
        }

        val startedAt = if (startIfUnstarted) {
            ensureStarted()
        } else {
            prefs.getLong(KEY_TRIAL_STARTED_AT_MS, 0L)
        }

        if (startedAt <= 0L) {
            return OfflineTrialStatus(
                isSignedIn = false,
                userEmail = "",
                hasStarted = false,
                startedAtMs = 0L,
                remainingMs = TRIAL_DURATION_MS,
                isExpired = false
            )
        }

        val elapsed = (clockMs() - startedAt).coerceAtLeast(0L)
        val remaining = (TRIAL_DURATION_MS - elapsed).coerceAtLeast(0L)
        return OfflineTrialStatus(
            isSignedIn = false,
            userEmail = "",
            hasStarted = true,
            startedAtMs = startedAt,
            remainingMs = remaining,
            isExpired = elapsed >= TRIAL_DURATION_MS
        )
    }

    companion object {
        const val TRIAL_DURATION_MS: Long = 24L * 60L * 60L * 1000L
        private const val PREFS_NAME = "world_tech_ai_trial"
        private const val KEY_TRIAL_STARTED_AT_MS = "offline_ai_trial_started_at_ms"
    }
}
