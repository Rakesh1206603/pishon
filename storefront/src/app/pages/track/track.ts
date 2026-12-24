import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { I18nService } from '../../core/i18n.service';
import { MoneyPipe } from '../../core/money.pipe';
import { TrackingView } from '../../core/models';

const STEPS = [
  'NEW_ORDER', 'CONFIRMED', 'PACKING', 'READY_TO_DISPATCH',
  'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED',
];


@Component({
  selector: 'app-track',
  imports: [FormsModule, RouterLink, MoneyPipe, DatePipe],
  templateUrl: './track.html',
  styleUrl: './track.css',
})
export class TrackPage implements OnInit {
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);
  readonly i18n = inject(I18nService);

  readonly tokenInput = signal('');
  readonly result = signal<TrackingView | null>(null);
  readonly loading = signal(false);
  readonly notFound = signal(false);

  readonly steps = STEPS;

  ngOnInit(): void {
    const token = this.route.snapshot.paramMap.get('token');
    if (token) {
      this.tokenInput.set(token);
      this.lookup();
    }
  }

  lookup(): void {
    const token = this.tokenInput().trim();
    if (!token) {
      return;
    }
    this.loading.set(true);
    this.notFound.set(false);
    this.result.set(null);

    this.api.track(token).subscribe({
      next: r => { this.result.set(r); this.loading.set(false); },
      error: () => { this.notFound.set(true); this.loading.set(false); },
    });
  }

  label(status: string): string {
    return this.i18n.t('status.' + status);
  }

  /** Index reached in the happy path, used to colour the progress bar. */
  reachedIndex(): number {
    const status = this.result()?.fulfilmentStatus;
    if (!status) {
      return -1;
    }
    return STEPS.indexOf(status);
  }

  isTerminalBad(): boolean {
    const s = this.result()?.fulfilmentStatus;
    return s === 'CANCELLED' || s === 'RETURNED';
  }
}
