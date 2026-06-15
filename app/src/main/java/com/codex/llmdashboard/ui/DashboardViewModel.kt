package com.codex.llmdashboard.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.codex.llmdashboard.data.AccountLoginRequest
import com.codex.llmdashboard.data.AccountProvider
import com.codex.llmdashboard.data.AccountUsageEntity
import com.codex.llmdashboard.data.AppSettings
import com.codex.llmdashboard.data.AutoDetectRequest
import com.codex.llmdashboard.data.JsonFieldOption
import com.codex.llmdashboard.data.SiteDraft
import com.codex.llmdashboard.data.SiteEntity
import com.codex.llmdashboard.data.SiteRepository
import com.codex.llmdashboard.data.SiteResultEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SiteCardUi(
    val site: SiteEntity,
    val result: SiteResultEntity?,
    val accountUsage: AccountUsageEntity?,
    val isRefreshing: Boolean = false,
)

data class DashboardUiState(
    val cards: List<SiteCardUi> = emptyList(),
    val isRefreshing: Boolean = false,
    val balanceWarningThreshold: Double = 3.0,
)

class DashboardViewModel(
    private val repository: SiteRepository,
    private val settings: AppSettings,
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)
    private val refreshingSiteIds = MutableStateFlow<Set<String>>(emptySet())

    private val dashboardState = combine(
        repository.sites,
        repository.results,
        repository.accountUsage,
        refreshing,
        refreshingSiteIds,
    ) { sites, results, accountUsage, isRefreshing, refreshingSiteIds ->
        val resultsBySite = results.associateBy { it.siteId }
        val accountUsageBySite = accountUsage.associateBy { it.siteId }
        DashboardUiState(
            cards = sites.map { site ->
                SiteCardUi(
                    site = site,
                    result = resultsBySite[site.id],
                    accountUsage = accountUsageBySite[site.id],
                    isRefreshing = refreshingSiteIds.contains(site.id),
                )
            },
            isRefreshing = isRefreshing,
        )
    }

    val uiState = combine(
        dashboardState,
        settings.balanceWarningThreshold,
    ) { state, balanceWarningThreshold ->
        state.copy(balanceWarningThreshold = balanceWarningThreshold)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    fun refreshAll() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            try {
                repository.refreshAll()
            } finally {
                refreshing.value = false
            }
        }
    }

    fun refreshSite(siteId: String) {
        if (refreshingSiteIds.value.contains(siteId)) return
        viewModelScope.launch {
            refreshingSiteIds.update { it + siteId }
            try {
                repository.refreshSite(siteId)
            } finally {
                refreshingSiteIds.update { it - siteId }
            }
        }
    }

    fun saveSite(draft: SiteDraft) {
        viewModelScope.launch {
            repository.saveSite(draft)
            refreshAll()
        }
    }

    fun deleteSite(siteId: String) {
        viewModelScope.launch {
            repository.deleteSite(siteId)
        }
    }

    fun moveSite(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.moveSite(fromIndex, toIndex)
        }
    }

    fun updateRechargeRate(siteId: String, rechargeRate: Double) {
        viewModelScope.launch {
            repository.updateRechargeRate(siteId, rechargeRate)
        }
    }

    fun updateBalanceWarningThreshold(threshold: Double) {
        settings.setBalanceWarningThreshold(threshold)
    }

    fun apiKeyFor(siteId: String): String = repository.apiKeyFor(siteId)

    suspend fun autoDetectFields(request: AutoDetectRequest): List<JsonFieldOption> =
        repository.autoDetectFields(request)

    suspend fun loginAccount(request: AccountLoginRequest) {
        repository.loginAccount(request)
    }

    suspend fun saveManualAccountToken(
        siteId: String,
        provider: AccountProvider,
        token: String,
        userId: String? = null,
    ) {
        repository.saveManualAccountToken(siteId, provider, token, userId)
    }

    suspend fun saveWebLogin(
        siteId: String,
        provider: AccountProvider,
        token: String?,
        cookie: String?,
        userId: String?,
    ) {
        repository.saveWebLogin(siteId, provider, token, cookie, userId)
    }

    suspend fun refreshAccountUsage(siteId: String) {
        repository.refreshAccountUsage(siteId)
    }

    fun clearAllLoginInfo() {
        viewModelScope.launch {
            repository.clearAllLoginInfo()
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(
                    repository = SiteRepository(context.applicationContext),
                    settings = AppSettings(context.applicationContext),
                ) as T
            }
        }
    }
}
