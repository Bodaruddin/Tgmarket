-- =============================================================================
-- AI-POWERED TELEGRAM DIGITAL PRODUCT MARKETING BOT — SUPABASE POSTGRESQL SCHEMA
-- =============================================================================
-- Run this migration inside Supabase SQL Editor (or via supabase db push).
-- Enforces UUID primary keys, foreign keys, timestamps, indexes, unique
-- constraints, and Row Level Security (RLS). Server accesses with service_role.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Helper trigger function for updated_at timestamps
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
  NEW.updated_at = NOW();
  RETURN NEW;
END;
$$;

-- 1. ADMINS
CREATE TABLE IF NOT EXISTS public.admins (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  telegram_id BIGINT NOT NULL UNIQUE,
  username TEXT,
  full_name TEXT NOT NULL DEFAULT 'Admin',
  role TEXT NOT NULL DEFAULT 'admin' CHECK (role IN ('owner', 'admin', 'editor')),
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_admins_telegram_id ON public.admins (telegram_id);

-- 2. PRODUCTS
CREATE TABLE IF NOT EXISTS public.products (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  slug TEXT NOT NULL UNIQUE,
  title TEXT NOT NULL,
  title_hi TEXT,
  category TEXT NOT NULL DEFAULT 'Digital Product',
  price_inr NUMERIC(10, 2) NOT NULL CHECK (price_inr >= 0),
  description TEXT NOT NULL,
  description_hi TEXT,
  benefits TEXT[] NOT NULL DEFAULT '{}',
  image_url TEXT,
  purchase_url TEXT NOT NULL,
  offer_tag TEXT,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  is_featured BOOLEAN NOT NULL DEFAULT FALSE,
  created_by UUID REFERENCES public.admins (id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_products_active ON public.products (is_active);
CREATE INDEX IF NOT EXISTS idx_products_category ON public.products (category);

-- 3. AUTHORIZED SOURCES (Public groups/channels where monitoring & promo are permitted)
CREATE TABLE IF NOT EXISTS public.sources (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  username TEXT NOT NULL UNIQUE,
  title TEXT NOT NULL,
  source_type TEXT NOT NULL DEFAULT 'group' CHECK (source_type IN ('group', 'supergroup', 'channel')),
  is_authorized BOOLEAN NOT NULL DEFAULT FALSE,
  monitoring_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  authorization_note TEXT,
  keywords TEXT[] NOT NULL DEFAULT '{}',
  relevance_score NUMERIC(4, 2) NOT NULL DEFAULT 0.00 CHECK (relevance_score >= 0 AND relevance_score <= 100),
  last_scanned_at TIMESTAMPTZ,
  created_by UUID REFERENCES public.admins (id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_sources_authorized ON public.sources (is_authorized, monitoring_enabled);

-- 4. LEADS (Voluntary bot users only — never scraped!)
CREATE TABLE IF NOT EXISTS public.leads (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  telegram_id BIGINT NOT NULL UNIQUE,
  username TEXT,
  first_name TEXT NOT NULL DEFAULT 'Customer',
  last_name TEXT,
  language_pref TEXT NOT NULL DEFAULT 'en' CHECK (language_pref IN ('en', 'hi')),
  interests TEXT[] NOT NULL DEFAULT '{}',
  consent_source TEXT NOT NULL DEFAULT 'bot_start',
  source_id UUID REFERENCES public.sources (id) ON DELETE SET NULL,
  last_active_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_leads_telegram_id ON public.leads (telegram_id);
CREATE INDEX IF NOT EXISTS idx_leads_language ON public.leads (language_pref);

-- 5. SUBSCRIPTIONS (Explicit marketing consent audit trail)
CREATE TABLE IF NOT EXISTS public.subscriptions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  lead_id UUID NOT NULL UNIQUE REFERENCES public.leads (id) ON DELETE CASCADE,
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'subscribed', 'unsubscribed')),
  consent_given BOOLEAN NOT NULL DEFAULT FALSE,
  consent_date TIMESTAMPTZ,
  consent_source TEXT NOT NULL DEFAULT 'bot_inline_prompt',
  unsubscribed_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_subscriptions_status ON public.subscriptions (status, consent_given);

-- 6. CAMPAIGNS
CREATE TABLE IF NOT EXISTS public.campaigns (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL,
  product_id UUID NOT NULL REFERENCES public.products (id) ON DELETE CASCADE,
  target_source_id UUID REFERENCES public.sources (id) ON DELETE SET NULL,
  audience_filter TEXT NOT NULL DEFAULT 'all_opted_in' CHECK (audience_filter IN ('all_opted_in', 'en_only', 'hi_only', 'source_specific')),
  message_en TEXT NOT NULL,
  message_hi TEXT,
  status TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'scheduled', 'active', 'paused', 'completed', 'cancelled')),
  scheduled_at TIMESTAMPTZ,
  sent_count INT NOT NULL DEFAULT 0,
  failed_count INT NOT NULL DEFAULT 0,
  created_by UUID REFERENCES public.admins (id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_campaigns_status ON public.campaigns (status, scheduled_at);

-- 7. MESSAGES (Delivery ledger + duplicate prevention)
CREATE TABLE IF NOT EXISTS public.messages (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  campaign_id UUID REFERENCES public.campaigns (id) ON DELETE CASCADE,
  lead_id UUID NOT NULL REFERENCES public.leads (id) ON DELETE CASCADE,
  telegram_message_id BIGINT,
  direction TEXT NOT NULL DEFAULT 'outbound' CHECK (direction IN ('inbound', 'outbound')),
  language TEXT NOT NULL DEFAULT 'en' CHECK (language IN ('en', 'hi')),
  body TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'queued' CHECK (status IN ('queued', 'sent', 'delivered', 'failed', 'skipped_unsubscribed')),
  retry_count INT NOT NULL DEFAULT 0,
  error_message TEXT,
  sent_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT uq_campaign_lead UNIQUE (campaign_id, lead_id)
);

CREATE INDEX IF NOT EXISTS idx_messages_campaign_status ON public.messages (campaign_id, status);
CREATE INDEX IF NOT EXISTS idx_messages_lead ON public.messages (lead_id);

-- 8. CLICKS
CREATE TABLE IF NOT EXISTS public.clicks (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  lead_id UUID REFERENCES public.leads (id) ON DELETE SET NULL,
  product_id UUID NOT NULL REFERENCES public.products (id) ON DELETE CASCADE,
  campaign_id UUID REFERENCES public.campaigns (id) ON DELETE SET NULL,
  target_url TEXT NOT NULL,
  click_source TEXT NOT NULL DEFAULT 'bot_inline_button',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_clicks_product ON public.clicks (product_id);
CREATE INDEX IF NOT EXISTS idx_clicks_campaign ON public.clicks (campaign_id);

-- 9. SALES
CREATE TABLE IF NOT EXISTS public.sales (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  lead_id UUID REFERENCES public.leads (id) ON DELETE SET NULL,
  product_id UUID NOT NULL REFERENCES public.products (id) ON DELETE CASCADE,
  campaign_id UUID REFERENCES public.campaigns (id) ON DELETE SET NULL,
  amount_inr NUMERIC(10, 2) NOT NULL CHECK (amount_inr >= 0),
  payment_ref TEXT UNIQUE,
  status TEXT NOT NULL DEFAULT 'completed' CHECK (status IN ('pending', 'completed', 'refunded')),
  purchased_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_sales_product ON public.sales (product_id);
CREATE INDEX IF NOT EXISTS idx_sales_purchased_at ON public.sales (purchased_at DESC);

-- 10. AUTOMATION LOGS
CREATE TABLE IF NOT EXISTS public.automation_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  event_type TEXT NOT NULL,
  severity TEXT NOT NULL DEFAULT 'info' CHECK (severity IN ('info', 'warning', 'error', 'success')),
  source_module TEXT NOT NULL,
  message TEXT NOT NULL,
  metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_logs_created_at ON public.automation_logs (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_logs_event_type ON public.automation_logs (event_type);

-- Triggers for updated_at
DO $$
DECLARE
  t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'admins', 'products', 'sources', 'leads', 'subscriptions',
    'campaigns', 'messages', 'sales'
  ]
  LOOP
    EXECUTE format('DROP TRIGGER IF EXISTS trg_%I_updated_at ON public.%I;', t, t);
    EXECUTE format(
      'CREATE TRIGGER trg_%I_updated_at BEFORE UPDATE ON public.%I FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();',
      t, t
    );
  END LOOP;
END;
$$;

-- Row Level Security (Deny all anon access; server uses service_role key exclusively)
ALTER TABLE public.admins ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.products ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sources ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.leads ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.subscriptions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.campaigns ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.clicks ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sales ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.automation_logs ENABLE ROW LEVEL SECURITY;

-- Public catalog read policy (only active products, no PII or service tables)
DROP POLICY IF EXISTS "Allow read active products" ON public.products;
CREATE POLICY "Allow read active products"
  ON public.products FOR SELECT
  USING (is_active = TRUE);

-- All write operations and private tables remain restricted to Supabase service_role
-- (which bypasses RLS on the backend Node.js server only).
