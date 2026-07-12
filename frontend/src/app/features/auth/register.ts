import { Component, ChangeDetectionStrategy, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-register',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="container" style="max-width: 460px">
      <div class="card grid" style="margin-top: 2rem">
        <h2>Create your account</h2>
        <div>
          <label>Full name</label>
          <input [(ngModel)]="fullName" />
        </div>
        <div>
          <label>Email</label>
          <input type="email" [(ngModel)]="email" />
        </div>
        <div>
          <label>Phone (with country code, e.g. 9198…)</label>
          <input [(ngModel)]="phone" />
        </div>
        <div>
          <label>Password (min 8 chars)</label>
          <input type="password" [(ngModel)]="password" />
        </div>
        @if (error()) { <p class="error">{{ error() }}</p> }
        <button (click)="submit()" [disabled]="loading()">
          {{ loading() ? 'Creating…' : 'Create account' }}
        </button>
        <p class="muted">Already have an account? <a routerLink="/login">Sign in</a></p>
      </div>
    </div>
  `,
})
export class Register {
  private auth = inject(AuthService);
  private router = inject(Router);

  fullName = '';
  email = '';
  phone = '';
  password = '';
  loading = signal(false);
  error = signal('');

  async submit(): Promise<void> {
    this.error.set('');
    this.loading.set(true);
    try {
      await this.auth.register({
        fullName: this.fullName.trim(),
        email: this.email.trim(),
        phone: this.phone.trim(),
        password: this.password,
      });
      this.router.navigate(['/shop']);
    } catch (e: any) {
      this.error.set(e?.error?.detail ?? 'Registration failed. Try a different email/phone.');
    } finally {
      this.loading.set(false);
    }
  }
}
