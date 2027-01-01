import express from 'express';
import { Telegraf } from 'telegraf';
import { env } from './config/env';
import { logger } from './config/logger';
import { checkSupabaseConnection } from './config/supabase';
import { registerStartCommand } from './commands/start';
import { registerAdminCommands } from './commands/admin';
import { registerAdminCallbacks } from './callbacks/adminCallbacks';
import { registerCustomerCallbacks } from './callbacks/customerCallbacks';
import { answerCustomerQuestion } from './services/gemini';
import { listProducts } from './services/productService';
import { startCampaignScheduler, stopCampaignScheduler } from './jobs/campaignScheduler';

const bot = new Telegraf(env.TELEGRAM_BOT_TOKEN);

// Global error guard so a single handler error never crashes the server
bot.catch((err, ctx) => {
  logger.error(`Unhandled Telegram error for update ${ctx.update.update_id}`, err);
});

registerStartCommand(bot);
registerAdminCommands(bot);
registerAdminCallbacks(bot);
registerCustomerCallbacks(bot);

// Natural language AI Q&A handler (English & Hindi)
bot.on('text', async (ctx) => {
  if (ctx.message.text.startsWith('/')) return;
  try {
    const { items } = await listProducts(true, 0, 10);
    const catalogSummary = items
      .map((p) => `- ${p.title} (₹${p.price_inr}): ${p.description}`)
      .join('\n');
    const isHindi = /[\u0900-\u097F]/.test(ctx.message.text);
    const reply = await answerCustomerQuestion(ctx.message.text, catalogSummary, isHindi ? 'hi' : 'en');
    await ctx.reply(reply);
  } catch (err) {
    logger.error('AI customer support reply failed', err);
    await ctx.reply('Sorry, I could not process that right now. Please try again in a moment.');
  }
});

const app = express();
app.use(express.json());

app.get('/', (_req, res) => {
  res.json({ service: 'telemarket-ai-bot', status: 'running' });
});

app.get('/health', async (_req, res) => {
  const dbOk = await checkSupabaseConnection();
  res.status(dbOk ? 200 : 503).json({
    status: dbOk ? 'ok' : 'degraded',
    database: dbOk ? 'connected' : 'unreachable',
    mode: env.USE_WEBHOOK && env.WEBHOOK_DOMAIN ? 'webhook' : 'polling',
    timestamp: new Date().toISOString(),
  });
});

async function bootstrap() {
  // Mount webhook route BEFORE app.listen so requests are accepted immediately
  const useWebhook = env.USE_WEBHOOK && Boolean(env.WEBHOOK_DOMAIN);
  if (useWebhook) {
    app.use(env.WEBHOOK_SECRET_PATH, bot.webhookCallback(env.WEBHOOK_SECRET_PATH));
  }

  // Bind HTTP port FIRST so Render detects an open port immediately
  const server = app.listen(env.PORT, '0.0.0.0', () => {
    logger.info(`TeleMarket HTTP server listening on port ${env.PORT} (${useWebhook ? 'webhook' : 'polling'} mode)`);
  });

  const dbOk = await checkSupabaseConnection();
  if (!dbOk) {
    logger.warn('Supabase health check failed on startup. Check SUPABASE_URL, schema.sql, and SUPABASE_SERVICE_ROLE_KEY.');
  }

  if (useWebhook) {
    const hookUrl = `${env.WEBHOOK_DOMAIN.replace(/\/$/, '')}${env.WEBHOOK_SECRET_PATH}`;
    try {
      await bot.telegram.setWebhook(hookUrl);
      logger.info(`Webhook registered at ${hookUrl}`);
    } catch (err) {
      logger.error('Failed to register Telegram webhook', err);
    }
  } else {
    // Do NOT await bot.launch() because Telegraf polling never resolves until stopped
    bot.launch()
      .then(() => logger.info('Bot polling stopped'))
      .catch((err) => logger.error('Bot polling error', err));
    logger.info('Bot started in long-polling mode');
  }

  startCampaignScheduler(bot);

  const shutdown = (signal: string) => {
    logger.info(`Received ${signal}. Shutting down gracefully...`);
    stopCampaignScheduler();
    bot.stop(signal);
    server.close(() => process.exit(0));
  };

  process.once('SIGINT', () => shutdown('SIGINT'));
  process.once('SIGTERM', () => shutdown('SIGTERM'));
}

bootstrap().catch((err) => {
  logger.error('Fatal startup error', err);
  process.exit(1);
});
