import { Component, ChangeDetectionStrategy, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { OrderService } from '../../core/order.service';
import { Order } from '../../core/models';

@Component({
  selector: 'app-order-list',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, DecimalPipe, RouterLink],
  template: `
    <div class="container" style="max-width: 760px">
      <h2>Your orders</h2>
      @if (loading()) {
        <p class="muted">Loading…</p>
      } @else if (orders().length === 0) {
        <div class="card"><p class="muted">You haven't placed any orders yet.</p></div>
      } @else {
        <div class="grid">
          @for (o of orders(); track o.id) {
            <a class="card row order" [routerLink]="['/orders', o.id]">
              <div>
                <strong>{{ o.orderNumber }}</strong>
                <div class="muted">{{ o.createdAt | date:'medium' }} · {{ o.items.length }} item(s)</div>
              </div>
              <span class="spacer"></span>
              <span class="pill" [class.done]="o.status === 'DELIVERED'"
                    [class.cancel]="o.status === 'CANCELLED'">{{ label(o.status) }}</span>
              <strong>₹{{ o.total | number:'1.2-2' }}</strong>
            </a>
          }
        </div>
      }
    </div>
  `,
  styles: [`.order { text-decoration: none; color: inherit; }
    .order:hover { border-color: var(--brand); }
    .pill.done { background: #c8e6c9; color: var(--brand-dark); }
    .pill.cancel { background: #ffcdd2; color: var(--danger); }`],
})
export class OrderList {
  private svc = inject(OrderService);
  orders = signal<Order[]>([]);
  loading = signal(true);

  constructor() {
    firstValueFrom(this.svc.myOrders())
      .then((o) => this.orders.set(o))
      .finally(() => this.loading.set(false));
  }

  label(s: string): string {
    return s.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
  }
}
