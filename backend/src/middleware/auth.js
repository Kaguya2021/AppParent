import jwt from 'jsonwebtoken';
import { query } from '../database/pool.js';

export function authenticateJwt(req, res, next) {
  const header = req.headers.authorization || '';
  const token = header.startsWith('Bearer ') ? header.slice(7) : null;
  if (!token) {
    return res.status(401).json({ error: 'Требуется авторизация (Bearer token).' });
  }

  try {
    const payload = jwt.verify(token, process.env.JWT_SECRET);
    req.user = payload;
    return next();
  } catch {
    return res.status(401).json({ error: 'Недействительный или истёкший токен.' });
  }
}

export function requireRole(...roles) {
  return (req, res, next) => {
    if (!req.user || !roles.includes(req.user.role)) {
      return res.status(403).json({ error: 'Недостаточно прав для этого действия.' });
    }
    return next();
  };
}

export async function requireActiveFamilyMember(req, res, next) {
  try {
    const { rows } = await query(
      `SELECT family_id, role
       FROM family_members
       WHERE user_id = $1 AND is_active = TRUE
       ORDER BY joined_at DESC
       LIMIT 1`,
      [req.user.userId]
    );

    if (rows.length === 0) {
      return res.status(403).json({
        error: 'Устройство не привязано к активной семейной группе или доступ отозван.'
      });
    }

    req.familyId = rows[0].family_id;
    return next();
  } catch (err) {
    console.error('[AUTH] Family membership check failed:', err);
    return res.status(500).json({ error: 'Ошибка проверки семейной группы.' });
  }
}
