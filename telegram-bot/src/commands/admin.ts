import { Telegraf } from 'telegraf';
import { adminMainMenu } from '../bot/keyboards';
import { requireAdmin } from '../middleware/adminAuth';
import { supabase } from '../config/supabase';

export function registerAdminCommands(bot: Telegraf) {
  bot.command('admin', requireAdmin, async (ctx) => {
    await ctx.reply('TeleMarket Admin Panel — Choose a module:', adminMainMenu());
  });

  bot.command('stats', requireAdmin, async (ctx) => {
    const [customers, optedIn, products, campaigns, clicks, sales] = await Promise.all([
      supabase.from('leads').select('*', { count: 'exact', head: true }),
      supabase.from('subscriptions').select('*', { count: 'exact', head: true }).eq('status', 'subscribed'),
      supabase.from('products').select('*', { count: 'exact', head: true }),
      supabase.from('campaigns').select('*', { count: 'exact', head: true }).eq('status', 'active'),
      supabase.from('clicks').select('*', { count: 'exact', head: true }),
      supabase.from('sales').select('*', { count: 'exact', head: true }),
    ]);

    await ctx.reply(
      [
        'TeleMarket Live Dashboard',
        `• Total Customers: ${customers.count ?? 0}`,
        `• Opted-in Customers: ${optedIn.count ?? 0}`,
        `• Total Products: ${products.count ?? 0}`,
        `• Active Campaigns: ${campaigns.count ?? 0}`,
        `• Total Clicks: ${clicks.count ?? 0}`,
        `• Total Sales: ${sales.count ?? 0}`,
      ].join('\n'),
      adminMainMenu()
    );
  });
}
