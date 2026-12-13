import crypto from 'crypto';
import { query } from '../database/pool.js';
import { broadcastToFamily } from '../services/wsHub.js';
import { notifyFamilyParents } from '../services/pushService.js';

export async function createFamily(req, res) {
  const { name } = req.validated;
  try {
    const { rows: familyRows } = await query(
      `INSERT INTO families (name, created_by)
       VALUES ($1, $2)
       RETURNING id, name, created_at`,
      [name, req.user.userId]
    );
    const family = familyRows[0];

    await query(
      `INSERT INTO family_members (family_id, user_id, role, device_name, is_active)
       VALUES ($1, $2, 'PARENT', 'Parent Android', TRUE)`,
      [family.id, req.user.userId]
    );

    return res.status(201).json({ family });
  } catch (err) {
    console.error('[FAMILY] createFamily error:', err);
    return res.status(500).json({ error: 'Ошибка создания семейной группы.' });
  }
}

export async function generatePairingCode(req, res) {
  try {
    const code = String(crypto.randomInt(100000, 999999));
    const expiresAt = new Date(Date.now() + 15 * 60 * 1000);

    const { rows } = await query(
      `INSERT INTO pairing_codes (family_id, code, created_by, expires_at)
       VALUES ($1, $2, $3, $4)
       RETURNING id, code, expires_at`,
      [req.familyId, code, req.user.userId, expiresAt]
    );

    return res.status(201).json(rows[0]);
  } catch (err) {
    console.error('[FAMILY] generatePairingCode error:', err);
    return res.status(500).json({ error: 'Ошибка генерации кода.' });
  }
}

export async function pairChildDevice(req, res) {
  const { code, deviceName } = req.validated;
  try {
    const { rows: codeRows } = await query(
      `SELECT id, family_id, expires_at, used_at
       FROM pairing_codes
       WHERE code = $1
       ORDER BY created_at DESC
       LIMIT 1`,
      [code]
    );

    if (codeRows.length === 0) {
      return res.status(404).json({ error: 'Семейный код не найден.' });
    }

    const record = codeRows[0];
    if (record.used_at) {
      return res.status(400).json({ error: 'Этот код уже использован.' });
    }
    if (new Date(record.expires_at) < new Date()) {
      return res.status(400).json({ error: 'Срок действия кода истёк. Запросите новый у родителя.' });
    }

    await query(
      `UPDATE pairing_codes
       SET used_at = NOW(), used_by = $1
       WHERE id = $2`,
      [req.user.userId, record.id]
    );

    await query(
      `INSERT INTO family_members (family_id, user_id, role, device_name, is_active, revoked_at)
       VALUES ($1, $2, 'CHILD', $3, TRUE, NULL)
       ON CONFLICT (family_id, user_id)
       DO UPDATE SET is_active = TRUE, device_name = EXCLUDED.device_name, revoked_at = NULL`,
      [record.family_id, req.user.userId, deviceName || 'SAPER Android']
    );

    broadcastToFamily(record.family_id, 'DEVICE_PAIRED', {
      childUserId: req.user.userId,
      deviceName: deviceName || 'SAPER Android'
    });

    await notifyFamilyParents(
      record.family_id,
      'Устройство SAPER подключено',
      'Ребёнок подтвердил подключение к семейной группе.'
    );

    return res.json({ paired: true, familyId: record.family_id });
  } catch (err) {
    console.error('[FAMILY] pairChildDevice error:', err);
    return res.status(500).json({ error: 'Ошибка привязки устройства.' });
  }
}

export async function listFamilyMembers(req, res) {
  try {
    const { rows } = await query(
      `SELECT fm.id, fm.user_id, u.full_name, u.email, fm.role, fm.device_name, fm.is_active, fm.joined_at, fm.revoked_at
       FROM family_members fm
       JOIN users u ON u.id = fm.user_id
       WHERE fm.family_id = $1
       ORDER BY fm.joined_at ASC`,
      [req.familyId]
    );
    return res.json({ members: rows });
  } catch (err) {
    console.error('[FAMILY] listFamilyMembers error:', err);
    return res.status(500).json({ error: 'Ошибка загрузки списка семьи.' });
  }
}

export async function revokeDeviceAccess(req, res) {
  const targetUserId = req.params.userId || req.user.userId;
  try {
    if (req.user.role === 'CHILD' && targetUserId !== req.user.userId) {
      return res.status(403).json({ error: 'Можно отключить только своё устройство.' });
    }

    await query(
      `UPDATE family_members
       SET is_active = FALSE, revoked_at = NOW()
       WHERE family_id = $1 AND user_id = $2`,
      [req.familyId, targetUserId]
    );

    broadcastToFamily(req.familyId, 'DEVICE_REVOKED', { userId: targetUserId });
    await notifyFamilyParents(
      req.familyId,
      'Устройство отключено',
      'Доступ устройства SAPER к семейной группе отозван.'
    );

    return res.json({ revoked: true, userId: targetUserId });
  } catch (err) {
    console.error('[FAMILY] revokeDeviceAccess error:', err);
    return res.status(500).json({ error: 'Ошибка отзыва доступа.' });
  }
}
