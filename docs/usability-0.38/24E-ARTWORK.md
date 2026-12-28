# 24E: exercise pictures

The audit looked at all 541 pictures. This checkpoint worked only on the ten it named. The other 531 are unchanged.

| Picture | Fault | Correction |
| --- | --- | --- |
| Machine Row, Decline Bench Press, Banded Glute Bridge, Banded Row | A curved tick like a real brand's logo (UI-01) | Painted out in both positions |
| Machine Chest Press | Shoe stripes worth checking (UI-01) | Painted out |
| Split Jerk | A letter shape on the shoes (UI-01) | Painted out in all three positions |
| Lying Windshield Wipers | White editing brackets round the feet (UI-02) | Removed |
| High Knees | The same leg raised twice (UI-03) | The second figure is mirrored, so the other leg and arm lead. The caption says it is seen from the other side |
| Pop Squat | The jump was missing (UI-03) | A figure in the air added between the two positions, taken from the app's own Squat Jump picture |
| Landmine Press | The bar and pivot were cut off in the second position (UI-03) | Bar and pivot restored at the same distance and length as in the first position |

Before (left) and after (right): [part 1](images/artwork-before-after-1.webp), [part 2](images/artwork-before-after-2.webp).

## Checks

- Each picture was compared with its written steps, start and finish positions and equipment.
- Each was viewed enlarged, at full size and at phone width.
- `scripts/verify-guidance-assets.py` passes for all 541 files, and the provenance record names each change.
- Exercise IDs, file names and picture sizes are the same, so past workouts are unaffected.

| Count | Pictures |
| --- | --- |
| Corrected | 10 |
| Rejected or withdrawn | 0 |
| Size of the ten files | 475,478 bytes before, about 487,000 after |

## Limits

- The corrections were made and reviewed by the same author. No second person has reviewed them.
- The Pop Squat figure in the air has its feet about hip width apart; the caption says to hop them out.
- The audit noted "fainter shapes" on several other shoes without naming them, and they were not changed. Removing the
  marks is not legal advice. The register recommends taking advice before a wide public launch.
