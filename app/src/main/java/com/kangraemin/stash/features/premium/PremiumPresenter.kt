package com.kangraemin.stash.features.premium

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.kangraemin.stash.domain.repository.UsageLimitRepository
import com.revenuecat.purchases.PurchaseParams
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.awaitOfferings
import com.revenuecat.purchases.awaitPurchase
import com.revenuecat.purchases.awaitRestore
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.launch

class PremiumPresenter @AssistedInject constructor(
    @Assisted private val navigator: Navigator,
    private val usageLimitRepository: UsageLimitRepository,
) : Presenter<PremiumScreen.State> {

    @CircuitInject(PremiumScreen::class, SingletonComponent::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): PremiumPresenter
    }

    @Composable
    override fun present(): PremiumScreen.State {
        val context = LocalContext.current
        val activity = context as? Activity

        var isLoading by remember { mutableStateOf(false) }
        var isPremium by remember { mutableStateOf(usageLimitRepository.isPremium) }
        var todayCount by remember { mutableIntStateOf(usageLimitRepository.getTodayCount()) }
        var error by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()

        return PremiumScreen.State(
            isLoading = isLoading,
            isPremium = isPremium,
            todayCount = todayCount,
            error = error,
        ) { event ->
            when (event) {
                PremiumScreen.Event.OnPurchaseClicked -> {
                    if (activity == null || isLoading) return@State
                    isLoading = true
                    error = null
                    scope.launch {
                        try {
                            val offerings = Purchases.sharedInstance.awaitOfferings()
                            val pkg = offerings.current?.monthly
                                ?: offerings.current?.availablePackages?.firstOrNull()
                            if (pkg == null) {
                                error = "구매 가능한 상품이 없습니다"
                                isLoading = false
                                return@launch
                            }
                            val purchaseParams = PurchaseParams.Builder(activity, pkg).build()
                            Purchases.sharedInstance.awaitPurchase(purchaseParams)
                            isPremium = true
                        } catch (e: Exception) {
                            error = e.message ?: "구매 중 오류가 발생했습니다"
                        } finally {
                            isLoading = false
                        }
                    }
                }
                PremiumScreen.Event.OnRestoreClicked -> {
                    if (isLoading) return@State
                    isLoading = true
                    error = null
                    scope.launch {
                        try {
                            val customerInfo = Purchases.sharedInstance.awaitRestore()
                            isPremium = customerInfo.entitlements["premium"]?.isActive == true
                            if (!isPremium) {
                                error = "복원할 구매 내역이 없습니다"
                            }
                        } catch (e: Exception) {
                            error = e.message ?: "복원 중 오류가 발생했습니다"
                        } finally {
                            isLoading = false
                        }
                    }
                }
                PremiumScreen.Event.OnBackClicked -> {
                    navigator.pop()
                }
            }
        }
    }
}
