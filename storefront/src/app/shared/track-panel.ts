import { Component, inject, input, output, signal, effect } from '@angular/core';
import { I18nService } from '../core/i18n.service';

/** The gold tracking block, shared by the home page and /track. */
@Component({
  selector: 'app-track-panel',
  template: `
    <section class="gold">
      <div class="box sec wrap">
        <div class="head">
          @if (main()) { <h1 class="h2">{{ i18n.t('track.title') }}</h1> }
          @else { <h2 class="h2">{{ i18n.t('track.title') }}</h2> }
          <p>{{ i18n.t('track.intro') }}</p>
        </div>
        <div class="body">
          <form (submit)="send($event)" novalidate>
            <label for="track-code">{{ i18n.t('track.label') }}</label>
            <div class="row">
              <input id="track-code" class="inp" autocomplete="off" [value]="value()"
                     (input)="type($event)" [placeholder]="i18n.t('track.placeholder')"
                     [attr.aria-invalid]="missing()" />
              <button type="submit" class="bx bx-green" [disabled]="busy()">
                {{ busy() ? i18n.t('track.checking') : i18n.t('track.button') }}
              </button>
            </div>
            @if (missing()) { <p class="need" role="alert">{{ i18n.t('track.empty') }}</p> }
          </form>
          <ng-content />
        </div>
      </div>
    </section>
  `,
  styles: [`
    .gold { background: var(--gold); color: var(--ink); }
    .wrap { display: flex; flex-wrap: wrap; gap: 32px 72px; align-items: flex-start; }
    .head { flex: 1 1 340px; display: flex; flex-direction: column; gap: 14px; }
    .head p { max-width: 420px; }
    .body { flex: 2 1 480px; min-width: 0; display: flex; flex-direction: column; gap: 32px; }
    form { display: flex; flex-direction: column; gap: 10px; }
    label, .need { font-weight: 700; }
    .row { display: flex; flex-wrap: wrap; gap: 10px; }
    .row .inp { flex: 1 1 240px; width: auto; height: 64px; padding: 0 18px; }
    .row .bx { min-height: 64px; }
    @media (max-width: 859px) { .head, .body { flex-basis: 100%; } }
  `],
})
export class TrackPanelComponent {
  readonly i18n = inject(I18nService);

  readonly code = input('');
  readonly busy = input(false);
  /** True on /track, where this is the page heading. */
  readonly main = input(false);
  readonly track = output<string>();

  readonly value = signal('');
  readonly missing = signal(false);

  constructor() {
    effect(() => this.value.set(this.code()));
  }

  type(event: Event): void {
    this.value.set((event.target as HTMLInputElement).value);
    this.missing.set(false);
  }

  send(event: Event): void {
    event.preventDefault();
    const code = this.value().trim();
    if (!code) {
      this.missing.set(true);
      return;
    }
    this.track.emit(code);
  }
}
