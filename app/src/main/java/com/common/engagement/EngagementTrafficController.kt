package com.common.engagement

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

data class EngagementState(
    val lastPromptTimestamp: Long = 0L,
    val installTimestamp: Long = 0L,
    val launchCount: Int = 0,
    val successfulTasksCount: Int = 0,
    val crashCount: Int = 0,
    val isRated: Boolean = false,
    val lastRatingPromptTime: Long = 0L,
    val ratingPromptCount: Int = 0,
    val isShared: Boolean = false,
    val lastSharePromptTime: Long = 0L,
    val sharePromptCount: Int = 0,
    val lastUpdatePromptTime: Long = 0L
)

enum class PromptType {
    NONE,
    CRITICAL_UPDATE,
    FLEXIBLE_UPDATE,
    RATE_APP,
    SHARE_APP
}

class EngagementTrafficController(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("app_engagement_engine_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val GLOBAL_COOLDOWN_MS = 48 * 60 * 60 * 1000L // 48 Hours
        private const val RATING_COOLDOWN_MS = 30L * 24 * 60 * 60 * 1000L // 30 Days
        private const val SHARE_COOLDOWN_MS = 21L * 24 * 60 * 60 * 1000L // 21 Days
    }

    fun evaluateNextEligiblePrompt(
        now: Long = System.currentTimeMillis(),
        hasPendingUpdate: Boolean,
        isUpdateMandatory: Boolean,
        isCriticalFlowActive: Boolean
    ): PromptType {
        // 1. Guard check: Suppress if user is inside a critical flow or emergency task
        if (isCriticalFlowActive) return PromptType.NONE

        // 2. Critical updates bypass standard 48-hour global cooldown
        if (hasPendingUpdate && isUpdateMandatory) {
            return PromptType.CRITICAL_UPDATE
        }

        // 3. Global Cooldown Check (Traffic Controller)
        val lastPrompt = prefs.getLong("last_any_prompt_timestamp", 0L)
        if (now - lastPrompt < GLOBAL_COOLDOWN_MS) return PromptType.NONE

        // 4. Flexible Update (highest priority after critical)
        if (hasPendingUpdate) {
            return PromptType.FLEXIBLE_UPDATE
        }

        // 5. In-App Review Check
        if (isEligibleForRating(now)) {
            return PromptType.RATE_APP
        }

        // 6. Share Prompt Check
        if (isEligibleForSharing(now)) {
            return PromptType.SHARE_APP
        }

        return PromptType.NONE
    }

    private fun isEligibleForRating(now: Long): Boolean {
        val isRated = prefs.getBoolean("is_rated", false)
        if (isRated) return false

        val ratingPromptCount = prefs.getInt("rating_prompt_count", 0)
        if (ratingPromptCount >= 3) return false

        val lastRatingPrompt = prefs.getLong("last_rating_prompt_time", 0L)
        if (now - lastRatingPrompt < RATING_COOLDOWN_MS) return false

        val installTimestamp = prefs.getLong("install_timestamp", now)
        val daysInstalled = (now - installTimestamp) / (24 * 60 * 60 * 1000L)
        val launches = prefs.getInt("launch_count", 0)
        val tasks = prefs.getInt("successful_tasks", 0)
        val crashes = prefs.getInt("crash_count", 0)

        // Strict quality gates
        return daysInstalled >= 5 && launches >= 7 && tasks >= 15 && crashes == 0
    }

    private fun isEligibleForSharing(now: Long): Boolean {
        val isShared = prefs.getBoolean("is_shared", false)
        if (isShared) return false

        val sharePromptCount = prefs.getInt("share_prompt_count", 0)
        if (sharePromptCount >= 2) return false

        val lastSharePrompt = prefs.getLong("last_share_prompt_time", 0L)
        if (now - lastSharePrompt < SHARE_COOLDOWN_MS) return false

        val tasks = prefs.getInt("successful_tasks", 0)
        return tasks >= 5
    }

    fun recordPromptShown(type: PromptType, timestamp: Long = System.currentTimeMillis()) {
        prefs.edit {
            putLong("last_any_prompt_timestamp", timestamp)
            when (type) {
                PromptType.RATE_APP -> {
                    putLong("last_rating_prompt_time", timestamp)
                    putInt("rating_prompt_count", prefs.getInt("rating_prompt_count", 0) + 1)
                }
                PromptType.SHARE_APP -> {
                    putLong("last_share_prompt_time", timestamp)
                    putInt("share_prompt_count", prefs.getInt("share_prompt_count", 0) + 1)
                }
                PromptType.FLEXIBLE_UPDATE, PromptType.CRITICAL_UPDATE -> {
                    putLong("last_update_prompt_time", timestamp)
                }
                PromptType.NONE -> Unit
            }
        }
    }

    fun markRatingCompleted() = prefs.edit { putBoolean("is_rated", true) }
    fun markShareCompleted() = prefs.edit { putBoolean("is_shared", true) }
}
