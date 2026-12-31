import { GoogleGenAI } from '@google/genai';
import { env } from '../config/env';

const ai = new GoogleGenAI({ apiKey: env.GEMINI_API_KEY });

async function generateText(prompt: string, systemInstruction: string): Promise<string> {
  const response = await ai.models.generateContent({
    model: env.GEMINI_MODEL,
    contents: prompt,
    config: {
      systemInstruction,
      temperature: 0.7,
    },
  });
  return (response.text ?? '').trim();
}

export async function generatePromoMessage(input: {
  title: string;
  priceInr: number;
  benefits: string[];
  language: 'en' | 'hi';
}): Promise<string> {
  const langLabel = input.language === 'hi' ? 'natural conversational Hindi (Devanagari)' : 'clear persuasive English';
  return generateText(
    `Write a short Telegram promotional post in ${langLabel} for:\nProduct: ${input.title}\nPrice: ₹${input.priceInr}\nBenefits: ${input.benefits.join(', ')}\nInclude a clear call to action and keep it under 120 words.`,
    'You are an ethical digital product marketing copywriter for Telegram. Never use spammy promises or fake urgency.'
  );
}

export async function generateProductDescription(title: string, category: string, language: 'en' | 'hi'): Promise<string> {
  return generateText(
    `Write a crisp digital product description and 3 bullet benefits in ${language === 'hi' ? 'Hindi' : 'English'} for "${title}" in category "${category}".`,
    'You craft concise, trustworthy digital product copy optimized for Telegram cards.'
  );
}

export async function translateText(text: string, target: 'en' | 'hi'): Promise<string> {
  const targetLang = target === 'hi' ? 'Hindi (Devanagari script)' : 'English';
  return generateText(
    `Translate the following message into ${targetLang}. Preserve formatting and emojis:\n\n${text}`,
    'You are an accurate English-Hindi translator.'
  );
}

export async function answerCustomerQuestion(question: string, catalogSummary: string, language: 'en' | 'hi'): Promise<string> {
  return generateText(
    `Customer question: ${question}\n\nAvailable products:\n${catalogSummary}\n\nAnswer helpfully in ${language === 'hi' ? 'Hindi' : 'English'}. Recommend the best matching product if relevant.`,
    'You are a polite Telegram customer support assistant for digital products. Only reference products listed in the catalog.'
  );
}

export async function classifyConversationRelevance(discussionText: string, productKeywords: string[]): Promise<{
  relevant: boolean;
  score: number;
  interests: string[];
  suggestion: string;
}> {
  const raw = await generateText(
    `Analyze this authorized public Telegram discussion snippet:\n"${discussionText}"\nTarget product keywords: ${productKeywords.join(', ')}\nRespond ONLY as valid JSON: {"relevant":boolean,"score":number(0-100),"interests":string[],"suggestion":string}`,
    'You classify topic relevance ethically without harvesting user identities or suggesting unsolicited DMs.'
  );
  const cleaned = raw.replace(/^```json\s*/i, '').replace(/```\s*$/, '').trim();
  return JSON.parse(cleaned);
}
