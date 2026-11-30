/**
 * Route index — mounts auth and meta routers under /api.
 */

const express = require('express');
const authRoutes = require('./auth');
const metaRoutes = require('./meta');

const router = express.Router();

router.use('/auth', authRoutes);
router.use('/meta', metaRoutes);

module.exports = router;
