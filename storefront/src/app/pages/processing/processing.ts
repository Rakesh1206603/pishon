import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { I18nService } from '../../core/i18n.service';
import { MoneyPipe } from '../../core/money.pipe';
import { TrackingView } from '../../core/models';

type Outcome = 'waiting' | 'paid' | 'failed' | 'unconfirmed';

/**
 * Where Cashfree returns the customer after payment.
 *
 * The redirect itself proves nothing — a customer could reach this URL without
 * having paid. So this page polls the order until the server reports PAID,
 * which only happens once the signed webhook has been verified. It never
 * announces success on its own.
 */
@Component({
  selector: 'app-processing',
  imports: [RouterLink, MoneyPipe],
  templateUrl: './processing.html',
  styleUrl: './processing.css',
})
export class ProcessingPage implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(ApiService);
  readonly i18n = inject(I18nService);

  readonly outcome = signal<Outcome>('waiting');
  readonly order = signal<TrackingView | null>(null);
  readonly elapsed = signal(0);
  readonly token = signal('');

  private timer?: ReturnType<typeof setInterval>;
  /** Webhooks normally land in seconds; 90s is generous before we stop waiting. */
  private readonly maxSeconds = 90;

  ngOnInit(): void {
    const t = this.route.snapshot.queryParamMap.get('t') ?? '';
    this.token.set(t);

    if (!t) {
      this.outcome.set('unconfirmed');
      return;
    }

    this.poll();
    this.timer = setInterval(() => {
      this.elapsed.update(s => s + 2);
      if (this.elapsed() >= this.maxSeconds) {
        this.stop();
        if (this.outcome() === 'waiting') {
          this.outcome.set('unconfirmed');
        }
        return;
      }
      this.poll();
    }, 2000);
  }

  ngOnDestroy(): void {
    this.stop();
  }

  private poll(): void {
    // Ask the server to check with Cashfree directly as well. The webhook is
    // the primary path, but it can be delayed or lost, and the customer's
    // money has already moved — they should not be left watching a spinner.
    this.api.reconcile(this.token()).subscribe({
      next: () => this.readStatus(),
      error: () => this.readStatus(),
    });
  }

  private readStatus(): void {
    this.api.track(this.token()).subscribe({
      next: view => {
        this.order.set(view);

        switch (view.paymentStatus) {
          case 'PAID':
            this.outcome.set('paid');
            this.stop();
            break;
          case 'FAILED':
          case 'CANCELLED':
            this.outcome.set('failed');
            this.stop();
            break;
          default:
            // PENDING or NEEDS_REVIEW: keep waiting, say nothing yet.
            break;
        }
      },
      error: () => { /* transient; the next tick retries */ },
    });
  }

  private stop(): void {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = undefined;
    }
  }
}
