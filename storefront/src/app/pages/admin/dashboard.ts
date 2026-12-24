import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminApiService, DashboardStats } from '../../core/admin-api.service';
import { MoneyPipe } from '../../core/money.pipe';

@Component({
  selector: 'app-admin-dashboard',
  imports: [RouterLink, MoneyPipe],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class AdminDashboardPage implements OnInit {
  private readonly api = inject(AdminApiService);

  readonly stats = signal<DashboardStats | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly showTable = signal(false);
  readonly hovered = signal<number | null>(null);

  // --- chart geometry -------------------------------------------------
  readonly chartW = 720;
  readonly chartH = 190;
  readonly padL = 8;
  readonly padB = 26;

  readonly maxSales = computed(() => {
    const d = this.stats()?.daily ?? [];
    return Math.max(1, ...d.map(p => p.salesPaise));
  });

  readonly bars = computed(() => {
    const daily = this.stats()?.daily ?? [];
    if (!daily.length) {
      return [];
    }
    const usableW = this.chartW - this.padL * 2;
    const slot = usableW / daily.length;
    const barW = Math.max(6, Math.min(34, slot * 0.58));
    const plotH = this.chartH - this.padB;

    return daily.map((p, i) => {
      const h = p.salesPaise === 0 ? 0 : Math.max(3, (p.salesPaise / this.maxSales()) * (plotH - 10));
      return {
        ...p,
        i,
        x: this.padL + slot * i + (slot - barW) / 2,
        y: plotH - h,
        w: barW,
        h,
        cx: this.padL + slot * i + slot / 2,
        slotX: this.padL + slot * i,
        slotW: slot,
        isPeak: p.salesPaise === this.maxSales() && p.salesPaise > 0,
      };
    });
  });

  readonly plotH = computed(() => this.chartH - this.padB);

  /** Three recessive gridlines at 1/3, 2/3 and the top of the scale. */
  readonly gridlines = computed(() =>
    [1, 2, 3].map(n => ({ y: this.plotH() - ((this.plotH() - 10) * n) / 3 })));

  readonly hasAnySales = computed(() => (this.stats()?.daily ?? []).some(p => p.salesPaise > 0));

  ngOnInit(): void {
    this.api.dashboard(14).subscribe({
      next: s => { this.stats.set(s); this.loading.set(false); },
      error: () => { this.failed.set(true); this.loading.set(false); },
    });
  }

  /** Only label every other day, so the axis never collides with itself. */
  showLabel(i: number): boolean {
    const n = this.bars().length;
    return n <= 8 || i % 2 === 0;
  }
}
