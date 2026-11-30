package com.example.metaads.data

/**
 * Meta Marketing API configuration.
 *
 * OAuth flow replaces the hardcoded access token. After the user logs in,
 * the short-lived code is exchanged for a long-lived access token which is
 * stored in DataStore and used for all API calls.
 *
 * Never commit real access tokens or app secrets to version control.
 */
object MetaConfig {

    // Your app credentials
    const val APP_ID = "1304044391844193"
    const val APP_SECRET = "875fa483eaadbcdb7e0b4bb93fda5a52"

    // Redirect URI for mobile OAuth (must match your Meta App settings)
    const val REDIRECT_URI = "metaadsdemo://auth"

    // OAuth scopes needed for read + write access
    const val OAUTH_SCOPE = "ads_read,ads_management,business_management"

    // Graph API version
    const val API_VERSION = "v19.0"

    const val BASE_URL = "https://graph.facebook.com/"
    const val AUTH_BASE_URL = "https://www.facebook.com/"

    // Default fields for common endpoints
    const val AD_ACCOUNT_FIELDS =
        "id,name,account_id,account_status,currency,timezone_name,business,amount_spent,balance"

    /** Fallback page id used when creating ads (replace with your own page). */
    const val DEFAULT_PAGE_ID = ""

    const val CAMPAIGN_FIELDS =
        "id,name,status,effective_status,daily_budget,lifetime_budget,start_time,stop_time,created_time,updated_time,objective,buying_type"

    const val AD_SET_FIELDS =
        "id,name,campaign_id,status,effective_status,daily_budget,lifetime_budget,start_time,end_time,billing_event,optimization_goal,bid_strategy,targeting,created_time,updated_time"

    const val AD_FIELDS =
        "id,name,campaign_id,adset_id,status,effective_status,creative,created_time,updated_time"

    const val INSIGHT_FIELDS =
        "spend,impressions,clicks,ctr,cpc,cpm,actions,action_values,conversion_values,roas,date_start,date_stop,campaign_name,campaign_id,adset_name,adset_id,ad_name,ad_id"
}
