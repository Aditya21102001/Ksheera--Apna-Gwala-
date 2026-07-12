import { Component, ChangeDetectionStrategy, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { CartStore } from '../../core/cart.store';
import { OrderService } from '../../core/order.service';
import { Address, PaymentMethod } from '../../core/models';

declare global {
  interface Window { Razorpay?: any; }
}

@Component({
  selector: 'app-checkout',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DecimalPipe, FormsModule],
  template: `
    <div class="container" style="max-width: 640px">
      <h2>Checkout</h2>

      <div class="card grid">
        <h3>Delivery address</h3>
        <div><label>Address line 1</label><input [(ngModel)]="addr.line1" /></div>
        <div><label>Landmark</label><input [(ngModel)]="addr.landmark" /></div>
        <div class="row">
          <div style="flex:2"><label>City</label><input [(ngModel)]="addr.city" /></div>
          <div style="flex:1"><label>Pincode</label><input [(ngModel)]="addr.pincode" /></div>
        </div>
        <div><label>Delivery slot (optional)</label>
          <input [(ngModel)]="slot" placeholder="e.g. Tomorrow 6–8 AM" /></div>
        <button class="ghost" (click)="useMyLocation()">
          📍 {{ addr.latitude ? 'Location captured ✓' : 'Use my current location' }}
        </button>
      </div>

      <div class="card grid" style="margin-top:1rem">
        <h3>Payment</h3>
        <label class="opt"><input type="radio" name="pm" value="RAZORPAY" [(ngModel)]="method" /> Pay online (UPI/Card/Netbanking)</label>
        <label class="opt"><input type="radio" name="pm" value="COD" [(ngModel)]="method" /> Cash on Delivery</label>
        <div class="row">
          <input placeholder="Promo code (e.g. WELCOME10)" [(ngModel)]="promo" style="max-width:220px" />
        </div>
      </div>

      <div class="card grid" style="margin-top:1rem">
        <div class="row"><span>Items ({{ cart.count() }})</span><span class="spacer"></span>
          <span>₹{{ cart.subtotal() | number:'1.2-2' }}</span></div>
        @if (error()) { <p class="error">{{ error() }}</p> }
        <button (click)="placeOrder()" [disabled]="loading() || cart.items().length === 0">
          {{ loading() ? 'Processing…' : (method === 'COD' ? 'Place order' : 'Pay & place order') }}
        </button>
      </div>
    </div>
  `,
  styles: [`.opt { display: flex; gap: 0.5rem; align-items: center; }
    .opt input { width: auto; }`],
})
export class Checkout {
  cart = inject(CartStore);
  private orders = inject(OrderService);
  private router = inject(Router);

  addr: Address = {};
  slot = '';
  promo = '';
  method: PaymentMethod = 'RAZORPAY';
  loading = signal(false);
  error = signal('');

  useMyLocation(): void {
    navigator.geolocation?.getCurrentPosition(
      (pos) => {
        this.addr.latitude = pos.coords.latitude;
        this.addr.longitude = pos.coords.longitude;
      },
      () => this.error.set('Could not get your location. You can enter the address manually.'),
    );
  }

  async placeOrder(): Promise<void> {
    if (!this.addr.line1 || !this.addr.city) {
      this.error.set('Please enter your delivery address.');
      return;
    }
    this.error.set('');
    this.loading.set(true);
    try {
      const order = await firstValueFrom(
        this.orders.place({
          items: this.cart.items().map((i) => ({ productId: i.product.id, quantity: i.quantity })),
          deliveryAddress: this.addr,
          paymentMethod: this.method,
          deliverySlot: this.slot || undefined,
          promoCode: this.promo.trim() || undefined,
        }),
      );

      if (this.method === 'COD') {
        this.cart.clear();
        this.router.navigate(['/orders', order.id]);
        return;
      }
      await this.payWithRazorpay(order.id);
    } catch (e: any) {
      this.error.set(e?.error?.detail ?? 'Could not place your order. Please try again.');
    } finally {
      this.loading.set(false);
    }
  }

  private async payWithRazorpay(orderId: string): Promise<void> {
    const session = await firstValueFrom(this.orders.createCheckoutSession(orderId));
    await this.loadRazorpayScript();

    const rzp = new window.Razorpay!({
      key: session.razorpayKeyId,
      amount: session.amountPaise,
      currency: session.currency,
      name: 'Ksheera Dairy',
      description: `Order ${session.orderNumber}`,
      order_id: session.razorpayOrderId,
      prefill: {
        name: session.customerName,
        email: session.customerEmail,
        contact: session.customerPhone,
      },
      theme: { color: '#2e7d32' },
      handler: async (resp: any) => {
        try {
          await firstValueFrom(
            this.orders.verifyPayment({
              razorpayOrderId: resp.razorpay_order_id,
              razorpayPaymentId: resp.razorpay_payment_id,
              razorpaySignature: resp.razorpay_signature,
            }),
          );
          this.cart.clear();
          this.router.navigate(['/orders', orderId]);
        } catch {
          this.error.set('Payment verification failed. Contact support if you were charged.');
        }
      },
    });
    rzp.open();
  }

  private loadRazorpayScript(): Promise<void> {
    if (window.Razorpay) return Promise.resolve();
    return new Promise((resolve, reject) => {
      const s = document.createElement('script');
      s.src = 'https://checkout.razorpay.com/v1/checkout.js';
      s.onload = () => resolve();
      s.onerror = () => reject(new Error('Failed to load Razorpay'));
      document.body.appendChild(s);
    });
  }
}
