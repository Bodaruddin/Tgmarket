import { Context, MiddlewareFn } from 'telegraf';
import { env } from '../config/env';
import { supabase } from '../config/supabase';

export async function isAuthorizedAdmin(telegramId?: number): Promise<boolean> {
  if (!telegramId) return false;
  if (env.ADMIN_IDS.includes(telegramId)) return true;

  const { data } = await supabase
    .from('admins')
    .select('id, is_active')
    .eq('telegram_id', telegramId)
    .eq('is_active', true)
    .maybeSingle();

  return Boolean(data);
}

export const requireAdmin: MiddlewareFn<Context> = async (ctx, next) => {
  const userId = ctx.from?.id;
  if (!(await isAuthorizedAdmin(userId))) {
    if (ctx.callbackQuery) {
      await ctx.answerCbQuery('Unauthorized: Admin access only.', { show_alert: true });
    } else {
      await ctx.reply('Unauthorized. This command is restricted to verified administrators.');
    }
    return;
  }
  return next();
};
