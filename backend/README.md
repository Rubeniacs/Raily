# Raily Backend — FastAPI, PostgreSQL & 8-Hour Editorial Scheduler (Phase 3)

Server-side research, provenance registry, modular institutional source adapters, hard-fail Editorial QA gate, and automated `06:00 / 14:00 / 22:00 WIB` (`Asia/Jakarta`) publication scheduler.

## Quick Start (Docker Compose)
```bash
cd backend
cp .env.example .env
# Edit .env with your PostgreSQL password, CONGRESS_GOV_API_KEY, and LLM_API_KEY
docker compose up --build -d
```

The `api` container automatically runs `alembic upgrade head` before starting Uvicorn on port `8000`:
- `GET /healthz` — service status & `Asia/Jakarta` 8-hour schedule check
- `GET /v1/sources/registry` — registered institutional source adapters
- `GET /v1/explore/us-states` — 50-state Census region diversity index

## Run Unit Tests Locally
```bash
cd backend
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
pytest -v
```
