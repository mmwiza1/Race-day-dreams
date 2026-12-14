# Targeted preparation exercise candidates

Isolated preparation against PR #69 at `946a9377ab488b0aab711962ce60d1d67934b7b3`. All seven candidates are proposed catalogue entries. Owner visual approval and production integration are separate checkpoints.

- [Catalogue and preparation metadata](catalogue-integration-manifest.json)
- [Written exercise guidance](written-guidance.json)
- [Anatomical mapping](anatomical-mapping.json)
- [Movement evidence and catalogue gap assessment](RESEARCH.md)
- [Integration instructions and tests](INTEGRATION.md)

## Visual review

- [Full-resolution comparison](review/full-size.webp) with 1200 × 800 candidate panels.
- [Exercise-card comparison](review/card-size.webp) with 328 × 219 candidate panels.
- [Individual assessments and review limitations](ARTWORK_REVIEW.md).
- [Asset provenance, dimensions, sizes and hashes](artwork-manifest.json) and [original PNG masters](source). The [WebP exports](webp) are the candidate transfer payload.

Run `python3 docs/workout-preparation-0.26/exercise-candidates/validate_package.py` from the repository root. It uses the existing Python and Pillow tooling. `build_review.py` in the same directory re-exports the assets and rebuilds both contact sheets.

## Payload and local verification

The seven transfer WebPs total **355,668 bytes** (about **0.356 MB**). This is the estimated artwork-only contribution before archive overhead. The seven lossless masters total 11,223,586 bytes, and the two review sheets total 2,860,892 bytes. Both sets stay outside application packaging.

The package validator passed for all seven definitions, guidelines, region mappings, distinct WebPs, review sheets and the development-only file boundary. Git whitespace checks passed. Android and iOS builds and rendered app checks remain for integration.
