import dotenv from 'dotenv';
import { z } from 'zod';

dotenv.config();

const EnvSchema = z.object({
  TELEGRAM_BOT_TOKEN: z.string().min(10, 'TELEGRAM_BOT_TOKEN is required'),
  BOT_USERNAME: z.string().optional().default(''),
  ADMIN_TELEGRAM_IDS: z.string().min(1, 'At least one admin numeric Telegram ID is required'),
  WEBHOOK_DOMAIN: z.string().optional().default(''),
  WEBHOOK_SECRET_PATH: z.string().optional().default('/telegram-webhook'),
  USE_WEBHOOK: z.string().optional().default('false'),
  SUPABASE_URL: z.string().url('SUPABASE_URL must be a valid URL'),
  SUPABASE_SERVICE_ROLE_KEY: z.string().min(20, 'SUPABASE_SERVICE_ROLE_KEY is required'),
  SUPABASE_STORAGE_BUCKET: z.string().optional().default('product-images'),
  GEMINI_API_KEY: z.string().min(10, 'GEMINI_API_KEY is required'),
  GEMINI_MODEL: z.string().min(3, 'GEMINI_MODEL must be configured via environment'),
  PORT: z.coerce.number().int().positive().default(3000),
  NODE_ENV: z.enum(['development', 'production', 'test']).default('development'),
  RATE_LIMIT_MS: z.coerce.number().int().min(100).default(1100),
  MAX_SEND_RETRIES: z.coerce.number().int().min(1).max(5).default(3),
  CAMPAIGN_CRON_INTERVAL_MS: z.coerce.number().int().min(10000).default(60000),
});

const parsed = EnvSchema.safeParse(process.env);
if (!parsed.success) {
  console.error('Invalid environment configuration:', parsed.error.flatten().fieldErrors);
  process.exit(1);
}

const adminIds = parsed.data.ADMIN_TELEGRAM_IDS
  .split(',')
  .map((id) => Number(id.trim()))
  .filter((id) => Number.isSafeInteger(id) && id > 0);

if (adminIds.length === 0) {
  console.error('ADMIN_TELEGRAM_IDS must contain valid numeric Telegram IDs.');
  process.exit(1);
}

export const env = {
  ...parsed.data,
  USE_WEBHOOK: parsed.data.USE_WEBHOOK.toLowerCase() === 'true',
  ADMIN_IDS: adminIds,
};
