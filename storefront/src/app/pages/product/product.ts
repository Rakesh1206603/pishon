import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { CartService } from '../../core/cart.service';
import { SettingsService } from '../../core/settings.service';
import { MoneyPipe } from '../../core/money.pipe';
import { Product, Variant } from '../../core/models';

@Component({
  selector: 'app-product',
  imports: [RouterLink, MoneyPipe],
  templateUrl: './product.html',
  styleUrl: './product.css',
})
export class ProductPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  readonly cart = inject(CartService);
  readonly settings = inject(SettingsService);

  readonly product = signal<Product | null>(null);
  readonly selected = signal<Variant | null>(null);
  readonly qty = signal(1);
  readonly activeImage = signal(0);
  readonly loading = signal(true);
  readonly notFound = signal(false);
  readonly added = signal(false);

  readonly lineTotal = computed(() => {
    const v = this.selected();
    return v ? v.salePricePaise * this.qty() : 0;
  });

  readonly freeShippingGap = computed(() => {
    const threshold = this.settings.settings()?.freeShippingAbovePaise ?? 0;
    return Math.max(0, threshold - this.lineTotal());
  });

  ngOnInit(): void {
    const slug = this.route.snapshot.paramMap.get('slug')!;
    this.api.product(slug).subscribe({
      next: p => {
        this.product.set(p);
        this.selected.set(p.variants[0] ?? null);
        this.loading.set(false);
      },
      error: () => { this.notFound.set(true); this.loading.set(false); },
    });
  }

  images(): string[] {
    const p = this.product();
    const urls = p?.images.map(i => i.url) ?? [];
    return urls.length ? urls : ['/brand/product-placeholder.svg'];
  }

  selectVariant(v: Variant): void {
    this.selected.set(v);
    this.qty.set(1);
  }

  /** Never lets the stepper exceed sellable stock. */
  changeQty(delta: number): void {
    const max = this.selected()?.sellableQty ?? 1;
    this.qty.update(q => Math.max(1, Math.min(q + delta, max)));
  }

  addToCart(): void {
    const p = this.product();
    const v = this.selected();
    if (!p || !v || v.sellableQty <= 0) {
      return;
    }
    this.cart.add(p, v, this.qty());
    this.added.set(true);
    setTimeout(() => this.added.set(false), 2200);
  }

  buyNow(): void {
    this.addToCart();
    this.router.navigate(['/checkout']);
  }
}
