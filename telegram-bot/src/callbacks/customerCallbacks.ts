import { Telegraf, Markup } from 'telegraf';
import { consentKeyboard, customerMainMenu } from '../bot/keyboards';
import { listProducts } from '../services/productService';
import { setMarketingConsent } from '../services/customerService';
import { supabase } from '../config/supabase';

type InlineBtn =
  | ReturnType<typeof Markup.button.url>
  | ReturnType<typeof Markup.button.callback>;

export function registerCustomerCallbacks(bot: Telegraf) {
  bot.action('cust_home', async (ctx) => {
    await ctx.answerCbQuery();
    await ctx.editMessageText(
      'Welcome! Discover useful digital products and exclusive offers.',
      customerMainMenu()
    );
  });

  bot.action(/cust_products_(\d+)/, async (ctx) => {
    await ctx.answerCbQuery();
    const page = Number(ctx.match[1] ?? 0);
    const { items, total } = await listProducts(true, page, 4);
    const buttons: InlineBtn[][] = items.map((p) => [
      Markup.button.url(`${p.title} — ₹${p.price_inr}`, p.purchase_url),
    ]);
    const nav: InlineBtn[] = [];
    if (page > 0) nav.push(Markup.button.callback('« Prev', `cust_products_${page - 1}`));
    if ((page + 1) * 4 < total) nav.push(Markup.button.callback('Next »', `cust_products_${page + 1}`));
    if (nav.length) buttons.push(nav);
    buttons.push([Markup.button.callback('« Back', 'cust_home')]);

    await ctx.editMessageText(
      items.length ? 'Browse our active digital products:' : 'No active products right now.',
      Markup.inlineKeyboard(buttons)
    );
  });

  bot.action('cust_offers', async (ctx) => {
    await ctx.answerCbQuery();
    const { data } = await supabase
      .from('products')
      .select('title, price_inr, offer_tag, purchase_url')
      .eq('is_active', true)
      .not('offer_tag', 'is', null)
      .limit(5);
    const rows: InlineBtn[][] = (data ?? []).map((p: any) => [
      Markup.button.url(`${p.title} (${p.offer_tag}) — ₹${p.price_inr}`, p.purchase_url),
    ]);
    rows.push([Markup.button.callback('« Back', 'cust_home')]);
    await ctx.editMessageText(
      rows.length > 1 ? 'Special Offers:' : 'No special offers active right now.',
      Markup.inlineKeyboard(rows)
    );
  });

  bot.action('cust_ai_help', async (ctx) => {
    await ctx.answerCbQuery();
    await ctx.editMessageText(
      'Ask me any product question in English or Hindi! Simply send your message in this chat.',
      Markup.inlineKeyboard([[Markup.button.callback('« Back', 'cust_home')]])
    );
  });

  bot.action('cust_preferences', async (ctx) => {
    await ctx.answerCbQuery();
    await ctx.editMessageText(
      'Would you like to receive occasional digital product offers and updates? You can unsubscribe anytime with /unsubscribe.',
      consentKeyboard()
    );
  });

  bot.action('consent_opt_in', async (ctx) => {
    await ctx.answerCbQuery('Subscribed!');
    if (ctx.from) await setMarketingConsent(ctx.from.id, true, 'bot_inline_prompt');
    await ctx.editMessageText('Thank you! Marketing updates are enabled. Use /unsubscribe anytime.', customerMainMenu());
  });

  bot.action('consent_opt_out', async (ctx) => {
    await ctx.answerCbQuery('Unsubscribed');
    if (ctx.from) await setMarketingConsent(ctx.from.id, false, 'bot_inline_prompt');
    await ctx.editMessageText('You have been unsubscribed from promotional messages.', customerMainMenu());
  });
}
