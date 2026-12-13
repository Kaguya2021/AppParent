import 'dotenv/config';
import http from 'http';
import express from 'express';
import helmet from 'helmet';
import cors from 'cors';
import rateLimit from 'express-rate-limit';
import apiRouter from './routes/api.js';
import { initWebSocketHub } from './services/wsHub.js';
import { initPushService } from './services/pushService.js';

const app = express();
const port = Number(process.env.PORT || 10000);

app.set('trust proxy', 1);
app.use(helmet());
app.use(
  cors({
    origin: process.env.CORS_ORIGIN === '*' ? '*' : process.env.CORS_ORIGIN?.split(',') || '*'
  })
);
app.use(express.json({ limit: '1mb' }));

const apiLimiter = rateLimit({
  windowMs: 60 * 1000,
  max: 120,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: 'Слишком много запросов. Повторите через минуту.' }
});

app.use('/api/v1', apiLimiter, apiRouter);

app.get('/health', (_req, res) => {
  res.json({ status: 'ok', service: 'parent-guard-backend', timestamp: new Date().toISOString() });
});

const server = http.createServer(app);
initWebSocketHub(server);
initPushService();

server.listen(port, () => {
  console.log(`[SERVER] PARENT GUARD API listening on port ${port}`);
});
