package com.kangraemin.stash.features.premium

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.parcelize.Parcelize

@Parcelize
data object PremiumScreen : Screen, Parcelable {
    @Immutable
    data class State(
        val isLoading: Boolean = false,
        val isPremium: Boolean = false,
        val todayCount: Int = 0,
        val dailyLimit: Int = 3,
        val error: String? = null,
        val eventSink: (Event) -> Unit = {},
    ) : CircuitUiState

    sealed interface Event {
        data object OnPurchaseClicked : Event
        data object OnRestoreClicked : Event
        data object OnBackClicked : Event
    }
}
