import type { AuthProvider, LoginInput, OidcConfig, Role } from '@/lib/auth/types';

function readOidcConfig(): OidcConfig {
  const issuer = import.meta.env.VITE_OIDC_ISSUER ?? '';
  const clientId = import.meta.env.VITE_OIDC_CLIENT_ID ?? '';
  const redirectUri = import.meta.env.VITE_OIDC_REDIRECT_URI ?? window.location.origin + '/login';
  const scopes = (import.meta.env.VITE_OIDC_SCOPES ?? 'openid profile email').split(' ').filter(Boolean);

  if (!issuer || !clientId) {
    throw new Error('OIDC is selected but issuer/clientId is missing. Set VITE_OIDC_ISSUER and VITE_OIDC_CLIENT_ID.');
  }

  return {
    issuer,
    clientId,
    redirectUri,
    scopes,
  };
}

function decodeJwtPayload(token: string): Record<string, unknown> {
  const segments = token.split('.');
  if (segments.length < 2) {
    return {};
  }
  try {
    const payload = segments[1].replace(/-/g, '+').replace(/_/g, '/');
    const decoded = atob(payload.padEnd(Math.ceil(payload.length / 4) * 4, '='));
    return JSON.parse(decoded) as Record<string, unknown>;
  } catch {
    return {};
  }
}

function deriveRoles(payload: Record<string, unknown>, fallback: Role[]): Role[] {
  const claim = payload.roles;
  if (Array.isArray(claim)) {
    const normalized = claim
      .map((item) => String(item).toUpperCase())
      .filter((role): role is Role => ['ADMIN', 'OPERATOR', 'VIEWER'].includes(role));
    if (normalized.length > 0) {
      return normalized;
    }
  }
  return fallback;
}

export const oidcProvider: AuthProvider = {
  name: 'oidc',
  async login(input: LoginInput) {
    const config = readOidcConfig();
    void config;

    const token = input.token?.trim();
    if (!token) {
      throw new Error('OIDC mode expects a bearer token at login time. Configure your IdP callback/token bridge first.');
    }

    const payload = decodeJwtPayload(token);
    const roles = deriveRoles(payload, input.roles);
    const userId = String(payload.sub ?? input.userId);
    const orgId = String(payload.org_id ?? input.orgId);
    const locale = (String(payload.locale ?? input.locale).toLowerCase() === 'en' ? 'en' : 'tr') as 'tr' | 'en';

    return {
      token,
      userId,
      orgId,
      roles,
      locale,
      provider: 'oidc',
    };
  },
  async logout() {
    return;
  },
};
