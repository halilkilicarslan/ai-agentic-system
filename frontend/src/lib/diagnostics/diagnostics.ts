import type { AuthSession } from '@/lib/auth/types';

export interface DiagnosticsRecord {
  timestamp: string;
  correlationId?: string;
  message: string;
  level: 'info' | 'warn' | 'error';
  context?: Record<string, unknown>;
}

const entries: DiagnosticsRecord[] = [];

export function addDiagnostic(entry: DiagnosticsRecord): void {
  entries.unshift(entry);
  if (entries.length > 500) {
    entries.length = 500;
  }
}

export function listDiagnostics(): DiagnosticsRecord[] {
  return entries;
}

function redactValue(value: unknown): unknown {
  if (typeof value !== 'string') {
    return value;
  }
  if (value.length <= 12) {
    return '***';
  }
  return `${value.slice(0, 4)}***${value.slice(-4)}`;
}

function redactContext(context?: Record<string, unknown>): Record<string, unknown> | undefined {
  if (!context) {
    return undefined;
  }

  const sensitiveKeys = ['authorization', 'token', 'jwt', 'secret', 'password', 'cookie'];
  const redacted: Record<string, unknown> = {};

  for (const [key, value] of Object.entries(context)) {
    const lowered = key.toLowerCase();
    if (sensitiveKeys.some((item) => lowered.includes(item))) {
      redacted[key] = redactValue(value);
      continue;
    }
    redacted[key] = value;
  }

  return redacted;
}

export function exportDiagnostics(session: AuthSession | null): string {
  const payload = {
    exported_at: new Date().toISOString(),
    redaction: {
      enabled: true,
      rules: ['authorization', 'token', 'jwt', 'secret', 'password', 'cookie'],
    },
    user: session
      ? {
          userId: session.userId,
          orgId: session.orgId,
          roles: session.roles,
          provider: session.provider,
        }
      : null,
    entries: entries.map((entry) => ({
      ...entry,
      context: redactContext(entry.context),
    })),
  };

  return JSON.stringify(payload, null, 2);
}
