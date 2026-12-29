from __future__ import annotations

import secrets
import time
from collections import defaultdict, deque

from fastapi import Header, HTTPException, Request, status

from app.config import settings


def verify_client_token(authorization: str | None = Header(default=None)) -> None:
    """Optional timing-safe Bearer auth enforced automatically whenever RAILY_API_TOKEN is configured."""
    if not settings.raily_api_token:
        return
    expected = f"Bearer {settings.raily_api_token}"
    if not authorization or not secrets.compare_digest(authorization, expected):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or missing Raily client Bearer token.",
        )


class SlidingWindowRateLimiter:
    """Lightweight sliding-window rate limiter protecting /v1/* API endpoints from abuse."""

    def __init__(self, max_requests: int = 60, window_seconds: int = 60) -> None:
        self.max_requests = max_requests
        self.window_seconds = window_seconds
        self._hits: dict[str, deque[float]] = defaultdict(deque)

    def reset(self) -> None:
        self._hits.clear()

    def __call__(self, request: Request) -> None:
        client_host = request.client.host if request.client else "unknown"
        now = time.monotonic()
        cutoff = now - self.window_seconds
        bucket = self._hits[client_host]
        while bucket and bucket[0] < cutoff:
            bucket.popleft()
        if len(bucket) >= self.max_requests:
            raise HTTPException(
                status_code=status.HTTP_429_TOO_MANY_REQUESTS,
                detail="Rate limit exceeded. Please retry after a short pause.",
                headers={"Retry-After": str(self.window_seconds)},
            )
        bucket.append(now)


api_rate_limiter = SlidingWindowRateLimiter(max_requests=60, window_seconds=60)
