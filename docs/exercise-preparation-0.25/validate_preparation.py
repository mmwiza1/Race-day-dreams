"""Validate the isolated 8E catalogue and image review records using the existing artwork tooling."""
from collections import Counter
import hashlib
import json
from pathlib import Path
import re
import subprocess

from PIL import Image


ROOT = Path(__file__).resolve().parent
REPO = ROOT.parents[1]
BASELINE = '1f493bc916e2082534b1dcf4470ef1b350785737'
WEIGHTS = dict(anatomy=25, rendering=20, consistency=20, mechanics=20, identity=10, composition=5)
FILES = ['mobility-candidates.json', 'gym-candidates.json', 'q-rope-candidates.json']


def read_json(path):
    return json.loads(path.read_text())


def local_file(ref):
    path = (ROOT / ref.split('#', 1)[0]).resolve()
    assert path.is_relative_to(REPO) and path.is_file(), ref
    return path


def verify_image(path, dimensions, checksum, byte_count):
    assert hashlib.sha256(path.read_bytes()).hexdigest() == checksum, path
    assert path.stat().st_size == byte_count, path
    with Image.open(path) as image:
        assert image.format == ('WEBP' if path.suffix == '.webp' else 'PNG'), path
        assert list(image.size) == dimensions, path
        image.verify()


def valid_art(record):
    score = record['score']
    assert set(score) == set(WEIGHTS), record['id']
    assert all(0 <= score[k] <= WEIGHTS[k] for k in WEIGHTS), record['id']
    assert sum(score.values()) == record['total'], record['id']
    return record['total'] >= 90 and all(score[k] >= 0.8 * WEIGHTS[k] for k in WEIGHTS)


def candidate_source(candidate):
    for uri in candidate['sources']:
        if uri.startswith('https://'):
            assert re.match(r'https://[^/]+/.+', uri), uri
        else:
            local_file(uri)


def main():
    entries = [item for file in FILES for item in read_json(ROOT / file)]
    configurations = [config for item in entries for config in item.get('configurations', [])]
    all_items = entries + configurations
    ids = [item['id'] for item in all_items]
    assert len(ids) == len(set(ids)), 'Duplicate candidate identifier'
    names = [item['name'].casefold() for item in all_items]
    assert len(names) == len(set(names)), 'Duplicate candidate name'
    staged = read_json(REPO / 'docs/strength-mobility-0.24/7c-staged-mobility.json')['staged']
    assert len(staged) == 49
    assert {item['id'] for item in all_items if item['family'] == 'mobility'} == {
        item['id'] for item in staged
    }
    assert sum(item['family'] == 'gym' for item in entries) == 7
    march = next(item for item in entries if item['id'] == 'overhead-march')
    assert march['configurations'] == configurations
    assert march['artwork'] is None, 'The common guide must select art for the saved configuration'
    required_counts = {
        'single-dumbbell': (1, 1), 'double-dumbbell': (2, 2),
        'single-kettlebell': (1, 1), 'double-kettlebell': (2, 2), 'weight-plate': (1, 2),
    }
    assert len(configurations) == len(required_counts)
    assert {config['configurationKey']: (config['equipmentCount'], config['loadedArms'])
            for config in configurations} == required_counts
    for config in configurations:
        assert config['configurationOf'] == march['id']
        assert config['id'] == f"{march['id']}-{config['configurationKey']}"
        assert config['artwork'] and config['proposedAnalytics'], config['id']

    domain = REPO / 'sharedDomain/src/commonMain/kotlin/org/racedaydreams/domain/strength'
    vocabulary = set(re.findall(r'^    ([A-Z][A-Z_]+)\("', (domain / 'MuscleTargets.kt').read_text(), re.M))
    assert len(vocabulary) == 23
    compiled_catalogue = '\n'.join(path.read_text() for path in domain.glob('*.kt'))

    records = read_json(ROOT / 'artwork-review.json')
    assert len({r['id'] for r in records}) == len(records), 'Duplicate review record'
    shas = set()
    linked = {}
    for entry in records:
        assert entry['id'] in ids, entry['id']
        path = local_file(entry['path'])
        expected_dimensions = [1200, 800] if valid_art(entry) else [328, 219]
        assert (entry['decision'].startswith('author accepted')) == valid_art(entry)
        assert expected_dimensions == entry['dimensions']
        verify_image(path, entry['dimensions'], entry['sha256'], entry['bytes'])
        assert entry['sha256'] not in shas, entry['path']
        shas.add(entry['sha256'])
        if valid_art(entry):
            assert path.name == 'guide_' + entry['id'].replace('-', '_') + '.webp'
            assert entry['bytes'] < 130_000, f'Review compression for {path.name}'
            linked[entry['id']] = entry['path']
        source = entry['source']
        if source['retainedMaster']:
            verify_image(local_file(source['retainedMaster']), source['nativeDimensions'],
                         source['sha256'], source['bytes'])

    for item in all_items:
        assert re.fullmatch(r'[a-z0-9]+(?:-[a-z0-9]+)*', item['id']), item['id']
        assert f'"{item["id"]}"' not in compiled_catalogue, f'Already in production: {item["id"]}'
        assert isinstance(item['aliases'], list) and item['equipment'] and item['logging']['count'], item['id']
        fields = item['metadata']
        mapped = []
        for role in ['primary', 'secondary', 'stabilising', 'stretched']:
            vals = fields[role]
            assert all(v.upper() in vocabulary for v in vals), (item['id'], vals)
            mapped.extend(vals)
        assert len(mapped) == len(set(mapped)), f'Overlapping regions in {item["id"]}'
        assert fields['programmeSuitability'] and fields['proposedRecoveryDemand']
        assert item['sources']
        candidate_source(item)
        guide = item['guide']
        if isinstance(guide, str):
            path = local_file(guide)
            if '#' in guide:
                slug = guide.split('#', 1)[1]
                headings = re.findall(r'^#{1,6} (.+)$', path.read_text(), re.M)
                assert slug in {re.sub(r'[^\w -]', '', heading.lower()).replace(' ', '-')
                                for heading in headings}, guide
        else:
            for key in ['overview', 'equipment', 'setup', 'steps', 'breathing', 'cues',
                        'commonMistakes', 'safety', 'logging', 'panelDescriptions', 'accessibleImageDescription']:
                assert guide[key], (item['id'], key)
        assert item['artwork'] == linked.get(item['id']), item['id']

    for record in read_json(ROOT / 'artwork-review-history.json'):
        assert not valid_art(record), record['id']
        verify_image(local_file(record['path']), record['dimensions'], record['sha256'], record['bytes'])
    for study in read_json(ROOT / 'study-provenance.json'):
        assert study['reviewStatus'] in ('configuration study', 'Reusable reference only'), study['id']
        verify_image(local_file(study['path']), study.get('dimensions', study['nativeDimensions']),
                     study['sha256'], study['bytes'])
        for source in study['sources']:
            if not source.startswith('https://'):
                local_file(source)

    inventory = read_json(ROOT / 'q-rope-inventory.json')
    assert sum(r['disposition'] == 'new' for r in inventory) == sum(
        r['family'] == 'q-rope' for r in all_items
    )
    assert all(r['sources'] and r['evidence'] for r in inventory)
    actual = {p.relative_to(ROOT).as_posix() for p in (ROOT / 'artwork').rglob('*.webp')}
    assert actual == set(linked.values()), 'An approved candidate resource has no manifest entry'
    allowed = 'docs/exercise-preparation-0.25/'
    modified = subprocess.check_output(['git', 'diff', '--name-only', BASELINE], cwd=REPO, text=True)
    assert all(path.startswith(allowed) or path == 'CONTINUE_CODEX_025_EXERCISES.md'
               for path in modified.splitlines()), 'A tracked production path differs from baseline'
    print('Catalogue candidates:', dict(Counter(item['family'] for item in entries)))
    print('Equipment configurations:', len(configurations))
    print('Reviewed candidate images:', len(records))
    print('Author-accepted images:', dict(Counter(r['family'] for r in records if valid_art(r))))
    print('Optimised candidate bytes:', sum(r['bytes'] for r in records if valid_art(r)))


if __name__ == '__main__':
    main()
