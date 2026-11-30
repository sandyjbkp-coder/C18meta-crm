package com.example.metaads.data

import com.example.metaads.data.Ad
import com.example.metaads.data.AdAccount
import com.example.metaads.data.AdSet
import com.example.metaads.data.Campaign
import com.example.metaads.data.Insight
import com.example.metaads.data.InsightResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Meta Marketing API (Graph API) endpoints.
 *
 * Base URL: https://graph.facebook.com/v19.0/
 * Docs: https://developers.facebook.com/docs/marketing-api
 *
 * The access token is supplied per call by the repository (from OAuth storage),
 * so it is never baked into this interface.
 */
interface MetaApiService {

    // ---------------- Ad accounts ----------------

    /** GET /me/adaccounts */
    @GET("me/adaccounts")
    suspend fun getAdAccounts(
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String,
        @Query("limit") limit: Int = 25
    ): AdAccountResponse

    // ---------------- Campaigns ----------------

    /** GET /act_{account_id}/campaigns */
    @GET("{accountId}/campaigns")
    suspend fun getCampaigns(
        @Path("accountId") accountId: String,
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String,
        @Query("limit") limit: Int = 25
    ): CampaignResponse

    /** POST /act_{account_id}/campaigns */
    @POST("{accountId}/campaigns")
    suspend fun createCampaign(
        @Path("accountId") accountId: String,
        @Query("access_token") accessToken: String,
        @Body body: Map<String, Any>
    ): IdResponse

    /** POST /{campaign_id} */
    @POST("{campaignId}")
    suspend fun updateCampaign(
        @Path("campaignId") campaignId: String,
        @Query("access_token") accessToken: String,
        @Body body: Map<String, Any>
    ): IdResponse

    // ---------------- Ad sets ----------------

    /** GET /act_{account_id}/adsets */
    @GET("{accountId}/adsets")
    suspend fun getAdSets(
        @Path("accountId") accountId: String,
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String,
        @Query("limit") limit: Int = 25
    ): AdSetResponse

    /** POST /act_{account_id}/adsets */
    @POST("{accountId}/adsets")
    suspend fun createAdSet(
        @Path("accountId") accountId: String,
        @Query("access_token") accessToken: String,
        @Body body: Map<String, Any>
    ): IdResponse

    // ---------------- Ads ----------------

    /** GET /act_{account_id}/ads */
    @GET("{accountId}/ads")
    suspend fun getAds(
        @Path("accountId") accountId: String,
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String,
        @Query("limit") limit: Int = 25
    ): AdResponse

    /** POST /act_{account_id}/ads */
    @POST("{accountId}/ads")
    suspend fun createAd(
        @Path("accountId") accountId: String,
        @Query("access_token") accessToken: String,
        @Body body: Map<String, Any>
    ): IdResponse

    // ---------------- Insights ----------------

    /** GET /act_{account_id}/insights */
    @GET("{accountId}/insights")
    suspend fun getInsights(
        @Path("accountId") accountId: String,
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String,
        @Query("time_range") timeRange: String,
        @Query("level") level: String = "campaign",
        @Query("limit") limit: Int = 100
    ): InsightResponse
}

/** Graph API write calls return { "id": "..." }. */
data class IdResponse(
    @com.google.gson.annotations.SerializedName("id") val id: String? = null
)
