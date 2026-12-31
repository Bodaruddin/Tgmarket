import { createClient } from '@supabase/supabase-js';
import { env } from './env';

export const supabase = createClient(env.SUPABASE_URL, env.SUPABASE_SERVICE_ROLE_KEY, {
  auth: {
    persistSession: false,
    autoRefreshToken: false,
  },
});

export async function checkSupabaseConnection(): Promise<boolean> {
  const { error } = await supabase.from('admins').select('id').limit(1);
  if (error) {
    console.error('[Supabase] Health check failed:', error.message);
    return false;
  }
  return true;
}

export async function logAutomationEvent(
  eventType: string,
  severity: 'info' | 'warning' | 'error' | 'success',
  sourceModule: string,
  message: string,
  metadata: Record<string, unknown> = {}
): Promise<void> {
  const { error } = await supabase.from('automation_logs').insert({
    event_type: eventType,
    severity,
    source_module: sourceModule,
    message,
    metadata,
  });
  if (error) {
    console.error('[AuditLog] Failed to write log:', error.message);
  }
}
