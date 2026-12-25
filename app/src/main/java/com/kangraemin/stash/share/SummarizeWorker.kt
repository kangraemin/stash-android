package com.kangraemin.stash.share

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kangraemin.stash.BuildConfig
import com.kangraemin.stash.data.DeviceIdManager
import com.kangraemin.stash.domain.model.ShortsCategory
import com.kangraemin.stash.domain.repository.ContentRepository
import com.kangraemin.stash.domain.repository.UsageLimitRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

@HiltWorker
class SummarizeWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val contentRepository: ContentRepository,
    private val usageLimitRepository: UsageLimitRepository,
) : CoroutineWorker(appContext, workerParams) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    override suspend fun doWork(): Result {
        val contentId = inputData.getString(KEY_CONTENT_ID) ?: return Result.failure()
        val content = contentRepository.getById(contentId) ?: return Result.failure()

        if (content.transcript.isNullOrBlank()) {
            contentRepository.update(content.copy(category = ShortsCategory.OTHER.name))
            return Result.success()
        }

        // 서버 주소가 설정되지 않은 빌드는 요약하지 않고, 자막과 기기 ID도 보내지 않는다.
        if (BuildConfig.SUMMARIZE_API_URL.isBlank()) {
            contentRepository.update(content.copy(category = ShortsCategory.OTHER.name))
            return Result.success()
        }

        if (!usageLimitRepository.canSummarizeToday()) {
            contentRepository.update(content.copy(category = ShortsCategory.OTHER.name))
            return Result.success()
        }

        val result = callSummarizeApi(content.transcript)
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
            val body = JSONObject().apply {
                put("text", text)
                put("lang", "ko")
            }

            val deviceId = DeviceIdManager.getDeviceId(applicationContext)

            val request = Request.Builder()
                .url(BuildConfig.SUMMARIZE_API_URL)
                .header("x-device-id", deviceId)
                .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val responseBody = response.body?.string() ?: return@use null
                val json = JSONObject(responseBody)
                SummarizeResult(
                    summary = json.optString("summary", ""),
                    category = ShortsCategory.fromServer(json.optString("category")).name,
                )
            }
        }.getOrNull()
    }

    private data class SummarizeResult(
        val summary: String,
        val category: String,
    )

    companion object {
        const val KEY_CONTENT_ID = "content_id"
        private const val TIMEOUT_SECONDS = 30L
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
