package com.kangraemin.stash.domain.model

import java.time.Instant

data class SavedContent(
    val id: String,
    val title: String,
    val url: String,
    val contentType: ContentType,
    val thumbnailUrl: String? = null,
    val description: String? = null,
    val createdAt: Instant,
    val embedding: List<Float>? = null,
    val summary: String? = null,
    val category: String? = null,
    val transcript: String? = null,
) {
    companion object {
        val mock get() = SavedContent(
            id = "test-id",
            title = "테스트 쇼츠 요약",
            url = "https://youtube.com/shorts/abc123",
            contentType = ContentType.YOUTUBE,
            thumbnailUrl = null,
            description = null,
            createdAt = Instant.now(),
            summary = "맛있는 파스타 만드는 법을 알려주는 쇼츠",
            category = ShortsCategory.FOOD.name,
        )
    }
}
