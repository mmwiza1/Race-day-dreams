#!/usr/bin/env python3
"""Decide what this run must start, before any emulator or Mac is used, and write down why.

Each check in test-evidence.py's SUITES gets exactly one answer:
  run         start it now (always the answer when in doubt)
  reused      an earlier job of this repository passed on the same source; the record names it
  not_needed  the pull request changes only documents and tools, and none that this check depends on
The plan starts jobs. It does not decide whether a merge or publication is allowed: release-gate.py checks every answer again.

Set the repository variable RDD_FULL_VALIDATION to "true" to run everything, whatever the evidence says.
"""
import argparse, datetime, importlib.util, json, os, re
from pathlib import Path

spec = importlib.util.spec_from_file_location('evidence', Path(__file__).resolve().parent / 'test-evidence.py')
evidence = importlib.util.module_from_spec(spec)
spec.loader.exec_module(evidence)

LEVELS = (28, 35, 36)
TESTS = ('host', 'compile', 'android-28', 'android-35', 'android-36', 'ios')


def required(event):
    """Every check that must be accounted for. A publishing run also needs the files it publishes."""
    return TESTS + (('ios-files',) if event == 'pull_request' else ('ios-files', 'android-files'))


def documents_only(changed):
    return bool(changed) and all(any(p.fullmatch(path) for p in evidence.PAPERS) for path in changed)


# How the app is tested, built and published, never the app itself.
TOOLS = tuple(re.compile(pattern) for pattern in (r'(scripts|tools|\.github)/.+', r'config/formatting\.json'))


def unneeded(key, changed, base, git=evidence.git):
    """Why a pull request that changes no app file does not need this check, or '' if it does.

    Changing a tool or a workflow job needs the checks that use it, and no others. As soon as one app file changes, this
    answers '' for everything: leaving checks out by risk for app changes is Stage 2, which only observes.
    """
    if documents_only(changed):
        return f'only documents changed ({len(changed)} files)'
    if not changed or not base or not all(any(p.fullmatch(path) for p in evidence.DOCUMENTS + TOOLS) for path in changed):
        return ''
    suite = evidence.SUITES[key]
    try:
        if evidence.differences(suite, changed, git('show', f'{base}:{suite.workflow}'), git('show', f'HEAD:{suite.workflow}')):
            return ''
    except Exception as error:
        print(f'{key}: the base could not be compared: {error!r}')
        return ''
    return 'no app file changed, and no tool or workflow job that this check uses'


def decide(event, ref, draft, changed, found, promoted=(), everything=False, base='', git=evidence.git):
    """{check: {'answer', 'reason', ...record}}. changed: files that differ from the base of a pull request, or None."""
    plan = {}
    for key in required(event):
        spared = unneeded(key, changed, base, git) if event == 'pull_request' and not everything else ''
        if draft and key not in ('host', 'compile'):
            plan[key] = {'answer': 'later', 'reason': 'a draft is not checked in full'}
        elif everything:
            plan[key] = {'answer': 'run', 'reason': 'RDD_FULL_VALIDATION is on'}
        elif spared:
            plan[key] = {'answer': 'not_needed', 'reason': spared}
        elif event == 'push' and ref != 'refs/heads/main':
            plan[key] = {'answer': 'run', 'reason': 'a version tag runs everything'}
        elif key in promoted:
            plan[key] = {'answer': 'reused', 'reason': 'the verified files are published', **promoted[key]}
        elif event == 'push' and key.endswith('-files'):
            plan[key] = {'answer': 'run', 'reason': 'no reusable files'}
        elif key in found:
            plan[key] = {'answer': 'reused', 'reason': 'an earlier job passed on the same source', **found[key]}
        else:
            plan[key] = {'answer': 'run', 'reason': 'no matching evidence'}
    return plan


def outputs(plan, run_id):
    """What the workflows read. An Android version runs when its tests, or on main its files, are missing."""
    def runs(key):
        return plan.get(key, {}).get('answer') == 'run'
    levels = [level for level in LEVELS if runs(f'android-{level}') or level == 35 and runs('android-files')]
    pictures = plan['android-35']
    return {
        'levels': levels,
        'test_levels': [level for level in LEVELS if runs(f'android-{level}')],
        'host': runs('host'), 'compile': runs('compile'), 'ios': runs('ios'), 'ios_files': runs('ios-files'),
        'pictures_run': pictures.get('run', run_id),
        'plan': plan,
    }


def table(plan):
    lines = ['| Check | Answer | Why |', '| --- | --- | --- |']
    for key, entry in plan.items():
        link = f" ([job]({entry['url']}))" if entry.get('url') else ''
        lines.append(f"| {evidence.SUITES[key].title} | {entry['answer'].replace('_', ' ')} | {entry['reason']}{link} |")
    return '\n'.join(lines)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--repository', required=True)
    parser.add_argument('--event', required=True)
    parser.add_argument('--ref', required=True)
    parser.add_argument('--draft', default='')
    parser.add_argument('--base', default='', help="the pull request's base commit")
    parser.add_argument('--run', type=int, required=True)
    parser.add_argument('--promoted', default='', help="release-artifacts.py's record, on main")
    arguments = parser.parse_args()
    draft, everything = arguments.draft == 'true', os.environ.get('RDD_FULL_VALIDATION', '').lower() == 'true'
    changed, found, promoted = None, {}, {}
    if arguments.base:
        try:
            changed = evidence.changed_since(arguments.base)
        except Exception as error:
            print(f'The base could not be compared: {error!r}')
    record = json.loads(arguments.promoted) if arguments.promoted.strip() else {}
    for key in ('android', 'ios'):
        if record.get(key, {}).get('reused'):
            entry = record[key]
            promoted[key + '-files'] = {'commit': entry['build_commit'], 'run': int(entry['run_url'].rsplit('/', 1)[1]),
                                        'job': entry['job'], 'url': f"{entry['run_url']}/job/{entry['job']}"}
    first = decide(arguments.event, arguments.ref, draft, changed, {}, promoted, everything, arguments.base)
    wanted = [key for key, entry in first.items() if entry['reason'] == 'no matching evidence']
    if wanted:
        try:
            found = evidence.search(wanted, arguments.repository, datetime.datetime.now(datetime.timezone.utc))
        except Exception as error:  # never let a lookup problem count as evidence
            print(f'Evidence could not be checked: {error!r}')
    plan = decide(arguments.event, arguments.ref, draft, changed, found, promoted, everything, arguments.base)
    print(table(plan))
    result = [f'{name}={value if isinstance(value, str) else json.dumps(value)}'
              for name, value in outputs(plan, arguments.run).items()]
    for variable, text in (('GITHUB_OUTPUT', '\n'.join(result)), ('GITHUB_STEP_SUMMARY', '### Plan\n\n' + table(plan))):
        if os.environ.get(variable):
            with open(os.environ[variable], 'a') as stream:
                stream.write(text + '\n')


if __name__ == '__main__':
    main()
