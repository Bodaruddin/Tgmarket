import { Telegraf } from 'telegraf';
import { customerMainMenu, consentKeyboard } from '../bot/keyboards';
import { upsertLeadFromTelegram } from '../services/customerService';

export function registerStartCommand(bot: Telegraf) {
  bot.start(async (ctx) => {
    const startPayload = ctx.payload || 'bot_start';
    if (ctx.from) {
      await upsertLeadFromTelegram(ctx.from, startPayload);
    }
    await ctx.reply(
      'Welcome! Discover useful digital products and exclusive offers.',
      customerMainMenu()
    );
  });

  bot.command('unsubscribe', async (ctx) => {
    await ctx.reply(
      'Manage your promotional message preferences below:',
      consentKeyboard()
    );
  });
}
