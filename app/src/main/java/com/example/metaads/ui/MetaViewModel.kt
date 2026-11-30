package com.example.metaads.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.metaads.data.MetaRepository
import com.example.metaads.data.MetaResult
import com.example.metaads.ui.model.UiAd
import com.example.metaads.ui.model.UiAdAccount
import com.example.metaads.ui.model.UiAdSet
import com.example.metaads.ui.model.UiCampaign
import com.example.metaads.ui.model.UiInsight
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class MetaUiState(
    val loggedIn: Boolean = false,
    val authBusy: Boolean = false,
    val accounts: MetaResult<List<UiAdAccount>> = MetaResult.Loading,
    val campaigns: MetaResult<List<UiCampaign>> = MetaResult.Loading,
    val adSets: MetaResult<List<UiAdSet>> = MetaResult.Loading,
    val ads: MetaResult<List<UiAd>> = MetaResult.Loading,
    val insights: MetaResult<List<UiInsight>> = MetaResult.Loading,
    val selectedAccountId: String = "",
    val since: String = LocalDate.now().minusDays(30).toString(),
    val until: String = LocalDate.now().toString(),
    val message: String = "",
    val messageIsError: Boolean = false
)

/**
 * Drives the UI: OAuth login state, data loading, and write operations.
 *
 * The access token is never held here — [MetaRepository] reads it from the
 * AuthManager's DataStore on every call.
 */
class MetaViewModel(private val repository: MetaRepository) : ViewModel() {

    private val _state = MutableStateFlow(MetaUiState())
    val state: StateFlow<MetaUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val loggedIn = repository.isLoggedIn()
            _state.update { it.copy(loggedIn = loggedIn) }
            if (loggedIn) refreshAll()
        }
    }

    // ---------------- Auth ----------------

    fun loginIntent() = repository.createLoginIntent()

    /** Called with the authorization code returned by the login WebView. */
    fun onAuthCode(authCode: String) {
        viewModelScope.launch {
            _state.update { it.copy(authBusy = true) }
            when (val result = repository.completeLogin(authCode)) {
                is MetaResult.Success -> {
                    _state.update {
                        it.copy(loggedIn = true, authBusy = false, message = "Logged in", messageIsError = false)
                    }
                    refreshAll()
                }
                is MetaResult.Error -> _state.update {
                    it.copy(authBusy = false, message = "Login failed: ${result.exception.message}", messageIsError = true)
                }
                MetaResult.Loading -> Unit
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _state.update {
                MetaUiState(message = "Logged out", messageIsError = false)
            }
        }
    }

    // ---------------- Loaders ----------------

    fun refreshAll() {
        viewModelScope.launch {
            val loggedIn = repository.isLoggedIn()
            _state.update { it.copy(loggedIn = loggedIn) }
            if (!loggedIn) {
                _state.update { it.copy(message = "Please log in first", messageIsError = false) }
                return@launch
            }
            when (val result = repository.getAdAccounts()) {
                is MetaResult.Success -> {
                    _state.update { it.copy(accounts = result) }
                    val first = result.data.firstOrNull()?.accountId
                    if (first != null && _state.value.selectedAccountId.isEmpty()) {
                        _state.update { it.copy(selectedAccountId = first) }
                        loadCampaigns(first)
                        loadInsights(first, _state.value.since, _state.value.until)
                    }
                }
                is MetaResult.Error -> _state.update {
                    it.copy(accounts = result, message = result.exception.message ?: "Failed", messageIsError = true)
                }
                MetaResult.Loading -> Unit
            }
        }
    }

    fun selectAccount(accountId: String) {
        _state.update { it.copy(selectedAccountId = accountId) }
        loadCampaigns(accountId)
        loadInsights(accountId, _state.value.since, _state.value.until)
    }

    fun loadCampaigns(accountId: String) {
        viewModelScope.launch {
            _state.update { it.copy(campaigns = MetaResult.Loading) }
            val result = repository.getCampaigns(accountId)
            _state.update {
                it.copy(
                    campaigns = result,
                    message = (result as? MetaResult.Error)?.exception?.message ?: it.message,
                    messageIsError = if (result is MetaResult.Error) true else it.messageIsError
                )
            }
        }
    }

    fun loadAdSets(accountId: String) {
        viewModelScope.launch {
            _state.update { it.copy(adSets = MetaResult.Loading) }
            val result = repository.getAdSets(accountId)
            _state.update { it.copy(adSets = result) }
        }
    }

    fun loadAds(accountId: String) {
        viewModelScope.launch {
            _state.update { it.copy(ads = MetaResult.Loading) }
            val result = repository.getAds(accountId)
            _state.update { it.copy(ads = result) }
        }
    }

    fun loadInsights(accountId: String, since: String, until: String) {
        _state.update { it.copy(since = since, until = until) }
        viewModelScope.launch {
            _state.update { it.copy(insights = MetaResult.Loading) }
            val result = repository.getInsights(accountId, since, until)
            _state.update {
                it.copy(
                    insights = result,
                    message = (result as? MetaResult.Error)?.exception?.message ?: it.message,
                    messageIsError = if (result is MetaResult.Error) true else it.messageIsError
                )
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = "", messageIsError = false) }

    // ---------------- Writes ----------------

    fun createCampaign(name: String, dailyBudgetCents: Long) {
        val accountId = _state.value.selectedAccountId
        if (accountId.isEmpty() || name.isBlank()) {
            _state.update { it.copy(message = "Account and name required", messageIsError = true) }
            return
        }
        viewModelScope.launch {
            when (val result = repository.createCampaign(accountId, name, dailyBudgetCents)) {
                is MetaResult.Success -> {
                    _state.update {
                        it.copy(message = "Campaign created (id: ${result.data})", messageIsError = false)
                    }
                    loadCampaigns(accountId)
                }
                is MetaResult.Error -> _state.update {
                    it.copy(message = "Create failed: ${result.exception.message}", messageIsError = true)
                }
                MetaResult.Loading -> Unit
            }
        }
    }

    fun updateCampaign(campaignId: String, status: String) {
        viewModelScope.launch {
            when (val result = repository.updateCampaign(campaignId, null, status)) {
                is MetaResult.Success -> {
                    _state.update { it.copy(message = "Campaign $status", messageIsError = false) }
                    loadCampaigns(_state.value.selectedAccountId)
                }
                is MetaResult.Error -> _state.update {
                    it.copy(message = "Update failed: ${result.exception.message}", messageIsError = true)
                }
                MetaResult.Loading -> Unit
            }
        }
    }

    fun createAdSet(campaignId: String, name: String, dailyBudgetCents: Long) {
        val accountId = _state.value.selectedAccountId
        if (campaignId.isBlank() || name.isBlank()) {
            _state.update { it.copy(message = "Campaign and name required", messageIsError = true) }
            return
        }
        viewModelScope.launch {
            when (val result = repository.createAdSet(accountId, campaignId, name, dailyBudgetCents)) {
                is MetaResult.Success -> {
                    _state.update {
                        it.copy(message = "Ad set created (id: ${result.data})", messageIsError = false)
                    }
                    loadAdSets(accountId)
                }
                is MetaResult.Error -> _state.update {
                    it.copy(message = "Create ad set failed: ${result.exception.message}", messageIsError = true)
                }
                MetaResult.Loading -> Unit
            }
        }
    }

    fun createAd(campaignId: String, adsetId: String, name: String, pageId: String, linkUrl: String) {
        val accountId = _state.value.selectedAccountId
        if (name.isBlank() || adsetId.isBlank() || pageId.isBlank()) {
            _state.update { it.copy(message = "Name, ad set and page id required", messageIsError = true) }
            return
        }
        viewModelScope.launch {
            when (val result = repository.createAd(accountId, campaignId, adsetId, name, pageId, linkUrl)) {
                is MetaResult.Success -> {
                    _state.update {
                        it.copy(message = "Ad created (id: ${result.data})", messageIsError = false)
                    }
                    loadAds(accountId)
                }
                is MetaResult.Error -> _state.update {
                    it.copy(message = "Create ad failed: ${result.exception.message}", messageIsError = true)
                }
                MetaResult.Loading -> Unit
            }
        }
    }
}
