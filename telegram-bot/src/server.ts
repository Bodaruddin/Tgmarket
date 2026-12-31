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

app.get('/health', async (_req, res) => {
  const dbOk = await checkSupabaseConnection();
  res.status(dbOk ? 200 : 503).json({
    status: dbOk ? 'ok' : 'degraded',
    database: dbOk ? 'connected' : 'unreachable',
    mode: env.USE_WEBHOOK ? 'webhook' : 'polling',
    timestamp: new Date().toISOString(),
  });
});

async function bootstrap() {
  const dbOk = await checkSupabaseConnection();
  if (!dbOk) {
    logger.warn('Supabase health check failed on startup. Check SUPABASE_URL and schema.sql.');
  }

  if (env.USE_WEBHOOK && env.WEBHOOK_DOMAIN) {
    const hookUrl = `${env.WEBHOOK_DOMAIN.replace(/\/$/, '')}${env.WEBHOOK_SECRET_PATH}`;
    app.use(env.WEBHOOK_SECRET_PATH, bot.webhookCallback(env.WEBHOOK_SECRET_PATH));
    await bot.telegram.setWebhook(hookUrl);
    logger.info(`Webhook registered at ${hookUrl}`);
  } else {
    await bot.launch();
    logger.info('Bot started in long-polling mode');
  }

  startCampaignScheduler(bot);

  const server = app.listen(env.PORT, () => {
    logger.info(`TeleMarket HTTP server listening on port ${env.PORT}`);
  });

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
