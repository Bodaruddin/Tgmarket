import { supabase } from '../config/supabase';

export interface ProductRecord {
  id: string;
  slug: string;
  title: string;
  title_hi?: string | null;
  category: string;
  price_inr: number;
  description: string;
  description_hi?: string | null;
  benefits: string[];
  image_url?: string | null;
  purchase_url: string;
  offer_tag?: string | null;
  is_active: boolean;
  is_featured: boolean;
}

export async function listProducts(onlyActive = false, page = 0, pageSize = 5) {
  let query = supabase.from('products').select('*', { count: 'exact' }).order('created_at', { ascending: false });
  if (onlyActive) query = query.eq('is_active', true);
  const from = page * pageSize;
  const to = from + pageSize - 1;
  const { data, count, error } = await query.range(from, to);
  if (error) throw error;
  return { items: (data ?? []) as ProductRecord[], total: count ?? 0 };
}

export async function getProductById(id: string) {
  const { data, error } = await supabase.from('products').select('*').eq('id', id).maybeSingle();
  if (error) throw error;
  return data as ProductRecord | null;
}

export async function createProduct(payload: Omit<ProductRecord, 'id'>) {
  const { data, error } = await supabase.from('products').insert(payload).select().single();
  if (error) throw error;
  return data as ProductRecord;
}

export async function toggleProductActive(id: string, isActive: boolean) {
  const { data, error } = await supabase.from('products').update({ is_active: isActive }).eq('id', id).select().single();
  if (error) throw error;
  return data as ProductRecord;
}

export async function deleteProduct(id: string) {
  const { error } = await supabase.from('products').delete().eq('id', id);
  if (error) throw error;
}
