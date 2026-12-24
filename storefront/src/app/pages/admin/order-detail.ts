import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AdminApiService, OrderDetail } from '../../core/admin-api.service';
import { MoneyPipe } from '../../core/money.pipe';

@Component({
  selector: 'app-admin-order-detail',
  imports: [RouterLink, FormsModule, MoneyPipe, DatePipe],
  templateUrl: './order-detail.html',
  styleUrl: './order-detail.css',
})
export class AdminOrderDetailPage implements OnInit {
  private readonly api = inject(AdminApiService);
  private readonly route = inject(ActivatedRoute);

  readonly order = signal<OrderDetail | null>(null);
  readonly loading = signal(true);
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  readonly flash = signal<string | null>(null);
  readonly statusNote = signal('');
  readonly notes = signal('');
  readonly upiNote = signal('');
  readonly origin = location.origin;

  private id = 0;

  ngOnInit(): void {
    this.id = Number(this.route.snapshot.paramMap.get('id'));
    this.load();
  }

  private load(): void {
    this.api.order(this.id).subscribe({
      next: o => { this.order.set(o); this.notes.set(o.adminNotes ?? ''); this.loading.set(false); },
      error: () => { this.error.set('Could not load this order.'); this.loading.set(false); },
    });
  }

  advance(status: string): void {
    this.busy.set(true);
    this.error.set(null);
    this.api.changeStatus(this.id, status, this.statusNote()).subscribe({
      next: o => {
        this.order.set(o);
        this.statusNote.set('');
        this.busy.set(false);
        this.say('Status updated to ' + this.label(status));
      },
      error: err => {
        this.error.set(err.error?.message ?? 'Could not update the status.');
        this.busy.set(false);
      },
    });
  }

  saveNotes(): void {
    this.api.saveNotes(this.id, this.notes()).subscribe(() => this.say('Notes saved'));
  }

  verifyUpi(received: boolean): void {
    this.busy.set(true);
    this.api.verifyUpi(this.id, received, this.upiNote()).subscribe({
      next: o => {
        this.order.set(o);
        this.busy.set(false);
        this.say(received ? 'Payment marked as received' : 'Payment marked as not received');
      },
      error: err => {
        this.error.set(err.error?.message ?? 'Could not record the verification.');
        this.busy.set(false);
      },
    });
  }

  copy(text: string, what: string): void {
    navigator.clipboard?.writeText(text).then(() => this.say(what + ' copied'));
  }

  copyAddress(): void {
    const o = this.order();
    if (o) {
      this.copy(`${o.address.labelBlock}\nMobile: ${o.address.mobile}`, 'Address');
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

  private say(msg: string): void {
    this.flash.set(msg);
    setTimeout(() => this.flash.set(null), 2600);
  }
}
