import { describe, expect, it } from 'vitest';
import { sha256Hex } from '@/lib/graphql/pq';

describe('pq hash', () => {
  it('is deterministic', async () => {
    const first = await sha256Hex('abc');
    const second = await sha256Hex('abc');
    expect(first).toBe(second);
  });
});
