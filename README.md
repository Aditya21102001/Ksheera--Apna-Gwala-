# Ksheera 🐄 — Dairy Farm Ordering & Delivery Platform

Direct-from-farm dairy ordering, subscriptions, payments, live delivery tracking, and
AI-powered promotions — a Zomato-style experience for your dairy farm.

> **Brand name** "Ksheera" (Sanskrit: *milk*) is a placeholder — search/replace to rename.

## Monorepo layout

| Path          | Stack                                   | Responsibility |
|---------------|-----------------------------------------|----------------|
| `frontend/`   | Angular 22 (zoneless, signals), PWA     | Customer + admin web app |
| `backend/`    | Spring Boot 3 / Java 21                  | Core API: auth, catalog, orders, payments, delivery, notifications |
| `ai-service/` | Python 3.12, FastAPI, LangChain         | Chatbot, recommendations, promo copy, demand forecasting |
| `infra/`      | Docker Compose, DB init                 | Local dev orchestration |

## Core features

- **Catalog & subscriptions** — one-off orders and recurring milk/curd subscriptions.
- **Cart & checkout** — Razorpay (UPI/cards/netbanking) + Cash on Delivery.
- **Live order tracking** — order state machine with real-time status via WebSocket/SSE.
- **Delivery map** — Leaflet + OpenStreetMap farm locator and live delivery-agent tracking.
- **Notifications (Zomato-style)** — FCM web push + WhatsApp for order status & promotions.
- **AI (LangChain)** — support chatbot, product recommendations, auto-generated promo copy,
  daily demand forecasting.

## Order lifecycle (state machine)

```
PLACED → CONFIRMED → PREPARING → OUT_FOR_DELIVERY → DELIVERED
   │                                     
   └─→ CANCELLED   (+ payment: PENDING → PAID / FAILED / REFUNDED)
```
Every transition publishes a `NotificationEvent` → push + WhatsApp.

## Quick start (local dev)

Prereqs: Docker + Docker Compose. For running services natively you also need
JDK 21, Node 20+, and Python 3.12.

```bash
# 1. Copy env templates and fill in secrets (Razorpay keys, Firebase, etc.)
cp .env.example .env

# 2. Start infra (Postgres+PostGIS, Redis) + all three services
docker compose up --build

# App:        http://localhost:4200
# API:        http://localhost:8080/api
# AI service: http://localhost:8000/docs
```

See per-service READMEs in `backend/`, `frontend/`, `ai-service/` for running natively.

## Environment variables

All secrets live in `.env` (git-ignored). See `.env.example` for the full list:
Razorpay key/secret, Firebase service account, WhatsApp API token, JWT secret, DB creds.
