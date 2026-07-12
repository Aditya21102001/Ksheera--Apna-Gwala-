import { Injectable, computed, effect, signal } from '@angular/core';
import { CartItem, Product } from './models';

const CART_KEY = 'ksheera.cart';

/** Client-side cart as a signal store, persisted to localStorage. */
@Injectable({ providedIn: 'root' })
export class CartStore {
  private readonly _items = signal<CartItem[]>(this.restore());

  readonly items = this._items.asReadonly();
  readonly count = computed(() => this._items().reduce((n, i) => n + i.quantity, 0));
  readonly subtotal = computed(() =>
    this._items().reduce((sum, i) => sum + i.product.price * i.quantity, 0),
  );

  constructor() {
    // Persist on every change.
    effect(() => localStorage.setItem(CART_KEY, JSON.stringify(this._items())));
  }

  add(product: Product, qty = 1): void {
    this._items.update((items) => {
      const existing = items.find((i) => i.product.id === product.id);
      if (existing) {
        return items.map((i) =>
          i.product.id === product.id ? { ...i, quantity: i.quantity + qty } : i,
        );
      }
      return [...items, { product, quantity: qty }];
    });
  }

  setQty(productId: string, qty: number): void {
    if (qty <= 0) return this.remove(productId);
    this._items.update((items) =>
      items.map((i) => (i.product.id === productId ? { ...i, quantity: qty } : i)),
    );
  }

  remove(productId: string): void {
    this._items.update((items) => items.filter((i) => i.product.id !== productId));
  }

  clear(): void {
    this._items.set([]);
  }

  private restore(): CartItem[] {
    try {
      return JSON.parse(localStorage.getItem(CART_KEY) ?? '[]') as CartItem[];
    } catch {
      return [];
    }
  }
}
