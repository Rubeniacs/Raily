from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    app_env: str = "development"
    tz: str = "Asia/Jakarta"
    database_url: str = "postgresql+asyncpg://raily:change_me@localhost:5432/raily"
    raily_api_token: str = ""

    # Official source API keys (server-side only — NEVER placed in Android APK)
    congress_gov_api_key: str = ""

    # Pluggable LLM provider config
    llm_provider: str = "gemini"
    llm_model: str = "gemini-2.5-pro"
    llm_api_key: str = ""

    # Eight-hour publication schedule in Asia/Jakarta
    edition_cycles_wib: str = "06:00,14:00,22:00"

    @property
    def cycle_hours(self) -> list[tuple[int, int]]:
        pairs: list[tuple[int, int]] = []
        for token in self.edition_cycles_wib.split(","):
            parts = token.strip().split(":")
            if len(parts) == 2 and parts[0].isdigit() and parts[1].isdigit():
                pairs.append((int(parts[0]), int(parts[1])))
        return pairs or [(6, 0), (14, 0), (22, 0)]


settings = Settings()
