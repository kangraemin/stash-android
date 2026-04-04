package com.kangraemin.stash.features.home

import app.cash.molecule.RecompositionMode
import app.cash.molecule.moleculeFlow
import app.cash.turbine.test
import com.kangraemin.stash.domain.model.ContentType
import com.kangraemin.stash.domain.model.SavedContent
import com.kangraemin.stash.domain.model.ShortsCategory
import com.kangraemin.stash.domain.repository.FakeContentRepository
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.screen.PopResult
import com.slack.circuit.runtime.screen.Screen
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant

class HomePresenterTest {

    private val fakeNavigator = object : Navigator {
        val screens = mutableListOf<Screen>()
        override fun goTo(screen: Screen): Boolean {
            screens.add(screen)
            return true
        }
        override fun pop(result: PopResult?): Screen? = null
        override fun resetRoot(
            newRoot: Screen,
            saveState: Boolean,
            restoreState: Boolean,
        ): ImmutableList<Screen> = persistentListOf()
        override fun peek(): Screen? = null
        override fun peekBackStack(): ImmutableList<Screen> = persistentListOf()
    }

    private val foodContent = SavedContent(
        id = "food-1",
        title = "맛집 쇼츠",
        url = "https://youtube.com/shorts/abc",
        contentType = ContentType.YOUTUBE,
        createdAt = Instant.ofEpochMilli(1700000000000L),
        category = ShortsCategory.FOOD.name,
    )

    private val fitnessContent = SavedContent(
        id = "fitness-1",
        title = "운동 쇼츠",
        url = "https://youtube.com/shorts/def",
        contentType = ContentType.YOUTUBE,
        createdAt = Instant.ofEpochMilli(1700000001000L),
        category = ShortsCategory.FITNESS.name,
    )

    @Nested
    inner class `콘텐츠 로드` {
        @Test
        fun `콘텐츠 로드 시 목록에 표시된다`() = runTest {
            val repository = FakeContentRepository(listOf(foodContent, fitnessContent))
            val presenter = HomePresenter(navigator = fakeNavigator, contentRepository = repository)

            moleculeFlow(RecompositionMode.Immediate) {
                presenter.present()
            }.test {
                val state = expectMostRecentItem()
                assertEquals(2, state.contents.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `콘텐츠가 없으면 빈 목록이 반환된다`() = runTest {
            val repository = FakeContentRepository()
            val presenter = HomePresenter(navigator = fakeNavigator, contentRepository = repository)

            moleculeFlow(RecompositionMode.Immediate) {
                presenter.present()
            }.test {
                val state = expectMostRecentItem()
                assertTrue(state.contents.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Nested
    inner class `에러 처리` {
        @Test
        fun `데이터 로딩 실패 시 error 상태가 설정된다`() = runTest {
            val repository = FakeContentRepository(shouldThrow = true)
            val presenter = HomePresenter(navigator = fakeNavigator, contentRepository = repository)

            moleculeFlow(RecompositionMode.Immediate) {
                presenter.present()
            }.test {
                val state = expectMostRecentItem()
                assertNotNull(state.error)
                assertTrue(state.contents.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Nested
    inner class `카테고리 필터링` {
        @Test
        fun `카테고리 선택 시 해당 카테고리만 표시된다`() = runTest {
            val repository = FakeContentRepository(listOf(foodContent, fitnessContent))
            val presenter = HomePresenter(navigator = fakeNavigator, contentRepository = repository)

            moleculeFlow(RecompositionMode.Immediate) {
                presenter.present()
            }.test {
                var state = expectMostRecentItem()
                state.eventSink(HomeScreen.Event.OnCategorySelected(ShortsCategory.FOOD.name))

                state = expectMostRecentItem()
                assertEquals(1, state.contents.size)
                assertEquals(ShortsCategory.FOOD.name, state.contents.first().category)
                assertEquals(ShortsCategory.FOOD.name, state.selectedCategory)
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `전체 선택 시 모든 콘텐츠가 표시된다`() = runTest {
            val repository = FakeContentRepository(listOf(foodContent, fitnessContent))
            val presenter = HomePresenter(navigator = fakeNavigator, contentRepository = repository)

            moleculeFlow(RecompositionMode.Immediate) {
                presenter.present()
            }.test {
                var state = expectMostRecentItem()
                state.eventSink(HomeScreen.Event.OnCategorySelected(ShortsCategory.FOOD.name))
                state = expectMostRecentItem()

                state.eventSink(HomeScreen.Event.OnCategorySelected(null))
                state = expectMostRecentItem()

                assertEquals(2, state.contents.size)
                assertNull(state.selectedCategory)
                cancelAndIgnoreRemainingEvents()
            }
        }
    }
}
