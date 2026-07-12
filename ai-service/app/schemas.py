from typing import List, Optional

from pydantic import BaseModel, Field


# ── Chatbot ──────────────────────────────────────────────
class ChatMessage(BaseModel):
    role: str = Field(description="'user' or 'assistant'")
    content: str


class ChatRequest(BaseModel):
    message: str
    history: List[ChatMessage] = Field(default_factory=list)


class ChatResponse(BaseModel):
    reply: str


# ── Recommendations ──────────────────────────────────────
class RecommendationItem(BaseModel):
    product_id: str
    name: str
    reason: str


class RecommendationResponse(BaseModel):
    recommendations: List[RecommendationItem]


# ── Promo copy ───────────────────────────────────────────
class PromoCopyRequest(BaseModel):
    occasion: Optional[str] = None
    products: List[str] = Field(default_factory=list)
    tone: Optional[str] = "warm and inviting"


class PromoCopy(BaseModel):
    title: str = Field(description="Short punchy notification title, <= 50 chars")
    body: str = Field(description="1-2 sentence promotional message with a call to action")


# ── Forecast ─────────────────────────────────────────────
class ForecastPoint(BaseModel):
    date: str
    predicted_quantity: float


class ProductForecast(BaseModel):
    product_id: str
    name: str
    forecast: List[ForecastPoint]


class ForecastResponse(BaseModel):
    horizon_days: int
    products: List[ProductForecast]
