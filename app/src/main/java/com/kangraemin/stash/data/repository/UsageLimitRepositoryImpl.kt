package com.kangraemin.stash.data.repository

import android.content.SharedPreferences
import com.kangraemin.stash.domain.repository.UsageLimitRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class UsageLimitRepositoryImpl @Inject constructor(
    private val prefs: SharedPreferences,
) : UsageLimitRepository {

    override val isPremium: Boolean
        get() = prefs.getBoolean(KEY_PREMIUM, false)

    override fun canSummarizeToday(): Boolean {
        if (isPremium) return true
        return getTodayCount() < DAILY_LIMIT
    }

    override fun incrementSummarizeCount() {
        val today = todayKey()
        val storedDate = prefs.getString(KEY_DATE, null)
        val count = if (storedDate == today) {
            prefs.getInt(KEY_COUNT, 0)
        } else {
            0
        }
        prefs.edit()
            .putString(KEY_DATE, today)
            .putInt(KEY_COUNT, count + 1)
            .apply()
    }

    override fun getTodayCount(): Int {
        val today = todayKey()
        val storedDate = prefs.getString(KEY_DATE, null)
        return if (storedDate == today) {
            prefs.getInt(KEY_COUNT, 0)
        } else {
            0
        }
    }

    private fun todayKey(): String =
        LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    companion object {
        private const val KEY_DATE = "summarize_date"
        private const val KEY_COUNT = "summarize_count"
        private const val KEY_PREMIUM = "is_premium"
        private const val DAILY_LIMIT = 3
    }
}
