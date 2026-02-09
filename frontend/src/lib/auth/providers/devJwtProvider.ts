import type { AuthProvider, LoginInput } from '@/lib/auth/types';

export const devJwtProvider: AuthProvider = {
  name: 'dev-jwt',
  async login(input: LoginInput) {
    return {
      token: input.token,
      orgId: input.orgId,
      userId: input.userId,
      roles: input.roles,
      locale: input.locale,
      provider: 'dev-jwt',
    };
  },
  async logout() {
    return;
  },
};
