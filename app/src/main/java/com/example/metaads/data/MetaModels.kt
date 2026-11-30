package com.example.metaads.data

import com.google.gson.annotations.SerializedName

// ==================================================================
// Response wrappers (Graph API wraps collection results in "data")
// ==================================================================

data class AdAccountResponse(
    @SerializedName("data") val data: List<AdAccount> = emptyList(),
    @SerializedName("paging") val paging: Paging? = null,
    @SerializedName("error") val error: ApiError? = null
)

data class CampaignResponse(
    @SerializedName("data") val data: List<Campaign> = emptyList(),
    @SerializedName("paging") val paging: Paging? = null,
    @SerializedName("error") val error: ApiError? = null
)

data class AdSetResponse(
    @SerializedName("data") val data: List<AdSet> = emptyList(),
    @SerializedName("paging") val paging: Paging? = null,
    @SerializedName("error") val error: ApiError? = null
)

data class AdResponse(
    @SerializedName("data") val data: List<Ad> = emptyList(),
    @SerializedName("paging") val paging: Paging? = null,
    @SerializedName("error") val error: ApiError? = null
)

data class InsightResponse(
    @SerializedName("data") val data: List<Insight> = emptyList(),
    @SerializedName("paging") val paging: Paging? = null,
    @SerializedName("error") val error: ApiError? = null
)

data class ApiError(
    @SerializedName("message") val message: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("code") val code: Int? = null,
    @SerializedName("error_subcode") val errorSubcode: Int? = null,
    @SerializedName("fbtrace_id") val fbTraceId: String? = null
) {
    fun describe(): String =
        listOfNotNull(message, code?.let { "code=$it" }, errorSubcode?.let { "subcode=$it" })
            .joinToString(" ")
}

data class Paging(
    @SerializedName("cursors") val cursors: Cursors? = null,
    @SerializedName("next") val next: String? = null,
    @SerializedName("previous") val previous: String? = null
)

data class Cursors(
    @SerializedName("before") val before: String? = null,
    @SerializedName("after") val after: String? = null
)

// ==================================================================
// Domain models (Graph API uses snake_case, handled by @SerializedName)
// ==================================================================

data class AdAccount(
    @SerializedName("id") val id: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("account_id") val accountId: String = "",
    @SerializedName("account_status") val accountStatus: Int = 1,
    @SerializedName("currency") val currency: String = "USD",
    @SerializedName("timezone_name") val timezoneName: String = "",
    @SerializedName("amount_spent") val amountSpent: Long = 0,
    @SerializedName("balance") val balance: Long = 0
) {
    fun statusLabel(): String = when (accountStatus) {
        1 -> "ACTIVE"
        2 -> "DISABLED"
        3 -> "PENDING_REVIEW"
        4 -> "PENDING_SETTLEMENT"
        9 -> "PENDING_CLOSE"
        100 -> "ARCHIVED"
        else -> "UNKNOWN($accountStatus)"
    }
}

data class Campaign(
    @SerializedName("id") val id: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("status") val status: String = "ACTIVE",
    @SerializedName("effective_status") val effectiveStatus: String = "ACTIVE",
    @SerializedName("daily_budget") val dailyBudget: Long = 0,
    @SerializedName("lifetime_budget") val lifetimeBudget: Long = 0,
    @SerializedName("start_time") val startTime: String? = null,
    @SerializedName("stop_time") val stopTime: String? = null,
    @SerializedName("created_time") val createdTime: String? = null,
    @SerializedName("updated_time") val updatedTime: String? = null,
    @SerializedName("objective") val objective: String? = null,
    @SerializedName("buying_type") val buyingType: String? = null
)

data class AdSet(
    @SerializedName("id") val id: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("campaign_id") val campaignId: String = "",
    @SerializedName("status") val status: String = "ACTIVE",
    @SerializedName("effective_status") val effectiveStatus: String = "ACTIVE",
    @SerializedName("daily_budget") val dailyBudget: Long = 0,
    @SerializedName("lifetime_budget") val lifetimeBudget: Long = 0,
    @SerializedName("start_time") val startTime: String? = null,
    @SerializedName("end_time") val endTime: String? = null,
    @SerializedName("billing_event") val billingEvent: String? = null,
    @SerializedName("optimization_goal") val optimizationGoal: String? = null,
    @SerializedName("bid_strategy") val bidStrategy: String? = null,
    @SerializedName("targeting") val targeting: String? = null,
    @SerializedName("created_time") val createdTime: String? = null,
    @SerializedName("updated_time") val updatedTime: String? = null
)

data class Ad(
    @SerializedName("id") val id: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("campaign_id") val campaignId: String = "",
    @SerializedName("adset_id") val adsetId: String = "",
    @SerializedName("status") val status: String = "ACTIVE",
    @SerializedName("effective_status") val effectiveStatus: String = "ACTIVE",
    @SerializedName("creative") val creative: String? = null,
    @SerializedName("created_time") val createdTime: String? = null,
    @SerializedName("updated_time") val updatedTime: String? = null
)

data class Insight(
    @SerializedName("spend") val spend: String = "0",
    @SerializedName("impressions") val impressions: String = "0",
    @SerializedName("clicks") val clicks: String = "0",
    @SerializedName("ctr") val ctr: String = "0",
    @SerializedName("cpc") val cpc: String = "0",
    @SerializedName("cpm") val cpm: String = "0",
    @SerializedName("actions") val actions: List<Action>? = null,
    @SerializedName("action_values") val actionValues: List<Action>? = null,
    @SerializedName("conversion_values") val conversionValues: List<Action>? = null,
    @SerializedName("roas") val roas: String = "0",
    @SerializedName("date_start") val dateStart: String? = null,
    @SerializedName("date_stop") val dateStop: String? = null,
    @SerializedName("campaign_name") val campaignName: String? = null,
    @SerializedName("campaign_id") val campaignId: String? = null,
    @SerializedName("adset_name") val adsetName: String? = null,
    @SerializedName("adset_id") val adsetId: String? = null,
    @SerializedName("ad_name") val adName: String? = null,
    @SerializedName("ad_id") val adId: String? = null
) {
    data class Action(
        @SerializedName("action_type") val actionType: String? = null,
        @SerializedName("value") val value: String? = null
    )

    /** Sum of all action values of the given type (e.g. "purchase", "omni_purchase"). */
    fun actionsTotal(actionType: String): Int = actions
        ?.filter { it.actionType == actionType }
        ?.sumOf { it.value?.toDoubleOrNull()?.toInt() ?: 0 } ?: 0

    fun actionValueTotal(actionType: String): String {
        val sum = conversionValues
            ?.filter { it.actionType == actionType }
            ?.sumOf { it.value?.toDoubleOrNull() ?: 0.0 } ?: 0.0
        return if (sum == 0.0) "0" else sum.toString()
    }
}
