package com.kangraemin.stash.share

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kangraemin.stash.domain.model.ShortsCategory
import com.kangraemin.stash.domain.repository.ContentRepository
import com.kangraemin.stash.domain.repository.UsageLimitRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@HiltWorker
class SummarizeWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val contentRepository: ContentRepository,
    private val usageLimitRepository: UsageLimitRepository,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val contentId = inputData.getString(KEY_CONTENT_ID) ?: return Result.failure()
        val content = contentRepository.getById(contentId) ?: return Result.failure()

        if (content.transcript.isNullOrBlank()) {
            contentRepository.update(content.copy(category = ShortsCategory.OTHER.name))
            return Result.success()
        }

        if (!usageLimitRepository.canSummarizeToday()) {
            contentRepository.update(content.copy(category = ShortsCategory.OTHER.name))
            return Result.success()
        }

        val truncatedText = content.transcript.take(MAX_TRANSCRIPT_LENGTH)

        val result = callSummarizeApi(truncatedText)
        if (result != null) {
            usageLimitRepository.incrementSummarizeCount()
            contentRepository.update(
                content.copy(
                    summary = result.summary,
                    category = result.category,
                ),
            )
        } else {
            contentRepository.update(content.copy(category = ShortsCategory.OTHER.name))
        }

        return Result.success()
    }

    private fun callSummarizeApi(text: String): SummarizeResult? {
        return runCatching {
            val connection = URL(API_URL).openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.doOutput = true

            val body = JSONObject().apply {
                put("text", text)
                put("lang", "ko")
            }

            connection.outputStream.bufferedWriter().use { it.write(body.toString()) }

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                connection.disconnect()
                return@runCatching null
            }

            val response = connection.inputStream.bufferedReader().readText()
            connection.disconnect()

            val json = JSONObject(response)
            SummarizeResult(
                summary = json.optString("summary", ""),
                category = json.optString("category", ShortsCategory.OTHER.name),
            )
        }.getOrNull()
    }

    private data class SummarizeResult(
        val summary: String,
        val category: String,
    )

    companion object {
        const val KEY_CONTENT_ID = "content_id"
        private const val API_URL = "https://stash-api.vercel.app/api/summarize"
        private const val TIMEOUT_MS = 30_000
        private const val MAX_TRANSCRIPT_LENGTH = 3_000
    }
}
