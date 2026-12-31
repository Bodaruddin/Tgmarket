import { Telegraf, Markup } from 'telegraf';
import { adminMainMenu, backToAdminMenu } from '../bot/keyboards';
import { requireAdmin } from '../middleware/adminAuth';
import { supabase } from '../config/supabase';
import { listProducts } from '../services/productService';
import { listAuthorizedSources } from '../services/discoveryService';

export function registerAdminCallbacks(bot: Telegraf) {
  bot.action('adm_home', requireAdmin, async (ctx) => {
    await ctx.answerCbQuery();
    await ctx.editMessageText('TeleMarket Admin Panel — Choose a module:', adminMainMenu());
  });

  bot.action('adm_dashboard', requireAdmin, async (ctx) => {
    await ctx.answerCbQuery();
    const [leads, optedIn, products, activeCampaigns, clicks, sales] = await Promise.all([
      supabase.from('leads').select('*', { count: 'exact', head: true }),
      supabase.from('subscriptions').select('*', { count: 'exact', head: true }).eq('status', 'subscribed'),
      supabase.from('products').select('*', { count: 'exact', head: true }),
      supabase.from('campaigns').select('*', { count: 'exact', head: true }).eq('status', 'active'),
      supabase.from('clicks').select('*', { count: 'exact', head: true }),
      supabase.from('sales').select('*', { count: 'exact', head: true }),
    ]);

    await ctx.editMessageText(
      [
        '1. Dashboard Summary',
        `Total Customers: ${leads.count ?? 0}`,
        `Opted-in Customers: ${optedIn.count ?? 0}`,
        `Total Products: ${products.count ?? 0}`,
        `Active Campaigns: ${activeCampaigns.count ?? 0}`,
        `Total Clicks: ${clicks.count ?? 0}`,
        `Total Sales: ${sales.count ?? 0}`,
      ].join('\n'),
      backToAdminMenu()
    );
  });

  bot.action(/adm_products_(\d+)/, requireAdmin, async (ctx) => {
    await ctx.answerCbQuery();
    const page = Number(ctx.match[1] ?? 0);
    const { items, total } = await listProducts(false, page, 5);
    const lines = items.map((p) => `${p.is_active ? '🟢' : '⚪'} ${p.title} — ₹${p.price_inr}`).join('\n');
    const nav = [];
    if (page > 0) nav.push(Markup.button.callback('« Prev', `adm_products_${page - 1}`));
    if ((page + 1) * 5 < total) nav.push(Markup.button.callback('Next »', `adm_products_${page + 1}`));

    await ctx.editMessageText(
      `2. Product Management (${total} total)\n\n${lines || 'No products yet.'}`,
      Markup.inlineKeyboard([
        ...(nav.length ? [nav] : []),
        [Markup.button.callback('« Back to Admin Menu', 'adm_home')],
      ])
    );
  });

  bot.action('adm_sources', requireAdmin, async (ctx) => {
    await ctx.answerCbQuery();
    const sources = await listAuthorizedSources();
    const lines = sources
      .slice(0, 8)
      .map((s: any) => `${s.is_authorized ? '✅' : '⏳'} ${s.username} (${s.relevance_score}%)`)
      .join('\n');
    await ctx.editMessageText(
      `5. Authorized Discovery Sources\n(Zero member scraping enforced)\n\n${lines || 'No sources added.'}`,
      backToAdminMenu()
    );
  });

  bot.action(['adm_customers', 'adm_ai', 'adm_campaigns', 'adm_automation', 'adm_analytics', 'adm_settings'], requireAdmin, async (ctx) => {
    await ctx.answerCbQuery();
    await ctx.editMessageText(
      `Module active. Use the companion TeleMarket Android Admin Studio or Telegram commands to manage records synced with Supabase.`,
      backToAdminMenu()
    );
  });
}
