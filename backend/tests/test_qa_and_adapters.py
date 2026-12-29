from app.adapters.china_official import ChinaOfficialAdapter
from app.adapters.congress import CongressGovAdapter
from app.adapters.federal_register import FederalRegisterAdapter
from app.adapters.us_states import (
    US_STATE_REGIONS,
    StateStoryCandidate,
    rank_state_candidates_for_diversity,
)
from app.editorial.qa_gate import (
    compute_event_fingerprint,
    run_editorial_qa_gate,
    should_republish_event,
)
from app.schemas import (
    AlternativeSource,
    DraftArticle,
    EpistemicClass,
    EvidenceClaim,
    SourceCategory,
)


def test_us_states_registry_covers_all_50_states_and_4_regions():
    assert len(US_STATE_REGIONS) == 50
    assert set(US_STATE_REGIONS.values()) == {"NORTHEAST", "MIDWEST", "SOUTH", "WEST"}


def test_geographic_diversity_prioritizes_underrepresented_states_and_rejects_trivial_stories():
    candidates = [
        StateStoryCandidate("CA", "California budget update", 0.72, "budget"),
        StateStoryCandidate("ME", "Maine municipal property tax & school funding reform", 0.72, "fiscal"),
        StateStoryCandidate("VT", "Trivial local parade notice", 0.20, "misc"),
    ]
    ranked = rank_state_candidates_for_diversity(
        candidates=candidates,
        recent_state_counts={"CA": 8, "ME": 0, "VT": 0},
        recent_region_counts={"WEST": 10, "NORTHEAST": 1},
    )
    assert len(ranked) == 2  # Trivial Vermont item rejected below min_significance
    assert ranked[0][0].state_code == "ME"


def test_congress_enacted_law_classification():
    assert CongressGovAdapter.classify_enacted_status("Referred to the House Committee on Ways and Means.") is False
    assert CongressGovAdapter.classify_enacted_status("Passed House by recorded vote.") is False
    assert CongressGovAdapter.classify_enacted_status("Became Public Law No: 119-42.") is True


def test_federal_register_stage_mapping():
    assert FederalRegisterAdapter.map_regulatory_stage("Presidential Document") == "EXECUTIVE_ORDER_OR_DIRECTIVE"
    assert FederalRegisterAdapter.map_regulatory_stage("Proposed Rule") == "PROPOSED_RULE_NOT_FINAL"
    assert FederalRegisterAdapter.map_regulatory_stage("Rule") == "FINAL_RULE"


def test_china_institution_distinction():
    assert "Politburo Standing Committee" in ChinaOfficialAdapter.identify_institution(
        "Politburo Standing Committee convenes on economic resilience"
    )
    assert "NDRC" in ChinaOfficialAdapter.identify_institution(
        "National Development and Reform Commission outlines grid expansion"
    )
    assert "State Council" in ChinaOfficialAdapter.identify_institution(
        "State Council releases administrative guideline on manufacturing"
    )


def test_material_change_fingerprint_suppresses_unchanged_events():
    fp1 = compute_event_fingerprint("US_CONGRESS", "House Ways and Means", "IN_COMMITTEE", ["abc123"])
    fp2 = compute_event_fingerprint("US_CONGRESS", "House Ways and Means", "IN_COMMITTEE", ["abc123"])
    fp3 = compute_event_fingerprint("US_CONGRESS", "House Ways and Means", "PASSED_HOUSE", ["def456"])

    assert should_republish_event(None, fp1) is True
    assert should_republish_event(fp1, fp2) is False
    assert should_republish_event(fp1, fp3) is True


def test_editorial_qa_gate_accepts_grounded_article_and_rejects_violations():
    good = DraftArticle(
        id="art_1",
        environment="GENERAL",
        cadence="DAILY",
        pillar_id="KONGRES AS",
        institution_badge="US Congress · House Ways & Means",
        headline_id="Komite Kongres AS Membahas RUU Anggaran Infrastruktur di Tahap Markup",
        body_markdown_id="Penjelasan mendalam mengenai mekanisme komite, amandemen, dan skor fiskal Congressional Budget Office "
        "yang membedakan rancangan undang-undang dari hukum yang telah disahkan secara konstitusional.",
        evidences=[
            EvidenceClaim(
                epistemic_class=EpistemicClass.VERIFIED_FACT,
                statement_id="RUU masih berada pada tahap rujukan komite.",
                source_ref="Congress.gov",
            )
        ],
        alternative_sources=[
            AlternativeSource(
                title="Legislative Process Guide",
                publisher="Congress.gov",
                url="https://www.congress.gov/legislative-process",
                category=SourceCategory.PRIMARY_GOV,
                perspective_id="Dokumen primer resmi tahapan legislasi Kongres AS.",
            )
        ],
        status_fingerprint="fp_1",
        claims_enacted_law=False,
        verified_enacted_law=False,
    )
    assert run_editorial_qa_gate(good).passed is True

    # Violation: claiming an un-enacted bill is law + fabricated example.com URL
    bad = good.model_copy(
        update={
            "claims_enacted_law": True,
            "verified_enacted_law": False,
            "alternative_sources": [
                AlternativeSource(
                    title="Fake link",
                    publisher="Unknown",
                    url="https://example.com/fake",
                    category=SourceCategory.COMMENTARY,
                    perspective_id="Singkat",
                )
            ],
        }
    )
    res = run_editorial_qa_gate(bad)
    assert res.passed is False
    assert any("Legislative status violation" in r for r in res.reasons)
    assert any("example.com" in r for r in res.reasons)
