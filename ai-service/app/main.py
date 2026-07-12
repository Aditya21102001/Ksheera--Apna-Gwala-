from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from .config import settings
from .llm import llm_available
from .routers import ai

app = FastAPI(
    title=f"{settings.brand_name} AI Service",
    description="LangChain-powered chatbot, recommendations, promo copy, and demand forecasting.",
    version="0.1.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=[o.strip() for o in settings.cors_origins.split(",") if o.strip()],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(ai.router)


@app.get("/health")
def health() -> dict:
    return {
        "status": "ok",
        "model": settings.ai_model,
        "llm_configured": llm_available(),
    }
