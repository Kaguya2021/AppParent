import { query } from '../database/pool.js';

function haversineMeters(lat1, lon1, lat2, lon2) {
  const R = 6371000;
  const toRad = (deg) => (deg * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2;
  return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

export async function evaluateGeofences(familyId, childUserId, latitude, longitude) {
  const { rows: zones } = await query(
    `SELECT id, name, zone_type, latitude, longitude, radius_meters
     FROM safe_zones
     WHERE family_id = $1`,
    [familyId]
  );

  if (zones.length === 0) return [];

  const { rows: prevRows } = await query(
    `SELECT latitude, longitude
     FROM location_updates
     WHERE family_id = $1 AND child_user_id = $2
     ORDER BY recorded_at DESC
     OFFSET 1 LIMIT 1`,
    [familyId, childUserId]
  );

  const prev = prevRows[0] || null;
  const triggered = [];

  for (const zone of zones) {
    const insideNow =
      haversineMeters(latitude, longitude, zone.latitude, zone.longitude) <= zone.radius_meters;
    const insidePrev = prev
      ? haversineMeters(prev.latitude, prev.longitude, zone.latitude, zone.longitude) <=
        zone.radius_meters
      : false;

    if (insideNow && !insidePrev) {
      const eventType =
        zone.zone_type === 'SCHOOL'
          ? 'ARRIVED_SCHOOL'
          : zone.zone_type === 'HOME'
            ? 'ARRIVED_HOME'
            : 'ARRIVED_HOME';
      triggered.push({
        eventType,
        title: `Прибытие: ${zone.name}`,
        description: `Ребёнок вошёл в безопасную зону «${zone.name}».`
      });
    } else if (!insideNow && insidePrev && zone.zone_type === 'SCHOOL') {
      triggered.push({
        eventType: 'LEFT_SCHOOL',
        title: `Выход: ${zone.name}`,
        description: `Ребёнок покинул безопасную зону «${zone.name}».`
      });
    }
  }

  return triggered;
}
