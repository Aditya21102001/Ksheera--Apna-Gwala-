import { Component, ChangeDetectionStrategy, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { CatalogService } from '../../core/catalog.service';
import { CartStore } from '../../core/cart.store';
import { AuthService } from '../../core/auth.service';
import { AiService, Recommendation } from '../../core/ai.service';
import { Product, ProductCategory } from '../../core/models';

const CATEGORIES: (ProductCategory | 'ALL')[] = [
  'ALL', 'MILK', 'CURD', 'PANEER', 'GHEE', 'BUTTER', 'BUTTERMILK', 'SWEETS',
];

@Component({
  selector: 'app-catalog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DecimalPipe, FormsModule],
  template: `
    <div class="container">
      <section class="hero card">
        <h1>Farm-fresh dairy, delivered daily 🐄</h1>
        <p class="muted">Milk, curd, paneer, ghee & more — straight from our farm to your door.</p>
      </section>

      @if (recs().length) {
        <section style="margin-top:1rem">
          <h3>Recommended for you</h3>
          <div class="row" style="flex-wrap:wrap">
            @for (r of recs(); track r.product_id) {
              <span class="pill">{{ r.name }} — {{ r.reason }}</span>
            }
          </div>
        </section>
      }

      <div class="filters row" style="margin:1rem 0; flex-wrap:wrap">
        @for (c of categories; track c) {
          <button [class.ghost]="category() !== c" (click)="selectCategory(c)">{{ c }}</button>
        }
        <span class="spacer"></span>
        <input placeholder="Search…" [(ngModel)]="query" (keyup.enter)="load()" style="max-width:220px" />
      </div>

      @if (loading()) {
        <p class="muted">Loading products…</p>
      } @else {
        <div class="grid products">
          @for (p of products(); track p.id) {
            <div class="card product">
              <div class="thumb">{{ emoji(p.category) }}</div>
              <div class="row">
                <strong>{{ p.name }}</strong>
                @if (p.featured) { <span class="badge">Popular</span> }
              </div>
              <p class="muted desc">{{ p.description }}</p>
              <div class="row">
                <span>₹{{ p.price | number:'1.2-2' }} <small class="muted">/ {{ p.unitLabel }}</small></span>
                <span class="spacer"></span>
                <button (click)="cart.add(p)">Add</button>
              </div>
            </div>
          } @empty {
            <p class="muted">No products found.</p>
          }
        </div>
      }
    </div>
  `,
  styles: [`
    .hero { background: var(--brand-light); border: none; }
    .products { grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); }
    .product { display: flex; flex-direction: column; gap: 0.5rem; }
    .thumb { font-size: 2.4rem; text-align: center; background: var(--brand-light); border-radius: 8px; padding: 0.75rem; }
    .desc { min-height: 2.6em; font-size: 0.85rem; margin: 0; }
  `],
})
export class Catalog {
  private catalog = inject(CatalogService);
  private ai = inject(AiService);
  private auth = inject(AuthService);
  cart = inject(CartStore);

  categories = CATEGORIES;
  category = signal<ProductCategory | 'ALL'>('ALL');
  query = '';
  products = signal<Product[]>([]);
  loading = signal(true);
  recs = signal<Recommendation[]>([]);

  constructor() {
    this.load();
    this.loadRecs();
  }

  async load(): Promise<void> {
    this.loading.set(true);
    const cat = this.category();
    try {
      this.products.set(
        await firstValueFrom(
          this.catalog.list({
            category: cat === 'ALL' ? undefined : cat,
            q: this.query.trim() || undefined,
          }),
        ),
      );
    } finally {
      this.loading.set(false);
    }
  }

  selectCategory(c: ProductCategory | 'ALL'): void {
    this.category.set(c);
    this.query = '';
    this.load();
  }

  private async loadRecs(): Promise<void> {
    try {
      const userId = this.auth.user()?.id;
      const res = await firstValueFrom(this.ai.recommendations(userId, 4));
      this.recs.set(res.recommendations);
    } catch {
      /* AI service optional */
    }
  }

  emoji(c: ProductCategory): string {
    return ({
      MILK: '🥛', CURD: '🍶', PANEER: '🧀', GHEE: '🫙',
      BUTTER: '🧈', CHEESE: '🧀', BUTTERMILK: '🥤', SWEETS: '🍮', OTHER: '🐄',
    } as Record<ProductCategory, string>)[c] ?? '🐄';
  }
}
