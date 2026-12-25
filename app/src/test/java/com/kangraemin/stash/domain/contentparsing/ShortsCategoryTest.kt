package com.kangraemin.stash.domain.contentparsing

import com.kangraemin.stash.domain.model.ShortsCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ShortsCategoryTest {

    @Test
    fun `서버의 한글 카테고리 이름을 enum으로 바꾼다`() {
        val server = listOf("맛집", "운동", "꿀팁", "제품", "여행", "음악", "기타")

        assertEquals(ShortsCategory.entries.toList(), server.map { ShortsCategory.fromServer(it) })
    }

    @Test
    fun `모르는 이름이나 빈 값은 OTHER다`() {
        assertEquals(ShortsCategory.OTHER, ShortsCategory.fromServer("없는값"))
        assertEquals(ShortsCategory.OTHER, ShortsCategory.fromServer(""))
    }
}
