from langchain_core.messages import AIMessage, HumanMessage, SystemMessage

from ..config import settings
from ..db import popular_products
from ..llm import get_llm, llm_available
from ..schemas import ChatRequest, ChatResponse


def _system_prompt() -> str:
    catalog = popular_products(limit=12)
    lines = [f"- {p['name']}" for p in catalog] or ["(catalog unavailable)"]
    return (
        f"You are the friendly customer-support assistant for {settings.brand_name}, "
        "a farm-fresh dairy delivery service. Help customers with product questions, "
        "orders, subscriptions, delivery, and payments. Be concise, warm, and helpful. "
        "If you don't know something specific to their account (like a live order status), "
        "tell them to check the Orders page or contact support. Do not invent prices or "
        "delivery times.\n\n"
        "Products we offer:\n" + "\n".join(lines)
    )


def chat(req: ChatRequest) -> ChatResponse:
    if not llm_available():
        return ChatResponse(
            reply=(
                "Our AI assistant isn't configured yet. Meanwhile, you can browse the "
                "catalog, track orders on the Orders page, or reach us on WhatsApp."
            )
        )

    messages = [SystemMessage(content=_system_prompt())]
    for turn in req.history[-10:]:
        if turn.role == "assistant":
            messages.append(AIMessage(content=turn.content))
        else:
            messages.append(HumanMessage(content=turn.content))
    messages.append(HumanMessage(content=req.message))

    result = get_llm().invoke(messages)
    text = result.content if isinstance(result.content, str) else str(result.content)
    return ChatResponse(reply=text.strip())
