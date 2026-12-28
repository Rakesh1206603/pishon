import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { AdminApiService, VisitStep, VisitSummary } from '../../core/admin-api.service';

const LABELS: Record<VisitStep, string> = {
  VISIT: 'Landed on the website',
  PRODUCT: 'Opened the product page',
  CART: 'Added to cart',
  CHECKOUT: 'Reached checkout',
  REVIEW: 'Reviewed the order',
  ORDER: 'Placed an order',
};

@Component({
  selector: 'app-admin-visitors',
  imports: [DatePipe],
  templateUrl: './visitors.html',
  styleUrl: './reports.css',
})
export class AdminVisitorsPage implements OnInit {
  private readonly api = inject(AdminApiService);

  readonly ranges = [1, 7, 30, 90];
  readonly days = signal(30);
  readonly data = signal<VisitSummary | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly labels = LABELS;

  ngOnInit(): void {
    this.load(this.days());
  }

  load(days: number): void {
    this.days.set(days);
    this.failed.set(false);
    this.api.visits(days).subscribe({
      next: d => { this.data.set(d); this.loading.set(false); },
      error: () => { this.failed.set(true); this.loading.set(false); },
    });
  }

  percent(n: number, of: number): number {
    return of > 0 ? Math.round((n * 100) / of) : 0;
  }

  path(steps: VisitStep[]): string {
    return steps.map(s => LABELS[s]).join(' → ');
  }
}
