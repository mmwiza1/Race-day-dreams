#!/usr/bin/env python3
"""Runs before a walk gets an emulator or a Mac (0.42, after 373 minutes of walks for 0.41).

  check-walks.py            the parts in walks/plan.json

Refuses a part without "proves": the behaviour that only a running app can show. Refuses one that only opens pages and
takes pictures, unless "pictures_because" says why the pictures of the ordinary checks are not enough.
Lists words the walk presses that are nowhere in the source: most repeated walks of 0.41 pressed words that had changed.
"""
import json, re, sys
from pathlib import Path

WALKS = Path(__file__).resolve().parent / 'walks'
ROOT = WALKS.parents[2]
USES = re.compile(r'^(a )?(type|clear|relaunch|see|unseen|kill|host:route)\b')
PRESS = re.compile(r'^(?:a |i )?(?:tap|stap|stapx|see|tab):(.+)$')
SOURCES = ('sharedUi/src', 'app/src/main', 'sharedDomain/src', 'sharedStorage/src/commonMain', 'iosApp')


def refusals(plan, walks=WALKS):
    found = []
    for platform in ('android', 'ios'):
        for part in plan.get(platform, []):
            name = f"{platform} {part.get('name')}"
            if len(part.get('proves', '')) < 15:
                found.append(f'{name}: "proves" must say which behaviour only a running app can show')
            lines = [line for walk in part['walks'].split() for line in (walks / f'{walk}.txt').read_text().splitlines()]
            if not any(USES.match(line) for line in lines) and not part.get('pictures_because'):
                found.append(f'{name}: it only opens pages. Take the pictures from the ordinary checks, or add "pictures_because"')
    return found


def unknown(plan, text, walks=WALKS):
    names = {walk for platform in ('android', 'ios') for part in plan.get(platform, []) for walk in part['walks'].split()}
    pressed = {(walk, match.group(1).strip()) for walk in names for line in (walks / f'{walk}.txt').read_text().splitlines()
               if (match := PRESS.match(line.strip()))}
    return sorted((walk, words) for walk, words in pressed if re.search('[A-Za-z]{3}', words) and words not in text)


def main():
    plan = json.loads((WALKS / 'plan.json').read_text())
    found = refusals(plan)
    text = '\n'.join(path.read_text(errors='ignore') for folder in SOURCES for path in (ROOT / folder).rglob('*')
                     if path.suffix in ('.kt', '.java', '.swift', '.xml') and 'Test' not in path.name)
    for walk, words in unknown(plan, text):
        print(f'Look again: {walk} presses "{words}", which is not in the source as written')
    for line in found:
        print('Refused:', line)
    return 1 if found else 0


if __name__ == '__main__':
    sys.exit(main())
