import { Injectable, computed, signal } from '@angular/core';
import { EN } from './i18n.en';
import { TA } from './i18n.ta';

export type Lang = 'en' | 'ta';

const KEY = 'pishon.lang';

/**
 * Runtime translation, not Angular's build-time i18n. That keeps one deployed
 * bundle serving both languages, which matters on a static free-tier host where
 * two locale builds would mean two sites to manage.
 */
@Injectable({ providedIn: 'root' })
export class I18nService {
  private readonly _lang = signal<Lang>(this.restore());

  readonly lang = this._lang.asReadonly();
  readonly isTamil = computed(() => this._lang() === 'ta');

  private readonly dict = computed<Record<string, string>>(() =>
    this._lang() === 'ta' ? { ...EN, ...TA } : EN);

  /** Falls back to English, then to the key itself, so nothing renders blank. */
  t(key: string, vars?: Record<string, string | number>): string {
    let text = this.dict()[key] ?? EN[key] ?? key;
    if (vars) {
      for (const [k, v] of Object.entries(vars)) {
        text = text.replaceAll(`{${k}}`, String(v));
      }
    }
    return text;
  }

  setLang(lang: Lang): void {
    this._lang.set(lang);
    try {
      localStorage.setItem(KEY, lang);
    } catch { /* storage unavailable */ }
    document.documentElement.lang = lang;
  }

  toggle(): void {
    this.setLang(this._lang() === 'en' ? 'ta' : 'en');
  }

  /** Picks the Tamil field when it exists, otherwise the English one. */
  pick(english: string | null | undefined, tamil: string | null | undefined): string {
    if (this._lang() === 'ta' && tamil && tamil.trim()) {
      return tamil;
    }
    return english ?? '';
  }

  private restore(): Lang {
    try {
      const saved = localStorage.getItem(KEY);
      if (saved === 'ta' || saved === 'en') {
        document.documentElement.lang = saved;
        return saved;
      }
      // First visit: follow the browser, since most Tamil speakers will not
      // think to look for a toggle.
      if (navigator.language?.toLowerCase().startsWith('ta')) {
        document.documentElement.lang = 'ta';
        return 'ta';
      }
    } catch { /* storage unavailable */ }
    return 'en';
  }
}
