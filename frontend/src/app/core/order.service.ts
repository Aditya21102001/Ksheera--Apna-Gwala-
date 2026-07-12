import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { CheckoutSession, Order, PlaceOrderRequest } from './models';

@Injectable({ providedIn: 'root' })
export class OrderService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  place(body: PlaceOrderRequest): Observable<Order> {
    return this.http.post<Order>(`${this.base}/orders`, body);
  }

  myOrders(): Observable<Order[]> {
    return this.http.get<Order[]>(`${this.base}/orders`);
  }

  get(id: string): Observable<Order> {
    return this.http.get<Order>(`${this.base}/orders/${id}`);
  }

  cancel(id: string): Observable<Order> {
    return this.http.post<Order>(`${this.base}/orders/${id}/cancel`, {});
  }

  // ── Razorpay ──
  createCheckoutSession(orderId: string): Observable<CheckoutSession> {
    return this.http.post<CheckoutSession>(`${this.base}/payments/razorpay/order/${orderId}`, {});
  }

  verifyPayment(body: {
    razorpayOrderId: string;
    razorpayPaymentId: string;
    razorpaySignature: string;
  }): Observable<{ orderId: string; status: string; amount: number }> {
    return this.http.post<{ orderId: string; status: string; amount: number }>(
      `${this.base}/payments/razorpay/verify`,
      body,
    );
  }

  /** SSE stream of status + delivery-location events for live tracking. */
  trackStream(orderId: string): EventSource {
    return new EventSource(`${this.base}/orders/${orderId}/track`);
  }
}
