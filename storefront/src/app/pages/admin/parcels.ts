import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import {
  AdminApiService, ChecklistUpdate, OrderDetail, ParcelRow, ShipmentUpdate,
} from '../../core/admin-api.service';
import { MoneyPipe } from '../../core/money.pipe';

@Component({
  selector: 'app-admin-parcels',
  imports: [RouterLink, FormsModule, MoneyPipe],
  templateUrl: './parcels.html',
  styleUrl: './parcels.css',
})
export class AdminParcelsPage implements OnInit {
  private readonly api = inject(AdminApiService);
  private readonly router = inject(Router);

  readonly rows = signal<ParcelRow[]>([]);
  readonly loading = signal(true);
  readonly openId = signal<number | null>(null);
  readonly detail = signal<OrderDetail | null>(null);
  readonly busy = signal(false);
  readonly flash = signal<string | null>(null);
  readonly error = signal<string | null>(null);
  readonly selected = signal<Set<number>>(new Set());

  // editable working copies for the open row
  readonly checklist = signal<ChecklistUpdate>(this.emptyChecklist());
  readonly shipment = signal<ShipmentUpdate>(this.emptyShipment());

  readonly allSelected = computed(() =>
    this.rows().length > 0 && this.selected().size === this.rows().length);

  readonly checklistDone = computed(() => {
    const c = this.checklist();
    return c.quantityVerified && c.capAndSealChecked && c.safelyPacked && c.labelAttached;
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.parcelQueue().subscribe({
      next: r => { this.rows.set(r); this.loading.set(false); },
      error: () => { this.error.set('Could not load the packing queue.'); this.loading.set(false); },
    });
  }

  toggleRow(row: ParcelRow): void {
    if (this.openId() === row.orderId) {
      this.openId.set(null);
      this.detail.set(null);
      return;
    }
    this.openId.set(row.orderId);
    this.error.set(null);

    this.api.order(row.orderId).subscribe(o => {
      this.detail.set(o);
      const s = o.shipment;
      this.checklist.set({
        quantityVerified: s?.quantityVerified ?? false,
        capAndSealChecked: s?.capAndSealChecked ?? false,
        safelyPacked: s?.safelyPacked ?? false,
        labelAttached: s?.labelAttached ?? false,
        pickupCompleted: s?.pickupCompleted ?? false,
      });
      this.shipment.set({
        courierName: s?.courierName ?? null,
        awbNumber: s?.awbNumber ?? null,
        courierTrackingUrl: s?.courierTrackingUrl ?? null,
        weightGrams: s?.weightGrams ?? null,
        lengthCm: s?.lengthCm ?? null,
        widthCm: s?.widthCm ?? null,
        heightCm: s?.heightCm ?? null,
        dispatchDate: s?.dispatchDate ?? null,
      });
    });
  }

  setCheck<K extends keyof ChecklistUpdate>(key: K, value: boolean): void {
    this.checklist.update(c => ({ ...c, [key]: value }));
  }

  setShip<K extends keyof ShipmentUpdate>(key: K, value: ShipmentUpdate[K]): void {
    this.shipment.update(s => ({ ...s, [key]: value }));
  }

  saveChecklist(): void {
    const id = this.openId();
    if (!id) { return; }
    this.busy.set(true);
    this.api.saveChecklist(id, this.checklist()).subscribe({
      next: () => { this.busy.set(false); this.say('Checklist saved'); this.load(); },
      error: () => { this.busy.set(false); this.error.set('Could not save the checklist.'); },
    });
  }

  saveShipment(): void {
    const id = this.openId();
    if (!id) { return; }
    this.busy.set(true);
    this.api.saveShipment(id, this.shipment()).subscribe({
      next: () => { this.busy.set(false); this.say('Courier details saved'); this.load(); },
      error: () => { this.busy.set(false); this.error.set('Could not save the courier details.'); },
    });
  }

  /** Saves everything, then advances the order's status in one action. */
  advance(status: string): void {
    const id = this.openId();
    if (!id) { return; }
    this.busy.set(true);
    this.error.set(null);

    this.api.saveChecklist(id, this.checklist()).subscribe({
      next: () => this.api.saveShipment(id, this.shipment()).subscribe({
        next: () => this.api.changeStatus(id, status, this.shipment().awbNumber
          ? `Courier ${this.shipment().courierName}, AWB ${this.shipment().awbNumber}`
          : '').subscribe({
            next: () => { this.busy.set(false); this.say('Moved to ' + this.label(status)); this.reset(); },
            error: err => {
              this.busy.set(false);
              this.error.set(err.error?.message ?? 'Could not update the status.');
            },
          }),
        error: () => { this.busy.set(false); this.error.set('Could not save courier details.'); },
      }),
      error: () => { this.busy.set(false); this.error.set('Could not save the checklist.'); },
    });
  }

  // ---- selection and printing ----
  toggleSelect(id: number): void {
    this.selected.update(set => {
      const next = new Set(set);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });
  }

  toggleAll(): void {
    this.selected.set(this.allSelected() ? new Set() : new Set(this.rows().map(r => r.orderId)));
  }

  printSelected(size: '4x6' | 'a4'): void {
    const ids = [...this.selected()];
    if (ids.length) {
      this.router.navigate(['/admin/labels'], { queryParams: { ids: ids.join(','), size } });
    }
  }

  printOne(id: number, size: '4x6' | 'a4'): void {
    this.router.navigate(['/admin/labels'], { queryParams: { ids: String(id), size } });
  }

  label(status: string): string {
    return status.replace(/_/g, ' ').toLowerCase().replace(/^\w/, c => c.toUpperCase());
  }

  private reset(): void {
    this.openId.set(null);
    this.detail.set(null);
    this.load();
  }

  private say(msg: string): void {
    this.flash.set(msg);
    setTimeout(() => this.flash.set(null), 2600);
  }

  private emptyChecklist(): ChecklistUpdate {
    return {
      quantityVerified: false, capAndSealChecked: false, safelyPacked: false,
      labelAttached: false, pickupCompleted: false,
    };
  }

  private emptyShipment(): ShipmentUpdate {
    return {
      courierName: null, awbNumber: null, courierTrackingUrl: null, weightGrams: null,
      lengthCm: null, widthCm: null, heightCm: null, dispatchDate: null,
    };
  }
}
