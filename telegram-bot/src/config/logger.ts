const SECRET_PATTERNS = [/bot[0-9]{6,}:[A-Za-z0-9_-]+/g, /AIza[0-9A-Za-z_-]+/g, /eyJ[A-Za-z0-9._-]+/g];

function redact(input: unknown): string {
  const text = typeof input === 'string' ? input : JSON.stringify(input);
  return SECRET_PATTERNS.reduce((acc, pattern) => acc.replace(pattern, '[REDACTED]'), text ?? '');
}

export const logger = {
  info: (msg: string, meta?: unknown) =>
    console.log(JSON.stringify({ level: 'info', ts: new Date().toISOString(), msg: redact(msg), meta })),
  warn: (msg: string, meta?: unknown) =>
    console.warn(JSON.stringify({ level: 'warn', ts: new Date().toISOString(), msg: redact(msg), meta })),
  error: (msg: string, err?: unknown) =>
    console.error(
      JSON.stringify({
        level: 'error',
        ts: new Date().toISOString(),
        msg: redact(msg),
        err: err instanceof Error ? redact(err.message) : redact(err),
      })
    ),
};
