import { WebSocketServer } from 'ws';
import jwt from 'jsonwebtoken';
import { query } from '../database/pool.js';

const familySockets = new Map();

export function initWebSocketHub(httpServer) {
  const wss = new WebSocketServer({ server: httpServer, path: '/ws' });

  wss.on('connection', async (ws, req) => {
    try {
      const url = new URL(req.url, `http://${req.headers.host}`);
      const token = url.searchParams.get('token');
      if (!token) {
        ws.close(4001, 'Missing token');
        return;
      }

      const payload = jwt.verify(token, process.env.JWT_SECRET);
      const { rows } = await query(
        `SELECT family_id FROM family_members WHERE user_id = $1 AND is_active = TRUE LIMIT 1`,
        [payload.userId]
      );

      if (rows.length === 0) {
        ws.close(4003, 'No active family');
        return;
      }

      const familyId = rows[0].family_id;
      if (!familySockets.has(familyId)) {
        familySockets.set(familyId, new Set());
      }
      familySockets.get(familyId).add(ws);

      ws.send(JSON.stringify({ type: 'CONNECTED', familyId }));

      ws.on('close', () => {
        familySockets.get(familyId)?.delete(ws);
      });
    } catch {
      ws.close(4001, 'Unauthorized');
    }
  });

  console.log('[WS] WebSocket hub initialized at /ws');
}

export function broadcastToFamily(familyId, eventType, payload) {
  const clients = familySockets.get(familyId);
  if (!clients || clients.size === 0) return;

  const message = JSON.stringify({
    type: eventType,
    payload,
    timestamp: new Date().toISOString()
  });

  for (const ws of clients) {
    if (ws.readyState === 1) {
      ws.send(message);
    }
  }
}
