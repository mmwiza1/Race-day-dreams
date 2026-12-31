#!/usr/bin/env python3
"""Decide, one job at a time, whether an earlier result still answers for the current source.

Owner policy: test the code, not the branch. A new commit, a merge or a failure in another job does not invalidate a
passed test. A result is reused only when
  * the job ran in this repository's own pull request run, on a branch of this repository (never a fork),
  * the job passed, and every test step listed here really ran and passed (a skipped step is not evidence),
  * it is at most 14 days old, and
  * nothing that can affect it differs between that commit and this one: source, resources, dependencies, build files,
    test inputs or the job's own definition.
Anything unknown, different or unreachable means "run it". The original job is always named, never a copy of a copy.
`validation-plan.py` uses this to decide what to start; `release-gate.py` uses it again to check what was reused.
"""
import datetime, json, os, re, subprocess, urllib.request

# Runner images and emulator images change under the same name, so evidence expires. Two weeks is
# longer than any release candidate has waited for its merge and shorter than most image updates.
MAX_AGE_DAYS = 14
SEARCHED_RUNS = 30

# Pure documents: a pull request that changes nothing else needs no build and no device test.
# Data kept under docs/ is not a document: the host tests read route, artwork and baseline files there.
DATA_IN_DOCS = re.compile(r'docs/(?!screenshots/).+\.(json|txt)')
PAPERS = (
    re.compile(r'docs/screenshots/.+|docs/.+\.(?!json$|txt$)[^./]+'),
    # Shown inside the app, so not every root document is harmless.
    re.compile(r'(?!THIRD_PARTY\.md$)[^/]+\.md'),
)
# Files that cannot change any build or test result. A new kind of file counts as a difference until it is added on purpose.
DOCUMENTS = PAPERS + (
    DATA_IN_DOCS,
    # Decide what is reused, reported or started; they are part of no build. Their own tests run every time.
    re.compile(r'scripts/(test-)?(test-evidence|validation-plan|release-gate|release-requirements|ci-report|release-artifacts)\.py'),
    # Writes the release page only. Its own test runs in release-ready every time.
    re.compile(r'scripts/(test-)?release-notes\.py'),
    # Walks finished apps and keeps pictures. No build, test or release job reads these files.
    re.compile(r'scripts/audit/.+'),
    re.compile(r'\.github/workflows/audit-walks\.yml'),
    # Tells git which new files to leave out. Every job starts from a clean copy of what is already in the repository.
    re.compile(r'\.gitignore'),
)
# Every part of the repository somebody has thought about. Anything else is "unclassified" and is never reused past.
KNOWN = DOCUMENTS + tuple(re.compile(p) for p in (
    r'(app|domain|iosApp|sharedDomain|sharedHealth|sharedStorage|sharedUi|scripts|config|gradle|\.github|artwork|third_party|tools)/.+',
    r'(build|settings)\.gradle|gradle\.properties|gradlew(\.bat)?|THIRD_PARTY\.md|LICENSE|\.gitattributes|\.editorconfig',
))
ANDROID, MULTIPLATFORM = '.github/workflows/android.yml', '.github/workflows/multiplatform.yml'

IPHONE_SOURCES = (r'iosApp/(?!Info\.plist$).+', r'shared(Domain|Health|Storage|Ui)/src/ios(Main|Test)/.+')
IPHONE_CHECK = (r'scripts/(capture-ios-startup-stack\.py|check-ios-kotlin\.sh|ios-linux-libraries\.gradle|check-ios-startup\.swift|ios-ui-scope\.sh|test-ios-ui-scope\.py)',)
ANDROID_CODE = (r'app/src/(main/java|test|androidTest)/.+',)
HOST_TEST_SOURCES = (r'shared(Domain|Health|Storage|Ui)/src/(jvmTest|androidUnitTest)/.+', r'(domain|app)/src/test/.+')
# Tools, by the jobs that read them. Traced job by job in December 2026; a script that is not listed affects everything.
# Release tools: no build or app test reads them. Their own tests run in every plan. release-artifacts.py is stricter.
RELEASE_TOOLS = (r'scripts/(test-)?(app-version|development-assets|format-code|outdated-tests)\.py', r'scripts/(sign-distribution-apk|before-full-run)\.sh',
                 r'scripts/test-(android-gate|release-tools|screenshot-source|showcase|upgrade-snapshot|ios-ui-scope)\.py',
                 # Compares pictures with their source, after the tests. The Android job only reads its answer, on main.
                 r'scripts/screenshot-source\.py',
                 r'config/formatting\.json', r'\.github/(release\.yml|workflows/signing-identity\.yml)',
                 r'scripts/exercise_art(3d|_assets)?/.+', r'tools/widget-preview/.+')
# Read by the emulator jobs only, the second group by Android 15 only.
DEVICE_SCRIPTS = (r'scripts/(run-android-gate|optimised-android-gate|assert-not-debuggable)\.sh',)
UPGRADE_SCRIPTS = (r'scripts/(verify-android-upgrade|verify-signed-upgrade)\.sh', r'scripts/upgrade-(snapshot\.py|fixture\.json)')
# Read by host-tests only.
HOST_SCRIPTS = (r'scripts/(ExerciseGuidanceAudit\.java|test-domain\.sh|test-schema\.py|shared-schema\.py|verify-guidance-assets\.py)',
                r'scripts/(dream-map-source|dream-projection|dream_kotlin|(test|verify)-dream-artwork|test-dream-(map-source|screenshots))\.py',
                r'scripts/generate-[a-z-]+-geometry\.py', r'scripts/(generate|prepare)-dream-(basemaps|context)\.py')
SHARED_TESTS = (r'shared(Domain|Health|Storage|Ui)/src/commonTest/.+',)


class Suite:
    def __init__(self, title, workflow, job, name, steps, unrelated=(), inputs=()):
        # job: its key in the workflow file. name: what GitHub calls it in a run. steps: must all have passed.
        self.title, self.workflow, self.job, self.name, self.steps = title, workflow, job, name, tuple(steps)
        # inputs win over unrelated.
        self.unrelated = DOCUMENTS + tuple(re.compile(pattern) for pattern in RELEASE_TOOLS + tuple(unrelated))
        self.inputs = tuple(inputs)

    def affected_by(self, path):
        return any(p.fullmatch(path) for p in self.inputs) or not any(p.fullmatch(path) for p in self.unrelated)


DEVICE_TESTS = ('Run Android persistence and draft tests',)
OPTIMISED_TESTS = ('Run the focused classes against the optimised release code',)


def android(level, extra=()):
    # Android 15 alone rehearses the upgrade, and its optimised tests read their class list from multiplatform.yml.
    return Suite(f'Android {level} tests', ANDROID, 'build', f'build ({level})', DEVICE_TESTS + tuple(extra),
                 IPHONE_SOURCES + IPHONE_CHECK + HOST_TEST_SOURCES + SHARED_TESTS + HOST_SCRIPTS
                 + (() if level == 35 else UPGRADE_SCRIPTS + (re.escape(MULTIPLATFORM),)))


SUITES = {
    'host': Suite('Host tests', ANDROID, 'host-tests', 'host-tests', (
        'Offline-compatible domain tests',
        'Shared Kotlin, coaching simulation, database and backup tests',
        'Require every canonical exercise and routine illustration',
    ), IPHONE_SOURCES + IPHONE_CHECK + DEVICE_SCRIPTS + UPGRADE_SCRIPTS + (re.escape(MULTIPLATFORM),), (DATA_IN_DOCS,)),
    'compile': Suite('Lint and test compilation', ANDROID, 'code-check', 'code-check', (
        'Compile the Android app and every Android test',
        'Type-check the shared code and tests for iPhone',
    ), (r'iosApp/(?!Info\.plist$).+', re.escape(MULTIPLATFORM)) + HOST_TEST_SOURCES + HOST_SCRIPTS + DEVICE_SCRIPTS + UPGRADE_SCRIPTS),
    'android-28': android(28),
    'android-35': android(35, OPTIMISED_TESTS),
    'android-36': android(36),
    'ios': Suite('iPhone simulator tests', MULTIPLATFORM, 'apple-shared', 'apple / apple-shared', (
        'Compile and test the real shared code for this simulator architecture',
        'Test shared UI and the native document decoder',
        'Build the iOS simulator application',
        'Launch the iOS app and verify local database startup',
        'Exercise workout persistence through the iOS app',
    ), (re.escape(ANDROID),) + ANDROID_CODE + HOST_TEST_SOURCES + HOST_SCRIPTS + DEVICE_SCRIPTS + UPGRADE_SCRIPTS),
    'ios-files': Suite('iPhone release files', MULTIPLATFORM, 'apple-device', 'apple / apple-device', (
        'Verify the pinned Xcode',
        'Build for a physical iPhone without signing',
        'Verify the optional WidgetKit extension and standard app-only packaging',
    # The iPhone project uses app/src/main/assets and res, so only Android code and tests are listed.
    ), (re.escape(ANDROID), r'iosApp/(UITests|Tests)/.+', r'shared(Domain|Health|Storage|Ui)/src/iosTest/.+')
        + ANDROID_CODE + HOST_TEST_SOURCES + SHARED_TESTS + HOST_SCRIPTS + DEVICE_SCRIPTS + UPGRADE_SCRIPTS),
    # On main only: the published APK is built by the Android 15 job.
    'android-files': Suite('Android release files', ANDROID, 'build', 'build (35)', (
        'Build the distribution APK and the test APKs',
        'Require a non-debuggable distribution build',
        'Upload non-debuggable distribution APK',
        'Upload the seeded user data for the signed upgrade check',
    ), IPHONE_SOURCES + IPHONE_CHECK + HOST_TEST_SOURCES + SHARED_TESTS + (r'app/src/androidTest/.+',)),
}


def suite_definition(suite, workflow):
    """The suite's job and any workflow-wide settings, without when-to-run lines or comments."""
    kept, section, folded = [], None, False
    for line in workflow.splitlines():
        if re.match(r'\S', line) and not line.startswith('#'):
            section = 'global' if re.match(r'(env|defaults):', line) else None
        elif re.match(r'  [\w-]+:\s*$', line) and section != 'global':
            section = 'job' if line.strip() == suite.job + ':' else None
        if section is None or not line.strip() or line.lstrip().startswith('#'):
            continue
        if folded and re.match(r'      ', line):  # the rest of a when-to-run condition written over several lines
            continue
        folded = False
        if section == 'job' and re.match(r'    (if|needs): \S', line):
            folded = bool(re.search(r': [>|][-+]?\s*$', line))
            continue
        kept.append(line.rstrip())
    if not any(line.strip() == suite.job + ':' for line in kept):
        raise ValueError(f'{suite.workflow} has no {suite.job} job')
    return '\n'.join(kept)


def differences(suite, changed, tested_workflow, current_workflow):
    """Changed files that could affect the result. Empty means the evidence still applies."""
    found = [path for path in changed if path != suite.workflow and suite.affected_by(path)]
    if suite.workflow in changed and \
            suite_definition(suite, tested_workflow) != suite_definition(suite, current_workflow):
        found.append(f'{suite.workflow} ({suite.job} job)')
    return found


def unclassified(paths):
    return [path for path in paths if not any(p.fullmatch(path) for p in KNOWN)]


def recent(finished, now):
    made = datetime.datetime.fromisoformat(finished.replace('Z', '+00:00'))
    return datetime.timedelta(0) <= now - made <= datetime.timedelta(days=MAX_AGE_DAYS)


def job_state(suite, job):
    """('passed', '') or why this job's own result does not count."""
    if job is None:
        return 'missing', f'no job called "{suite.name}"'
    if job.get('status') != 'completed':
        return 'missing', 'the job has not finished'
    if job['conclusion'] != 'success':
        return {'failure': 'failed', 'timed_out': 'failed', 'cancelled': 'cancelled', 'skipped': 'skipped'}.get(
            job['conclusion'], 'failed'), f"the job ended as {job['conclusion']}"
    steps = {step['name']: step['conclusion'] for step in job.get('steps') or []}
    for step in suite.steps:
        if step not in steps:
            return 'missing', f'the step "{step}" was not in the job'
        if steps[step] != 'success':
            return ('skipped' if steps[step] == 'skipped' else 'failed'), f'the step "{step}" ended as {steps[step]}'
    return 'passed', ''


def one(jobs, name):
    found = [job for job in jobs if job['name'] == name]
    return found[0] if len(found) == 1 else None


def own_run(run, repository):
    """A pull request run of the release workflow, for a branch of this repository."""
    return (run.get('event') == 'pull_request' and run.get('path', '').split('@')[0] == ANDROID
            and (run.get('repository') or {}).get('full_name', repository) == repository
            and (run.get('head_repository') or {}).get('full_name') == repository
            and bool(re.fullmatch(r'[0-9a-f]{40}', run.get('head_sha') or '')))


def api(path):
    # Public run results are also readable without a token.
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


def changed_since(commit, git=git, head='HEAD'):
    # Names only, not contents: with them, looking at 30 runs took over three minutes instead of seconds.
    git('fetch', '--quiet', '--no-tags', '--depth=1', '--filter=blob:none', 'origin', commit)
    return git('diff', '--name-only', '--no-renames', '-z', commit, head).split('\0')[:-1]


COMPARED = {}  # HEAD does not move while a script runs


def judge(suite, run, job, repository, now, git=git):
    """Does this earlier job answer for HEAD? ('reused', reason) or one of the refusals, with the reason."""
    if not own_run(run, repository):
        return 'untrusted', "not this repository's own pull request run"
    state, reason = job_state(suite, job)
    if state != 'passed':
        return state, reason
    if job.get('head_sha', run['head_sha']) != run['head_sha'] or job.get('run_id', run['id']) != run['id']:
        return 'untrusted', 'the job does not belong to the run it was recorded with'
    if not recent(job['completed_at'], now):
        return 'expired', f"finished {job['completed_at']}, more than {MAX_AGE_DAYS} days ago or in the future"
    key = git, run['head_sha']
    if key not in COMPARED:
        COMPARED[key] = changed_since(run['head_sha'], git)
    changed = COMPARED[key]
    before = git('show', f"{run['head_sha']}:{suite.workflow}")
    blocking = differences(suite, changed, before, git('show', f'HEAD:{suite.workflow}'))
    if blocking:
        strange = unclassified(blocking)
        if strange:
            return 'unclassified', f'{len(strange)} files of a kind nobody has classified, such as {strange[0]}'
        return 'incompatible', f'{len(blocking)} relevant differences, such as {blocking[0]}'
    return 'reused', f'same source and tests ({len(changed)} unrelated files differ)'


def recorded(run, job):
    return {'commit': run['head_sha'], 'run': run['id'], 'job': job['id'], 'finished': job['completed_at'],
            'url': f"{run['html_url']}/job/{job['id']}"}


def search(wanted, repository, now, api=api, git=git, say=print):
    """{suite key: record} for every wanted suite that an earlier job still answers for, newest first."""
    found, tried = {}, {}
    runs = api(f'repos/{repository}/actions/workflows/{ANDROID.rsplit("/", 1)[1]}/runs'
               f'?event=pull_request&per_page={SEARCHED_RUNS}')['workflow_runs']
    for run in runs:
        left = [key for key in wanted if key not in found]
        if not left:
            break
        if not own_run(run, repository):
            continue
        try:
            jobs = api(f"repos/{repository}/actions/runs/{run['id']}/jobs?per_page=100")['jobs']
            for key in left:
                job = one(jobs, SUITES[key].name)
                state, reason = judge(SUITES[key], run, job, repository, now, git)
                if state == 'reused':
                    found[key] = recorded(run, job)
                    say(f"{key}: {run['head_sha'][:9]}, {reason}")
                elif job is not None and job['conclusion'] == 'success' and key not in tried:
                    tried[key] = True
                    say(f"{key}: {run['head_sha'][:9]} cannot be used: {state}, {reason}")
        except Exception as error:  # this run cannot be read; an older one may still do
            say(f"{run['head_sha'][:9]}: could not be checked: {error!r}")
    return found
