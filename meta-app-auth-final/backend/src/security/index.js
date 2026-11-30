/**
 * Security module — JWT utilities, password hashing, and auth middleware.
 *
 * Provides signing/verification of JWT access tokens, bcrypt password hashing
 * for local accounts, and Express middleware to protect routes.
 */

const jwt = require('jsonwebtoken');
const bcrypt = require('bcryptjs');

const JWT_SECRET = process.env.JWT_SECRET || 'change-me-in-production';
const JWT_EXPIRES_IN = process.env.JWT_EXPIRES_IN || '7d';
const SALT_ROUNDS = Number(process.env.BCRYPT_SALT_ROUNDS || 10);

/**
 * Sign a JWT access token for a user.
 * @param {Object} payload - user claims (e.g. { userId, email })
 * @returns {string} signed JWT
 */
function signToken(payload) {
  return jwt.sign(payload, JWT_SECRET, { expiresIn: JWT_EXPIRES_IN });
}

/**
 * Verify a JWT access token.
 * @param {string} token - JWT string
 * @returns {Object|null} decoded payload or null if invalid/expired
 */
function verifyToken(token) {
  try {
    return jwt.verify(token, JWT_SECRET);
  } catch (err) {
    return null;
  }
}

/**
 * Hash a plaintext password.
 * @param {string} password
 * @returns {Promise<string>} bcrypt hash
 */
async function hashPassword(password) {
  return bcrypt.hash(password, SALT_ROUNDS);
}

/**
 * Compare a plaintext password against a bcrypt hash.
 * @param {string} password
 * @param {string} hash
 * @returns {Promise<boolean>}
 */
async function comparePassword(password, hash) {
  return bcrypt.compare(password, hash);
}

/**
 * Express middleware: require a valid Bearer JWT.
 * Sets req.user to the decoded payload on success.
 * Returns 401 if missing or invalid.
 */
function authenticate(req, res, next) {
  const authHeader = req.headers.authorization;
  if (!authHeader || !authHeader.startsWith('Bearer ')) {
    return res.status(401).json({ error: 'Missing or invalid Authorization header' });
  }

  const token = authHeader.slice(7);
  const payload = verifyToken(token);
  if (!payload) {
    return res.status(401).json({ error: 'Token expired or invalid' });
  }

  req.user = payload;
  next();
}

module.exports = {
  JWT_SECRET,
  JWT_EXPIRES_IN,
  SALT_ROUNDS,
  signToken,
  verifyToken,
  hashPassword,
  comparePassword,
  authenticate,
};
