import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../environments/environment';
import { Notification } from './models';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  readonly items = signal<Notification[]>([]);
  readonly unread = signal<number>(0);

  async refresh(): Promise<void> {
    const [list, count] = await Promise.all([
      firstValueFrom(this.http.get<Notification[]>(`${this.base}/notifications`)),
      firstValueFrom(this.http.get<{ count: number }>(`${this.base}/notifications/unread-count`)),
    ]);
    this.items.set(list);
    this.unread.set(count.count);
  }

  async markRead(id: string): Promise<void> {
    await firstValueFrom(this.http.post(`${this.base}/notifications/${id}/read`, {}));
    this.items.update((xs) => xs.map((n) => (n.id === id ? { ...n, read: true } : n)));
    this.unread.update((n) => Math.max(0, n - 1));
  }

  async registerDeviceToken(token: string): Promise<void> {
    await firstValueFrom(
      this.http.post(`${this.base}/notifications/device-token`, { token, platform: 'WEB' }),
    );
  }
}
