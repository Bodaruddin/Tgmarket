import { Telegraf } from 'telegraf';
import { env } from '../config/env';
import { logger } from '../config/logger';
import { supabase } from '../config/supabase';
import { dispatchCampaign } from '../services/campaignService';

let timer: NodeJS.Timeout | null = null;
let running = false;

export function startCampaignScheduler(bot: Telegraf) {
  timer = setInterval(async () => {
    if (running) return;
    running = true;
    try {
      const { data: dueCampaigns } = await supabase
        .from('campaigns')
        .select('id, name')
        .eq('status', 'scheduled')
        .lte('scheduled_at', new Date().toISOString())
        .limit(3);

      for (const camp of dueCampaigns ?? []) {
        await supabase.from('campaigns').update({ status: 'active' }).eq('id', camp.id);
        await dispatchCampaign(bot, camp.id);
      }
    } catch (err) {
      logger.error('Scheduler tick failed', err);
    } finally {
      running = false;
    }
  }, env.CAMPAIGN_CRON_INTERVAL_MS);
}

export function stopCampaignScheduler() {
  if (timer) clearInterval(timer);
  timer = null;
}
