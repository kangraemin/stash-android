package com.kangraemin.stash.share

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.kangraemin.stash.domain.contentparsing.UrlParser
import com.kangraemin.stash.domain.model.SavedContent
import com.kangraemin.stash.domain.repository.ContentRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class ShareActivity : ComponentActivity() {

    @Inject
    lateinit var contentRepository: ContentRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val url = extractUrl()
        if (url == null) {
            Toast.makeText(this, "URL을 찾을 수 없습니다", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        if (!isYouTubeShorts(url)) {
            Toast.makeText(this, "현재 숏폼만 지원합니다. 롱폼은 추후 지원 예정!", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        saveContent(url)
    }

    private fun saveContent(url: String) {
        val contentType = UrlParser.parseContentType(url)
        val content = SavedContent(
            id = UUID.randomUUID().toString(),
            url = url,
            contentType = contentType,
            title = url,
            createdAt = Instant.now(),
        )

        lifecycleScope.launch {
            val count = contentRepository.getCount()
            if (count >= MAX_SAVED_CONTENTS) {
                Toast.makeText(
                    this@ShareActivity,
                    "저장 한도($MAX_SAVED_CONTENTS 건)를 초과했습니다",
                    Toast.LENGTH_LONG,
                ).show()
                finish()
                return@launch
            }

            contentRepository.save(content)
            enqueueProcessingChain(content.id)
            Toast.makeText(this@ShareActivity, "저장 완료! 요약 중...", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun enqueueProcessingChain(contentId: String) {
        val inputData = workDataOf(MetadataWorker.KEY_CONTENT_ID to contentId)

        val metadataRequest = OneTimeWorkRequestBuilder<MetadataWorker>()
            .setInputData(inputData)
            .build()
        val transcriptRequest = OneTimeWorkRequestBuilder<TranscriptWorker>()
            .setInputData(inputData)
            .build()
        val summarizeRequest = OneTimeWorkRequestBuilder<SummarizeWorker>()
            .setInputData(inputData)
            .build()
        val embeddingRequest = OneTimeWorkRequestBuilder<EmbeddingWorker>()
            .setInputData(inputData)
            .build()

        WorkManager.getInstance(this)
            .beginWith(metadataRequest)
            .then(transcriptRequest)
            .then(summarizeRequest)
            .then(embeddingRequest)
            .enqueue()
    }

    private fun isYouTubeShorts(url: String): Boolean {
        return url.contains("/shorts/")
    }

    private fun extractUrl(): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type != "text/plain") return null
        return intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }
    }

    companion object {
        private const val MAX_SAVED_CONTENTS = 100
    }
}
