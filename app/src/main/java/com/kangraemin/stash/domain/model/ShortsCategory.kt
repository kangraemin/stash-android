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
    }
}
