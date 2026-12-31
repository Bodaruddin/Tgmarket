# TeleMarket AI — Telegram Bot Backend (Render + Supabase + Gemini)

Production-ready Node.js + TypeScript Telegram marketing automation server built with **Telegraf**, **Supabase PostgreSQL**, and the official **`@google/genai`** SDK.

## Phase 1–9 Setup Checklist
1. Create a Supabase project and run `supabase/schema.sql` in the SQL Editor.
2. Create a Telegram bot via `@BotFather` and copy `TELEGRAM_BOT_TOKEN`.
3. Get your numeric Telegram user ID via `@userinfobot` for `ADMIN_TELEGRAM_IDS`.
4. Copy `.env.example` to `.env` and fill in all values (keep `SUPABASE_SERVICE_ROLE_KEY` server-side only).
5. Install & run locally:
   ```bash
   npm install
   npm run build
   npm start
   ```
6. Deploy to **Render** using `render.yaml`, with health check path `/health`.

## Compliance Guardrails
- Zero member scraping or username harvesting.
- Zero unsolicited private direct messages.
- Consent timestamp + source recorded in `subscriptions`.
- Unsubscribe check executed before every campaign send.
- Duplicate-send prevention via unique `(campaign_id, lead_id)` constraint.
