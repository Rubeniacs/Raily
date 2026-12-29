from __future__ import annotations

from dataclasses import dataclass

US_STATE_REGIONS: dict[str, str] = {
    # Northeast
    "ME": "NORTHEAST", "VT": "NORTHEAST", "NH": "NORTHEAST", "MA": "NORTHEAST",
    "RI": "NORTHEAST", "CT": "NORTHEAST", "NY": "NORTHEAST", "NJ": "NORTHEAST", "PA": "NORTHEAST",
    # Midwest
    "OH": "MIDWEST", "MI": "MIDWEST", "IN": "MIDWEST", "IL": "MIDWEST", "WI": "MIDWEST",
    "MN": "MIDWEST", "IA": "MIDWEST", "MO": "MIDWEST", "ND": "MIDWEST", "SD": "MIDWEST",
    "NE": "MIDWEST", "KS": "MIDWEST",
    # South
    "DE": "SOUTH", "MD": "SOUTH", "VA": "SOUTH", "WV": "SOUTH", "NC": "SOUTH", "SC": "SOUTH",
    "GA": "SOUTH", "FL": "SOUTH", "KY": "SOUTH", "TN": "SOUTH", "AL": "SOUTH", "MS": "SOUTH",
    "AR": "SOUTH", "LA": "SOUTH", "OK": "SOUTH", "TX": "SOUTH",
    # West
    "MT": "WEST", "ID": "WEST", "WY": "WEST", "CO": "WEST", "NM": "WEST", "AZ": "WEST",
    "UT": "WEST", "NV": "WEST", "WA": "WEST", "OR": "WEST", "CA": "WEST", "AK": "WEST", "HI": "WEST",
}


@dataclass(frozen=True)
class StateStoryCandidate:
    state_code: str
    title: str
    public_significance: float  # 0.0 - 1.0 (must exceed min threshold; never pick trivial stories!)
    policy_domain: str


def rank_state_candidates_for_diversity(
    candidates: list[StateStoryCandidate],
    recent_state_counts: dict[str, int],
    recent_region_counts: dict[str, int],
    min_significance: float = 0.55,
) -> list[tuple[StateStoryCandidate, float]]:
    """
    Geographic Diversity Mechanism (Section 6).
    Balances public significance with underrepresentation across all 50 states and 4 Census regions,
    strictly rejecting trivial stories below `min_significance`.
    """
    scored: list[tuple[StateStoryCandidate, float]] = []
    for c in candidates:
        if c.public_significance < min_significance:
            continue
        code = c.state_code.upper()
        region = US_STATE_REGIONS.get(code, "OTHER")
        state_freq = recent_state_counts.get(code, 0)
        region_freq = recent_region_counts.get(region, 0)

        # Higher bonus for underrepresented states and regions, damped smoothly
        state_diversity_bonus = 1.0 / (1.0 + state_freq)
        region_diversity_bonus = 1.0 / (1.0 + 0.5 * region_freq)
        composite_score = (0.60 * c.public_significance) + (0.25 * state_diversity_bonus) + (0.15 * region_diversity_bonus)
        scored.append((c, round(composite_score, 4)))

    return sorted(scored, key=lambda pair: pair[1], reverse=True)
