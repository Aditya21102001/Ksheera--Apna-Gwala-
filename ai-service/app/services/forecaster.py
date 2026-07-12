from datetime import timedelta

import pandas as pd

from ..db import daily_quantities
from ..schemas import ForecastPoint, ForecastResponse, ProductForecast


def forecast(horizon_days: int = 7) -> ForecastResponse:
    """Naive demand forecast per product.

    Uses a 7-day moving average blended with a day-of-week seasonality factor
    derived from the trailing window. Statistical (no LLM) — fast and explainable.
    """
    rows = daily_quantities(days=60)
    if not rows:
        return ForecastResponse(horizon_days=horizon_days, products=[])

    df = pd.DataFrame(rows)
    df["day"] = pd.to_datetime(df["day"])
    df["qty"] = pd.to_numeric(df["qty"], errors="coerce").fillna(0)

    products: list[ProductForecast] = []
    last_day = df["day"].max()

    for (pid, name), g in df.groupby(["product_id", "name"]):
        g = g.sort_values("day")
        base = g["qty"].tail(7).mean()
        if pd.isna(base):
            base = g["qty"].mean()

        # Day-of-week seasonality (ratio of each weekday's mean to overall mean).
        overall = g["qty"].mean() or 1.0
        dow_factor = g.groupby(g["day"].dt.dayofweek)["qty"].mean() / overall

        points: list[ForecastPoint] = []
        for i in range(1, horizon_days + 1):
            future = last_day + timedelta(days=i)
            factor = float(dow_factor.get(future.dayofweek, 1.0))
            predicted = round(max(base * factor, 0), 2)
            points.append(ForecastPoint(date=future.date().isoformat(), predicted_quantity=predicted))

        products.append(ProductForecast(product_id=pid, name=name, forecast=points))

    return ForecastResponse(horizon_days=horizon_days, products=products)
