from fastapi import APIRouter, Query

from ..schemas import (
    ChatRequest,
    ChatResponse,
    ForecastResponse,
    PromoCopy,
    PromoCopyRequest,
    RecommendationResponse,
)
from ..services import chatbot, forecaster, promo_copy, recommender

router = APIRouter(prefix="/ai", tags=["ai"])


@router.post("/chat", response_model=ChatResponse)
def chat(req: ChatRequest) -> ChatResponse:
    """LangChain-powered customer-support chatbot."""
    return chatbot.chat(req)


@router.get("/recommendations", response_model=RecommendationResponse)
def recommendations(user_id: str | None = Query(default=None), limit: int = 5) -> RecommendationResponse:
    """Personalized + popularity-based product recommendations."""
    return recommender.recommend(user_id, limit)


@router.post("/promo-copy", response_model=PromoCopy)
def promo_copy_endpoint(req: PromoCopyRequest) -> PromoCopy:
    """Generate marketing copy for a promotional campaign."""
    return promo_copy.generate(req)


@router.get("/forecast", response_model=ForecastResponse)
def forecast(horizon_days: int = Query(default=7, ge=1, le=30)) -> ForecastResponse:
    """Daily demand forecast per product for production planning."""
    return forecaster.forecast(horizon_days)
