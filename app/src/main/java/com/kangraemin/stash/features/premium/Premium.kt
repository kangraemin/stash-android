package com.kangraemin.stash.features.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kangraemin.stash.ui.theme.StashTheme
import com.slack.circuit.codegen.annotations.CircuitInject
import dagger.hilt.components.SingletonComponent

@OptIn(ExperimentalMaterial3Api::class)
@CircuitInject(PremiumScreen::class, SingletonComponent::class)
@Composable
fun Premium(state: PremiumScreen.State, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("프리미엄") },
                navigationIcon = {
                    IconButton(onClick = { state.eventSink(PremiumScreen.Event.OnBackClicked) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "뒤로가기",
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (state.isPremium) {
                PremiumActiveContent()
            } else {
                FreeTierContent(
                    todayCount = state.todayCount,
                    dailyLimit = state.dailyLimit,
                    isLoading = state.isLoading,
                    error = state.error,
                    onPurchaseClicked = { state.eventSink(PremiumScreen.Event.OnPurchaseClicked) },
                    onRestoreClicked = { state.eventSink(PremiumScreen.Event.OnRestoreClicked) },
                )
            }
        }
    }
}

@Composable
private fun PremiumActiveContent() {
    Text(
        text = "프리미엄 사용 중",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "무제한 요약을 이용할 수 있습니다",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun FreeTierContent(
    todayCount: Int,
    dailyLimit: Int,
    isLoading: Boolean,
    error: String?,
    onPurchaseClicked: () -> Unit,
    onRestoreClicked: () -> Unit,
) {
    val limitReached = todayCount >= dailyLimit

    if (limitReached) {
        Text(
            text = "오늘 무료 요약을\n모두 사용했습니다",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "내일 다시 ${dailyLimit}건 무료!",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Text(
            text = "오늘 ${todayCount}/${dailyLimit}건 사용",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "프리미엄으로 업그레이드하면\n무제한 요약을 이용할 수 있습니다",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

    Spacer(modifier = Modifier.height(32.dp))

    if (isLoading) {
        CircularProgressIndicator()
    } else {
        Button(
            onClick = onPurchaseClicked,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("프리미엄 업그레이드")
        }
    }

    error?.let {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    OutlinedButton(
        onClick = onRestoreClicked,
        enabled = !isLoading,
    ) {
        Text("구매 내역 복원")
    }
}

@Preview(showBackground = true)
@Composable
private fun PremiumLimitReachedPreview() {
    StashTheme {
        Premium(
            state = PremiumScreen.State(
                todayCount = 3,
                dailyLimit = 3,
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PremiumActivePreview() {
    StashTheme {
        Premium(
            state = PremiumScreen.State(isPremium = true),
        )
    }
}
