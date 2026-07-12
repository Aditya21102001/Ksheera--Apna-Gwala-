# Ksheera Frontend (Angular 22 · zoneless · signals)

Customer + admin PWA. No zone.js — change detection is driven entirely by signals
(`provideZonelessChangeDetection()`), and every component uses
`ChangeDetectionStrategy.OnPush`.

## Run natively

```bash
cd frontend
npm install
npm start          # http://localhost:4200
```

Point the app at your services in `src/environments/environment.ts`
(`apiBaseUrl`, `aiBaseUrl`, `razorpayKeyId`).

## Structure

| Path | Role |
|------|------|
| `core/` | Signal-based services (auth, cart, catalog, orders, notifications, AI, farm), JWT interceptor, guards, models |
| `features/catalog` | Storefront + AI recommendations |
| `features/cart` · `features/checkout` | Cart signal store + Razorpay checkout |
| `features/orders` | Order list + live tracking (SSE + Leaflet map) |
| `features/farm` | Farm locator map (Leaflet + OpenStreetMap) |
| `features/notifications` | In-app notification inbox |
| `features/chatbot` | Floating LangChain-powered support chat |
| `features/admin` | Order ops, AI promo copy + broadcast, demand forecast |

## Key patterns

- **Signals everywhere** — `signal()`, `computed()`, `effect()`; no `NgZone`.
- **New control flow** — `@if` / `@for` / `@switch` in templates.
- **Standalone components** — no NgModules; routes lazy-load each feature.
- **Live tracking** — `EventSource` (SSE) from the backend streams status + delivery
  GPS to the Leaflet map.

## Demo accounts (seeded by the backend)

| Role | Email | Password |
|------|-------|----------|
| Customer | `customer@ksheera.local` | `password12345` |
| Admin | `admin@ksheera.local` | `password12345` |
| Delivery agent | `agent@ksheera.local` | `password12345` |
