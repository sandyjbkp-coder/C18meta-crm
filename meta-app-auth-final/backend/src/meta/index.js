/**
 * Meta module — Meta Marketing (Graph) API integration.
 *
 * Mirrors the Android app's MetaConfig / MetaRepository / MetaApiClient:
 *   - OAuth code exchange (short-lived -> long-lived token)
 *   - Graph API v19.0 proxy for ad accounts, campaigns, ad sets, ads, insights
 *   - In-memory token store keyed by userId (replace with DB in production)
 *
 * Endpoints exposed via routes/meta.js:
 *   GET  /api/meta/auth/url        -> Facebook OAuth dialog URL
 *   POST /api/meta/auth/token      -> exchange auth code for long-lived token
 *   GET  /api/meta/adaccounts      -> list ad accounts
 *   GET  /api/meta/:accountId/campaigns
 *   POST /api/meta/:accountId/campaigns
 *   GET  /api/meta/:accountId/adsets
 *   POST /api/meta/:accountId/adsets
 *   GET  /api/meta/:accountId/ads
 *   POST /api/meta/:accountId/ads
 *   GET  /api/meta/:accountId/insights?since=&until=
 */

const axios = require('axios');

const META_APP_ID = process.env.META_APP_ID || '';
const META_APP_SECRET = process.env.META_APP_SECRET || '';
const META_REDIRECT_URI = process.env.META_REDIRECT_URI || 'http://localhost:3001/auth/callback';
const META_API_VERSION = process.env.META_API_VERSION || 'v19.0';
const META_BASE_URL = `https://graph.facebook.com/${META_API_VERSION}/`;
const META_OAUTH_BASE = 'https://www.facebook.com/';

// In-memory long-lived token store: userId -> { accessToken, expiresAt, grantedScopes }
const tokens = new Map();

/**
 * Build the Facebook OAuth dialog URL for the client to redirect the user to.
 */
function buildAuthUrl(scopes = 'ads_read,ads_management,business_management') {
  const params = new URLSearchParams({
    client_id: META_APP_ID,
    redirect_uri: META_REDIRECT_URI,
    scope: scopes,
    response_type: 'code',
  });
  return `${META_OAUTH_BASE}${META_API_VERSION.replace('v', '')}/dialog/oauth?${params.toString()}`;
}

/**
 * Exchange a short-lived authorization code for a long-lived user access token.
 *  1. POST /oauth/access_token  (code -> short-lived token)
 *  2. GET  /oauth/access_token  (short-lived -> long-lived ~60 days)
 * @param {string} code - authorization code from Facebook redirect
 * @returns {Promise<{accessToken, expiresIn, grantedScopes}>}
 */
async function exchangeCodeForToken(code) {
  // Step 1: code -> short-lived token
  const tokenRes = await axios.get(`${META_OAUTH_BASE}${META_API_VERSION.replace('v', '')}/oauth/access_token`, {
    params: {
      client_id: META_APP_ID,
      redirect_uri: META_REDIRECT_URI,
      client_secret: META_APP_SECRET,
      code,
    },
  });

  const shortLivedToken = tokenRes.data.access_token;
  const shortLivedExpiresIn = tokenRes.data.expires_in;

  // Step 2: short-lived -> long-lived token
  const longLivedRes = await axios.get(`${META_OAUTH_BASE}${META_API_VERSION.replace('v', '')}/oauth/access_token`, {
    params: {
      grant_type: 'fb_exchange_token',
      client_id: META_APP_ID,
      client_secret: META_APP_SECRET,
      fb_exchange_token: shortLivedToken,
    },
  });

  const accessToken = longLivedRes.data.access_token;
  const expiresIn = longLivedRes.data.expires_in; // seconds (~5184000 for 60 days)

  return {
    accessToken,
    expiresIn,
    grantedScopes: scopes, // Facebook doesn't always return granted scopes on exchange
  };
}

/**
 * Store a long-lived token for a user.
 */
function storeToken(userId, { accessToken, expiresIn }) {
  const expiresAt = Date.now() + expiresIn * 1000;
  tokens.set(userId, { accessToken, expiresAt });
}

/**
 * Get the stored long-lived token for a user, or null if missing/expired.
 */
function getToken(userId) {
  const entry = tokens.get(userId);
  if (!entry) return null;
  if (Date.now() > entry.expiresAt) {
    tokens.delete(userId);
    return null;
  }
  return entry.accessToken;
}

/**
 * Remove a stored token (logout).
 */
function removeToken(userId) {
  tokens.delete(userId);
}

/**
 * Make a Graph API GET request with the user's access token.
 * @param {string} path - Graph API path (e.g. 'me/adaccounts')
 * @param {string} userId - owner of the token
 * @param {Object} params - query params
 * @returns {Promise<Object>} Graph API response data
 */
async function graphGet(path, userId, params = {}) {
  const token = getToken(userId);
  if (!token) {
    const err = new Error('Not authenticated with Meta. Complete OAuth login first.');
    err.status = 401;
    throw err;
  }

  const response = await axios.get(`${META_BASE_URL}${path}`, {
    params: { access_token: token, ...params },
  });

  if (response.data && response.data.error) {
    const err = new Error(response.data.error.message || 'Graph API error');
    err.status = response.data.error.code || 500;
    err.graphError = response.data.error;
    throw err;
  }

  return response.data;
}

/**
 * Make a Graph API POST request with the user's access token.
 * @param {string} path - Graph API path
 * @param {string} userId
 * @param {Object} body - request body
 * @param {Object} params - query params
 * @returns {Promise<Object>}
 */
async function graphPost(path, userId, body = {}, params = {}) {
  const token = getToken(userId);
  if (!token) {
    const err = new Error('Not authenticated with Meta. Complete OAuth login first.');
    err.status = 401;
    throw err;
  }

  const response = await axios.post(`${META_BASE_URL}${path}`, body, {
    params: { access_token: token, ...params },
  });

  if (response.data && response.data.error) {
    const err = new Error(response.data.error.message || 'Graph API error');
    err.status = response.data.error.code || 500;
    err.graphError = response.data.error;
    throw err;
  }

  return response.data;
}

module.exports = {
  META_APP_ID,
  META_APP_SECRET,
  META_REDIRECT_URI,
  META_API_VERSION,
  META_BASE_URL,
  buildAuthUrl,
  exchangeCodeForToken,
  storeToken,
  getToken,
  removeToken,
  graphGet,
  graphPost,
  tokens,
};
