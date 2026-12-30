import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { Product, Variant } from './models';
import { VisitService } from './visit.service';

export interface CartLine {
  variantId: number;
  slug: string;
  productName: string;
  /** Absent on carts saved before this field existed. */
  productNameTa?: string | null;
  sku: string;
  packSizeMl: number;
  unitPricePaise: number;
  mrpPaise: number;
  imageUrl: string | null;
  quantity: number;
  /** Snapshot of sellable stock, used to stop the UI exceeding it. */
  maxQty: number;
}

const STORAGE_KEY = 'pishon.cart.v1';

@Injectable({ providedIn: 'root' })
export class CartService {
  private readonly visits = inject(VisitService);
  private readonly _lines = signal<CartLine[]>(this.restore());

  readonly lines = this._lines.asReadonly();

  readonly count = computed(() => this._lines().reduce((n, l) => n + l.quantity, 0));

  readonly subtotalPaise = computed(() =>
    this._lines().reduce((sum, l) => sum + l.unitPricePaise * l.quantity, 0));

  readonly mrpTotalPaise = computed(() =>
    this._lines().reduce((sum, l) => sum + l.mrpPaise * l.quantity, 0));

  readonly savingsPaise = computed(() => this.mrpTotalPaise() - this.subtotalPaise());

  readonly isEmpty = computed(() => this._lines().length === 0);

  constructor() {
    // Persist on every change. Wrapped because storage can throw in private mode.
    effect(() => {
      const snapshot = this._lines();
      try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(snapshot));
      } catch {
        /* storage unavailable - the cart still works for this session */
      }
    });
  }

  add(product: Product, variant: Variant, quantity = 1): void {
    if (variant.sellableQty <= 0) {
      return;
    }
    this.visits.record('CART');
    const existing = this._lines().find(l => l.variantId === variant.id);

    if (existing) {
      this.setQuantity(variant.id, existing.quantity + quantity);
      return;
    }

    const line: CartLine = {
      variantId: variant.id,
      slug: product.slug,
      productName: product.name,
      productNameTa: product.nameTa,
      sku: variant.sku,
      packSizeMl: variant.packSizeMl,
      unitPricePaise: variant.salePricePaise,
      mrpPaise: variant.mrpPaise,
      imageUrl: product.images[0]?.url ?? null,
      quantity: Math.min(quantity, variant.sellableQty),
      maxQty: variant.sellableQty,
    };
    this._lines.update(lines => [...lines, line]);
  }

  /** Clamped to available stock, so the cart can never ask for more than exists. */
  setQuantity(variantId: number, quantity: number): void {
    this._lines.update(lines => lines
      .map(l => l.variantId === variantId
        ? { ...l, quantity: Math.max(0, Math.min(quantity, l.maxQty)) }
        : l)
      .filter(l => l.quantity > 0));
  }

  remove(variantId: number): void {
    this._lines.update(lines => lines.filter(l => l.variantId !== variantId));
  }

  clear(): void {
    this._lines.set([]);
  }

  /**
   * Refreshes cached prices and stock limits after a fresh product fetch, so
   * a cart saved earlier can never check out at a stale price or quantity.
   */
  reconcileStock(products: Product[]): void {
    const liveByVariant = new Map<number, Variant>();
    for (const p of products) {
      for (const v of p.variants) {
        liveByVariant.set(v.id, v);
      }
    }
    this._lines.update(lines => lines
      .map(l => {
        const live = liveByVariant.get(l.variantId);
        if (!live) {
          return { ...l, quantity: 0, maxQty: 0 };
        }
        return {
          ...l,
          unitPricePaise: live.salePricePaise,
          mrpPaise: live.mrpPaise,
          maxQty: live.sellableQty,
          quantity: Math.min(l.quantity, live.sellableQty),
        };
      })
      .filter(l => l.quantity > 0));
  }

  private restore(): CartLine[] {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as CartLine[]) : [];
    } catch {
      return [];
    }
  }
}
