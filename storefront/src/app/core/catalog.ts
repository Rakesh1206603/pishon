/**
 * Display helpers for the product, plus the instant-render fallback below.
 * Live prices and stock always come from the API; the fallback only stops
 * the buy section sitting on "Loading…" while the backend wakes up.
 */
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

/** The 500 ml bottle is the default choice; it is the easier first purchase. */
export function defaultVariant(product: Product | null): Variant | null {
  const sizes = bySize(product);
  return sizes.find(v => v.packSizeMl === 500) ?? sizes[sizes.length - 1] ?? null;
}

/** The WhatsApp number already shown on the site, used until settings load. */
export const FALLBACK_WHATSAPP_NUMBER = '9944546980';

/** Free-delivery threshold already shown on the site, until settings load. */
export const FALLBACK_FREE_SHIPPING_ABOVE_PAISE = 49900;

/**
 * Owner-confirmed sizes and prices, rendered instantly on first paint.
 *
 * Display only: the negative variant ids can never be ordered, and the pages
 * refuse to add to cart or check out until the API has confirmed the live
 * price and stock, at which point this object is replaced wholesale. The
 * sellableQty here is only a quantity-stepper cap, never shown as stock.
 * Keep the prices in step with Admin -> Products if they ever change.
 */
export const FALLBACK_PRODUCT: Product = {
  id: 0,
  name: 'Pishon Herbal Hair Oil',
  nameTa: 'பிஷோன் மூலிகை தலை எண்ணெய்',
  slug: 'pishon-herbal-hair-oil',
  description:
    'A herbal hair oil made with 28 herbs in a base of almond and castor oils. ' +
    'The herbs are slow-infused in the oil, rested for a week, then pressed and ' +
    'filtered. Blended in small batches at our own unit in Aundipatti, Theni ' +
    'district. For external use only.',
  descriptionTa: null,
  usageInstructions:
    'Pour a little oil into your palm. Apply to the scalp and massage gently ' +
    'with your fingertips, then work it through the length of the hair. Leave ' +
    'for at least 30 minutes, or overnight if you prefer, then wash with a mild ' +
    'shampoo. Use two or three times a week. For external use only.',
  usageInstructionsTa: null,
  hsnCode: '3004',
  ayushLicenceNo: null,
  ingredients: [
    { sanskritName: 'Vatada Taila', englishName: 'Almond oil' },
    { sanskritName: 'Eranda Taila', englishName: 'Castor oil' },
    { sanskritName: 'Surabhinimba', englishName: 'Curry leaf' },
    { sanskritName: 'Bhringraj', englishName: 'Karisalankanni (Eclipta alba)' },
    { sanskritName: 'Nimba', englishName: 'Neem leaf' },
    { sanskritName: 'Japa Pushpa', englishName: 'Hibiscus flower' },
    { sanskritName: 'Japa Patra', englishName: 'Hibiscus leaf' },
    { sanskritName: 'Krishna Jiraka', englishName: 'Black cumin' },
    { sanskritName: 'Nilavembu', englishName: 'Andrographis paniculata' },
    { sanskritName: 'Jatamansi', englishName: 'Nardostachys jatamansi' },
    { sanskritName: 'Taila Parnika', englishName: 'Olive' },
  ],
  images: [],
  variants: [
    {
      id: -500, sku: 'PSH-HHO-500', packSizeMl: 500,
      mrpPaise: 85000, salePricePaise: 74900, discountPercent: 12,
      sellableQty: 10, lowStock: false,
    },
    {
      id: -1000, sku: 'PSH-HHO-1000', packSizeMl: 1000,
      mrpPaise: 150000, salePricePaise: 139900, discountPercent: 7,
      sellableQty: 10, lowStock: false,
    },
  ],
};

export function bottleImage(packSizeMl: number): string {
  return packSizeMl >= 1000 ? '/img/bottle-1000ml.jpg' : '/img/bottle-500ml.jpg';
}

/** Photos the owner uploaded in admin take priority over the bundled pictures. */
export function uploadedImages(product: Product | null): string[] {
  return (product?.images ?? []).map(i => i.url).filter(u => !u.startsWith('/art/') && !u.startsWith('/brand/'));
}
