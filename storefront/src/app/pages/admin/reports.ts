import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { AdminApiService, ReportBucket, ReportSummary } from '../../core/admin-api.service';
import { MoneyPipe } from '../../core/money.pipe';

type Period = 'daily' | 'weekly' | 'monthly';

@Component({
  selector: 'app-admin-reports',
  imports: [MoneyPipe],
  templateUrl: './reports.html',
  styleUrl: './reports.css',
})
export class AdminReportsPage implements OnInit {
  private readonly api = inject(AdminApiService);

  readonly data = signal<ReportSummary | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly period = signal<Period>('daily');
  readonly showTable = signal(false);
  readonly hovered = signal<number | null>(null);
  readonly downloading = signal<string | null>(null);

  readonly chartW = 760;
  readonly chartH = 210;
  readonly padL = 8;
  readonly padB = 28;

  readonly series = computed<ReportBucket[]>(() => {
    const d = this.data();
    if (!d) { return []; }
    return this.period() === 'daily' ? d.daily : this.period() === 'weekly' ? d.weekly : d.monthly;
  });

  readonly maxSales = computed(() => Math.max(1, ...this.series().map(p => p.salesPaise)));
  readonly plotH = computed(() => this.chartH - this.padB);
  readonly hasSales = computed(() => this.series().some(p => p.salesPaise > 0));

  readonly bars = computed(() => {
    const s = this.series();
    if (!s.length) { return []; }
    const usable = this.chartW - this.padL * 2;
    const slot = usable / s.length;
    const w = Math.max(6, Math.min(38, slot * 0.6));
    const plot = this.plotH();

    return s.map((p, i) => {
      const h = p.salesPaise === 0 ? 0 : Math.max(3, (p.salesPaise / this.maxSales()) * (plot - 12));
      return {
        ...p, i,
        x: this.padL + slot * i + (slot - w) / 2,
        y: plot - h, w, h,
        cx: this.padL + slot * i + slot / 2,
        slotX: this.padL + slot * i,
        slotW: slot,
        isPeak: p.salesPaise === this.maxSales() && p.salesPaise > 0,
      };
    });
  });

  readonly gridlines = computed(() =>
    [1, 2, 3].map(n => ({ y: this.plotH() - ((this.plotH() - 12) * n) / 3 })));

  readonly methods = computed(() => {
    const d = this.data();
    if (!d) { return []; }
    return Object.keys(d.ordersByMethod).map(k => ({
      method: k,
      orders: d.ordersByMethod[k] ?? 0,
      salesPaise: d.salesByMethodPaise[k] ?? 0,
    }));
  });

  ngOnInit(): void {
    this.api.reportSummary(30).subscribe({
      next: d => { this.data.set(d); this.loading.set(false); },
      error: () => { this.failed.set(true); this.loading.set(false); },
    });
  }

  showLabel(i: number): boolean {
    const n = this.bars().length;
    return n <= 12 || i % Math.ceil(n / 12) === 0;
  }

  /** Saves the CSV the server generated, keeping its own filename. */
  download(name: 'orders' | 'inventory' | 'products'): void {
    this.downloading.set(name);
    this.api.downloadCsv(name).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `pishon-${name}.csv`;
        a.click();
        URL.revokeObjectURL(url);
        this.downloading.set(null);
      },
      error: () => this.downloading.set(null),
    });
  }
}
