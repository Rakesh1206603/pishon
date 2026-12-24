import { DatePipe } from '@angular/common';
import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AdminApiService, NotificationRow } from '../../core/admin-api.service';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-admin-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, DatePipe],
  templateUrl: './layout.html',
  styleUrl: './layout.css',
})
export class AdminLayout implements OnInit, OnDestroy {
  private readonly api = inject(AdminApiService);
  readonly auth = inject(AuthService);

  readonly unread = signal(0);
  readonly panelOpen = signal(false);
  readonly navOpen = signal(false);
  readonly notifications = signal<NotificationRow[]>([]);
  readonly soundOn = signal(this.readSound());

  /** Built here rather than in the template, which cannot parse \u{...} escapes. */
  readonly soundIcon = computed(() => (this.soundOn() ? '\u{1F514}' : '\u{1F515}'));

  private timer?: ReturnType<typeof setInterval>;
  private lastSeen = 0;

  ngOnInit(): void {
    this.poll();
    // Polling, not websockets - one request every 20s is cheap and needs no
    // extra infrastructure on a free-tier host.
    this.timer = setInterval(() => this.poll(), 20000);
  }

  ngOnDestroy(): void {
    if (this.timer) {
      clearInterval(this.timer);
    }
  }

  private poll(): void {
    this.api.unreadCount().subscribe({
      next: r => {
        if (r.unread > this.lastSeen && this.lastSeen !== 0) {
          this.chime();
        }
        this.lastSeen = r.unread;
        this.unread.set(r.unread);
      },
      error: () => { /* interceptor handles auth failures */ },
    });
  }

  togglePanel(): void {
    const next = !this.panelOpen();
    this.panelOpen.set(next);
    if (next) {
      this.api.notifications().subscribe(r => {
        this.notifications.set(r.rows);
        this.unread.set(r.unread);
      });
    }
  }

  markAllRead(): void {
    this.api.markAllRead().subscribe(() => {
      this.unread.set(0);
      this.lastSeen = 0;
      this.notifications.update(rows => rows.map(n => ({ ...n, read: true })));
    });
  }

  openOrder(n: NotificationRow): void {
    if (!n.read) {
      this.api.markRead(n.id).subscribe(() => this.unread.update(u => Math.max(0, u - 1)));
    }
    this.panelOpen.set(false);
  }

  toggleSound(): void {
    const next = !this.soundOn();
    this.soundOn.set(next);
    try { localStorage.setItem('pishon.admin.sound', String(next)); } catch { /* ignore */ }
  }

  /** Short tone via WebAudio, so no audio file has to be shipped or hosted. */
  private chime(): void {
    if (!this.soundOn()) {
      return;
    }
    try {
      const Ctx = window.AudioContext ?? (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      const ctx = new Ctx();
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(880, ctx.currentTime);
      osc.frequency.setValueAtTime(1174, ctx.currentTime + 0.12);
      gain.gain.setValueAtTime(0.0001, ctx.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.18, ctx.currentTime + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + 0.45);
      osc.connect(gain).connect(ctx.destination);
      osc.start();
      osc.stop(ctx.currentTime + 0.46);
    } catch {
      // Browsers block audio until the user interacts with the page; the badge
      // is the reliable signal, the sound is a bonus.
    }
  }

  private readSound(): boolean {
    try { return localStorage.getItem('pishon.admin.sound') !== 'false'; } catch { return true; }
  }
}
