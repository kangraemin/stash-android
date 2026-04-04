package com.kangraemin.stash.share

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kangraemin.stash.domain.repository.ContentRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@HiltWorker
class MetadataWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val contentRepository: ContentRepository,
) : CoroutineWorker(appContext, workerParams) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    override suspend fun doWork(): Result {
        val contentId = inputData.getString(KEY_CONTENT_ID) ?: return Result.failure()

        val content = contentRepository.getById(contentId) ?: return Result.failure()

        val metadata = fetchOgMetadata(content.url) ?: return Result.success()

        val updated = content.copy(
            title = metadata.title ?: content.title,
            description = metadata.description,
            thumbnailUrl = metadata.imageUrl,
        )
        contentRepository.update(updated)

        return Result.success()
    }

    private fun fetchOgMetadata(url: String): OgMetadata? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            val html = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                response.body?.string()
            } ?: return@runCatching null

            parseOgTags(html)
        }.getOrNull()
    }

    private fun parseOgTags(html: String): OgMetadata {
        val title = extractMetaContent(html, "og:title")
            ?: extractHtmlTitle(html)
        val description = extractMetaContent(html, "og:description")
        val imageUrl = extractMetaContent(html, "og:image")

        return OgMetadata(title = title, description = description, imageUrl = imageUrl)
    }

    private fun extractMetaContent(html: String, property: String): String? {
        val regex = Regex(
            """<meta[^>]*property\s*=\s*["']$property["'][^>]*content\s*=\s*["']([^"']*)["'][^>]*/?>""",
            RegexOption.IGNORE_CASE,
        )
        regex.find(html)?.groupValues?.get(1)?.let { return it }

        val altRegex = Regex(
            """<meta[^>]*content\s*=\s*["']([^"']*)["'][^>]*property\s*=\s*["']$property["'][^>]*/?>""",
            RegexOption.IGNORE_CASE,
        )
        return altRegex.find(html)?.groupValues?.get(1)
    }

    private fun extractHtmlTitle(html: String): String? {
        val regex = Regex("""<title[^>]*>([^<]*)</title>""", RegexOption.IGNORE_CASE)
        return regex.find(html)?.groupValues?.get(1)?.trim()
    }

    private data class OgMetadata(
        val title: String?,
        val description: String?,
        val imageUrl: String?,
    )

    companion object {
        const val KEY_CONTENT_ID = "content_id"
        private const val TIMEOUT_SECONDS = 10L
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36"
    }
}
