import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { I18nService } from '../../core/i18n.service';
import { MoneyPipe } from '../../core/money.pipe';
import { TrackingView } from '../../core/models';
import { TrackPanelComponent } from '../../shared/track-panel';

const STEPS = [
  'NEW_ORDER', 'CONFIRMED', 'PACKING', 'READY_TO_DISPATCH',
  'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED',
];

/** Notes the server writes on its own; the status label already says the same. */
const SYSTEM_NOTES = ['Order placed'];

@Component({
  selector: 'app-track',
  imports: [MoneyPipe, TrackPanelComponent],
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
      this.lookup(token);
    }
  }

  lookup(code: string): void {
    const token = code.trim();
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

  /** Index reached in the happy path, used to fill the steps. */
  reachedIndex(): number {
    const status = this.result()?.fulfilmentStatus;
    return status ? STEPS.indexOf(status) : -1;
  }

  isTerminalBad(): boolean {
    const s = this.result()?.fulfilmentStatus;
    return s === 'CANCELLED' || s === 'RETURNED';
  }

  entry(status: string) {
    return this.result()?.timeline.filter(t => t.status === status).pop();
  }

  note(status: string): string {
    const note = this.entry(status)?.note;
    if (note && !SYSTEM_NOTES.includes(note)) {
      return note;
    }
    return status === 'SHIPPED' && this.result()?.fulfilmentStatus === 'SHIPPED'
      ? this.i18n.t('track.shippedNote') : '';
  }

  date(value: string): string {
    return new Intl.DateTimeFormat(this.i18n.isTamil() ? 'ta-IN' : 'en-IN', {
      day: 'numeric', month: 'short', year: 'numeric', hour: 'numeric', minute: '2-digit',
    }).format(new Date(value));
  }
}
