"""Validate the isolated draft payload without building the application."""
import csv
import json
import re
import subprocess

from build_review import CARD_SIZE, HERE, PRODUCTION_SIZE, ROOT, file_metadata

BASE = "946a9377ab488b0aab711962ce60d1d67934b7b3"
IDS = {"a-march", "a-skip", "b-skip", "butt-kicks", "carioca", "ankling", "rowing-machine"}


def load(name):
    def unique(pairs):
        result = {}
        for key, value in pairs:
            assert key not in result, f"Duplicate JSON key: {key}"
            result[key] = value
        return result

    return json.loads((HERE / f"{name}.json").read_text(), object_pairs_hook=unique)


def validate():
    catalogue = load("catalogue-integration-manifest")
    guides = load("written-guidance")
    anatomy = load("anatomical-mapping")
    artwork = load("artwork-manifest")
    assert set(catalogue) == set(guides) == set(anatomy) == set(artwork["assets"]) == IDS
    with (ROOT / "docs/strength-coaching-0.25/catalogue-coaching-audit.csv").open() as stream:
        existing = {row["id"] for row in csv.DictReader(stream)}
    assert len(existing) == 375 and "high-knees" in existing and not (existing & IDS)
    domain = ROOT / "sharedDomain/src/commonMain/kotlin/org/racedaydreams/domain/strength"
    regions = {
        key.lower()
        for key in re.findall(r'^    ([A-Z_]+)\("', (domain / "MuscleTargets.kt").read_text(), re.M)
    }
    assert len(regions) == 23
    terms = {}
    for exercise_id, entry in catalogue.items():
        for term in [entry["name"], *entry["aliases"]]:
            normalised = re.sub(r"[^a-z0-9]", "", term.lower())
            assert terms.setdefault(normalised, exercise_id) == exercise_id, term
        guide = guides[exercise_id]
        for text_key in ("overview", "equipment", "setup", "breathing", "safety", "logging",
                         "unilateralGuidance", "accessibleImageDescription", "panelDescription"):
            assert guide[text_key].strip(), (exercise_id, text_key)
        assert len(guide["steps"]) >= 3 and len(guide["cues"]) >= 2 and len(guide["mistakes"]) >= 2
        assert set(guide["relatedExercises"]) <= existing | IDS
        assert entry["sources"] and all(url.startswith("https://") for url in entry["sources"])
        content = " ".join([guide["overview"], guide["equipment"], guide["setup"],
                            guide["breathing"], guide["safety"], *guide["steps"], *guide["cues"], *guide["mistakes"]])
        assert 50 <= len(content.split()) <= 320, exercise_id
        for field in ("automaticStrengthGeneration", "strengthSubstitution", "countsTowardsStrengthAnalytics",
                      "workingSets", "personalBests", "comparableVolume", "strengthExposure",
                      "strengthFatigue", "strengthReadinessEvidence", "preparationCreatesActivity"):
            assert entry[field] is False, (exercise_id, field)
        assert entry["loadConvention"] == "NONE"
        assert entry["exerciseMode"] == "BODYWEIGHT" and entry["estimateOneRepMax"] is False
        assert entry["exerciseRegion"] == ("FULL" if exercise_id == "rowing-machine" else "LOWER")
        assert entry["recoveryDemand"] in {"NONE", "LOW"}
        assert entry["equipment"] == (["ROWER"] if exercise_id == "rowing-machine" else [])
        assert entry["countConvention"] == ("EACH_DIRECTION" if exercise_id == "carioca" else "STANDARD")
        assert entry["measurement"] == (
            "DURATION" if exercise_id in {"rowing-machine", "a-march", "butt-kicks"} else "DISTANCE"
        )
        assert entry["travelling"] == (exercise_id in {"a-skip", "b-skip", "ankling", "carioca"})
        assert entry["advanced"] == (exercise_id in {"a-skip", "b-skip", "carioca"})
        assert entry["preparationUse"] == (
            "GENERAL_RAISE" if exercise_id == "rowing-machine" else
            "DYNAMIC_MOBILITY" if exercise_id == "butt-kicks" else "ACTIVATION"
        )
        expected_experience = {"a-skip": "INTERMEDIATE", "carioca": "INTERMEDIATE", "b-skip": "TECHNICAL"}
        assert entry["experience"] == expected_experience.get(exercise_id, "BEGINNER_FRIENDLY")
        target = anatomy[exercise_id]
        primary, supporting = set(target["primary"]), set(target["supporting"])
        assert primary and supporting and (primary | supporting) <= regions and not primary & supporting
        assert target["side"] == "BOTH" and not (
            target["stretched"] or target["directStrengthStimulus"] or target["indirectStrengthStimulus"]
        )
        art = artwork["assets"][exercise_id]
        for key, file_format in (("source", "PNG"), ("export", "WEBP")):
            row = art[key]
            assert row == file_metadata(HERE / row["path"]) and row["format"] == file_format, exercise_id
        assert art["source"]["dimensions"] == [1536, 1024]
        assert art["export"]["path"] == "webp/guide_" + exercise_id.replace("-", "_") + ".webp"
        assert art["export"]["dimensions"] == list(PRODUCTION_SIZE) and art["export"]["bytes"] < 100_000
        assert sum(art["scores"].values()) == art["authorScore"] >= 90
        for criterion, weight in artwork["scoreWeights"].items():
            assert 0.8 * weight <= art["scores"][criterion] <= weight, (exercise_id, criterion)
        assert art["reviewStatus"] == "AUTHOR_PASS_OWNER_PENDING"
        assert entry["artworkRef"] == "artwork-manifest.json#" + exercise_id
    for size_key, size in (("fullSize", PRODUCTION_SIZE), ("cardSize", CARD_SIZE)):
        row = artwork["reviewSheets"][size_key]
        assert row["panelDimensions"] == list(size)
        assert {k: v for k, v in row.items() if k != "panelDimensions"} == file_metadata(HERE / row["path"])
    for role in ("source", "export"):
        assert len({entry[role]["sha256"] for entry in artwork["assets"].values()}) == len(IDS)
    total = sum(entry["export"]["bytes"] for entry in artwork["assets"].values())
    assert total == artwork["totalWebpBytes"]
    changed = subprocess.check_output(["git", "diff", "--name-only", BASE], cwd=ROOT, text=True)
    changed += subprocess.check_output(
        ["git", "ls-files", "--others", "--exclude-standard"], cwd=ROOT, text=True
    )
    prefix = HERE.relative_to(ROOT).as_posix() + "/"
    assert all(
        path == "CONTINUE_CODEX_026_EXERCISES.md" or path.startswith(prefix) for path in changed.splitlines()
    )
    print(f"7 candidates, 7 guides, 7 anatomical maps and 7 distinct WebPs ({total:,} bytes) validated.")
    print("Both review sheets and the development-only repository boundary validated.")


if __name__ == "__main__":
    validate()
