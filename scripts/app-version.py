#!/usr/bin/env python3
"""The app version lives in app/build.gradle. This keeps the iPhone's Info.plist the same.

  app-version.py --check                 fail if any version source differs
  app-version.py --set 0.31.0-test1 46   change both files together
  app-version.py --name | --code         print one value
"""
from pathlib import Path
import argparse
import re
import sys

GRADLE = 'app/build.gradle'
PLIST = 'iosApp/Info.plist'
NAME = r"(versionName\s+')([^']+)(')"
CODE = r'(versionCode\s+)(\d+)()'
SHORT = r'(<key>CFBundleShortVersionString</key>\s*<string>)([^<]*)(</string>)'
BUILD = r'(<key>CFBundleVersion</key>\s*<string>)([^<]*)(</string>)'


def one(pattern, text):
    found = re.findall(pattern, text)
    if len(found) != 1:
        raise ValueError(f'Expected one version for {pattern}, found {len(found)}')
    return found[0][1]


def read(root):
    text = (root / GRADLE).read_text()
    return one(NAME, text), int(one(CODE, text))


def note(root, name):
    return root / ('docs/RELEASE_' + '_'.join(name.split('-', 1)[0].split('.')) + '.md')


def problems(root):
    name, code = read(root)
    found = []
    if not re.fullmatch(r'\d+\.\d+\.\d+-test\d+', name):
        found.append(f'{name} is not a development version')
    plist = (root / PLIST).read_text()
    if one(SHORT, plist) != name.split('-', 1)[0] or one(BUILD, plist) != str(code):
        found.append(f'{PLIST} is not {name} / {code}')
    path = note(root, name)
    if not path.is_file() or not path.read_text().startswith(f'# Race Day Dreams {name}\n'):
        found.append(f'{path.relative_to(root)} is missing or has another version in its title')
    for workflow in sorted((root / '.github/workflows').glob('*.yml')):
        for text in sorted(set(re.findall(r'\d+\.\d+\.\d+-test\d+', workflow.read_text()))):
            found.append(f'{workflow.relative_to(root)} repeats a version ({text})')
    return found


def write(root, name, code):
    if not re.fullmatch(r'\d+\.\d+\.\d+-test\d+', name) or int(code) < 1:
        raise ValueError('Use a version such as 0.31.0-test1 and a positive code')
    edits = {GRADLE: ((NAME, name), (CODE, code)), PLIST: ((SHORT, name.split('-', 1)[0]), (BUILD, code))}
    for path, changes in edits.items():
        text = (root / path).read_text()
        for pattern, value in changes:
            one(pattern, text)
            text = re.sub(pattern, lambda m: m.group(1) + str(value) + m.group(3), text)
        (root / path).write_text(text)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument('--check', action='store_true')
    mode.add_argument('--name', action='store_true')
    mode.add_argument('--code', action='store_true')
    mode.add_argument('--set', nargs=2, metavar=('NAME', 'CODE'))
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[1]
    if args.set:
        write(root, *args.set)
    elif args.check:
        found = problems(root)
        if found:
            sys.exit('\n'.join(found))
        print('Every version source is %s / %d' % read(root))
    else:
        print(read(root)[0 if args.name else 1])
