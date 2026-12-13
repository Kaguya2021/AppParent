import { Router } from 'express';
import { z } from 'zod';
import { authenticateJwt, requireActiveFamilyMember, requireRole } from '../middleware/auth.js';
import { validateBody } from '../middleware/validate.js';
import { login, register, updateFcmToken } from '../controllers/authController.js';
import {
  createFamily,
  generatePairingCode,
  listFamilyMembers,
  pairChildDevice,
  revokeDeviceAccess
} from '../controllers/familyController.js';
import {
  createSafeZone,
  getAppUsage,
  getEvents,
  getLatestLocation,
  getSafeZones,
  postAppUsage,
  postLocation,
  postPermissions,
  postSosOrMedia
} from '../controllers/telemetryController.js';

const router = Router();

const registerSchema = z.object({
  email: z.string().email(),
  password: z.string().min(8).max(128),
  fullName: z.string().min(2).max(80),
  role: z.enum(['PARENT', 'CHILD'])
});

const loginSchema = z.object({
  email: z.string().email(),
  password: z.string().min(1)
});

const fcmSchema = z.object({
  fcmToken: z.string().min(10)
});

const createFamilySchema = z.object({
  name: z.string().min(2).max(80)
});

const pairSchema = z.object({
  code: z.string().regex(/^\d{6}$/),
  deviceName: z.string().min(2).max(80).optional()
});

const locationSchema = z.object({
  latitude: z.number().min(-90).max(90),
  longitude: z.number().min(-180).max(180),
  accuracyMeters: z.number().min(0).max(10000),
  gpsEnabled: z.boolean(),
  internetConnected: z.boolean()
});

const appUsageSchema = z.object({
  usageDate: z.string().regex(/^\d{4}-\d{2}-\d{2}$/),
  apps: z.array(
    z.object({
      packageName: z.string().min(2).max(200),
      appName: z.string().min(1).max(120),
      durationMinutes: z.number().int().min(0).max(1440)
    })
  ).max(200)
});

const permissionsSchema = z.object({
  locationGranted: z.boolean(),
  backgroundLocationGranted: z.boolean(),
  notificationsGranted: z.boolean(),
  usageAccessGranted: z.boolean(),
  internetConnected: z.boolean()
});

const eventSchema = z.object({
  eventType: z.enum(['SOS', 'VOLUNTARY_MEDIA']),
  title: z.string().min(2).max(120),
  description: z.string().min(2).max(500),
  latitude: z.number().min(-90).max(90).optional(),
  longitude: z.number().min(-180).max(180).optional(),
  mediaUrl: z.string().url().optional()
});

const safeZoneSchema = z.object({
  name: z.string().min(2).max(80),
  zoneType: z.enum(['HOME', 'SCHOOL', 'CUSTOM']),
  latitude: z.number().min(-90).max(90),
  longitude: z.number().min(-180).max(180),
  radiusMeters: z.number().int().min(50).max(5000)
});

// Auth
router.post('/auth/register', validateBody(registerSchema), register);
router.post('/auth/login', validateBody(loginSchema), login);
router.post('/auth/fcm', authenticateJwt, validateBody(fcmSchema), updateFcmToken);

// Family & Pairing
router.post('/family', authenticateJwt, requireRole('PARENT'), validateBody(createFamilySchema), createFamily);
router.post('/family/pairing-code', authenticateJwt, requireRole('PARENT'), requireActiveFamilyMember, generatePairingCode);
router.post('/family/pair', authenticateJwt, requireRole('CHILD'), validateBody(pairSchema), pairChildDevice);
router.get('/family/members', authenticateJwt, requireActiveFamilyMember, listFamilyMembers);
router.post('/family/revoke/:userId?', authenticateJwt, requireActiveFamilyMember, revokeDeviceAccess);

// Telemetry (Child -> Server)
router.post('/telemetry/location', authenticateJwt, requireRole('CHILD'), requireActiveFamilyMember, validateBody(locationSchema), postLocation);
router.post('/telemetry/usage', authenticateJwt, requireRole('CHILD'), requireActiveFamilyMember, validateBody(appUsageSchema), postAppUsage);
router.post('/telemetry/permissions', authenticateJwt, requireRole('CHILD'), requireActiveFamilyMember, validateBody(permissionsSchema), postPermissions);
router.post('/telemetry/event', authenticateJwt, requireRole('CHILD'), requireActiveFamilyMember, validateBody(eventSchema), postSosOrMedia);

// Parent Queries
router.get('/parent/location', authenticateJwt, requireRole('PARENT'), requireActiveFamilyMember, getLatestLocation);
router.get('/parent/usage', authenticateJwt, requireRole('PARENT'), requireActiveFamilyMember, getAppUsage);
router.get('/parent/events', authenticateJwt, requireRole('PARENT'), requireActiveFamilyMember, getEvents);
router.get('/parent/zones', authenticateJwt, requireActiveFamilyMember, getSafeZones);
router.post('/parent/zones', authenticateJwt, requireRole('PARENT'), requireActiveFamilyMember, validateBody(safeZoneSchema), createSafeZone);

export default router;
