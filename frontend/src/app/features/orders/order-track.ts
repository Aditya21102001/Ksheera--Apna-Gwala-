import {
  Component, ChangeDetectionStrategy, inject, signal, input, effect,
  OnDestroy, ElementRef, viewChild,
} from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import * as L from 'leaflet';
import { firstValueFrom } from 'rxjs';
import { OrderService } from '../../core/order.service';
import { FarmService } from '../../core/farm.service';
import { Order, OrderStatus } from '../../core/models';

const STEPS: OrderStatus[] = ['PLACED', 'CONFIRMED', 'PREPARING', 'OUT_FOR_DELIVERY', 'DELIVERED'];

@Component({
  selector: 'app-order-track',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, DecimalPipe],
  template: `
    <div class="container" style="max-width: 820px">
      @if (order(); as o) {
        <div class="row">
          <h2>{{ o.orderNumber }}</h2>
          <span class="spacer"></span>
          @if (canCancel(o.status)) { <button class="danger" (click)="cancel()">Cancel order</button> }
        </div>

        <div class="card">
          <div class="timeline">
            @for (step of steps; track step; let i = $index) {
              <div class="step" [class.done]="reached(step)" [class.current]="o.status === step">
                <div class="dot">{{ reached(step) ? '✓' : i + 1 }}</div>
                <div class="lbl">{{ label(step) }}</div>
              </div>
            }
          </div>
          @if (o.status === 'CANCELLED') { <p class="error">This order was cancelled.</p> }
          <p class="muted">{{ message(o.status) }}</p>
        </div>

        <div class="card" style="margin-top:1rem; padding:0; overflow:hidden">
          <div #map class="map"></div>
        </div>

        <div class="card grid" style="margin-top:1rem">
          <h3>Items</h3>
          @for (it of o.items; track it.productName) {
            <div class="row"><span>{{ it.quantity }} × {{ it.productName }}</span>
              <span class="spacer"></span><span>₹{{ it.lineTotal | number:'1.2-2' }}</span></div>
          }
          <hr />
          <div class="row"><span>Subtotal</span><span class="spacer"></span><span>₹{{ o.subtotal | number:'1.2-2' }}</span></div>
          @if (o.discount > 0) { <div class="row"><span>Discount {{ o.appliedPromoCode ? '(' + o.appliedPromoCode + ')' : '' }}</span><span class="spacer"></span><span>−₹{{ o.discount | number:'1.2-2' }}</span></div> }
          <div class="row"><span>Delivery</span><span class="spacer"></span><span>{{ o.deliveryFee > 0 ? '₹' + (o.deliveryFee | number:'1.2-2') : 'FREE' }}</span></div>
          <div class="row"><strong>Total</strong><span class="spacer"></span><strong>₹{{ o.total | number:'1.2-2' }}</strong></div>
          <div class="row"><span class="muted">Payment</span><span class="spacer"></span>
            <span class="pill">{{ o.paymentMethod }} · {{ o.paymentStatus }}</span></div>
        </div>

        <h3 style="margin-top:1rem">Status history</h3>
        <div class="card grid">
          @for (e of o.statusHistory; track e.at) {
            <div class="row"><span>{{ label(e.status) }}</span><span class="spacer"></span>
              <span class="muted">{{ e.at | date:'short' }}</span></div>
          }
        </div>
      } @else {
        <p class="muted">Loading order…</p>
      }
    </div>
  `,
  styles: [`
    .timeline { display: flex; justify-content: space-between; gap: 0.25rem; }
    .step { flex: 1; text-align: center; position: relative; }
    .step:not(:last-child)::after { content: ''; position: absolute; top: 14px; left: 50%; width: 100%; height: 3px; background: var(--border); z-index: 0; }
    .step.done:not(:last-child)::after { background: var(--brand); }
    .dot { width: 30px; height: 30px; border-radius: 50%; background: var(--border); color: #fff; display: grid; place-items: center; margin: 0 auto 0.25rem; position: relative; z-index: 1; font-size: 0.85rem; }
    .step.done .dot { background: var(--brand); }
    .step.current .dot { background: var(--accent); color: #000; box-shadow: 0 0 0 4px rgba(249,168,37,0.3); }
    .lbl { font-size: 0.72rem; color: var(--muted); }
    .map { height: 320px; width: 100%; }
    hr { border: none; border-top: 1px solid var(--border); width: 100%; }
  `],
})
export class OrderTrack implements OnDestroy {
  id = input.required<string>();
  private svc = inject(OrderService);
  private farm = inject(FarmService);

  order = signal<Order | null>(null);
  steps = STEPS;

  private mapEl = viewChild<ElementRef<HTMLDivElement>>('map');
  private map?: L.Map;
  private agentMarker?: L.CircleMarker;
  private sse?: EventSource;

  constructor() {
    // Load order + open live stream whenever the id input is set.
    effect(() => {
      const id = this.id();
      if (id) this.init(id);
    });
    // The map container lives inside @if(order()), so it only exists after the order
    // loads. This effect re-runs when the viewChild signal resolves and inits the map then.
    effect(() => {
      const host = this.mapEl();
      if (host && !this.map) this.setupMap(host.nativeElement);
    });
  }

  private async init(id: string): Promise<void> {
    this.order.set(await firstValueFrom(this.svc.get(id)));
    this.openStream(id);
  }

  private async setupMap(el: HTMLDivElement): Promise<void> {
    if (this.map) return;
    const info = await firstValueFrom(this.farm.info());
    this.map = L.map(el).setView([info.latitude, info.longitude], 13);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '© OpenStreetMap', maxZoom: 19,
    }).addTo(this.map);

    // Farm marker.
    L.circleMarker([info.latitude, info.longitude], {
      radius: 10, color: '#2e7d32', fillColor: '#2e7d32', fillOpacity: 0.9,
    }).addTo(this.map).bindPopup(`🐄 ${info.name}`);

    // Delivery destination marker (if we have coordinates).
    const addr = this.order()?.deliveryAddress;
    if (addr?.latitude && addr?.longitude) {
      L.circleMarker([addr.latitude, addr.longitude], {
        radius: 9, color: '#1565c0', fillColor: '#1565c0', fillOpacity: 0.9,
      }).addTo(this.map).bindPopup('📍 Delivery address');
    }
  }

  private openStream(id: string): void {
    this.sse?.close();
    this.sse = this.svc.trackStream(id);

    this.sse.addEventListener('status', (ev: MessageEvent) => {
      const data = JSON.parse(ev.data) as { status: OrderStatus };
      // Re-fetch to get the updated history + payment fields.
      firstValueFrom(this.svc.get(id)).then((o) => this.order.set(o));
      void data;
    });

    this.sse.addEventListener('location', (ev: MessageEvent) => {
      const { lat, lng } = JSON.parse(ev.data) as { lat: number; lng: number };
      if (!this.map) return;
      if (!this.agentMarker) {
        this.agentMarker = L.circleMarker([lat, lng], {
          radius: 8, color: '#f9a825', fillColor: '#f9a825', fillOpacity: 1,
        }).addTo(this.map).bindPopup('🛵 Delivery agent');
      } else {
        this.agentMarker.setLatLng([lat, lng]);
      }
      this.map.panTo([lat, lng]);
    });
  }

  async cancel(): Promise<void> {
    const o = this.order();
    if (!o) return;
    this.order.set(await firstValueFrom(this.svc.cancel(o.id)));
  }

  reached(step: OrderStatus): boolean {
    const o = this.order();
    if (!o) return false;
    return o.statusHistory.some((e) => e.status === step);
  }

  canCancel(s: OrderStatus): boolean {
    return s === 'PLACED' || s === 'CONFIRMED' || s === 'PREPARING';
  }

  label(s: OrderStatus): string {
    return s.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
  }

  message(s: OrderStatus): string {
    return ({
      PLACED: "We've received your order! 🧾",
      CONFIRMED: 'Your order is confirmed. 🐄',
      PREPARING: "Fresh from the farm — we're packing your order. 📦",
      OUT_FOR_DELIVERY: 'Your order is out for delivery! 🛵',
      DELIVERED: 'Delivered. Enjoy your fresh dairy! ✅',
      CANCELLED: 'Your order has been cancelled.',
    } as Record<OrderStatus, string>)[s];
  }

  ngOnDestroy(): void {
    this.sse?.close();
    this.map?.remove();
  }
}
