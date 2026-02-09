import type { Role } from '@/lib/auth/types';

const rank: Record<Role, number> = {
  VIEWER: 1,
  OPERATOR: 2,
  ADMIN: 3,
};

export function isAllowedForAny(userRoles: Role[] | string[], requiredRoles: Role[] | string[]): boolean {
  if (requiredRoles.length === 0) {
    return true;
  }
  const normalized = (userRoles as string[]).filter(Boolean);
  return requiredRoles.some((role) => normalized.includes(role));
}

export function hasMinimumRole(userRoles: Role[] | string[], required: Role): boolean {
  const highest = (userRoles as string[])
    .map((item) => rank[item as Role] ?? 0)
    .sort((a, b) => b - a)[0] ?? 0;
  return highest >= rank[required];
}
