import { supabase } from '../config/supabase';
import { classifyConversationRelevance } from './gemini';

export async function listAuthorizedSources() {
  const { data, error } = await supabase
    .from('sources')
    .select('*')
    .order('created_at', { ascending: false });
  if (error) throw error;
  return data ?? [];
}

export async function addAuthorizedSource(input: {
  username: string;
  title: string;
  sourceType: 'group' | 'supergroup' | 'channel';
  keywords: string[];
  authorizationNote: string;
}) {
  const normalized = input.username.startsWith('@') ? input.username : `@${input.username}`;
  const { data, error } = await supabase
    .from('sources')
    .insert({
      username: normalized,
      title: input.title,
      source_type: input.sourceType,
      keywords: input.keywords,
      authorization_note: input.authorizationNote,
      is_authorized: false,
      monitoring_enabled: false,
    })
    .select()
    .single();
  if (error) throw error;
  return data;
}

export async function evaluatePublicTopicSnippet(sourceId: string, snippet: string) {
  const { data: source, error } = await supabase
    .from('sources')
    .select('*')
    .eq('id', sourceId)
    .single();
  if (error || !source) throw error ?? new Error('Source not found');
  if (!source.is_authorized || !source.monitoring_enabled) {
    throw new Error('Source is not authorized for monitoring.');
  }
  const result = await classifyConversationRelevance(snippet, source.keywords ?? []);
  await supabase
    .from('sources')
    .update({ relevance_score: result.score, last_scanned_at: new Date().toISOString() })
    .eq('id', sourceId);
  return result;
}
