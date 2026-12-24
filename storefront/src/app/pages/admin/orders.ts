import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AdminApiService, OrderPage } from '../../core/admin-api.service';
import { MoneyPipe } from '../../core/money.pipe';

@Component({
  selector: 'app-admin-orders',
  imports: [RouterLink, FormsModule, MoneyPipe, DatePipe],
  templateUrl: './orders.html',
  styleUrl: './orders.css',
})
export class AdminOrdersPage implements OnInit {
  private readonly api = inject(AdminApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly data = signal<OrderPage | null>(null);
  readonly loading = signal(true);
  readonly q = signal('');
  readonly status = signal('');
  readonly paymentStatus = signal('');
  readonly page = signal(0);

  readonly statuses = [
    'NEW_ORDER', 'CONFIRMED', 'PACKING', 'READY_TO_DISPATCH', 'SHIPPED',
    'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED', 'RETURNED',
  ];
  readonly payStatuses = [
    'PENDING', 'AWAITING_VERIFICATION', 'PAID', 'FAILED', 'CANCELLED', 'REFUNDED', 'NEEDS_REVIEW',
  ];

  ngOnInit(): void {
    const s = this.route.snapshot.queryParamMap.get('status');
    if (s) {
      this.status.set(s);
    }
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.orders({
      q: this.q() || undefined,
      status: this.status() || undefined,
      paymentStatus: this.paymentStatus() || undefined,
      page: this.page(),
    }).subscribe({
      next: d => { this.data.set(d); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  applyFilters(): void {
    this.page.set(0);
    this.router.navigate([], {
      queryParams: { status: this.status() || null },
      queryParamsHandling: 'merge',
    });
    this.load();
  }

  clearFilters(): void {
    this.q.set('');
    this.status.set('');
    this.paymentStatus.set('');
    this.applyFilters();
  }

  turnPage(delta: number): void {
    const d = this.data();
    if (!d) {
      return;
    }
    const next = this.page() + delta;
    if (next >= 0 && next < d.totalPages) {
      this.page.set(next);
      this.load();
    }
  }

  label(status: string): string {
    return status.replace(/_/g, ' ').toLowerCase().replace(/^\w/, c => c.toUpperCase());
  }

  payClass(status: string): string {
    if (status === 'PAID') { return 'badge--stock'; }
    if (status === 'FAILED' || status === 'NEEDS_REVIEW') { return 'badge--out'; }
    return 'badge--low';
  }
}
