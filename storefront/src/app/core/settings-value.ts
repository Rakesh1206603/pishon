/** Unfilled settings come back as this marker, and must never reach a customer. */
export function setting(value: string | null | undefined): string {
  const v = (value ?? '').trim();
  return v === 'NOT_SET' ? '' : v;
}

export function whatsappLink(number: string): string {
  return 'https://wa.me/91' + number.replace(/\s/g, '');
}
