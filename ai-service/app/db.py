"""Read-only DB access for recommendations & forecasting.

Reads directly from the tables Hibernate creates on the backend side
(``products``, ``orders``, ``order_items``). Degrades gracefully when no DB is
configured — callers should handle empty results.
"""
from typing import Any, Dict, List, Optional

from sqlalchemy import create_engine, text
from sqlalchemy.engine import Engine

from .config import settings

_engine: Optional[Engine] = None


def get_engine() -> Optional[Engine]:
    global _engine
    if not settings.database_url:
        return None
    if _engine is None:
        _engine = create_engine(settings.database_url, pool_pre_ping=True, future=True)
    return _engine


def _rows(sql: str, **params) -> List[Dict[str, Any]]:
    engine = get_engine()
    if engine is None:
        return []
    try:
        with engine.connect() as conn:
            result = conn.execute(text(sql), params)
            return [dict(r._mapping) for r in result]
    except Exception:
        return []


def popular_products(limit: int = 10) -> List[Dict[str, Any]]:
    return _rows(
        """
        SELECT p.id::text AS product_id, p.name,
               COALESCE(SUM(CASE WHEN o.status <> 'CANCELLED' THEN oi.quantity ELSE 0 END), 0) AS total_qty
        FROM products p
        LEFT JOIN order_items oi ON oi.product_id = p.id
        LEFT JOIN orders o ON o.id = oi.order_id
        WHERE p.active = true
        GROUP BY p.id, p.name
        ORDER BY total_qty DESC, p.name ASC
        LIMIT :limit
        """,
        limit=limit,
    )


def products_bought_by_user(user_id: str) -> List[Dict[str, Any]]:
    return _rows(
        """
        SELECT DISTINCT p.id::text AS product_id, p.name
        FROM orders o
        JOIN order_items oi ON oi.order_id = o.id
        JOIN products p ON p.id = oi.product_id
        WHERE o.customer_id = :user_id
        """,
        user_id=user_id,
    )


def daily_quantities(days: int = 60) -> List[Dict[str, Any]]:
    """Per-product daily sold quantity over the trailing window."""
    return _rows(
        """
        SELECT p.id::text AS product_id, p.name,
               DATE(o.created_at) AS day,
               SUM(oi.quantity) AS qty
        FROM orders o
        JOIN order_items oi ON oi.order_id = o.id
        JOIN products p ON p.id = oi.product_id
        WHERE o.created_at >= NOW() - (:days || ' days')::interval
          AND o.status <> 'CANCELLED'
        GROUP BY p.id, p.name, DATE(o.created_at)
        ORDER BY p.id, day
        """,
        days=days,
    )
