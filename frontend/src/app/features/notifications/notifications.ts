import { Component, ChangeDetectionStrategy, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { NotificationService } from '../../core/notification.service';

@Component({
  selector: 'app-notifications',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, RouterLink],
  template: `
    <div class="container" style="max-width: 680px">
      <h2>Notifications</h2>
      @if (svc.items().length === 0) {
        <div class="card"><p class="muted">No notifications yet.</p></div>
      } @else {
        <div class="grid">
          @for (n of svc.items(); track n.id) {
            <div class="card notif" [class.unread]="!n.read">
              <div class="row">
                <span class="tag" [attr.data-type]="n.type">{{ n.type }}</span>
                <span class="spacer"></span>
                <span class="muted">{{ n.createdAt | date:'short' }}</span>
              </div>
              <strong>{{ n.title }}</strong>
              <p style="margin:0.25rem 0">{{ n.body }}</p>
              <div class="row">
                @if (n.link) { <a [routerLink]="n.link">View</a> }
                <span class="spacer"></span>
                @if (!n.read) { <button class="ghost" (click)="svc.markRead(n.id)">Mark read</button> }
              </div>
            </div>
          }
        </div>
      }
    </div>
  `,
  styles: [`.notif.unread { border-left: 3px solid var(--brand); }
    .tag { font-size: 0.7rem; font-weight: 700; color: var(--muted); }
    .tag[data-type="PROMO"] { color: var(--accent); }`],
})
export class Notifications {
  svc = inject(NotificationService);
  constructor() {
    this.svc.refresh().catch(() => {});
  }
}
