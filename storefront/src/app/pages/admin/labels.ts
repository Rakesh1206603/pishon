import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AdminApiService, LabelData } from '../../core/admin-api.service';
import { MoneyPipe } from '../../core/money.pipe';

type LabelSize = '4x6' | 'a4';

@Component({
  selector: 'app-admin-labels',
  imports: [MoneyPipe],
  templateUrl: './labels.html',
  styleUrl: './labels.css',
})
export class AdminLabelsPage implements OnInit, OnDestroy {
  private readonly api = inject(AdminApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly labels = signal<LabelData[]>([]);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly size = signal<LabelSize>('4x6');

  private pageStyle?: HTMLStyleElement;

  ngOnInit(): void {
    const qp = this.route.snapshot.queryParamMap;
    const ids = (qp.get('ids') ?? '').split(',').map(Number).filter(n => !Number.isNaN(n) && n > 0);
    this.size.set(qp.get('size') === 'a4' ? 'a4' : '4x6');
    this.applyPageSize();

    if (!ids.length) {
      this.failed.set(true);
      this.loading.set(false);
      return;
    }

    this.api.labels(ids).subscribe({
      next: l => { this.labels.set(l); this.loading.set(false); },
      error: () => { this.failed.set(true); this.loading.set(false); },
    });
  }

  ngOnDestroy(): void {
    this.pageStyle?.remove();
  }

  switchSize(size: LabelSize): void {
    this.size.set(size);
    this.applyPageSize();
    this.router.navigate([], {
      queryParams: { size },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  print(): void {
    window.print();
  }

  back(): void {
    this.router.navigate(['/admin/parcels']);
  }

  /**
   * @page cannot be written conditionally in a component stylesheet, so the
   * rule is injected and swapped when the size changes.
   */
  private applyPageSize(): void {
    this.pageStyle?.remove();
    const style = document.createElement('style');
    style.textContent = this.size() === '4x6'
      ? '@page { size: 4in 6in; margin: 0; }'
      : '@page { size: A4 portrait; margin: 10mm; }';
    document.head.appendChild(style);
    this.pageStyle = style;
  }
}
