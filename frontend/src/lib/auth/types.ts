export type Role = 'ADMIN' | 'OPERATOR' | 'VIEWER';

export interface OidcConfig {
  issuer: string;
  clientId: string;
  redirectUri: string;
  scopes: string[];
}

export interface AuthSession {
  token: string;
  userId: string;
  orgId: string;
  roles: Role[];
  locale: 'tr' | 'en';
  provider?: 'dev-jwt' | 'oidc';
}

export interface LoginInput {
  token: string;
  userId: string;
  orgId: string;
  roles: Role[];
  locale: 'tr' | 'en';
}

export interface AuthProvider {
  name: string;
  login(input: LoginInput): Promise<AuthSession>;
  logout(): Promise<void>;
}
