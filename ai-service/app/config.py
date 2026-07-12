from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Environment-driven configuration for the AI service."""

    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    # LLM — default to Claude Opus 4.8; override with AI_MODEL (e.g. claude-sonnet-5 for lower cost)
    anthropic_api_key: str = ""
    ai_model: str = "claude-opus-4-8"
    ai_max_tokens: int = 1024

    # Read-only DB access for recommendations & forecasting (optional)
    database_url: str = ""

    # Brand
    brand_name: str = "Ksheera"

    # CORS
    cors_origins: str = "http://localhost:4200,http://localhost:8080"


settings = Settings()
