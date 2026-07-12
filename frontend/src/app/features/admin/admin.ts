import { Component, ChangeDetectionStrategy, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { AdminService } from './admin.service';
import { AiService } from '../../core/ai.service';
import { Order, OrderStatus } from '../../core/models';

const NEXT: Record<OrderStatus, OrderStatus[]> = {
  PLACED: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['PREPARING', 'CANCELLED'],
  PREPARING: ['OUT_FOR_DELIVERY', 'CANCELLED'],
  OUT_FOR_DELIVERY: ['DELIVERED', 'CANCELLED'],
  DELIVERED: [],
  CANCELLED: [],
};

@Component({
  selector: 'app-admin',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DecimalPipe, FormsModule],
  template: `
    <div class="container">
      <h2>Admin console</h2>
      <div class="row tabs">
        <button [class.ghost]="tab() !== 'orders'" (click)="tab.set('orders')">Orders</button>
        <button [class.ghost]="tab() !== 'promos'" (click)="tab.set('promos')">Promotions</button>
        <button [class.ghost]="tab() !== 'forecast'" (click)="loadForecast()">Demand forecast</button>
      </div>

      @switch (tab()) {
        @case ('orders') {
          <div class="grid">
            @for (o of orders(); track o.id) {
              <div class="card row">
                <div>
                  <strong>{{ o.orderNumber }}</strong>
                  <div class="muted">₹{{ o.total | number:'1.2-2' }} · {{ o.paymentMethod }}/{{ o.paymentStatus }}</div>
                </div>
                <span class="spacer"></span>
                <span class="pill">{{ label(o.status) }}</span>
                @for (ns of next(o.status); track ns) {
                  <button [class.danger]="ns === 'CANCELLED'" (click)="move(o, ns)">{{ label(ns) }}</button>
                }
              </div>
            } @empty { <p class="muted">No orders.</p> }
          </div>
        }

        @case ('promos') {
          <div class="grid" style="grid-template-columns: 1fr 1fr; align-items:start">
            <div class="card grid">
              <h3>Generate campaign copy (AI)</h3>
              <div><label>Occasion</label><input [(ngModel)]="occasion" placeholder="Diwali special" /></div>
              <div><label>Products (comma separated)</label><input [(ngModel)]="productsCsv" placeholder="Ghee, Paneer" /></div>
              <div><label>Tone</label><input [(ngModel)]="tone" placeholder="warm and festive" /></div>
              <button (click)="generate()" [disabled]="working()">✨ Generate copy</button>

              <hr />
              <div><label>Title</label><input [(ngModel)]="campaignTitle" /></div>
              <div><label>Body</label><textarea rows="3" [(ngModel)]="campaignBody"></textarea></div>
              <button (click)="broadcast()" [disabled]="working() || !campaignTitle">
                📣 Broadcast to all opted-in customers
              </button>
              @if (result()) { <p class="pill">{{ result() }}</p> }
            </div>

            <div class="card grid">
              <h3>Create promo code</h3>
              <div><label>Code</label><input [(ngModel)]="promoCode" placeholder="WELCOME10" /></div>
              <div class="row">
                <div><label>Type</label>
                  <select [(ngModel)]="promoType"><option>PERCENT</option><option>FLAT</option></select></div>
                <div><label>Value</label><input type="number" [(ngModel)]="promoValue" /></div>
              </div>
              <div><label>Min order (₹)</label><input type="number" [(ngModel)]="promoMin" /></div>
              <button (click)="createPromo()" [disabled]="working()">Create code</button>
              <hr />
              <h4>Existing codes</h4>
              @for (p of promos(); track p.id) {
                <div class="row"><span class="pill">{{ p.code }}</span>
                  <span class="muted">{{ p.type }} {{ p.value }}</span></div>
              }
            </div>
          </div>
        }

        @case ('forecast') {
          <div class="card">
            <h3>7-day demand forecast</h3>
            @if (forecast().length === 0) { <p class="muted">No historical data yet (place a few orders first).</p> }
            @for (p of forecast(); track p.product_id) {
              <div class="fc-row">
                <strong>{{ p.name }}</strong>
                <div class="row spark">
                  @for (pt of p.forecast; track pt.date) {
                    <div class="bar" [style.height.px]="20 + pt.predicted_quantity * 4"
                         [title]="pt.date + ': ' + pt.predicted_quantity"></div>
                  }
                </div>
              </div>
            }
          </div>
        }
      }
    </div>
  `,
  styles: [`.tabs { margin: 1rem 0; }
    .fc-row { padding: 0.5rem 0; border-bottom: 1px solid var(--border); }
    .spark { align-items: flex-end; height: 60px; gap: 4px; }
    .bar { width: 18px; background: var(--brand); border-radius: 3px 3px 0 0; }
    hr { border: none; border-top: 1px solid var(--border); width: 100%; }`],
})
export class Admin {
  private admin = inject(AdminService);
  private ai = inject(AiService);

  tab = signal<'orders' | 'promos' | 'forecast'>('orders');
  orders = signal<Order[]>([]);
  promos = signal<any[]>([]);
  forecast = signal<{ product_id: string; name: string; forecast: { date: string; predicted_quantity: number }[] }[]>([]);
  working = signal(false);
  result = signal('');

  // promo form
  occasion = '';
  productsCsv = '';
  tone = 'warm and inviting';
  campaignTitle = '';
  campaignBody = '';
  promoCode = '';
  promoType = 'PERCENT';
  promoValue = 10;
  promoMin = 200;

  constructor() {
    this.loadOrders();
    this.loadPromos();
  }

  private async loadOrders(): Promise<void> {
    this.orders.set(await firstValueFrom(this.admin.orders()));
  }
  private async loadPromos(): Promise<void> {
    this.promos.set(await firstValueFrom(this.admin.promos()));
  }

  async move(o: Order, status: OrderStatus): Promise<void> {
    const updated = await firstValueFrom(this.admin.transition(o.id, status));
    this.orders.update((xs) => xs.map((x) => (x.id === o.id ? updated : x)));
  }

  async generate(): Promise<void> {
    this.working.set(true);
    try {
      const products = this.productsCsv.split(',').map((s) => s.trim()).filter(Boolean);
      const copy = await firstValueFrom(this.ai.generatePromoCopy({ occasion: this.occasion, products, tone: this.tone }));
      this.campaignTitle = copy.title;
      this.campaignBody = copy.body;
    } finally {
      this.working.set(false);
    }
  }

  async broadcast(): Promise<void> {
    this.working.set(true);
    this.result.set('');
    try {
      const res = await firstValueFrom(this.admin.broadcast({ title: this.campaignTitle, body: this.campaignBody, link: '/shop' }));
      this.result.set(`Sent to ${res.recipients} customer(s).`);
    } finally {
      this.working.set(false);
    }
  }

  async createPromo(): Promise<void> {
    this.working.set(true);
    try {
      await firstValueFrom(this.admin.createPromo({
        code: this.promoCode, type: this.promoType, value: this.promoValue,
        minOrderAmount: this.promoMin, active: true,
      }));
      this.promoCode = '';
      await this.loadPromos();
    } finally {
      this.working.set(false);
    }
  }

  async loadForecast(): Promise<void> {
    this.tab.set('forecast');
    try {
      const res = await firstValueFrom(this.ai.forecast(7));
      this.forecast.set(res.products);
    } catch {
      this.forecast.set([]);
    }
  }

  next(s: OrderStatus): OrderStatus[] { return NEXT[s]; }
  label(s: string): string {
    return s.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
  }
}
