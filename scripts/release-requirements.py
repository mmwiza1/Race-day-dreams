#!/usr/bin/env python3
"""Nothing that was asked for in a release may be forgotten (0.42; C1-05 was overlooked in 0.41).

  release-requirements.py            what still stands in the way of the version in app/build.gradle

Each release from 0.42 has a list, docs/<name>-<major>.<minor>/RECONCILIATION.md: | ID | Requirement | State | Proof |.
It must name every checkpoint of the BRIEF.md beside it and every finding that a register plans for this release.

  done                       with a proof
  partly / unverified        only with "Owner, <date>" in the last column
  deferred by the owner      the same
  after the merge            only for the publication itself; the publishing run and its report prove it

Anything else, "open" above all, is a refusal. The release gate asks this; it starts no job of its own.
"""
import importlib.util, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FIRST = (0, 42)
FINDINGS = 'docs/assurance/campaign-001/FINDINGS.md'
OUTSTANDING = 'docs/assurance/OUTSTANDING.md'
AGREED = re.compile(r'\bOwner, \d{1,2} [A-Z][a-z]+ \d{4}\b')


def version(root):
    spec = importlib.util.spec_from_file_location('app_version', Path(__file__).resolve().parent / 'app-version.py')
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module.read(root)[0]


def rows(text):
    """{ID: (requirement, state, proof)}; a repeated ID is a mistake."""
    found = {}
    for line in text.splitlines():
        cells = [cell.strip() for cell in line.strip().strip('|').split('|')]
        if not line.startswith('|') or len(cells) < 4 or cells[0] == 'ID' or set(cells[0]) <= set('-: '):
            continue
        if cells[0] in found:
            raise ValueError(f'{cells[0]} is listed twice')
        found[cells[0]] = cells[1], cells[2], ' '.join(cells[3:]).strip()
    return found


def planned(root, release):
    """[(names, where)]: findings that belong to this release. One of the names must be in the list."""
    found, path = [], root / FINDINGS
    if path.exists():
        for part in re.split(r'^## ', path.read_text(), flags=re.M)[1:]:
            if re.search(rf'planned for {re.escape(release)}\b(?!\.\d)', part.split('\n| ', 1)[0]):
                found.append(([part.split('.', 1)[0]], FINDINGS))
    path = root / OUTSTANDING
    if path.exists():
        for line in path.read_text().splitlines():
            name = re.match(r'\| \*\*(OUT-\d+)\*\* \|', line)
            if name and re.search(rf'\*\*{re.escape(release)}\*\*', line):
                found.append(([name.group(1)] + re.findall(r'\b[A-Z]\d-\d+\b', line), OUTSTANDING))
    return found


def asked(brief):
    """Checkpoints of a brief: 'A' for "Checkpoint A", 'A1' for "A1 — ..."."""
    return re.findall(r'^#* ?Checkpoint ([A-Z])\b', brief, re.M), re.findall(r'^#* ?([A-Z]\d+) [—–-] ', brief, re.M)


def problems(root):
    """(what stands in the way, how many requirements, those left for after the merge)"""
    release = '.'.join(version(root).split('-', 1)[0].split('.')[:2])
    if tuple(int(part) for part in release.split('.')) < FIRST:
        return [], 0, []
    lists = sorted(root.glob(f'docs/*-{release}/RECONCILIATION.md'))
    if len(lists) != 1:
        return [f'{release} needs exactly one docs/<name>-{release}/RECONCILIATION.md, found {len(lists)}'], 0, []
    try:
        table = rows(lists[0].read_text())
    except ValueError as error:
        return [str(error)], 0, []
    found, later = [], []
    for name, (what, state, proof) in table.items():
        if state == 'done':
            if not proof:
                found.append(f'{name} ({what}) has no proof')
        elif state in ('partly', 'unverified', 'deferred by the owner'):
            if not AGREED.search(proof):
                found.append(f'{name} ({what}) is "{state}" without the owner\'s word and its date')
        elif state == 'after the merge':
            later.append(name)
            if 'publi' not in what.lower():
                found.append(f'{name} ({what}) cannot wait until after the merge')
        else:
            found.append(f'{name} ({what}) is "{state}"')
    brief = lists[0].parent / 'BRIEF.md'
    if not brief.exists():
        found.append(f'{brief.relative_to(root)} is missing')
    else:
        letters, parts = asked(brief.read_text())
        found += [f'checkpoint {letter} of the brief is not in the list' for letter in dict.fromkeys(letters)
                  if not any(re.fullmatch(letter + r'\d+', name) for name in table)]
        found += [f'{part} of the brief is not in the list' for part in dict.fromkeys(parts) if part not in table]
        if not letters:
            found.append('no checkpoint was found in the brief')
    for names, where in planned(root, release):
        if not any(name in table for name in names):
            found.append(f'{names[0]} is planned for {release} in {where}, but not in the list')
    return found, len(table), later


def main():
    found, count, later = problems(ROOT)
    for problem in found:
        print('-', problem)
    print(f'{count} requirements, {len(found)} in the way' + (f"; after the merge: {', '.join(later)}" if later else '') + '.')
    return 1 if found else 0


if __name__ == '__main__':
    sys.exit(main())
