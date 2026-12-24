import { Injectable, inject, signal } from '@angular/core';
import { ApiService } from './api.service';
import { PublicSettings } from './models';

/** Loaded once and shared, since header, footer and checkout all need it. */
@Injectable({ providedIn: 'root' })
export class SettingsService {
  private readonly api = inject(ApiService);

  readonly settings = signal<PublicSettings | null>(null);
  readonly loadFailed = signal(false);

  load(): void {
    if (this.settings()) {
      return;
    }
    this.api.settings().subscribe({
      next: s => this.settings.set(s),
      error: () => this.loadFailed.set(true),
    });
  }
}
