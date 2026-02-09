import { createI18n } from 'vue-i18n';
import tr from './locales/tr.json';
import en from './locales/en.json';

const locale = (localStorage.getItem('agentic-locale') as 'tr' | 'en' | null) ?? 'tr';

const i18n = createI18n({
  legacy: false,
  locale,
  fallbackLocale: 'en',
  messages: {
    tr,
    en,
  },
});

export default i18n;
