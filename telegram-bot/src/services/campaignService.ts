import { Telegraf } from 'telegraf';
import { env } from '../config/env';
import { logAutomationEvent, supabase } from '../config/supabase';
import { isLeadSubscribed, listOptedInLeads } from './customerService';

const sleep = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

export async function dispatchCampaign(bot: Telegraf, campaignId: string) {
  const { data: campaign, error } = await supabase
    .from('campaigns')
    .select('*, products(title, purchase_url, price_inr)')
    .eq('id', campaignId)
    .single();
  if (error || !campaign) throw error ?? new Error('Campaign not found');

  const recipients = await listOptedInLeads();
  let sent = 0;
  let failed = 0;

  for (const row of recipients) {
    const lead = Array.isArray(row.leads) ? row.leads[0] : row.leads;
    if (!lead) continue;

    // 1. Re-verify unsubscribe status immediately before every send
    if (!(await isLeadSubscribed(lead.id))) {
      await supabase.from('messages').upsert(
        {
          campaign_id: campaign.id,
          lead_id: lead.id,
          direction: 'outbound',
          language: lead.language_pref,
          body: '',
          status: 'skipped_unsubscribed',
        },
        { onConflict: 'campaign_id,lead_id', ignoreDuplicates: true }
      );
      continue;
    }

    // 2. Duplicate prevention check
    const { data: existing } = await supabase
      .from('messages')
      .select('id, status')
      .eq('campaign_id', campaign.id)
      .eq('lead_id', lead.id)
      .maybeSingle();
    if (existing && (existing.status === 'sent' || existing.status === 'delivered')) continue;

    const text = lead.language_pref === 'hi' && campaign.message_hi ? campaign.message_hi : campaign.message_en;

    // 3. Retry with exponential backoff and rate limiting
    let attempt = 0;
    let deliveredMsgId: number | null = null;
    let lastError = '';
    while (attempt < env.MAX_SEND_RETRIES) {
      try {
        attempt++;
        const res = await bot.telegram.sendMessage(lead.telegram_id, text, {
          reply_markup: {
            inline_keyboard: [
              [{ text: 'View Product', url: campaign.products.purchase_url }],
              [{ text: 'Unsubscribe', callback_data: 'consent_opt_out' }],
            ],
          },
        });
        deliveredMsgId = res.message_id;
        break;
      } catch (err: any) {
        lastError = err?.message ?? 'Unknown send error';
        const retryAfter = err?.parameters?.retry_after;
        await sleep(retryAfter ? retryAfter * 1000 : 1000 * attempt);
      }
    }

    if (deliveredMsgId) {
      sent++;
      await supabase.from('messages').upsert(
        {
          campaign_id: campaign.id,
          lead_id: lead.id,
          telegram_message_id: deliveredMsgId,
          direction: 'outbound',
          language: lead.language_pref,
          body: text,
          status: 'sent',
          retry_count: attempt - 1,
          sent_at: new Date().toISOString(),
        },
        { onConflict: 'campaign_id,lead_id' }
      );
    } else {
      failed++;
      await supabase.from('messages').upsert(
        {
          campaign_id: campaign.id,
          lead_id: lead.id,
          direction: 'outbound',
          language: lead.language_pref,
          body: text,
          status: 'failed',
          retry_count: attempt,
          error_message: lastError,
        },
        { onConflict: 'campaign_id,lead_id' }
      );
    }

    await sleep(env.RATE_LIMIT_MS);
  }

  await supabase
    .from('campaigns')
    .update({ status: 'completed', sent_count: sent, failed_count: failed })
    .eq('id', campaign.id);

  await logAutomationEvent(
    'campaign_dispatched',
    failed > 0 ? 'warning' : 'success',
    'campaignService',
    `Campaign "${campaign.name}" finished: ${sent} sent, ${failed} failed.`
  );

  return { sent, failed };
}
