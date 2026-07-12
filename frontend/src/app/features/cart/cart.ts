import { Component, ChangeDetectionStrategy, inject } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CartStore } from '../../core/cart.store';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-cart',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DecimalPipe, RouterLink],
  template: `
    <div class="container" style="max-width: 720px">
      <h2>Your cart</h2>
      @if (cart.items().length === 0) {
        <div class="card">
          <p class="muted">Your cart is empty.</p>
          <a routerLink="/shop"><button>Browse products</button></a>
        </div>
      } @else {
        <div class="card grid">
          @for (item of cart.items(); track item.product.id) {
            <div class="row line">
              <div>
                <strong>{{ item.product.name }}</strong>
                <div class="muted">₹{{ item.product.price | number:'1.2-2' }} / {{ item.product.unitLabel }}</div>
              </div>
              <span class="spacer"></span>
              <div class="qty row">
                <button class="ghost" (click)="cart.setQty(item.product.id, item.quantity - 1)">−</button>
                <span>{{ item.quantity }}</span>
                <button class="ghost" (click)="cart.setQty(item.product.id, item.quantity + 1)">+</button>
              </div>
              <strong style="width:90px; text-align:right">
                ₹{{ item.product.price * item.quantity | number:'1.2-2' }}
              </strong>
              <button class="danger" (click)="cart.remove(item.product.id)">✕</button>
            </div>
          }
          <hr />
          <div class="row">
            <strong>Subtotal</strong>
            <span class="spacer"></span>
            <strong>₹{{ cart.subtotal() | number:'1.2-2' }}</strong>
          </div>
          @if (auth.isLoggedIn()) {
            <a routerLink="/checkout"><button style="width:100%">Proceed to checkout</button></a>
          } @else {
            <a routerLink="/login"><button style="width:100%">Login to checkout</button></a>
          }
        </div>
      }
    </div>
  `,
  styles: [`
    .line { padding: 0.5rem 0; border-bottom: 1px solid var(--border); }
    .qty span { min-width: 1.5rem; text-align: center; }
    hr { border: none; border-top: 1px solid var(--border); width: 100%; }
  `],
})
export class Cart {
  cart = inject(CartStore);
  auth = inject(AuthService);
}
