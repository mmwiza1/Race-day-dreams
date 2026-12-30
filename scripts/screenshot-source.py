#!/usr/bin/env python3
"""Do the app pictures in docs/screenshots still show this source?

  screenshot-source.py           the fingerprint of everything that can change one of those pictures
  screenshot-source.py --check   0 if the pictures are current; otherwise 1, with what changed and what to do

docs/screenshots is the one set that belongs to a release: the Android 15 job makes it, and the release page and README show
it. Other pictures (walks, reports, iPhone review pictures) are reusable evidence with their own origin. Nothing here asks
about them. No picture is ever made for this check: a change that can alter one needs the Android 15 job anyway.
No user or device data is read.
"""
import hashlib, importlib.util, re, subprocess, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PICTURES = 'docs/screenshots'
WORKFLOW = '.github/workflows/android.yml'
FOLDERS = ('app/src/main', 'domain/src/main', 'sharedDomain/src/commonMain', 'sharedDomain/src/jvmMain',
           'sharedUi/src/commonMain', 'sharedUi/src/androidMain')
FILES = ('app/src/androidTest/java/org/racedaydreams/coach/CoachingScreenshotTest.kt', 'app/build.gradle', 'domain/build.gradle',
         'build.gradle', 'gradle.properties', 'settings.gradle', 'sharedDomain/build.gradle', 'sharedUi/build.gradle',
         'scripts/run-android-gate.sh')
# Production code that these Android pictures do not show. New code is not on this list, so it counts until someone adds it.
# Coaching rules (domain, sharedDomain) do count: they decide words and numbers on the pages.
NOT_SHOWN = tuple(re.compile(pattern) for pattern in (
    r'shared\w+/src/(iosMain|nativeInterop)/.+',         # iPhone only
    r'shared(Storage|Health)/(src/.+|build\.gradle)',    # keep and import records
    r'app/src/main/java/org/racedaydreams/(data|recording|portability|reminders)/.+',
))


def shown(path):
    """Can this file change a picture? The workflow is compared by its Android job only, see workflow_part."""
    return (path in FILES or path.startswith(tuple(folder + '/' for folder in FOLDERS))) \
        and not any(pattern.fullmatch(path) for pattern in NOT_SHOWN)


def workflow_part(text):
    """The job that takes the pictures: its phone, system image and commands. Other jobs do not change a picture."""
    spec = importlib.util.spec_from_file_location('evidence', Path(__file__).resolve().parent / 'test-evidence.py')
    evidence = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(evidence)
    return evidence.suite_definition(evidence.SUITES['android-35'], text)


def inputs(root=ROOT):
    found = {root / name for name in FILES}
    for folder in FOLDERS:
        found.update(path for path in (root / folder).rglob('*') if path.is_file())
    return sorted(path for path in found if shown(path.relative_to(root).as_posix()))


def fingerprint(root=ROOT):
    digest = hashlib.sha256()
    for path in inputs(root):
        digest.update(path.relative_to(root).as_posix().encode() + b'\0' + path.read_bytes() + b'\0')
    digest.update(WORKFLOW.encode() + b'\0' + workflow_part((root / WORKFLOW).read_text()).encode() + b'\0')
    return digest.hexdigest()


def recorded(name, root=ROOT):
    path = root / PICTURES / name
    return path.read_text().strip() if path.is_file() else ''


def git(*arguments):
    return subprocess.run(('git', '-C', str(ROOT)) + arguments, check=True, capture_output=True, text=True).stdout


def touches(changed, before, after):
    """The changed files that can alter a picture. before and after: the workflow's text in both versions."""
    found = [path for path in changed if shown(path)]
    if WORKFLOW in changed and workflow_part(before) != workflow_part(after):
        found.append(WORKFLOW + ' (build job)')
    return found


def since(commit, git=git):
    git('fetch', '--quiet', '--no-tags', '--depth=1', '--filter=blob:none', 'origin', commit)
    changed = git('diff', '--name-only', '--no-renames', '-z', commit, 'HEAD').split('\0')[:-1]
    return touches(changed, git('show', f'{commit}:{WORKFLOW}'), git('show', f'HEAD:{WORKFLOW}'))


REMEDY = """What to do. No emulator has to be started for this:
  1. If the Android 15 job failed, correct that first. It takes the pictures.
  2. Run `git pull`. The job "canonical-screenshots" may already have added them to the branch.
  3. If not, push your next ordinary commit, without [skip ci]. That short run takes the pictures of the last passed
     Android 15 job and adds them. If the app changed since that job, the job runs anyway and makes new ones.
Do not edit source.sha256 by hand to pass: the release page would show pages that no longer look like that."""


def explain(files):
    commit = recorded('source-commit.txt')[:9] or 'an unknown commit'
    what = f"{', '.join(files[:4])}{f' and {len(files) - 4} more' if len(files) > 4 else ''}" if files \
        else 'could not be listed; the fingerprint differs'
    return f'the release pictures in {PICTURES} show {commit}. Changed since, and visible in them: {what}'


def problem(git=git):
    """'' when the pictures are current, or why they are not."""
    if fingerprint() == recorded('source.sha256'):
        return ''
    try:
        files = since(recorded('source-commit.txt'), git)
    except Exception:  # only the explanation is lost; the answer stands
        files = []
    return explain(files)


def main():
    if '--check' not in sys.argv:
        print(fingerprint())
        return 0
    reason = problem()
    print(f"::error::Outdated: {reason}\n{REMEDY}" if reason else
          f"The release pictures are current. They were taken from {recorded('source-commit.txt')[:9]}.")
    return 1 if reason else 0


if __name__ == '__main__':
    sys.exit(main())
