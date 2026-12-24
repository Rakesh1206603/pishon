import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AdminApiService, ProductAdminView, VariantAdminView } from '../../core/admin-api.service';
import { MoneyPipe } from '../../core/money.pipe';

@Component({
  selector: 'app-admin-products',
  imports: [FormsModule, MoneyPipe],
  templateUrl: './products.html',
  styleUrl: './products.css',
})
export class AdminProductsPage implements OnInit {
  private readonly api = inject(AdminApiService);

  readonly items = signal<ProductAdminView[]>([]);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly openId = signal<number | null>(null);
  readonly draft = signal<ProductAdminView | null>(null);
  readonly flash = signal<string | null>(null);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.adminProducts().subscribe({
      next: p => { this.items.set(p); this.loading.set(false); },
      error: () => { this.error.set('Could not load products.'); this.loading.set(false); },
    });
  }

  open(p: ProductAdminView): void {
    if (this.openId() === p.id) {
      this.openId.set(null);
      this.draft.set(null);
      return;
    }
    this.openId.set(p.id);
    this.draft.set(structuredClone(p));
    this.error.set(null);
  }

  setField<K extends keyof ProductAdminView>(key: K, value: ProductAdminView[K]): void {
    this.draft.update(d => (d ? { ...d, [key]: value } : d));
  }

  setIngredient(i: number, field: 'sanskritName' | 'englishName', value: string): void {
    this.draft.update(d => {
      if (!d) { return d; }
      const ingredients = d.ingredients.map((ing, idx) =>
        idx === i ? { ...ing, [field]: value } : ing);
      return { ...d, ingredients };
    });
  }

  addIngredient(): void {
    this.draft.update(d => d ? { ...d, ingredients: [...d.ingredients, { sanskritName: '', englishName: '' }] } : d);
  }

  removeIngredient(i: number): void {
    this.draft.update(d => d ? { ...d, ingredients: d.ingredients.filter((_, idx) => idx !== i) } : d);
  }

  setVariant(id: number, key: keyof VariantAdminView, value: unknown): void {
    this.draft.update(d => {
      if (!d) { return d; }
      const variants = d.variants.map(v => v.id === id ? { ...v, [key]: value } : v);
      return { ...d, variants };
    });
  }

  rupees(paise: number): number {
    return Math.round(paise) / 100;
  }

  setPrice(id: number, key: 'mrpPaise' | 'salePricePaise', value: number | string): void {
    const n = Math.round(Number(value) * 100);
    this.setVariant(id, key, Number.isFinite(n) ? n : 0);
  }

  /** Editing the copy clears the claims sign-off, so it must be reviewed again. */
  saveProduct(): void {
    const d = this.draft();
    if (!d) { return; }
    this.busy.set(true);
    this.error.set(null);

    this.api.saveProduct(d.id, {
      name: d.name, nameTa: d.nameTa, description: d.description, descriptionTa: d.descriptionTa,
      usageInstructions: d.usageInstructions, usageInstructionsTa: d.usageInstructionsTa,
      hsnCode: d.hsnCode, ayushLicenceNo: d.ayushLicenceNo,
      ingredients: d.ingredients.filter(i => i.englishName.trim()),
      featured: d.featured, active: d.active,
      resetClaimsReview: true,
    }).subscribe({
      next: p => { this.applied(p, 'Product saved. It needs claims review again before publishing.'); },
      error: err => this.fail(err),
    });
  }

  saveVariant(v: VariantAdminView): void {
    this.busy.set(true);
    this.error.set(null);
    this.api.saveVariant(v.id, {
      mrpPaise: v.mrpPaise, salePricePaise: v.salePricePaise,
      stockOnHand: v.stockOnHand, lowStockThreshold: v.lowStockThreshold,
      grossWeightGrams: v.grossWeightGrams, active: v.active,
    }).subscribe({
      next: p => this.applied(p, 'Price and stock saved'),
      error: err => this.fail(err),
    });
  }

  reviewClaims(approved: boolean): void {
    const d = this.draft();
    if (!d) { return; }
    this.busy.set(true);
    this.api.reviewClaims(d.id, approved).subscribe({
      next: p => this.applied(p, approved ? 'Claims review recorded' : 'Claims approval withdrawn'),
      error: err => this.fail(err),
    });
  }

  publish(published: boolean): void {
    const d = this.draft();
    if (!d) { return; }
    this.busy.set(true);
    this.api.publishProduct(d.id, published).subscribe({
      next: p => this.applied(p, published ? 'Product is live' : 'Product unpublished'),
      error: err => this.fail(err),
    });
  }

  uploadImage(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    const d = this.draft();
    if (!file || !d) { return; }

    this.busy.set(true);
    this.api.uploadProductImage(d.id, file).subscribe({
      next: p => { this.applied(p, 'Photo uploaded'); input.value = ''; },
      error: err => { this.fail(err); input.value = ''; },
    });
  }

  deleteImage(imageId: number): void {
    const d = this.draft();
    if (!d) { return; }
    this.busy.set(true);
    this.api.deleteProductImage(d.id, imageId).subscribe({
      next: p => this.applied(p, 'Photo removed'),
      error: err => this.fail(err),
    });
  }

  private applied(p: ProductAdminView, msg: string): void {
    this.draft.set(structuredClone(p));
    this.items.update(list => list.map(x => x.id === p.id ? p : x));
    this.busy.set(false);
    this.flash.set(msg);
    setTimeout(() => this.flash.set(null), 3000);
  }

  private fail(err: { error?: { message?: string } }): void {
    this.error.set(err.error?.message ?? 'That change could not be saved.');
    this.busy.set(false);
  }
}
