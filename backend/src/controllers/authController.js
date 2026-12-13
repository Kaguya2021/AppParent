import bcrypt from 'bcryptjs';
import jwt from 'jsonwebtoken';
import { query } from '../database/pool.js';

function signToken(user) {
  return jwt.sign(
    { userId: user.id, email: user.email, role: user.role },
    process.env.JWT_SECRET,
    { expiresIn: process.env.JWT_EXPIRES_IN || '30d' }
  );
}

export async function register(req, res) {
  const { email, password, fullName, role } = req.validated;
  try {
    const existing = await query('SELECT id FROM users WHERE email = $1', [email.toLowerCase()]);
    if (existing.rows.length > 0) {
      return res.status(409).json({ error: 'Пользователь с таким email уже существует.' });
    }

    const passwordHash = await bcrypt.hash(password, 12);
    const { rows } = await query(
      `INSERT INTO users (email, password_hash, full_name, role)
       VALUES ($1, $2, $3, $4)
       RETURNING id, email, full_name, role, created_at`,
      [email.toLowerCase(), passwordHash, fullName, role]
    );

    const user = rows[0];
    const token = signToken(user);
    return res.status(201).json({ token, user });
  } catch (err) {
    console.error('[AUTH] Register error:', err);
    return res.status(500).json({ error: 'Ошибка регистрации.' });
  }
}

export async function login(req, res) {
  const { email, password } = req.validated;
  try {
    const { rows } = await query(
      `SELECT id, email, password_hash, full_name, role
       FROM users
       WHERE email = $1`,
      [email.toLowerCase()]
    );

    if (rows.length === 0) {
      return res.status(401).json({ error: 'Неверный email или пароль.' });
    }

    const user = rows[0];
    const match = await bcrypt.compare(password, user.password_hash);
    if (!match) {
      return res.status(401).json({ error: 'Неверный email или пароль.' });
    }

    const token = signToken(user);
    return res.json({
      token,
      user: {
        id: user.id,
        email: user.email,
        full_name: user.full_name,
        role: user.role
      }
    });
  } catch (err) {
    console.error('[AUTH] Login error:', err);
    return res.status(500).json({ error: 'Ошибка входа.' });
  }
}

export async function updateFcmToken(req, res) {
  const { fcmToken } = req.validated;
  try {
    await query('UPDATE users SET fcm_token = $1 WHERE id = $2', [fcmToken, req.user.userId]);
    return res.json({ ok: true });
  } catch (err) {
    console.error('[AUTH] FCM update error:', err);
    return res.status(500).json({ error: 'Ошибка обновления push-токена.' });
  }
}
