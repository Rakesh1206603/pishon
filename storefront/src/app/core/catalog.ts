/** Display helpers for the product. Nothing here holds prices, stock or policy. */
import { Lang } from './i18n.service';
import { Ingredient, Product, Variant } from './models';

/** Herbs the label names, keyed by the stored English name and listed in the order shown. */
const HERBS: Record<string, { en: string; ta: string }> = {
  'Almond oil': { en: 'Almond oil', ta: 'பாதாம் எண்ணெய்' },
  'Castor oil': { en: 'Castor oil', ta: 'விளக்கெண்ணெய்' },
  'Hibiscus flower': { en: 'Hibiscus flower', ta: 'செம்பருத்தி பூ' },
  'Curry leaf': { en: 'Curry leaf', ta: 'கறிவேப்\u200Bபிலை' },
  'Karisalankanni (Eclipta alba)': { en: 'Karisalankanni', ta: 'கரிசலாங்\u200Bகண்ணி' },
  'Neem leaf': { en: 'Neem leaf', ta: 'வேப்பிலை' },
  'Hibiscus leaf': { en: 'Hibiscus leaf', ta: 'செம்பருத்தி இலை' },
  'Black cumin': { en: 'Black cumin', ta: 'கருஞ்சீரகம்' },
  'Andrographis paniculata': { en: 'Nilavembu', ta: 'நிலவேம்பு' },
  'Nardostachys jatamansi': { en: 'Jatamansi', ta: 'ஜடாமாஞ்சி' },
  'Olive': { en: 'Olive', ta: 'ஆலிவ்' },
};

const BASE_OILS = ['Almond oil', 'Castor oil'];

/** The label claims 28 herbs on top of the two oils. */
const HERB_COUNT = 28;

export interface Herb {
  /** Name in the chosen language. */
  name: string;
  /** Name in the other language. */
  other: string;
  /** The Sanskrit or botanical name. */
  classical: string;
  isOil: boolean;
}

export function herbs(list: Ingredient[] | undefined, lang: Lang): Herb[] {
  const order = Object.keys(HERBS);
  // Herbs added later in admin follow the listed ones.
  const rank = (i: Ingredient) => (order.indexOf(i.englishName) + 1) || order.length + 1;
  return [...(list ?? [])].sort((a, b) => rank(a) - rank(b)).map(i => {
    const known = HERBS[i.englishName];
    const en = known?.en ?? i.englishName;
    const ta = known?.ta;
    return {
      name: lang === 'ta' ? ta ?? en : en,
      other: lang === 'ta' ? en : ta ?? i.sanskritName,
      classical: i.sanskritName === en ? i.englishName : i.sanskritName,
      isOil: BASE_OILS.includes(i.englishName),
    };
  });
}

export function moreHerbs(list: Herb[]): number {
  return list.length ? Math.max(0, HERB_COUNT - list.filter(h => !h.isOil).length) : 0;
}

/** Largest bottle first, as the design lists them. */
export function bySize(product: Product | null): Variant[] {
  return [...(product?.variants ?? [])].sort((a, b) => b.packSizeMl - a.packSizeMl);
}

export function bottleImage(packSizeMl: number): string {
  return packSizeMl >= 1000 ? '/img/bottle-1000ml.jpg' : '/img/bottle-500ml.jpg';
}

/** Photos the owner uploaded in admin take priority over the bundled pictures. */
export function uploadedImages(product: Product | null): string[] {
  return (product?.images ?? []).map(i => i.url).filter(u => !u.startsWith('/art/') && !u.startsWith('/brand/'));
}
