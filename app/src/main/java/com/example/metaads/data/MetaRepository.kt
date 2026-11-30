package com.example.metaads.data

import android.content.Context
import com.example.metaads.auth.AuthManager
import com.example.metaads.ui.model.MetaResult
import com.example.metaads.ui.model.UiAd
import com.example.metaads.ui.model.UiAdAccount
import com.example.metaads.ui.model.UiAdSet
import com.example.metaads.ui.model.UiCampaign
import com.example.metaads.ui.model.UiInsight
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Meta Marketing API repository.
 *
 * All calls read the current OAuth token from [AuthManager] instead of a
 * hardcoded value, and map Graph API models onto UI models. Network work runs
 * on [dispatcher]; failures surface as [MetaResult.Error].
 */
class MetaRepository(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    private val api = MetaApiClient.api
    private val authManager = AuthManager(context)

    val tokenFlow = authManager.tokenFlow()

    fun createLoginIntent() = authManager.createLoginIntent()

    suspend fun isLoggedIn(): Boolean = authManager.isLoggedIn()

    suspend fun logout() = authManager.logout()

    /** Performs the full code -> short-lived -> long-lived exchange and persists the token. */
    suspend fun completeLogin(authCode: String): MetaResult<String> = withContext(dispatcher) {
        try {
            MetaResult.Success(authManager.exchangeCodeForToken(authCode))
        } catch (e: Exception) {
            MetaResult.Error(e)
        }
    }

    // ---------------- Ad accounts ----------------

    suspend fun getAdAccounts(): MetaResult<List<UiAdAccount>> = withContext(dispatcher) {
        try {
            val token = requireToken()
            val response = api.getAdAccounts(token, MetaConfig.AD_ACCOUNT_FIELDS)
            response.error?.let { return@withContext MetaResult.Error(RuntimeException(it.describe())) }
            MetaResult.Success(response.data.map { a ->
                UiAdAccount(
                    id = a.id,
                    name = a.name,
                    accountId = a.accountId,
                    status = a.statusLabel(),
                    currency = a.currency,
                    amountSpent = a.amountSpent,
                    balance = a.balance
                )
            })
        } catch (e: Exception) {
            MetaResult.Error(e)
        }
    }

    // ---------------- Campaigns ----------------

    suspend fun getCampaigns(accountId: String): MetaResult<List<UiCampaign>> = withContext(dispatcher) {
        try {
            val token = requireToken()
            val response = api.getCampaigns(accountId, token, MetaConfig.CAMPAIGN_FIELDS)
            response.error?.let { return@withContext MetaResult.Error(RuntimeException(it.describe())) }
            MetaResult.Success(response.data.map { c ->
                UiCampaign(
                    id = c.id,
                    name = c.name,
                    status = c.status,
                    effectiveStatus = c.effectiveStatus,
                    dailyBudget = c.dailyBudget,
                    lifetimeBudget = c.lifetimeBudget,
                    startTime = c.startTime,
                    stopTime = c.stopTime,
                    createdTime = c.createdTime,
                    updatedTime = c.updatedTime,
                    objective = c.objective,
                    buyingType = c.buyingType
                )
            })
        } catch (e: Exception) {
            MetaResult.Error(e)
        }
    }

    suspend fun createCampaign(accountId: String, name: String, dailyBudgetCents: Long): MetaResult<String> =
        withContext(dispatcher) {
            try {
                val token = requireToken()
                val body = linkedMapOf<String, Any>(
                    "name" to name,
                    "status" to "PAUSED",
                    "objective" to "OUTCOME_TRAFFIC",
                    "buying_type" to "AUCTION",
                    "special_ad_categories" to emptyList<String>()
                )
                if (dailyBudgetCents > 0) body["daily_budget"] = dailyBudgetCents.toString()
                MetaResult.Success(api.createCampaign(accountId, token, body).id ?: "")
            } catch (e: Exception) {
                MetaResult.Error(e)
            }
        }

    suspend fun updateCampaign(campaignId: String, name: String?, status: String?): MetaResult<String> =
        withContext(dispatcher) {
            try {
                val token = requireToken()
                val body = linkedMapOf<String, Any>()
                name?.let { body["name"] = it }
                status?.let { body["status"] = it }
                if (body.isEmpty()) return@withContext MetaResult.Error(IllegalArgumentException("Nothing to update"))
                MetaResult.Success(api.updateCampaign(campaignId, token, body).id ?: "")
            } catch (e: Exception) {
                MetaResult.Error(e)
            }
        }

    // ---------------- Ad sets ----------------

    suspend fun getAdSets(accountId: String): MetaResult<List<UiAdSet>> = withContext(dispatcher) {
        try {
            val token = requireToken()
            val response = api.getAdSets(accountId, token, MetaConfig.AD_SET_FIELDS)
            response.error?.let { return@withContext MetaResult.Error(RuntimeException(it.describe())) }
            MetaResult.Success(response.data.map { s ->
                UiAdSet(
                    id = s.id,
                    name = s.name,
                    campaignId = s.campaignId,
                    status = s.status,
                    effectiveStatus = s.effectiveStatus,
                    dailyBudget = s.dailyBudget,
                    lifetimeBudget = s.lifetimeBudget,
                    startTime = s.startTime,
                    endTime = s.endTime,
                    billingEvent = s.billingEvent,
                    optimizationGoal = s.optimizationGoal,
                    bidStrategy = s.bidStrategy,
                    targeting = s.targeting,
                    createdTime = s.createdTime,
                    updatedTime = s.updatedTime
                )
            })
        } catch (e: Exception) {
            MetaResult.Error(e)
        }
    }

    suspend fun createAdSet(
        accountId: String,
        campaignId: String,
        name: String,
        dailyBudgetCents: Long
    ): MetaResult<String> = withContext(dispatcher) {
        try {
            val token = requireToken()
            val body = linkedMapOf<String, Any>(
                "name" to name,
                "campaign_id" to campaignId,
                "status" to "PAUSED",
                "billing_event" to "IMPRESSIONS",
                "optimization_goal" to "REACH",
                "targeting" to mapOf(
                    "geo_locations" to mapOf("countries" to listOf("US")),
                    "age_min" to 18,
                    "age_max" to 65
                )
            )
            if (dailyBudgetCents > 0) body["daily_budget"] = dailyBudgetCents.toString()
            MetaResult.Success(api.createAdSet(accountId, token, body).id ?: "")
        } catch (e: Exception) {
            MetaResult.Error(e)
        }
    }

    // ---------------- Ads ----------------

    suspend fun getAds(accountId: String): MetaResult<List<UiAd>> = withContext(dispatcher) {
        try {
            val token = requireToken()
            val response = api.getAds(accountId, token, MetaConfig.AD_FIELDS)
            response.error?.let { return@withContext MetaResult.Error(RuntimeException(it.describe())) }
            MetaResult.Success(response.data.map { a ->
                UiAd(
                    id = a.id,
                    name = a.name,
                    campaignId = a.campaignId,
                    adsetId = a.adsetId,
                    status = a.status,
                    effectiveStatus = a.effectiveStatus,
                    creative = a.creative,
                    createdTime = a.createdTime,
                    updatedTime = a.updatedTime
                )
            })
        } catch (e: Exception) {
            MetaResult.Error(e)
        }
    }

    suspend fun createAd(
        accountId: String,
        campaignId: String,
        adsetId: String,
        name: String,
        pageId: String,
        linkUrl: String
    ): MetaResult<String> = withContext(dispatcher) {
        try {
            val token = requireToken()
            val creative = linkedMapOf<String, Any>(
                "object_story_spec" to mapOf(
                    "page_id" to pageId,
                    "link_data" to mapOf("link" to linkUrl)
                )
            )
            val body = linkedMapOf<String, Any>(
                "name" to name,
                "adset_id" to adsetId,
                "campaign_id" to campaignId,
                "status" to "PAUSED",
                "creative" to creative
            )
            MetaResult.Success(api.createAd(accountId, token, body).id ?: "")
        } catch (e: Exception) {
            MetaResult.Error(e)
        }
    }

    // ---------------- Insights ----------------

    suspend fun getInsights(
        accountId: String,
        since: String,
        until: String
    ): MetaResult<List<UiInsight>> = withContext(dispatcher) {
        try {
            val token = requireToken()
            val timeRange = "{\"since\":\"$since\",\"until\":\"$until\"}"
            val response = api.getInsights(accountId, token, MetaConfig.INSIGHT_FIELDS, timeRange)
            response.error?.let { return@withContext MetaResult.Error(RuntimeException(it.describe())) }
            MetaResult.Success(response.data.map { i ->
                UiInsight(
                    spend = i.spend,
                    impressions = i.impressions,
                    clicks = i.clicks,
                    ctr = i.ctr,
                    cpc = i.cpc,
                    cpm = i.cpm,
                    roas = i.roas,
                    dateStart = i.dateStart,
                    dateStop = i.dateStop,
                    campaignName = i.campaignName,
                    campaignId = i.campaignId,
                    adsetName = i.adsetName,
                    adsetId = i.adsetId,
                    adName = i.adName,
                    adId = i.adId,
                    conversions = i.actionsTotal("omni_purchase"),
                    conversionValue = i.actionValueTotal("omni_purchase")
                )
            })
        } catch (e: Exception) {
            MetaResult.Error(e)
        }
    }

    @Suppress("SameParameterValue")
    private suspend fun requireToken(): String =
        authManager.getStoredToken() ?: throw IllegalStateException("Not logged in. Complete OAuth login first.")
}
