package com.kangraemin.stash.domain.repository

interface UsageLimitRepository {
    val isPremium: Boolean
    fun canSummarizeToday(): Boolean
    fun incrementSummarizeCount()
    fun getTodayCount(): Int
}
