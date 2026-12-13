import admin from 'firebase-admin';
import { query } from '../database/pool.js';

let fcmEnabled = false;

export function initPushService() {
  const raw = process.env.FIREBASE_SERVICE_ACCOUNT_JSON;
  if (!raw) {
    console.warn('[FCM] FIREBASE_SERVICE_ACCOUNT_JSON not set. Push notifications are disabled.');
    return;
  }

  try {
    const serviceAccount = JSON.parse(raw);
    if (!admin.apps.length) {
      admin.initializeApp({
        credential: admin.credential.cert(serviceAccount)
      });
    }
    fcmEnabled = true;
    console.log('[FCM] Firebase Cloud Messaging initialized.');
  } catch (err) {
    console.error('[FCM] Failed to initialize Firebase Admin:', err.message);
  }
}

export async function notifyFamilyParents(familyId, title, body, data = {}) {
  if (!fcmEnabled) return;

  try {
    const { rows } = await query(
      `SELECT u.fcm_token
       FROM family_members fm
       JOIN users u ON u.id = fm.user_id
       WHERE fm.family_id = $1
         AND fm.role = 'PARENT'
         AND fm.is_active = TRUE
         AND u.fcm_token IS NOT NULL`,
      [familyId]
    );

    const tokens = rows.map((r) => r.fcm_token).filter(Boolean);
    if (tokens.length === 0) return;

    await admin.messaging().sendEachForMulticast({
      tokens,
      notification: { title, body },
      data: Object.fromEntries(
        Object.entries(data).map(([k, v]) => [k, String(v)])
      ),
      android: {
        priority: 'high'
      }
    });
  } catch (err) {
    console.error('[FCM] Push delivery failed:', err.message);
  }
}
