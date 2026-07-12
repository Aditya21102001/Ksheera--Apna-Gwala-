from ..db import popular_products, products_bought_by_user
from ..schemas import RecommendationItem, RecommendationResponse


def recommend(user_id: str | None, limit: int = 5) -> RecommendationResponse:
    """Hybrid recommender: personalized 'buy again' + popular-among-others.

    Pure data-driven (no LLM call) so it's fast and cheap on the hot path.
    """
    bought = {p["product_id"]: p for p in products_bought_by_user(user_id)} if user_id else {}
    popular = popular_products(limit=limit * 3)

    items: list[RecommendationItem] = []

    # 1) Re-order suggestions for staples the user already buys.
    for pid, p in list(bought.items())[:2]:
        items.append(RecommendationItem(
            product_id=pid, name=p["name"],
            reason="You've ordered this before — reorder for your daily needs.",
        ))

    # 2) Popular products the user hasn't tried yet.
    for p in popular:
        if len(items) >= limit:
            break
        if p["product_id"] in bought:
            continue
        items.append(RecommendationItem(
            product_id=p["product_id"], name=p["name"],
            reason="Popular with other customers this week.",
        ))

    return RecommendationResponse(recommendations=items[:limit])
