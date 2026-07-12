import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthResponse, User } from './models';

const TOKEN_KEY = 'ksheera.accessToken';
const REFRESH_KEY = 'ksheera.refreshToken';
const USER_KEY = 'ksheera.user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  // Signal-based session state.
  readonly user = signal<User | null>(this.readUser());
  readonly token = signal<string | null>(localStorage.getItem(TOKEN_KEY));

  readonly isLoggedIn = computed(() => !!this.token());
  readonly isAdmin = computed(() => this.user()?.role === 'ADMIN');
  readonly isAgent = computed(() => this.user()?.role === 'DELIVERY_AGENT');

  async register(body: { email: string; phone: string; password: string; fullName: string }): Promise<void> {
    const res = await firstValueFrom(this.http.post<AuthResponse>(`${this.base}/auth/register`, body));
    this.persist(res);
  }

  async login(email: string, password: string): Promise<void> {
    const res = await firstValueFrom(this.http.post<AuthResponse>(`${this.base}/auth/login`, { email, password }));
    this.persist(res);
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_KEY);
    localStorage.removeItem(USER_KEY);
    this.token.set(null);
    this.user.set(null);
  }

  private refreshing: Promise<boolean> | null = null;

  /** Refreshes the access token using the stored refresh token. De-duplicates
   *  concurrent calls (many simultaneous 401s) into a single in-flight request. */
  tryRefresh(): Promise<boolean> {
    if (this.refreshing) return this.refreshing;
    const rt = localStorage.getItem(REFRESH_KEY);
    if (!rt) return Promise.resolve(false);
    this.refreshing = (async () => {
      try {
        const res = await firstValueFrom(
          this.http.post<AuthResponse>(`${this.base}/auth/refresh`, { refreshToken: rt }),
        );
        this.persist(res);
        return true;
      } catch {
        return false;
      } finally {
        this.refreshing = null;
      }
    })();
    return this.refreshing;
  }

  private persist(res: AuthResponse): void {
    localStorage.setItem(TOKEN_KEY, res.accessToken);
    localStorage.setItem(REFRESH_KEY, res.refreshToken);
    localStorage.setItem(USER_KEY, JSON.stringify(res.user));
    this.token.set(res.accessToken);
    this.user.set(res.user);
  }

  private readUser(): User | null {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? (JSON.parse(raw) as User) : null;
  }
}
