package com.kangraemin.stash.share

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kangraemin.stash.domain.repository.ContentRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.net.HttpURLConnection
import java.net.URL

@HiltWorker
class TranscriptWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val contentRepository: ContentRepository,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val contentId = inputData.getString(KEY_CONTENT_ID) ?: return Result.failure()
        val content = contentRepository.getById(contentId) ?: return Result.failure()

        val transcript = extractTranscript(content.url)
        if (transcript != null) {
            contentRepository.update(content.copy(transcript = transcript))
        }

        return Result.success()
    }

    private fun extractTranscript(videoUrl: String): String? {
        return runCatching {
            val html = fetchHtml(videoUrl) ?: return@runCatching null
            val captionTracks = extractCaptionTracks(html) ?: return@runCatching null
            val captionUrl = selectCaptionUrl(captionTracks) ?: return@runCatching null
            fetchCaptionText(captionUrl)
        }.getOrNull()
    }

    private fun fetchHtml(url: String): String? {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("User-Agent", USER_AGENT)
        connection.setRequestProperty("Accept-Language", "ko-KR,ko;q=0.9,en;q=0.8")

        return try {
            connection.inputStream.bufferedReader().use { reader ->
                val buffer = StringBuilder()
                val charArray = CharArray(READ_BUFFER_SIZE)
                var totalRead = 0
                var read: Int
                while (reader.read(charArray).also { read = it } != -1 && totalRead < MAX_READ_SIZE) {
                    buffer.append(charArray, 0, read)
                    totalRead += read
                }
                buffer.toString()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun extractCaptionTracks(html: String): String? {
        val pattern = """"captionTracks"\s*:\s*(\[.*?\])"""
        val regex = Regex(pattern)
        return regex.find(html)?.groupValues?.get(1)
    }

    private fun selectCaptionUrl(captionTracksJson: String): String? {
        val priorities = listOf("ko", "ko-auto", "en", "en-auto")

        for (langCode in priorities) {
            val url = findCaptionUrlForLang(captionTracksJson, langCode)
            if (url != null) return url
        }

        return findFirstCaptionUrl(captionTracksJson)
    }

    private fun findCaptionUrlForLang(json: String, langCode: String): String? {
        val pattern = """\{[^}]*"languageCode"\s*:\s*"$langCode"[^}]*\}"""
        val trackMatch = Regex(pattern).find(json) ?: run {
            if (langCode.endsWith("-auto")) return null
            val autoPattern = """\{[^}]*"languageCode"\s*:\s*"$langCode"[^}]*"kind"\s*:\s*"asr"[^}]*\}"""
            Regex(autoPattern).find(json)
        } ?: return null

        return extractBaseUrl(trackMatch.value)
    }

    private fun findFirstCaptionUrl(json: String): String? {
        val pattern = """\{[^}]*"baseUrl"\s*:\s*"([^"]*)"[^}]*\}"""
        return Regex(pattern).find(json)?.let { extractBaseUrl(it.value) }
    }

    private fun extractBaseUrl(trackJson: String): String? {
        val urlPattern = """"baseUrl"\s*:\s*"([^"]*)""""
        val url = Regex(urlPattern).find(trackJson)?.groupValues?.get(1) ?: return null
        return url.replace("\\u0026", "&")
    }

    private fun fetchCaptionText(captionUrl: String): String? {
        val urlWithFormat = if ("fmt=" in captionUrl) captionUrl else "$captionUrl&fmt=json3"

        val connection = URL(urlWithFormat).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("User-Agent", USER_AGENT)

        return try {
            val response = connection.inputStream.bufferedReader().readText()
            parseTranscriptFromJson3(response)
                ?: parseTranscriptFromXml(response)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseTranscriptFromJson3(response: String): String? {
        return runCatching {
            val segments = mutableListOf<String>()
            val eventPattern = """"segs"\s*:\s*\[(.*?)\]"""
            val textPattern = """"utf8"\s*:\s*"([^"]*)""""

            Regex(eventPattern).findAll(response).forEach { eventMatch ->
                Regex(textPattern).findAll(eventMatch.groupValues[1]).forEach { textMatch ->
                    val text = textMatch.groupValues[1]
                        .replace("\\n", " ")
                        .replace("\\\"", "\"")
                        .trim()
                    if (text.isNotBlank()) {
                        segments.add(text)
                    }
                }
            }

            segments.joinToString(" ").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun parseTranscriptFromXml(response: String): String? {
        return runCatching {
            val textPattern = Regex("""<text[^>]*>(.*?)</text>""", RegexOption.DOT_MATCHES_ALL)
            val segments = textPattern.findAll(response).map { match ->
                match.groupValues[1]
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .replace("\n", " ")
                    .trim()
            }.filter { it.isNotBlank() }.toList()

            segments.joinToString(" ").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    companion object {
        const val KEY_CONTENT_ID = "content_id"
        private const val TIMEOUT_MS = 15_000
        private const val READ_BUFFER_SIZE = 8192
        private const val MAX_READ_SIZE = 500_000
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    }
}
