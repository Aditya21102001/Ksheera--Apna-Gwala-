import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Product, ProductCategory } from './models';

@Injectable({ providedIn: 'root' })
export class CatalogService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  list(opts?: { category?: ProductCategory; q?: string }): Observable<Product[]> {
    let params = new HttpParams();
    if (opts?.category) params = params.set('category', opts.category);
    if (opts?.q) params = params.set('q', opts.q);
    return this.http.get<Product[]>(`${this.base}/catalog/products`, { params });
  }

  get(id: string): Observable<Product> {
    return this.http.get<Product>(`${this.base}/catalog/products/${id}`);
  }
}
