import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Order, OrderStatus, Product } from '../../core/models';

export interface ProductRequest {
  name: string; description?: string; category: string; price: number;
  unitLabel: string; imageUrl?: string; stockQuantity?: number;
  subscribable: boolean; featured: boolean; active?: boolean;
}

@Injectable({ providedIn: 'root' })
export class AdminService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  // Products
  products(): Observable<Product[]> { return this.http.get<Product[]>(`${this.base}/admin/products`); }
  createProduct(p: ProductRequest): Observable<Product> { return this.http.post<Product>(`${this.base}/admin/products`, p); }
  updateProduct(id: string, p: ProductRequest): Observable<Product> { return this.http.put<Product>(`${this.base}/admin/products/${id}`, p); }

  // Orders
  orders(status?: OrderStatus): Observable<Order[]> {
    const url = status ? `${this.base}/admin/orders?status=${status}` : `${this.base}/admin/orders`;
    return this.http.get<Order[]>(url);
  }
  transition(id: string, status: OrderStatus, note?: string): Observable<Order> {
    return this.http.patch<Order>(`${this.base}/admin/orders/${id}/status`, { status, note });
  }

  // Promotions
  promos(): Observable<any[]> { return this.http.get<any[]>(`${this.base}/admin/promos`); }
  createPromo(body: any): Observable<any> { return this.http.post(`${this.base}/admin/promos`, body); }
  generateCopy(body: { occasion?: string; products?: string[]; tone?: string }): Observable<{ title: string; body: string }> {
    return this.http.post<{ title: string; body: string }>(`${this.base}/admin/promos/generate-copy`, body);
  }
  broadcast(body: { title: string; body: string; link?: string }): Observable<{ recipients: number }> {
    return this.http.post<{ recipients: number }>(`${this.base}/admin/promos/broadcast`, body);
  }
}
