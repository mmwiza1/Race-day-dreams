#!/usr/bin/env python3
"""Before the first full run: tests that still expect words or numbers this branch has changed (0.42, J4).

  outdated-tests.py [--base origin/main]

A text that left the app since the base, but is still written in a test, is listed. It may be right that it is gone:
look at each. Correct the test to demand the new behaviour; never delete a check to make it pass.
"""
import argparse, re, subprocess, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APP = ('app/src/main', 'sharedUi/src/commonMain', 'sharedUi/src/androidMain', 'sharedUi/src/iosMain', 'sharedDomain/src/commonMain',
       'sharedStorage/src/commonMain', 'sharedHealth/src', 'domain/src/main', 'iosApp')
TESTS = re.compile(r'(^|/)(androidTest|commonTest|jvmTest|iosTest|androidUnitTest|test|UITests|[A-Za-z]*Tests)(/|$)')
TEXT = re.compile(r'"((?:[^"\\\n]|\\.){4,})"')
NUMBERS = (r'const val VERSION = (\d+)', r'SCHEMA_VERSION\s*=\s*(\d+)', r'\bVERSION\s*=\s*(\d+);')


def texts(source):
    """The fixed parts of every text: a test looks for a part, and values are filled in while the app runs."""
    return {part.strip() for text in TEXT.findall(source) for part in re.split(r'\$\{[^}]*\}|\$\w+|\\n', text)
            if len(part.strip()) >= 6 and re.search('[A-Za-z]{3}', part) and ' ' in part.strip()}


def outdated(removed, present, tests):
    """[(test, text)]: gone from the app, still in a test."""
    gone = {text for text in texts(removed) if text not in present}
    return sorted((path, text) for path, source in tests.items() for text in gone if text in source)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--base', default='origin/main')
    base = parser.parse_args().base
    diff = subprocess.run(['git', 'diff', f'{base}...HEAD', '--unified=0', '--', *APP], cwd=ROOT, capture_output=True, text=True, check=True).stdout
    removed = '\n'.join(line[1:] for line in diff.splitlines() if line.startswith('-') and not line.startswith('---'))
    present, tests = [], {}
    for name in subprocess.run(['git', 'ls-files'], cwd=ROOT, capture_output=True, text=True, check=True).stdout.splitlines():
        if not name.endswith(('.kt', '.java', '.swift')):
            continue
        if TESTS.search(name):
            tests[name] = (ROOT / name).read_text()
        elif name.startswith(APP):
            present.append((ROOT / name).read_text())
    found = outdated(removed, '\n'.join(present), tests)
    for path, text in found:
        print(f'{path}: "{text}"')
    for pattern in NUMBERS:
        for old in set(re.findall(pattern, removed)):
            print(f'A version number {old} was raised: search the Android and iPhone tests for it.')
    print(f'{len(found)} texts to look at.')
    return 0


if __name__ == '__main__':
    sys.exit(main())
