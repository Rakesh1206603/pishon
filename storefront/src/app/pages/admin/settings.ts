import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AdminApiService, SettingsView } from '../../core/admin-api.service';
import { SettingsService } from '../../core/settings.service';

@Component({
  selector: 'app-admin-settings',
  imports: [FormsModule],
  templateUrl: './settings.html',
  styleUrl: './settings.css',
})
export class AdminSettingsPage implements OnInit {
  private readonly api = inject(AdminApiService);
  private readonly publicSettings = inject(SettingsService);

  readonly s = signal<SettingsView | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly flash = signal<string | null>(null);
  readonly error = signal<string | null>(null);
  readonly tab = signal<'business' | 'shipping' | 'payments' | 'policies'>('business');

  /**
   * Field names the backend reports as blocking go-live, mapped to labels.
   * Typed as possibly-undefined so an unrecognised key falls back to its raw name.
   */
  readonly blockerLabels: Record<string, string | undefined> = {
    supportPhone: 'Support phone',
    businessEmail: 'Business email',
    ayushLicenceNo: 'AYUSH licence number',
    senderAddress: 'Sender address for parcels',
    aboutUs: 'About us page',
    returnPolicy: 'Return & refund policy',
    privacyPolicy: 'Privacy policy',
    termsAndConditions: 'Terms & conditions',
    shippingPolicy: 'Shipping policy',
  };

  ngOnInit(): void {
    this.api.settings().subscribe({
      next: v => { this.s.set(this.blankPlaceholders(v)); this.loading.set(false); },
      error: () => { this.error.set('Could not load settings.'); this.loading.set(false); },
    });
  }

  set<K extends keyof SettingsView>(key: K, value: SettingsView[K]): void {
    this.s.update(v => (v ? { ...v, [key]: value } : v));
  }

  /** Rupee-facing fields are edited in rupees but stored in paise. */
  rupees(paise: number): number {
    return Math.round(paise) / 100;
  }

  setRupees<K extends keyof SettingsView>(key: K, value: number | string): void {
    const n = Math.round(Number(value) * 100);
    this.set(key, (Number.isFinite(n) ? n : 0) as SettingsView[K]);
  }

  save(): void {
    const v = this.s();
    if (!v) { return; }
    this.busy.set(true);
    this.error.set(null);

    this.api.saveSettings(v).subscribe({
      next: saved => {
        this.s.set(this.blankPlaceholders(saved));
        this.busy.set(false);
        this.say('Settings saved');
        // Refresh the storefront's cached copy so the footer updates at once.
        this.publicSettings.settings.set(null);
        this.publicSettings.load();
      },
      error: err => {
        this.error.set(err.error?.message ?? 'Could not save settings.');
        this.busy.set(false);
      },
    });
  }

  goLive(mode: 'TEST' | 'LIVE'): void {
    this.busy.set(true);
    this.api.setPaymentMode(mode).subscribe({
      next: r => {
        this.set('paymentMode', r.paymentMode);
        this.busy.set(false);
        this.say('Payment mode set to ' + r.paymentMode);
      },
      error: err => {
        this.error.set(err.error?.message ?? 'Could not change the payment mode.');
        this.busy.set(false);
      },
    });
  }

  uploadLogo(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) { return; }

    this.busy.set(true);
    this.api.uploadLogo(file).subscribe({
      next: r => {
        this.set('logoPath', r.logoPath);
        this.busy.set(false);
        this.say('Logo uploaded');
        this.publicSettings.settings.set(null);
        this.publicSettings.load();
        input.value = '';
      },
      error: err => {
        this.error.set(err.error?.message ?? 'Could not upload that file.');
        this.busy.set(false);
      },
    });
  }

  /** NOT_SET is a backend sentinel; the form should show an empty box instead. */
  private blankPlaceholders(v: SettingsView): SettingsView {
    const clean = { ...v } as Record<string, unknown>;
    for (const [k, val] of Object.entries(clean)) {
      if (val === 'NOT_SET') {
        clean[k] = '';
      }
    }
    return clean as unknown as SettingsView;
  }

  private say(msg: string): void {
    this.flash.set(msg);
    setTimeout(() => this.flash.set(null), 2800);
  }
}
