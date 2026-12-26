#!/usr/bin/env python3
"""Decide whether main can reuse a test suite that a pull request already passed.

Owner policy (0.31): a merge alone does not invalidate a passed test. Evidence is reused only when
  * a pull request run in this repository finished every job of the suite successfully,
  * every test step in those jobs really ran and passed (a skipped suite is not evidence), and
  * nothing that can affect the suite differs between that commit and this one: source, resources,
    dependencies, build files, test inputs or the job's own definition.
Anything unknown, different or unreachable means "run the suite". Writes reuse=true/false and commit.

Suites: `ios` (simulator suite) and `android` (Android 9/15/16, optimised release, shared Kotlin,
coaching simulations, database and backup tests, and screenshots).
"""
import argparse, datetime, json, os, re, subprocess, sys, urllib.request

# Runner images and emulator images change under the same name, so evidence expires. Two weeks is
# longer than any release candidate has waited for its merge and shorter than most image updates.
MAX_AGE_DAYS = 14

# A new kind of file counts as a difference until it is added to a list here on purpose.
DOCUMENTS = (
    re.compile(r'docs/.+'),
    # Shown inside the app, so not every root document is harmless.
    re.compile(r'(?!THIRD_PARTY\.md$)[^/]+\.md'),
    re.compile(r'scripts/(test-)?test-evidence\.py'),
    # Decides whether built files are reused; it is not part of any build. Its test runs every time.
    re.compile(r'scripts/(test-)?release-artifacts\.py'),
    # Writes the release page only. Its own test runs in release-ready every time.
    re.compile(r'scripts/(test-)?release-notes\.py'),
    # Walks finished apps and keeps pictures. No build, test or release job reads these files.
    re.compile(r'scripts/audit/.+'),
    re.compile(r'\.github/workflows/audit-walks\.yml'),
)
ANDROID, MULTIPLATFORM = '.github/workflows/android.yml', '.github/workflows/multiplatform.yml'


class Suite:
    def __init__(self, title, workflow, job, required, unrelated):
        # job: its key in the workflow. required: {job name in a run: steps that must have passed}.
        self.title, self.workflow, self.job, self.required = title, workflow, job, required
        self.unrelated = DOCUMENTS + tuple(re.compile(pattern) for pattern in unrelated)


HOST_TESTS = (
    'Offline-compatible domain tests',
    'Shared Kotlin, coaching simulation, database and backup tests',
)
DEVICE_TESTS = ('Run Android persistence and draft tests',)
OPTIMISED_TESTS = ('Run the focused classes against the optimised release code',)
SUITES = {
    'ios': Suite('iOS simulator suite', MULTIPLATFORM, 'apple-shared', {'apple-shared': (
        'Compile and test the real shared code for this simulator architecture',
        'Test shared UI and the native document decoder',
        'Build the iOS simulator application',
        'Launch the iOS app and verify local database startup',
        'Exercise workout persistence through the iOS app',
    )}, (re.escape(ANDROID),)),
    'android': Suite('Android 9, 15 and 16 suite', ANDROID, 'build', {
        'build (28)': DEVICE_TESTS,
        'build (35)': HOST_TESTS + DEVICE_TESTS + OPTIMISED_TESTS,
        'build (36)': DEVICE_TESTS,
    # Only iPhone sources. multiplatform.yml is NOT here: the optimised tests read their class list
    # from it, so a change there is compared like any other test input.
    }, (r'iosApp/.+', r'shared(Domain|Health|Storage|Ui)/src/ios(Main|Test)/.+')),
}


def suite_definition(suite, workflow):
    """The suite's job and any workflow-wide settings, without when-to-run lines or comments."""
    kept, section = [], None
    for line in workflow.splitlines():
        if re.match(r'\S', line) and not line.startswith('#'):
            section = 'global' if re.match(r'(env|defaults):', line) else None
        elif re.match(r'  [\w-]+:\s*$', line) and section != 'global':
            section = 'job' if line.strip() == suite.job + ':' else None
        if section is None or not line.strip() or line.lstrip().startswith('#'):
            continue
        if section == 'job' and re.match(r'    (if|needs): \S', line):
            continue
        kept.append(line.rstrip())
    if not any(line.strip() == suite.job + ':' for line in kept):
        raise ValueError(f'{suite.workflow} has no {suite.job} job')
    return '\n'.join(kept)


def differences(suite, changed, tested_workflow, current_workflow):
    """Changed files that could affect the result. Empty means the evidence still applies."""
    found = [path for path in changed
             if path != suite.workflow and not any(p.fullmatch(path) for p in suite.unrelated)]
    if suite.workflow in changed and \
            suite_definition(suite, tested_workflow) != suite_definition(suite, current_workflow):
        found.append(f'{suite.workflow} ({suite.job} job)')
    return found


def suite_passed(suite, jobs):
    """Every required job of the suite passed in full in this run."""
    for name, tests in suite.required.items():
        matching = [job for job in jobs if job['name'] == name]
        if len(matching) != 1 or matching[0]['conclusion'] != 'success':
            return False
        steps = {step['name']: step['conclusion'] for step in matching[0].get('steps') or []}
        if not all(steps.get(test) == 'success' for test in tests):
            return False
    return True


def recent(created, now):
    made = datetime.datetime.fromisoformat(created.replace('Z', '+00:00'))
    return datetime.timedelta(0) <= now - made <= datetime.timedelta(days=MAX_AGE_DAYS)


def api(path):
    # android.yml grants this job no Actions scope; public run results are also readable without a token.
    error = None
    for token in (os.environ.get('GH_TOKEN'), None):
        request = urllib.request.Request('https://api.github.com/' + path, headers={
            'Accept': 'application/vnd.github+json', 'User-Agent': 'rdd-test-evidence'})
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


def find(suite, repository, now, api=api, git=git):
    workflow_file = suite.workflow.rsplit('/', 1)[1]
    runs = api(f'repos/{repository}/actions/workflows/{workflow_file}/runs'
               '?event=pull_request&status=success&per_page=10')['workflow_runs']
    current = git('show', f'HEAD:{suite.workflow}')
    for run in runs:
        commit = run['head_sha']
        source = (run.get('head_repository') or {}).get('full_name')
        if source != repository or not recent(run['created_at'], now):
            continue
        if not suite_passed(suite, api(f"repos/{repository}/actions/runs/{run['id']}/jobs?per_page=100")['jobs']):
            print(f'{commit[:9]}: the suite did not run in full')
            continue
        git('fetch', '--quiet', '--no-tags', '--depth=1', 'origin', commit)
        changed = git('diff', '--name-only', '--no-renames', '-z', commit, 'HEAD').split('\0')[:-1]
        blocking = differences(suite, changed, git('show', f'{commit}:{suite.workflow}'), current)
        if not blocking:
            print(f'{commit}: same source and tests ({len(changed)} unrelated files differ)')
            return commit, run['html_url']
        print(f'{commit[:9]}: {len(blocking)} relevant differences, such as {blocking[0]}')
    return None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--repository', required=True)
    parser.add_argument('--suite', required=True, choices=sorted(SUITES))
    arguments = parser.parse_args()
    suite = SUITES[arguments.suite]
    try:
        found = find(suite, arguments.repository, datetime.datetime.now(datetime.timezone.utc))
    except Exception as error:  # never let a lookup problem count as evidence
        print(f'Evidence could not be checked: {error!r}')
        found = None
    if found:
        message = f'{suite.title}: reused from commit {found[0]}, {found[1]}'
    else:
        message = f'{suite.title}: no matching evidence, so it runs now'
    print(message)
    result = f"reuse={'true' if found else 'false'}\ncommit={found[0] if found else ''}"
    for variable, text in (('GITHUB_OUTPUT', result), ('GITHUB_STEP_SUMMARY', message)):
        if os.environ.get(variable):
            with open(os.environ[variable], 'a') as output:
                output.write(text + '\n')


if __name__ == '__main__':
    main()
