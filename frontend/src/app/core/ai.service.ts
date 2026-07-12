import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface ChatTurn { role: 'user' | 'assistant'; content: string; }
export interface Recommendation { product_id: string; name: string; reason: string; }

@Injectable({ providedIn: 'root' })
export class AiService {
  private http = inject(HttpClient);
  private base = environment.aiBaseUrl;

  chat(message: string, history: ChatTurn[]): Observable<{ reply: string }> {
    return this.http.post<{ reply: string }>(`${this.base}/ai/chat`, { message, history });
  }

  recommendations(userId?: string, limit = 5): Observable<{ recommendations: Recommendation[] }> {
    let params = new HttpParams().set('limit', limit);
    if (userId) params = params.set('user_id', userId);
    return this.http.get<{ recommendations: Recommendation[] }>(
      `${this.base}/ai/recommendations`,
      { params },
    );
  }

  generatePromoCopy(body: { occasion?: string; products?: string[]; tone?: string }) {
    return this.http.post<{ title: string; body: string }>(`${this.base}/ai/promo-copy`, body);
  }

  forecast(horizonDays = 7) {
    const params = new HttpParams().set('horizon_days', horizonDays);
    return this.http.get<{
      horizon_days: number;
      products: { product_id: string; name: string; forecast: { date: string; predicted_quantity: number }[] }[];
    }>(`${this.base}/ai/forecast`, { params });
  }
}
