import { Markup } from 'telegraf';

export const customerMainMenu = () =>
  Markup.inlineKeyboard([
    [Markup.button.callback('Explore Products', 'cust_products_0')],
    [Markup.button.callback('Special Offers', 'cust_offers')],
    [Markup.button.callback('Ask AI Assistant', 'cust_ai_help')],
    [Markup.button.callback('Marketing Preferences', 'cust_preferences')],
  ]);

export const adminMainMenu = () =>
  Markup.inlineKeyboard([
    [Markup.button.callback('1. Dashboard', 'adm_dashboard'), Markup.button.callback('2. Products', 'adm_products_0')],
    [Markup.button.callback('3. Customers', 'adm_customers'), Markup.button.callback('4. AI Assistant', 'adm_ai')],
    [Markup.button.callback('5. Discovery Sources', 'adm_sources'), Markup.button.callback('6. Campaigns', 'adm_campaigns')],
    [Markup.button.callback('7. Automation Settings', 'adm_automation'), Markup.button.callback('8. Analytics', 'adm_analytics')],
    [Markup.button.callback('9. Bot Settings', 'adm_settings')],
  ]);

export const backToAdminMenu = () =>
  Markup.inlineKeyboard([[Markup.button.callback('« Back to Admin Menu', 'adm_home')]]);

export const consentKeyboard = () =>
  Markup.inlineKeyboard([
    [Markup.button.callback('Yes, send offers & updates', 'consent_opt_in')],
    [Markup.button.callback('No thanks / Unsubscribe', 'consent_opt_out')],
    [Markup.button.callback('« Back', 'cust_home')],
  ]);
