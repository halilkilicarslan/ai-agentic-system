import { describe, expect, it } from 'vitest';
import i18n from '@/i18n';

describe('i18n', () => {
  it('switches locale and resolves translated labels', () => {
    i18n.global.locale.value = 'en';
    expect(i18n.global.t('app.logout')).toBe('Logout');

    i18n.global.locale.value = 'tr';
    expect(i18n.global.t('app.logout')).toBe('Çıkış');
  });
});
