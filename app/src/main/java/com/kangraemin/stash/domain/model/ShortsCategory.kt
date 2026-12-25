package com.kangraemin.stash.domain.model

enum class ShortsCategory(val displayName: String) {
    FOOD("맛집"),
    FITNESS("운동"),
    TIPS("꿀팁"),
    PRODUCT("제품"),
    TRAVEL("여행"),
    MUSIC("음악"),
    OTHER("기타"),
    ;

    companion object {
        fun fromName(name: String?): ShortsCategory =
            entries.find { it.name == name } ?: OTHER

        /** 요약 서버는 한글 이름("맛집" 등)으로 답한다. */
        fun fromServer(category: String?): ShortsCategory =
            entries.find { it.displayName == category } ?: OTHER
    }
}
