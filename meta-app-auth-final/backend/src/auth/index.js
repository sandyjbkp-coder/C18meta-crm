/**
 * Auth module — local user registration/login and JWT issuance.
 *
 * In-memory user store for MVP. Replace with a database in production.
 * Endpoints exposed via routes/auth.js:
 *   POST /api/auth/register
 *   POST /api/auth/login
 *   POST /api/auth/logout
 *   GET  /api/auth/me
 */

const { signToken, verifyToken, hashPassword, comparePassword, authenticate } = require('../security');

const users = new Map(); // email -> { id, email, passwordHash, role, createdAt }

/**
 * Register a new local user.
 */
async function register(req, res) {
  const { email, password, role = 'user' } = req.body || {};

  if (!email || !password) {
    return res.status(400).json({ error: 'email and password are required' });
  }
  if (password.length < 8) {
    return res.status(400).json({ error: 'password must be at least 8 characters' });
  }
  if (users.has(email.toLowerCase())) {
    return res.status(409).json({ error: 'user already exists' });
  }

  const passwordHash = await hashPassword(password);
  const user = {
    id: `user_${Date.now()}`,
    email: email.toLowerCase(),
    passwordHash,
    role,
    createdAt: new Date().toISOString(),
  };
  users.set(user.email, user);

  const token = signToken({ userId: user.id, email: user.email, role: user.role });
  return res.status(201).json({
    user: { id: user.id, email: user.email, role: user.role },
    token,
  });
}

/**
 * Login with email + password, return JWT.
 */
async function login(req, res) {
  const { email, password } = req.body || {};

  if (!email || !password) {
    return res.status(400).json({ error: 'email and password are required' });
  }

  const user = users.get(email.toLowerCase());
  if (!user) {
    return res.status(401).json({ error: 'invalid credentials' });
  }

  const valid = await comparePassword(password, user.passwordHash);
  if (!valid) {
    return res.status(401).json({ error: 'invalid credentials' });
  }

  const token = signToken({ userId: user.id, email: user.email, role: user.role });
  return res.json({
    user: { id: user.id, email: user.email, role: user.role },
    token,
  });
}

/**
 * Logout — stateless JWT, so just confirm success. Client discards token.
 */
function logout(req, res) {
  return res.json({ ok: true, message: 'logged out' });
}

/**
 * Return the authenticated user's profile.
 */
function me(req, res) {
  const user = users.get(req.user.email);
  if (!user) {
    return res.status(404).json({ error: 'user not found' });
  }
  return res.json({
    id: user.id,
    email: user.email,
    role: user.role,
    createdAt: user.createdAt,
  });
}

module.exports = {
  register,
  login,
  logout,
  me,
  authenticate,
  users,
};
