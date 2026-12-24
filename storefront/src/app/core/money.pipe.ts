import { Pipe, PipeTransform } from '@angular/core';

/**
 * Paise to rupees. Whole amounts drop the decimals, because "₹649" reads
 * better on a product card than "₹649.00".
 */
@Pipe({ name: 'money' })
export class MoneyPipe implements PipeTransform {
  transform(paise: number | null | undefined, forceDecimals = false): string {
    if (paise == null) {
      return '';
    }
    const rupees = paise / 100;
    const decimals = forceDecimals || paise % 100 !== 0 ? 2 : 0;
    return '₹' + rupees.toLocaleString('en-IN', {
      minimumFractionDigits: decimals,
      maximumFractionDigits: decimals,
    });
  }
}
