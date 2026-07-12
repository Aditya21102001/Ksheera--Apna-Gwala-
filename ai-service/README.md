# Ksheera AI Service (Python · FastAPI · LangChain)

LangChain-powered microservice for the four AI features.

| Endpoint | Feature |
|----------|---------|
| `POST /ai/chat` | Customer-support chatbot |
| `GET  /ai/recommendations?user_id=&limit=` | Product recommendations |
| `POST /ai/promo-copy` | AI-generated promotion copy |
| `GET  /ai/forecast?horizon_days=` | Demand forecasting |
| `GET  /health` | Health + model/config check |

Uses `langchain-anthropic` (ChatAnthropic → official Anthropic SDK). Model defaults
to `claude-opus-4-8`; set `AI_MODEL=claude-sonnet-5` to lower cost. Sampling params
are intentionally not sent (rejected on Opus 4.8 / Sonnet 5).

## Run natively

```bash
cd ai-service
python -m venv .venv && source .venv/Scripts/activate   # Windows Git Bash
pip install -r requirements.txt

export ANTHROPIC_API_KEY=sk-ant-...
export DATABASE_URL=postgresql://ksheera:change_me_local@localhost:5432/ksheera
export AI_MODEL=claude-opus-4-8

uvicorn app.main:app --reload --port 8000
# Interactive docs: http://localhost:8000/docs
```

The service **degrades gracefully**: with no `ANTHROPIC_API_KEY`, chat and promo-copy
return sensible fallbacks; with no `DATABASE_URL`, recommendations/forecast return empty.
