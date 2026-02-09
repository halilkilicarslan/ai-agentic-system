import { describe, expect, it } from 'vitest';
import { hasMinimumRole, isAllowedForAny } from '@/lib/rbac/rbac';

describe('rbac', () => {
  it('allows if any role matches', () => {
    expect(isAllowedForAny(['VIEWER'], ['VIEWER', 'ADMIN'])).toBe(true);
    expect(isAllowedForAny(['VIEWER'], ['ADMIN'])).toBe(false);
  });

  it('checks minimum role', () => {
    expect(hasMinimumRole(['ADMIN'], 'OPERATOR')).toBe(true);
    expect(hasMinimumRole(['VIEWER'], 'OPERATOR')).toBe(false);
  });
});
