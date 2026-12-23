#!/usr/bin/env python3
"""Decide whether main can reuse the iOS simulator suite a pull request already passed.

Owner policy (0.31): a merge alone does not invalidate a passed test. Evidence is reused only when
  * a pull request run in this repository finished its apple-shared job successfully,
  * every test step in that job really ran and passed (a skipped suite is not evidence), and
  * nothing that can affect the iOS app or its tests differs between that commit and this one.
Anything unknown, different or unreachable means "run the suite". Writes reuse=true/false.
"""
import argparse, datetime, json, os, re, subprocess, sys, urllib.request

JOB = 'apple-shared'
WORKFLOW = '.github/workflows/multiplatform.yml'
MAX_AGE_DAYS = 14
# Every one of these must have run and passed.
TEST_STEPS = (
    'Compile and test the real shared code for this simulator architecture',
    'Test shared UI and the native document decoder',
    'Build the iOS simulator application',
    'Launch the iOS app and verify local database startup',
    'Exercise workout persistence through the iOS app',
)
# The only files that may differ: none is read by the iOS build, app or tests. A new kind of file
# counts as a difference until it is added here on purpose.
UNRELATED = (
    re.compile(r'docs/.+'),
    re.compile(r'[^/]+\.md'),
    re.compile(r'\.github/workflows/android\.yml'),
    re.compile(r'scripts/(test-)?ios-evidence\.py'),
)


def suite_definition(workflow):
    """The apple-shared job and any workflow-wide settings, without when-to-run lines or comments."""
    kept, section = [], None
    for line in workflow.splitlines():
        if re.match(r'\S', line) and not line.startswith('#'):
            section = 'global' if re.match(r'(env|defaults):', line) else None
        elif re.match(r'  [\w-]+:\s*$', line) and section != 'global':
            section = 'job' if line.strip() == JOB + ':' else None
        if section is None or not line.strip() or line.lstrip().startswith('#'):
            continue
        if section == 'job' and re.match(r'    (if|needs): \S', line):
            continue
        kept.append(line.rstrip())
    if not any(line.strip() == JOB + ':' for line in kept):
        raise ValueError(f'{WORKFLOW} has no {JOB} job')
    return '\n'.join(kept)


def differences(changed, tested_workflow, current_workflow):
    """Changed files that could affect the iOS result. Empty means the evidence still applies."""
    found = [path for path in changed if path != WORKFLOW and not any(p.fullmatch(path) for p in UNRELATED)]
    if WORKFLOW in changed and suite_definition(tested_workflow) != suite_definition(current_workflow):
        found.append(f'{WORKFLOW} ({JOB} job)')
    return found


def suite_passed(jobs):
    """The successful apple-shared job in a run, or None."""
    for job in jobs:
        if job['name'] != JOB or job['conclusion'] != 'success':
            continue
        steps = {step['name']: step['conclusion'] for step in job.get('steps') or []}
        if all(steps.get(name) == 'success' for name in TEST_STEPS):
            return job
    return None


def recent(created, now):
    made = datetime.datetime.fromisoformat(created.replace('Z', '+00:00'))
    return now - made <= datetime.timedelta(days=MAX_AGE_DAYS)


def api(path):
    # android.yml grants this job no Actions scope; public run results are also readable without a token.
    error = None
    for token in (os.environ.get('GH_TOKEN'), None):
        request = urllib.request.Request('https://api.github.com/' + path, headers={
            'Accept': 'application/vnd.github+json', 'User-Agent': 'ios-evidence'})
        if token:
            request.add_header('Authorization', 'Bearer ' + token)
        try:
            with urllib.request.urlopen(request, timeout=30) as response:
                return json.load(response)
        except OSError as caught:
            error = caught
    raise error


def git(*arguments):
    return subprocess.run(('git',) + arguments, check=True, capture_output=True, text=True).stdout


def find(repository, now):
    runs = api(f'repos/{repository}/actions/workflows/multiplatform.yml/runs'
               '?event=pull_request&status=success&per_page=10')['workflow_runs']
    current = git('show', f'HEAD:{WORKFLOW}')
    for run in runs:
        commit = run['head_sha']
        source = (run.get('head_repository') or {}).get('full_name')
        if source != repository or not recent(run['created_at'], now):
            continue
        job = suite_passed(api(f"repos/{repository}/actions/runs/{run['id']}/jobs?per_page=100")['jobs'])
        if not job:
            print(f'{commit[:9]}: the simulator suite did not run in full')
            continue
        git('fetch', '--quiet', '--no-tags', '--depth=1', 'origin', commit)
        changed = git('diff', '--name-only', '--no-renames', '-z', commit, 'HEAD').split('\0')[:-1]
        blocking = differences(changed, git('show', f'{commit}:{WORKFLOW}'), current)
        if not blocking:
            print(f'{commit}: same iOS source and tests ({len(changed)} unrelated files differ)')
            return commit, job['html_url']
        print(f'{commit[:9]}: {len(blocking)} relevant differences, such as {blocking[0]}')
    return None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--repository', required=True)
    arguments = parser.parse_args()
    try:
        found = find(arguments.repository, datetime.datetime.now(datetime.timezone.utc))
    except Exception as error:  # never let a lookup problem count as evidence
        print(f'Evidence could not be checked: {error!r}')
        found = None
    if found:
        message = f'iOS simulator suite: reused from commit {found[0]}, {found[1]}'
    else:
        message = 'iOS simulator suite: no matching evidence, so it runs now'
    print(message)
    for variable, text in (('GITHUB_OUTPUT', f"reuse={'true' if found else 'false'}"), ('GITHUB_STEP_SUMMARY', message)):
        if os.environ.get(variable):
            with open(os.environ[variable], 'a') as output:
                output.write(text + '\n')


if __name__ == '__main__':
    main()
