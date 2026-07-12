import { Component, ChangeDetectionStrategy, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-login',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="container" style="max-width: 420px">
      <div class="card grid" style="margin-top: 2rem">
        <h2>Welcome back</h2>
        <div>
          <label>Email</label>
          <input type="email" [(ngModel)]="email" autocomplete="email" />
        </div>
        <div>
          <label>Password</label>
          <input type="password" [(ngModel)]="password" autocomplete="current-password" />
        </div>
        @if (error()) { <p class="error">{{ error() }}</p> }
        <button (click)="submit()" [disabled]="loading()">
          {{ loading() ? 'Signing in…' : 'Sign in' }}
        </button>
        <p class="muted">New here? <a routerLink="/register">Create an account</a></p>
        <p class="muted" style="font-size:0.8rem">Demo: customer&#64;ksheera.local / password12345</p>
      </div>
    </div>
  `,
})
export class Login {
  private auth = inject(AuthService);
  private router = inject(Router);

  email = '';
  password = '';
  loading = signal(false);
  error = signal('');

  async submit(): Promise<void> {
    this.error.set('');
    this.loading.set(true);
    try {
      await this.auth.login(this.email.trim(), this.password);
      this.router.navigate(['/shop']);
    } catch {
      this.error.set('Invalid email or password.');
    } finally {
      this.loading.set(false);
    }
  }
}
