package com.kangraemin.stash.domain.repository

interface UsageLimitRepository {
    fun canSummarizeToday(): Boolean
    fun incrementSummarizeCount()
    fun getTodayCount(): Int
}
