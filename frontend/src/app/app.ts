import { Component, ChangeDetectionStrategy, inject, effect, computed } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { CartStore } from './core/cart.store';
import { NotificationService } from './core/notification.service';
import { Chatbot } from './features/chatbot/chatbot';

@Component({
  selector: 'app-root',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Chatbot],
  template: `
    <header class="topbar">
      <div class="topbar-inner container">
        <a routerLink="/shop" class="brand">🥛 Ksheera</a>
        <nav class="links">
          <a routerLink="/shop" routerLinkActive="active">Shop</a>
          <a routerLink="/locate" routerLinkActive="active">Locate Us</a>
          @if (auth.isLoggedIn()) {
            <a routerLink="/orders" routerLinkActive="active">Orders</a>
          }
          @if (auth.isAdmin()) {
            <a routerLink="/admin" routerLinkActive="active">Admin</a>
          }
        </nav>
        <span class="spacer"></span>
        <a routerLink="/cart" class="icon-btn" title="Cart">
          🛒 @if (cart.count() > 0) { <span class="badge">{{ cart.count() }}</span> }
        </a>
        @if (auth.isLoggedIn()) {
          <a routerLink="/notifications" class="icon-btn" title="Notifications">
            🔔 @if (notify.unread() > 0) { <span class="badge">{{ notify.unread() }}</span> }
          </a>
          <span class="who">Hi, {{ firstName() }}</span>
          <button class="ghost" (click)="auth.logout()">Logout</button>
        } @else {
          <a routerLink="/login"><button class="ghost">Login</button></a>
        }
      </div>
    </header>

    <main>
      <router-outlet />
    </main>

    <app-chatbot />
  `,
  styles: [`
    .topbar { background: var(--card); border-bottom: 1px solid var(--border); position: sticky; top: 0; z-index: 100; }
    .topbar-inner { display: flex; align-items: center; gap: 1rem; }
    .brand { font-weight: 800; font-size: 1.25rem; color: var(--brand-dark); }
    .links { display: flex; gap: 1rem; }
    .links a.active { color: var(--brand); font-weight: 600; }
    .icon-btn { position: relative; font-size: 1.15rem; padding: 0.25rem 0.5rem; }
    .icon-btn .badge { position: absolute; top: -4px; right: -6px; }
    .who { font-size: 0.9rem; color: var(--muted); }
    main { min-height: calc(100vh - 60px); }
    @media (max-width: 640px) { .who { display: none; } }
  `],
})
export class App {
  auth = inject(AuthService);
  cart = inject(CartStore);
  notify = inject(NotificationService);

  readonly firstName = computed(() => this.auth.user()?.fullName?.split(' ')[0] ?? '');

  constructor() {
    // Refresh notifications whenever the user logs in (signal-driven).
    effect(() => {
      if (this.auth.isLoggedIn()) {
        this.notify.refresh().catch(() => {});
      }
    });
  }
}
