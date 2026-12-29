#!/usr/bin/env python3
"""Check and count the coverage inventory, docs/assurance/coverage.csv.

  coverage.py           the figures for docs/assurance/INVENTORY.md and for a release report
  coverage.py --write   work out every page's status again from its own row
A page's status follows from the last version it was walked in, on each platform, and the versions that changed its feature.
"""
import csv, sys
from pathlib import Path

LIST = Path(__file__).resolve().parents[2] / 'docs/assurance/coverage.csv'
PLATFORMS = (('Android', 'android'), ('iPhone', 'iphone'))
WALKED = 'Automated native UI interaction with visual evidence'
REUSE = 'Evidence can be reused if its code is unchanged'


def version(text):
    return tuple(int(part) for part in text.split('.'))


def last_walk(row, platform):
    """The last version this page was really opened in on this platform, or '' if never, or None if it has no such page."""
    if row[f'{platform}_later_walk']:
        return row[f'{platform}_later_walk']
    if row[f'{platform}_last_evidence'] == 'Not applicable':
        return None
    return row['evidence_version'] if row[f'{platform}_last_evidence'] == WALKED else ''


def status(row):
    walks = {title: last_walk(row, platform) for title, platform in PLATFORMS}
    never = [title for title, walk in walks.items() if walk == '']
    if never:
        return 'Walk for the first time: ' + ' and '.join(never)
    changes = row['changed_since'].split()
    old = [title for title, walk in walks.items()
           if walk is not None and any(version(change) > version(walk) for change in changes)]
    return 'Walk again: changed since on ' + ' and '.join(old) if old else REUSE


def main():
    with LIST.open(newline='') as stream:
        reader = csv.DictReader(stream)
        rows, fields = list(reader), reader.fieldnames
    ids = [row['id'] for row in rows]
    features = {row['id'] for row in rows if row['type'] == 'feature'}
    problems = [f'{name} is listed twice' for name in sorted({i for i in ids if ids.count(i) > 1})]
    for row in rows:
        problems += [f"{row['id']} names the unknown feature {name}" for name in row['parent_features'].split() if name not in features]
    pages = [row for row in rows if row['type'] not in ('feature', 'journey')]
    if '--write' in sys.argv:
        for row in pages:
            row['status_for_next_campaign'] = status(row)
        with LIST.open('w', newline='') as stream:
            writer = csv.DictWriter(stream, fields, lineterminator='\n')
            writer.writeheader()
            writer.writerows(rows)
    problems += [f"{row['id']} has an old status: run scripts/audit/coverage.py --write" for row in pages
                 if row['status_for_next_campaign'] != status(row)]
    if problems:
        sys.exit('\n'.join(problems))
    journeys = [row for row in rows if row['type'] == 'journey']
    print(f"Features {len(features)}, changed since their last campaign {sum(bool(r['changed_since']) for r in rows if r['type'] == 'feature')}")
    print(f"Pages {len(pages)}: never walked on a platform {sum('first time' in r['status_for_next_campaign'] for r in pages)}, "
          f"changed since the last walk {sum('Walk again' in r['status_for_next_campaign'] for r in pages)}, "
          f"evidence may count {sum(r['status_for_next_campaign'] == REUSE for r in pages)}")
    print(f"Journeys {len(journeys)}, not finished on both platforms "
          f"{sum(r['status_for_next_campaign'].startswith('Not yet') for r in journeys)}")


if __name__ == '__main__':
    main()
