import { query } from '../database/pool.js';
import { evaluateGeofences } from '../services/geofenceService.js';
import { broadcastToFamily } from '../services/wsHub.js';
import { notifyFamilyParents } from '../services/pushService.js';

export async function postLocation(req, res) {
  const { latitude, longitude, accuracyMeters, gpsEnabled, internetConnected } = req.validated;
  try {
    const { rows } = await query(
      `INSERT INTO location_updates (family_id, child_user_id, latitude, longitude, accuracy_meters, gps_enabled, internet_connected)
       VALUES ($1, $2, $3, $4, $5, $6, $7)
       RETURNING id, latitude, longitude, accuracy_meters, gps_enabled, internet_connected, recorded_at`,
      [req.familyId, req.user.userId, latitude, longitude, accuracyMeters, gpsEnabled, internetConnected]
    );

    const saved = rows[0];
    broadcastToFamily(req.familyId, 'LOCATION_UPDATE', saved);

    const geofenceEvents = await evaluateGeofences(req.familyId, req.user.userId, latitude, longitude);
    for (const ev of geofenceEvents) {
      await query(
        `INSERT INTO safety_events (family_id, child_user_id, event_type, title, description, latitude, longitude)
         VALUES ($1, $2, $3, $4, $5, $6, $7)`,
        [req.familyId, req.user.userId, ev.eventType, ev.title, ev.description, latitude, longitude]
      );
      broadcastToFamily(req.familyId, 'SAFETY_EVENT', ev);
      await notifyFamilyParents(req.familyId, ev.title, ev.description, { eventType: ev.eventType });
    }

    return res.status(201).json({ location: saved, geofenceEvents });
  } catch (err) {
    console.error('[TELEMETRY] postLocation error:', err);
    return res.status(500).json({ error: 'Ошибка сохранения геолокации.' });
  }
}

export async function getLatestLocation(req, res) {
  try {
    const { rows } = await query(
      `SELECT id, child_user_id, latitude, longitude, accuracy_meters, gps_enabled, internet_connected, recorded_at
       FROM location_updates
       WHERE family_id = $1
       ORDER BY recorded_at DESC
       LIMIT 1`,
      [req.familyId]
    );

    if (rows.length === 0) {
      return res.json({ location: null, isStale: true });
    }

    const loc = rows[0];
    const ageMinutes = (Date.now() - new Date(loc.recorded_at).getTime()) / 60000;
    return res.json({
      location: loc,
      isStale: ageMinutes > 10 || !loc.gps_enabled
    });
  } catch (err) {
    console.error('[TELEMETRY] getLatestLocation error:', err);
    return res.status(500).json({ error: 'Ошибка получения геолокации.' });
  }
}

export async function postAppUsage(req, res) {
  const { usageDate, apps } = req.validated;
  try {
    for (const app of apps) {
      await query(
        `INSERT INTO app_usage_logs (family_id, child_user_id, package_name, app_name, usage_date, duration_minutes)
         VALUES ($1, $2, $3, $4, $5, $6)
         ON CONFLICT (child_user_id, package_name, usage_date)
         DO UPDATE SET duration_minutes = EXCLUDED.duration_minutes, app_name = EXCLUDED.app_name, synced_at = NOW()`,
        [req.familyId, req.user.userId, app.packageName, app.appName, usageDate, app.durationMinutes]
      );
    }

    await query(
      `INSERT INTO safety_events (family_id, child_user_id, event_type, title, description)
       VALUES ($1, $2, 'NEW_STATS', 'Обновлена статистика приложений', $3)`,
      [req.familyId, req.user.userId, `Синхронизировано приложений: ${apps.length}`]
    );

    broadcastToFamily(req.familyId, 'USAGE_UPDATED', { usageDate, count: apps.length });
    return res.status(201).json({ synced: apps.length });
  } catch (err) {
    console.error('[TELEMETRY] postAppUsage error:', err);
    return res.status(500).json({ error: 'Ошибка сохранения статистики приложений.' });
  }
}

export async function getAppUsage(req, res) {
  try {
    const { rows: dailyApps } = await query(
      `SELECT package_name, app_name,
              SUM(CASE WHEN usage_date = CURRENT_DATE THEN duration_minutes ELSE 0 END)::INT AS minutes_today,
              SUM(duration_minutes)::INT AS minutes_week
       FROM app_usage_logs
       WHERE family_id = $1 AND usage_date >= CURRENT_DATE - INTERVAL '6 days'
       GROUP BY package_name, app_name
       ORDER BY minutes_today DESC, minutes_week DESC`,
      [req.familyId]
    );

    const { rows: dailyTotals } = await query(
      `SELECT usage_date::TEXT AS date, SUM(duration_minutes)::INT AS total_minutes
       FROM app_usage_logs
       WHERE family_id = $1 AND usage_date >= CURRENT_DATE - INTERVAL '6 days'
       GROUP BY usage_date
       ORDER BY usage_date ASC`,
      [req.familyId]
    );

    return res.json({ apps: dailyApps, dailyTotals });
  } catch (err) {
    console.error('[TELEMETRY] getAppUsage error:', err);
    return res.status(500).json({ error: 'Ошибка загрузки статистики.' });
  }
}

export async function postPermissions(req, res) {
  const { locationGranted, backgroundLocationGranted, notificationsGranted, usageAccessGranted, internetConnected } =
    req.validated;
  try {
    await query(
      `INSERT INTO permission_statuses (
         child_user_id, family_id, location_granted, background_location_granted,
         notifications_granted, usage_access_granted, internet_connected, updated_at
       )
       VALUES ($1, $2, $3, $4, $5, $6, $7, NOW())
       ON CONFLICT (child_user_id)
       DO UPDATE SET
         location_granted = EXCLUDED.location_granted,
         background_location_granted = EXCLUDED.background_location_granted,
         notifications_granted = EXCLUDED.notifications_granted,
         usage_access_granted = EXCLUDED.usage_access_granted,
         internet_connected = EXCLUDED.internet_connected,
         updated_at = NOW()`,
      [
        req.user.userId,
        req.familyId,
        locationGranted,
        backgroundLocationGranted,
        notificationsGranted,
        usageAccessGranted,
        internetConnected
      ]
    );

    if (!locationGranted || !usageAccessGranted) {
      const msg = 'Ребёнок отключил одно из разрешений на устройстве SAPER.';
      await query(
        `INSERT INTO safety_events (family_id, child_user_id, event_type, title, description)
         VALUES ($1, $2, 'PERMISSION_REVOKED', 'Изменение разрешений', $3)`,
        [req.familyId, req.user.userId, msg]
      );
      await notifyFamilyParents(req.familyId, 'Изменение разрешений', msg);
    }

    broadcastToFamily(req.familyId, 'PERMISSIONS_UPDATED', req.validated);
    return res.json({ ok: true });
  } catch (err) {
    console.error('[TELEMETRY] postPermissions error:', err);
    return res.status(500).json({ error: 'Ошибка обновления разрешений.' });
  }
}

export async function postSosOrMedia(req, res) {
  const { eventType, title, description, latitude, longitude, mediaUrl } = req.validated;
  try {
    const { rows } = await query(
      `INSERT INTO safety_events (family_id, child_user_id, event_type, title, description, latitude, longitude, media_url)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
       RETURNING *`,
      [req.familyId, req.user.userId, eventType, title, description, latitude ?? null, longitude ?? null, mediaUrl ?? null]
    );

    const event = rows[0];
    broadcastToFamily(req.familyId, 'SAFETY_EVENT', event);
    await notifyFamilyParents(req.familyId, title, description, { eventType });

    return res.status(201).json({ event });
  } catch (err) {
    console.error('[TELEMETRY] postSosOrMedia error:', err);
    return res.status(500).json({ error: 'Ошибка отправки события.' });
  }
}

export async function getEvents(req, res) {
  try {
    const { rows } = await query(
      `SELECT id, event_type, title, description, latitude, longitude, media_url, created_at
       FROM safety_events
       WHERE family_id = $1
       ORDER BY created_at DESC
       LIMIT 50`,
      [req.familyId]
    );
    return res.json({ events: rows });
  } catch (err) {
    console.error('[TELEMETRY] getEvents error:', err);
    return res.status(500).json({ error: 'Ошибка загрузки событий.' });
  }
}

export async function createSafeZone(req, res) {
  const { name, zoneType, latitude, longitude, radiusMeters } = req.validated;
  try {
    const { rows } = await query(
      `INSERT INTO safe_zones (family_id, name, zone_type, latitude, longitude, radius_meters)
       VALUES ($1, $2, $3, $4, $5, $6)
       RETURNING *`,
      [req.familyId, name, zoneType, latitude, longitude, radiusMeters]
    );
    return res.status(201).json({ zone: rows[0] });
  } catch (err) {
    console.error('[TELEMETRY] createSafeZone error:', err);
    return res.status(500).json({ error: 'Ошибка создания безопасной зоны.' });
  }
}

export async function getSafeZones(req, res) {
  try {
    const { rows } = await query(
      `SELECT id, name, zone_type, latitude, longitude, radius_meters, created_at
       FROM safe_zones
       WHERE family_id = $1
       ORDER BY created_at ASC`,
      [req.familyId]
    );
    return res.json({ zones: rows });
  } catch (err) {
    console.error('[TELEMETRY] getSafeZones error:', err);
    return res.status(500).json({ error: 'Ошибка загрузки безопасных зон.' });
  }
}
