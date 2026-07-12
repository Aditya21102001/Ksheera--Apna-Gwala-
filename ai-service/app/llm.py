"""LangChain LLM factory.

Uses ``langchain-anthropic`` (ChatAnthropic), which wraps the official Anthropic
SDK. The model defaults to ``claude-opus-4-8`` and is configurable via ``AI_MODEL``.

NOTE: sampling params (``temperature``/``top_p``/``top_k``) are rejected (HTTP 400)
on Opus 4.8 / 4.7 and Sonnet 5, so we deliberately do NOT pass ``temperature``.
Steer tone via prompting instead.
"""
from functools import lru_cache

from langchain_anthropic import ChatAnthropic

from .config import settings


@lru_cache(maxsize=1)
def get_llm() -> ChatAnthropic:
    return ChatAnthropic(
        model=settings.ai_model,
        api_key=settings.anthropic_api_key or None,
        max_tokens=settings.ai_max_tokens,
        timeout=60,
    )


def llm_available() -> bool:
    return bool(settings.anthropic_api_key)
