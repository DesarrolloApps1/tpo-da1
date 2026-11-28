package com.takeabreak.presentation.code

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.takeabreak.di.appContainer
import com.takeabreak.domain.model.Redemption
import com.takeabreak.domain.model.Reward
import com.takeabreak.domain.repository.NetworkMonitor
import com.takeabreak.domain.usecase.GetRedemptions
import com.takeabreak.domain.usecase.GetRewards
import com.takeabreak.presentation.ScreenState
import com.takeabreak.presentation.toScreenState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

// reward es null si el premio ya salió del catálogo: el código se muestra igual
data class CodeDetails(val redemption: Redemption, val reward: Reward?)

// Un canje guardado en Room. Se actualiza solo cuando el cajero confirma la entrega o vence
class CodeViewModel(
    private val redemptionId: String,
    getRedemptions: GetRedemptions,
    getRewards: GetRewards,
    network: NetworkMonitor,
) : ViewModel() {

    val state: StateFlow<ScreenState<CodeDetails?>> =
        combine(getRedemptions(), getRewards()) { redemptions, rewards ->
            redemptions.firstOrNull { it.id == redemptionId }?.let { redemption ->
                CodeDetails(redemption, rewards.firstOrNull { it.id == redemption.rewardId })
            }
        }.toScreenState(network.isOnline, viewModelScope) { it == null }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val id = requireNotNull(createSavedStateHandle().get<String>("id"))
                appContainer.run { CodeViewModel(id, getRedemptions, getRewards, networkMonitor) }
            }
        }
    }
}
