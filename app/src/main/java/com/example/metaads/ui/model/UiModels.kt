package com.example.metaads.ui.model

// UI-friendly models (flattened for Compose consumption)

data class UiAdAccount(
    val id: String,
    val name: String,
    val accountId: String,
    val status: String,        // ACTIVE / DISABLED / etc.
    val currency: String,
    val amountSpent: Long,     // in account currency minor units
    val balance: Long
)

data class UiCampaign(
    val id: String,
    val name: String,
    val status: String,
    val effectiveStatus: String,
    val dailyBudget: Long,
    val lifetimeBudget: Long,
    val startTime: String?,
    val stopTime: String?,
    val createdTime: String?,
    val updatedTime: String?,
    val objective: String?,
    val buyingType: String?
)

data class UiAdSet(
    val id: String,
    val name: String,
    val campaignId: String,
    val status: String,
    val effectiveStatus: String,
    val dailyBudget: Long,
    val lifetimeBudget: Long,
    val startTime: String?,
    val endTime: String?,
    val billingEvent: String?,
    val optimizationGoal: String?,
    val bidStrategy: String?,
    val targeting: String?,
    val createdTime: String?,
    val updatedTime: String?
)

data class UiAd(
    val id: String,
    val name: String,
    val campaignId: String,
    val adsetId: String,
    val status: String,
    val effectiveStatus: String,
    val creative: String?,
    val createdTime: String?,
    val updatedTime: String?
)

data class UiInsight(
    val spend: String,
    val impressions: String,
    val clicks: String,
    val ctr: String,
    val cpc: String,
    val cpm: String,
    val roas: String,
    val dateStart: String?,
    val dateStop: String?,
    val campaignName: String?,
    val campaignId: String?,
    val adsetName: String?,
    val adsetId: String?,
    val adName: String?,
    val adId: String?,
    val conversions: Int,       // derived from actions
    val conversionValue: String // derived from conversion_values
)

// Result wrapper for repository calls
sealed class MetaResult<T> {
    data class Success<T>(val data: T) : MetaResult<T>()
    data class Error(val exception: Throwable) : MetaResult<Nothing>()
    object Loading : MetaResult<Nothing>()
}
