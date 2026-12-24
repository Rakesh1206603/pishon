import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { I18nService } from '../../core/i18n.service';
import { MoneyPipe } from '../../core/money.pipe';
import { OrderSummary } from '../../core/models';

@Component({
  selector: 'app-confirmation',
  imports: [RouterLink, FormsModule, MoneyPipe],
  templateUrl: './confirmation.html',
  styleUrl: './confirmation.css',
})
export class ConfirmationPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  readonly i18n = inject(I18nService);
  private readonly router = inject(Router);
  private readonly api = inject(ApiService);

  readonly orderRef = signal('');
  readonly order = signal<OrderSummary | null>(null);
  readonly utr = signal('');
  readonly utrSubmitted = signal(false);
  readonly utrError = signal<string | null>(null);

  ngOnInit(): void {
    this.orderRef.set(this.route.snapshot.paramMap.get('ref') ?? '');

    // Passed through router state so a page refresh cannot re-trigger checkout.
    const nav = this.router.getCurrentNavigation()?.extras.state
      ?? (history.state as { order?: OrderSummary });
    if (nav?.['order']) {
      this.order.set(nav['order'] as OrderSummary);
    }
  }

  trackingUrl(): string {
    const t = this.order()?.trackingToken;
    return t ? `${location.origin}/track/${t}` : '';
  }

  copyTracking(): void {
    const url = this.trackingUrl();
    if (url) {
      navigator.clipboard?.writeText(url);
    }
  }

  submitUtr(): void {
    const ref = this.orderRef();
    const value = this.utr().trim();
    if (!ref || value.length < 6) {
      this.utrError.set('Please enter the UPI reference number from your payment app');
      return;
    }
    this.utrError.set(null);
    this.api.submitUtr(ref, value).subscribe({
      next: () => this.utrSubmitted.set(true),
      error: () => this.utrError.set('We could not record that reference. Please try again.'),
    });
  }
}
