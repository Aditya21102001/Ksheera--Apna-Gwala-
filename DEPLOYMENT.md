# Ksheera — Deployment Guide (Neon · Render · Vercel)

Deploy the whole platform on free tiers:

| Component | Platform | Why |
|-----------|----------|-----|
| PostgreSQL | **Neon** | Serverless Postgres, generous free tier, SSL by default |
| Spring Boot API | **Render** (Docker web service) | Free Docker hosting, health checks, SSE works |
| Python AI service | **Render** (Docker web service) | Same |
| Angular PWA | **Vercel** | Best static/SPA hosting, instant CDN |

```
  Browser ──► Vercel (Angular PWA)
                 │  REST + SSE            │ direct REST
                 ▼                        ▼
        Render: ksheera-backend ──►  Render: ksheera-ai
                 │                        │
                 └──────────► Neon Postgres ◄────────┘
   External: Razorpay · Firebase FCM · WhatsApp Cloud API · OpenStreetMap tiles
```

> The app **boots and works with zero external credentials** — payments, FCM, WhatsApp
> and AI all degrade gracefully. Add credentials only for the features you want live.

The three code repos already contain everything needed: `render.yaml` (Render Blueprint),
`frontend/vercel.json`, Dockerfiles, and a production Angular environment. Follow the steps
in order.

---

## 0. Prerequisites

- Push this repo to GitHub/GitLab (Render + Vercel deploy from a git remote):
  ```bash
  git commit -m "Ksheera dairy platform"
  git remote add origin <your-repo-url>
  git push -u origin main
  ```
- Accounts: [neon.tech](https://neon.tech), [render.com](https://render.com), [vercel.com](https://vercel.com).
- (Optional) Razorpay, Firebase, WhatsApp Cloud API, Anthropic API key.

---

## 1. Neon — PostgreSQL

1. Create a project (choose a region near your users, e.g. AWS `ap-southeast-1` Singapore).
2. In **Dashboard → Connection Details**, copy the **pooled** connection string
   (the host contains `-pooler`). It looks like:
   ```
   postgresql://ksheera_owner:npg_XXXX@ep-cool-name-123456-pooler.ap-southeast-1.aws.neon.tech/ksheera?sslmode=require
   ```
3. Derive the two forms you'll paste into Render:

   **For the Spring backend (JDBC):**
   | Variable | Value |
   |----------|-------|
   | `SPRING_DATASOURCE_URL` | `jdbc:postgresql://ep-cool-name-123456-pooler.ap-southeast-1.aws.neon.tech/ksheera?sslmode=require` |
   | `SPRING_DATASOURCE_USERNAME` | `ksheera_owner` |
   | `SPRING_DATASOURCE_PASSWORD` | `npg_XXXX` |

   **For the AI service (SQLAlchemy):** use the raw string as-is →
   `DATABASE_URL = postgresql://ksheera_owner:npg_XXXX@ep-...-pooler.../ksheera?sslmode=require`

No manual schema step: on first boot the backend creates all tables (Hibernate
`ddl-auto=update`) and seeds demo data. No PostGIS/extensions required.

---

## 2. Render — backend + AI service (via Blueprint)

1. **New → Blueprint**, select this repo. Render reads [`render.yaml`](render.yaml) and
   proposes two services: `ksheera-backend` and `ksheera-ai`.
2. Click **Apply**. `JWT_SECRET` is auto-generated; other secrets are left blank.
3. Open **ksheera-backend → Environment** and set:
   - `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` (from Neon)
   - `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` (Razorpay dashboard)
   - `CORS_ALLOWED_ORIGINS` → your Vercel URL (fill after step 3; e.g. `https://ksheera.vercel.app`)
   - `AI_SERVICE_URL` → the AI service URL (fill after it deploys; `https://ksheera-ai.onrender.com`)
   - *(optional)* `WHATSAPP_PHONE_NUMBER_ID`, `WHATSAPP_ACCESS_TOKEN`
   - *(optional, FCM)* add a **Secret File** named `firebase-serviceAccount.json` (paste the
     service-account JSON), then set `FIREBASE_CREDENTIALS=/etc/secrets/firebase-serviceAccount.json`
4. Open **ksheera-ai → Environment** and set:
   - `DATABASE_URL` (Neon raw string)
   - *(optional)* `ANTHROPIC_API_KEY` — without it, chat/promo-copy return safe fallbacks
   - `CORS_ORIGINS` → `https://<your-app>.vercel.app,https://ksheera-backend.onrender.com`
5. **Manual Deploy → Clear build cache & deploy** both services once all vars are set.
6. Verify:
   - `https://ksheera-backend.onrender.com/api/actuator/health` → `{"status":"UP"}`
   - `https://ksheera-ai.onrender.com/health` → `{"status":"ok", ...}`

> **Free-tier note:** Render free web services **sleep after ~15 min idle** and cold-start in
> ~30–60 s. The SSE live-tracking reconnects automatically after a cold start. For an
> always-on demo, upgrade to the Starter plan or ping the health URL periodically.

---

## 3. Vercel — Angular PWA

1. Before deploying, edit [`frontend/src/environments/environment.production.ts`](frontend/src/environments/environment.production.ts):
   ```ts
   apiBaseUrl: 'https://ksheera-backend.onrender.com/api',
   aiBaseUrl:  'https://ksheera-ai.onrender.com',
   razorpayKeyId: 'rzp_test_xxx',   // your Razorpay key id
   ```
   Commit & push.
2. **Vercel → New Project → Import** this repo. Set **Root Directory = `frontend`**.
   `frontend/vercel.json` supplies the build command, output dir (`dist/ksheera/browser`),
   and the SPA rewrite — no other config needed. (If Vercel's Node is < 20.19, set the
   project's Node version to 22 in Settings; `package.json` `engines` already requests it.)
3. **Deploy.** Note the URL, e.g. `https://ksheera.vercel.app`.
4. Go back and set the backend `CORS_ALLOWED_ORIGINS` and AI `CORS_ORIGINS` to this URL,
   then redeploy those two Render services (or just save env — Render auto-redeploys).

---

## 4. Razorpay webhook (only if using online payments)

In the Razorpay dashboard → **Settings → Webhooks → Add**:
- URL: `https://ksheera-backend.onrender.com/api/payments/webhook`
- Secret: the same value you put in `RAZORPAY_WEBHOOK_SECRET`
- Events: `payment.captured`, `payment.failed`

---

## 5. Smoke test

1. Open the Vercel URL. Register, or log in with a seeded account
   (`customer@ksheera.local` / `password12345`).
2. Add products → checkout with **Cash on Delivery** → you land on the live-tracking page
   with the farm map.
3. Log in as `admin@ksheera.local` → **Admin → Orders** → advance the order status; watch
   the customer's tracking timeline update in real time (SSE).
4. **Admin → Promotions** → generate AI copy → broadcast (needs `ANTHROPIC_API_KEY` for real copy).
5. **Locate Us** → map loads farm + your location.

---

## 6. Production hardening checklist (do before real traffic)

- [ ] **Schema migrations**: flip `JPA_DDL_AUTO=validate` + `FLYWAY_ENABLED=true` and add
      migrations under `backend/src/main/resources/db/migration` instead of `ddl-auto=update`.
- [ ] **Lock down the AI service**: `/ai/*` is currently public (browser calls it directly).
      Add an API key/rate limit, or proxy it through the authenticated backend, to avoid abuse
      of your Anthropic quota.
- [ ] **Custom domains + HTTPS** on Vercel and Render (both provide free certs).
- [ ] **Neon**: create a non-owner role with least privilege for the app.
- [ ] **Secrets rotation**: rotate `JWT_SECRET`, Razorpay, and DB creds; never commit `.env`.
- [ ] **Move Razorpay to live keys** and complete KYC.
- [ ] **FCM web push last mile**: add the Firebase JS SDK + `firebase-messaging-sw.js` on the
      frontend to actually obtain browser push tokens (backend send path is already wired).

---

## Environment variable reference

### Backend (Render: ksheera-backend)
| Var | Required | Notes |
|-----|----------|-------|
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` | ✅ | Neon (JDBC) |
| `JWT_SECRET` | ✅ | auto-generated by Render |
| `CORS_ALLOWED_ORIGINS` | ✅ | Vercel URL(s), comma-separated |
| `RAZORPAY_KEY_ID` / `_KEY_SECRET` / `_WEBHOOK_SECRET` | for payments | |
| `AI_SERVICE_URL` | for admin AI copy | AI service URL |
| `FIREBASE_CREDENTIALS` | for push | path to Render Secret File |
| `WHATSAPP_PHONE_NUMBER_ID` / `_ACCESS_TOKEN` | for WhatsApp | |
| `FARM_LAT` / `FARM_LNG` / `FARM_ADDRESS` | optional | map marker |
| `PORT` | — | injected by Render; app binds to it |

### AI service (Render: ksheera-ai)
| Var | Required | Notes |
|-----|----------|-------|
| `DATABASE_URL` | for recs/forecast | Neon (raw postgresql://) |
| `ANTHROPIC_API_KEY` | for chat/promo copy | falls back if unset |
| `AI_MODEL` | optional | `claude-opus-4-8` (default) or `claude-sonnet-5` |
| `CORS_ORIGINS` | ✅ | Vercel + backend URLs |

### Frontend (Vercel — build-time, in `environment.production.ts`)
`apiBaseUrl`, `aiBaseUrl`, `razorpayKeyId`.
