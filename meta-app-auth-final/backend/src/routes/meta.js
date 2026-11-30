/**
 * Meta routes — proxy to the Meta Marketing Graph API.
 *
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

const express = require('express');
const {
  buildAuthUrl,
  exchangeCodeForToken,
  storeToken,
  graphGet,
  graphPost,
} = require('../meta');
const { authenticate } = require('../auth');

const router = express.Router();

// OAuth: give the client the Facebook dialog URL
router.get('/auth/url', (_req, res) => {
  const url = buildAuthUrl();
  return res.json({ url });
});

// OAuth: exchange the authorization code for a long-lived token
router.post('/auth/token', authenticate, async (req, res) => {
  const { code } = req.body || {};
  if (!code) {
    return res.status(400).json({ error: 'code is required' });
  }

  try {
    const result = await exchangeCodeForToken(code);
    storeToken(req.user.userId, result);
    return res.json({
      accessToken: result.accessToken,
      expiresIn: result.expiresIn,
      grantedScopes: result.grantedScopes,
    });
  } catch (err) {
    console.error('Meta token exchange failed:', err.message);
    const status = err.status || 500;
    return res.status(status).json({ error: err.message });
  }
});

// Ad accounts
router.get('/adaccounts', authenticate, async (req, res) => {
  try {
    const data = await graphGet('me/adaccounts', req.user.userId, {
      fields:
        'id,name,account_id,account_status,currency,timezone_name,business,amount_spent,balance',
      limit: 25,
    });
    return res.json(data);
  } catch (err) {
    const status = err.status || 500;
    return res.status(status).json({ error: err.message, graphError: err.graphError });
  }
});

// Campaigns
router.get('/:accountId/campaigns', authenticate, async (req, res) => {
  try {
    const data = await graphGet(
      `${req.params.accountId}/campaigns`,
      req.user.userId,
      {
        fields:
          'id,name,status,effective_status,daily_budget,lifetime_budget,start_time,stop_time,created_time,updated_time,objective,buying_type',
        limit: 25,
      }
    );
    return res.json(data);
  } catch (err) {
    const status = err.status || 500;
    return res.status(status).json({ error: err.message, graphError: err.graphError });
  }
});

router.post('/:accountId/campaigns', authenticate, async (req, res) => {
  try {
    const data = await graphPost(
      `${req.params.accountId}/campaigns`,
      req.user.userId,
      req.body
    );
    return res.status(201).json(data);
  } catch (err) {
    const status = err.status || 500;
    return res.status(status).json({ error: err.message, graphError: err.graphError });
  }
});

// Ad sets
router.get('/:accountId/adsets', authenticate, async (req, res) => {
  try {
    const data = await graphGet(
      `${req.params.accountId}/adsets`,
      req.user.userId,
      {
        fields:
          'id,name,campaign_id,status,effective_status,daily_budget,lifetime_budget,start_time,end_time,billing_event,optimization_goal,bid_strategy,targeting,created_time,updated_time',
        limit: 25,
      }
    );
    return res.json(data);
  } catch (err) {
    const status = err.status || 500;
    return res.status(status).json({ error: err.message, graphError: err.graphError });
  }
});

router.post('/:accountId/adsets', authenticate, async (req, res) => {
  try {
    const data = await graphPost(`${req.params.accountId}/adsets`, req.user.userId, req.body);
    return res.status(201).json(data);
  } catch (err) {
    const status = err.status || 500;
    return res.status(status).json({ error: err.message, graphError: err.graphError });
  }
});

// Ads
router.get('/:accountId/ads', authenticate, async (req, res) => {
  try {
    const data = await graphGet(`${req.params.accountId}/ads`, req.user.userId, {
      fields:
        'id,name,campaign_id,adset_id,status,effective_status,creative,created_time,updated_time',
      limit: 25,
    });
    return res.json(data);
  } catch (err) {
    const status = err.status || 500;
    return res.status(status).json({ error: err.message, graphError: err.graphError });
  }
});

router.post('/:accountId/ads', authenticate, async (req, res) => {
  try {
    const data = await graphPost(`${req.params.accountId}/ads`, req.user.userId, req.body);
    return res.status(201).json(data);
  } catch (err) {
    const status = err.status || 500;
    return res.status(status).json({ error: err.message, graphError: err.graphError });
  }
});

// Insights
router.get('/:accountId/insights', authenticate, async (req, res) => {
  const { since, until, time_range, level = 'campaign', limit = 100 } = req.query;
  try {
    const data = await graphGet(`${req.params.accountId}/insights`, req.user.userId, {
      fields:
        'spend,impressions,clicks,ctr,cpc,cpm,actions,action_values,conversion_values,roas,date_start,date_stop,campaign_name,campaign_id,adset_name,adset_id,ad_name,ad_id',
      time_range: time_range || (since && until ? JSON.stringify({ since, until }) : undefined),
      level,
      limit,
    });
    return res.json(data);
  } catch (err) {
    const status = err.status || 500;
    return res.status(status).json({ error: err.message, graphError: err.graphError });
  }
});

module.exports = router;
