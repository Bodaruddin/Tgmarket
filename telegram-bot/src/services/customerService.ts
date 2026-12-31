import { supabase } from '../config/supabase';

export async function upsertLeadFromTelegram(user: {
  id: number;
  username?: string;
  first_name?: string;
  last_name?: string;
  language_code?: string;
}, consentSource = 'bot_start') {
  const lang = user.language_code?.startsWith('hi') ? 'hi' : 'en';
  const { data: lead, error } = await supabase
    .from('leads')
    .upsert(
      {
        telegram_id: user.id,
        username: user.username ?? null,
        first_name: user.first_name ?? 'Customer',
        last_name: user.last_name ?? null,
        language_pref: lang,
        consent_source: consentSource,
        last_active_at: new Date().toISOString(),
      },
      { onConflict: 'telegram_id' }
    )
    .select()
    .single();
  if (error) throw error;

  await supabase.from('subscriptions').upsert(
    {
      lead_id: lead.id,
      status: 'pending',
      consent_source: consentSource,
    },
    { onConflict: 'lead_id', ignoreDuplicates: true }
  );

  return lead;
}

export async function setMarketingConsent(telegramId: number, granted: boolean, source = 'bot_inline_prompt') {
  const { data: lead, error: leadErr } = await supabase
    .from('leads')
    .select('id')
    .eq('telegram_id', telegramId)
    .single();
  if (leadErr) throw leadErr;

  const now = new Date().toISOString();
  const { data, error } = await supabase
    .from('subscriptions')
    .upsert(
      {
        lead_id: lead.id,
        status: granted ? 'subscribed' : 'unsubscribed',
        consent_given: granted,
        consent_date: granted ? now : null,
        unsubscribed_at: granted ? null : now,
        consent_source: source,
      },
      { onConflict: 'lead_id' }
    )
    .select()
    .single();
  if (error) throw error;
  return data;
}

export async function listOptedInLeads() {
  const { data, error } = await supabase
    .from('subscriptions')
    .select('lead_id, status, consent_given, leads!inner(id, telegram_id, first_name, language_pref)')
    .eq('status', 'subscribed')
    .eq('consent_given', true);
  if (error) throw error;
  return data ?? [];
}

export async function isLeadSubscribed(leadId: string): Promise<boolean> {
  const { data } = await supabase
    .from('subscriptions')
    .select('status, consent_given')
    .eq('lead_id', leadId)
    .maybeSingle();
  return data?.status === 'subscribed' && data?.consent_given === true;
}
