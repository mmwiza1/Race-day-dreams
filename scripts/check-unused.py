#!/usr/bin/env python3
"""Fails when the app holds a function or type that nothing uses (ARCH-05).

A declaration counts as used when its name appears anywhere else in the app's own Kotlin, Java, Swift or XML. Names are
compared as text, so an unused function that shares its name with a used one is not found. Code that only tests use must
be listed in scripts/unused-allowed.txt with a reason; an entry that is no longer needed fails too.
"""
import collections
import pathlib
import re
import subprocess
import sys

KOTLIN = re.compile(
    r'(?m)^([ \t]*)((?:[\w@.()"]+ )*)(?:fun(?: <[^>]*>)? (?:[\w<>?.]+\.)?|class |object |interface )(\w+)')
JAVA = re.compile(r'(?m)^([ \t]*)((?:public |static |private |final |protected |synchronized )+)[\w<>\[\],.? ]+ (\w+)\(')


def app_code(path):
    return bool(re.search(r'/src/(\w*[mM]ain|debug|release)/', path)) or (
        path.startswith('iosApp/') and 'Test' not in path)


def unused(sources):
    """{path: text} -> [(path, line, name)] of declarations whose name appears once in the app's code."""
    text = {path: re.sub(r'(?m)//.*$', '', re.sub(r'/\*.*?\*/', lambda m: '\n' * m[0].count('\n'), body, flags=re.S))
            for path, body in sources.items() if app_code(path)}
    seen = collections.Counter(word for body in text.values() for word in re.findall(r'\w+', body))
    found = []
    for path, body in sorted(text.items()):
        pattern = KOTLIN if path.endswith('.kt') else JAVA if path.endswith('.java') else None
        for match in pattern.finditer(body) if pattern else ():
            if 'override' not in match[2] and seen[match[3]] == 1:
                found.append((path, body.count('\n', 0, match.start(3)) + 1, match[3]))
    return found


def allowed(text):
    rows = [line.split(None, 1) for line in text.splitlines() if line.strip() and not line.startswith('#')]
    bad = [row[0] for row in rows if len(row) != 2]
    if bad:
        raise SystemExit(f'Give a reason for: {", ".join(bad)}')
    return {name: reason for name, reason in rows}


def problems(sources, permitted):
    found = unused(sources)
    names = {name for _, _, name in found}
    return [f'{path}:{line} {name} is not used. Remove it.' for path, line, name in found if name not in permitted] + [
        f'{name} is used now, or gone. Remove it from the list.' for name in sorted(set(permitted) - names)]


def main():
    root = pathlib.Path(__file__).resolve().parent.parent
    files = subprocess.run(['git', 'ls-files', '-z'], cwd=root, capture_output=True, text=True, check=True).stdout
    sources = {path: (root / path).read_text(encoding='utf-8', errors='replace') for path in files.split('\0')
               if path.endswith(('.kt', '.java', '.swift', '.xml')) and app_code(path) and (root / path).is_file()}
    failures = problems(sources, allowed((root / 'scripts/unused-allowed.txt').read_text(encoding='utf-8')))
    print('\n'.join(failures) if failures else f'UNUSED_CODE none in {len(sources)} files')
    return bool(failures)


if __name__ == '__main__':
    sys.exit(main())
