#!/usr/bin/env python3
"""Build once, verify and promote: reuse the release files a pull request already built.

Owner policy (December 2026): a merge alone is not a reason to rebuild an equivalent file. Each platform's
files are decided separately. They are promoted only when
  * the run belongs to this repository's own workflow file, for a branch of this repository (never a fork),
    and the whole run passed, including every build and check step listed here,
  * that workflow file is identical on this commit, so no other job could have replaced a file,
  * nothing that can affect the files differs: source, resources, dependencies, build files or version,
  * each file is present, not expired and unique, and its bytes match the digest GitHub recorded, and
  * the commit and version inside the file are the ones that run built.
Anything unknown, different or unreachable means "build it again", for that platform only.

  --promote   on main: decide, download, check and unpack; writes GitHub outputs
  --verify    before publishing: every file must carry the commit and version recorded for it

The files keep the commit they were built from. Signing never happens here: these files are unsigned.
"""
import argparse, datetime, hashlib, importlib.util, io, json, os, re, shutil, subprocess, sys, urllib.request, zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent


def sibling(name):
    spec = importlib.util.spec_from_file_location(name.replace('-', '_'), HERE / (name + '.py'))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


evidence, assets, versions = sibling('test-evidence'), sibling('development-assets'), sibling('app-version')

APK, DEVICE, SIMULATOR = 'Race-Day-Dreams-release-api-35', 'experimental-ios-device-unsigned', 'ios-simulator-universal-unsigned'
VCS_ENTRY = 'META-INF/version-control-info.textproto'
MAX_BYTES = 1 << 30


class Files:
    def __init__(self, title, workflow, required, artifacts, unrelated=()):
        # artifacts: {name in the run: the exact files it holds}. required: as in test-evidence.py.
        self.title, self.workflow, self.required, self.artifacts = title, workflow, required, artifacts
        self.unrelated = evidence.DOCUMENTS + tuple(re.compile(pattern) for pattern in unrelated)


ANDROID_JOBS = dict(evidence.SUITES['android'].required)
ANDROID_JOBS['build (35)'] += (
    'Build, lint and compile instrumentation tests',
    'Require a non-debuggable distribution build',
    'Upload non-debuggable distribution APK',
    'Upload the seeded user data for the signed upgrade check',
)
INFORMATION = ('source-commit.txt', 'bundle-version.txt', 'bundle-build.txt')


def with_checksums(*names):
    return tuple(names) + tuple(name + '.sha256' for name in names) + INFORMATION


PLATFORMS = {
    'android': Files('Android app', evidence.ANDROID, ANDROID_JOBS, {
        APK: ('app-release-unsigned.apk',),
        'upgrade-seed-api-35': ('upgrade-seed.tar.gz',),
        'Race-Day-Dreams-release-mapping-api-35': ('mapping.txt',),
    }, (r'iosApp/(?!Info\.plist$).+', r'shared(Domain|Health|Storage|Ui)/src/ios(Main|Test)/.+')),
    'ios': Files('iPhone apps', evidence.MULTIPLATFORM, {'apple-device': (
        'Verify the pinned Xcode',
        'Build for a physical iPhone without signing',
        'Build a universal unsigned iOS Simulator app for publication',
        'Verify the optional WidgetKit extension and standard app-only packaging',
    )}, {
        DEVICE: with_checksums('RaceDayDreams-iphoneos-unsigned.zip', 'RaceDayDreams-unsigned.ipa',
                               'RaceDayDreams-widgets-unsigned.ipa'),
        SIMULATOR: with_checksums('RaceDayDreams-simulator-universal.zip'),
    # The iPhone project uses app/src/main/assets and res, so only Android code and tests are listed.
    }, (re.escape(evidence.ANDROID), r'app/src/(main/java|test|androidTest)/.+')),
}


def differences(platform, changed):
    """Changed files that could affect the built files. The workflow must be identical, not just the job."""
    return [path for path in changed if not any(p.fullmatch(path) for p in platform.unrelated)]


def trusted(run, platform, repository, now):
    """A finished, successful pull request run of the expected workflow, on a branch of this repository."""
    return (run.get('status') == 'completed' and run.get('conclusion') == 'success'
            and run.get('event') == 'pull_request'
            and run.get('path', '').split('@')[0] == platform.workflow
            and (run.get('repository') or {}).get('full_name') == repository
            and (run.get('head_repository') or {}).get('full_name') == repository
            and bool(re.fullmatch(r'[0-9a-f]{40}', run.get('head_sha') or ''))
            and evidence.recent(run['created_at'], now))


def select(platform, run, listed, now):
    """The run's artifact records, one for each required name, or an error that says what is wrong."""
    chosen = {}
    for name in platform.artifacts:
        found = [item for item in listed if item['name'] == name]
        if len(found) != 1:
            raise ValueError(f'{name}: {len(found)} copies in the run, expected one')
        item = found[0]
        origin = item.get('workflow_run') or {}
        expires = datetime.datetime.fromisoformat(item['expires_at'].replace('Z', '+00:00'))
        if item['expired'] or expires <= now:
            raise ValueError(f'{name}: expired')
        if origin.get('id') != run['id'] or origin.get('head_sha') != run['head_sha'] \
                or origin.get('head_repository_id') != origin.get('repository_id'):
            raise ValueError(f'{name}: does not belong to this run')
        if not re.fullmatch(r'sha256:[0-9a-f]{64}', item.get('digest') or ''):
            raise ValueError(f'{name}: GitHub recorded no digest')
        chosen[name] = item
    return chosen


def unpack(data, item, expected, directory):
    """Check the downloaded bytes against GitHub's digest, then write exactly the expected files."""
    actual = 'sha256:' + hashlib.sha256(data).hexdigest()
    if actual != item['digest']:
        raise ValueError(f"{item['name']}: bytes do not match the recorded digest")
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        if sorted(archive.namelist()) != sorted(expected):
            raise ValueError(f"{item['name']}: unexpected files {sorted(archive.namelist())}")
        shutil.rmtree(directory, ignore_errors=True)
        directory.mkdir(parents=True)
        for name in expected:
            (directory / name).write_bytes(archive.read(name))
            if (directory / name).stat().st_size == 0:
                raise ValueError(f'{name}: empty')


def apk_commit(apk):
    """The commit Gradle recorded inside the APK. It is read, never written."""
    with zipfile.ZipFile(apk) as archive:
        text = archive.read(VCS_ENTRY).decode()
    found = re.findall(r'^\s*revision: "([0-9a-f]{40})"\s*$', text, re.M)
    if len(found) != 1:
        raise ValueError('The APK does not record the commit it was built from')
    return found[0]


def badging(apk):
    tool = Path(os.environ['ANDROID_HOME']) / 'build-tools/35.0.0/aapt'
    if not tool.is_file():
        tool = max(Path(os.environ['ANDROID_HOME']).glob('build-tools/*/aapt'))
    return subprocess.run([str(tool), 'dump', 'badging', str(apk)], check=True, capture_output=True, text=True).stdout


def check_android(apk, commit, name, code, badging=badging):
    if apk_commit(apk) != commit:
        raise ValueError(f'The APK was built from {apk_commit(apk)}, not {commit}')
    text = badging(apk)
    if not text.startswith(f"package: name='{assets.PACKAGE_NAME}' versionCode='{code}' versionName='{name}' "):
        raise ValueError(f'The APK is not {assets.PACKAGE_NAME} {name} / {code}')
    if 'application-debuggable' in text.splitlines():
        raise ValueError('The APK is debuggable')


def check_ios(device, simulator, commit, name, code):
    for kind in assets.IOS_KINDS:
        assets.check_ios_source(simulator if kind == 'ios-simulator' else device, name, code, commit, kind)


def check(key, directory, commit, name, code, badging=badging):
    """The files of one platform, unpacked in directory/<artifact name>/, are what they should be."""
    if key == 'android':
        check_android(directory / APK / 'app-release-unsigned.apk', commit, name, code, badging)
    else:
        check_ios(directory / DEVICE, directory / SIMULATOR, commit, name, code)


def download(path):
    """An artifact zip. GitHub redirects to storage, which must not receive the token."""
    class Bare(urllib.request.HTTPRedirectHandler):
        def redirect_request(self, request, stream, status, message, headers, url):
            if not url.startswith('https://'):
                raise ValueError('Unsafe redirect')
            return urllib.request.Request(url)
    request = urllib.request.Request('https://api.github.com/' + path, headers={
        'Authorization': 'Bearer ' + os.environ['GH_TOKEN'], 'User-Agent': 'rdd-release-artifacts'})
    with urllib.request.build_opener(Bare).open(request, timeout=120) as response:
        data = response.read(MAX_BYTES + 1)
    if len(data) > MAX_BYTES:
        raise ValueError('The artifact is too large')
    return data


def promote(key, repository, now, directory, version, api=evidence.api, git=evidence.git, download=download, badging=badging):
    """The provenance record of reusable files, now unpacked in directory, or None to build them again."""
    platform = PLATFORMS[key]
    workflow_file = platform.workflow.rsplit('/', 1)[1]
    runs = api(f'repos/{repository}/actions/workflows/{workflow_file}/runs'
               '?event=pull_request&status=success&per_page=10')['workflow_runs']
    for run in runs:
        if not trusted(run, platform, repository, now):
            continue
        commit, base = run['head_sha'], f"repos/{repository}/actions/runs/{run['id']}"
        try:
            if not evidence.suite_passed(platform, api(base + '/jobs?per_page=100')['jobs']):
                raise ValueError('the build or its checks did not run in full')
            git('fetch', '--quiet', '--no-tags', '--depth=1', 'origin', commit)
            changed = git('diff', '--name-only', '--no-renames', '-z', commit, 'HEAD').split('\0')[:-1]
            blocking = differences(platform, changed)
            if blocking:
                raise ValueError(f'{len(blocking)} relevant differences, such as {blocking[0]}')
            chosen = select(platform, run, api(base + '/artifacts?per_page=100')['artifacts'], now)
            for name, item in chosen.items():
                data = download(f"repos/{repository}/actions/artifacts/{item['id']}/zip")
                unpack(data, item, platform.artifacts[name], directory / name)
            check(key, directory, commit, *version, badging=badging)
        except Exception as error:  # this run's files cannot be used; an older run may still do
            print(f'{platform.title} {commit[:9]}: {error}')
            for name in platform.artifacts:
                shutil.rmtree(directory / name, ignore_errors=True)
            continue
        return {'reused': True, 'build_commit': commit, 'run_url': run['html_url'],
                'unrelated_files_changed': len(changed),
                'artifacts': {name: item['digest'] for name, item in chosen.items()}}
    return None


def ledger(release_commit, run_url, found):
    """Both commits for each platform: where its files were built, and the release that publishes them."""
    here = {'reused': False, 'build_commit': release_commit, 'run_url': run_url}
    return {'release_commit': release_commit, **{key: found.get(key) or here for key in PLATFORMS}}


def read_ledger(text, release_commit, run_url):
    """The recorded ledger, or one that says everything was built here (version tags)."""
    value = json.loads(text) if text and text.strip() else ledger(release_commit, run_url, {})
    if value.get('release_commit') != release_commit:
        raise ValueError('The provenance record is for another release commit')
    for key in PLATFORMS:
        entry = value[key]
        if not re.fullmatch(r'[0-9a-f]{40}', entry['build_commit']) or not re.fullmatch(assets.RUN_URL, entry['run_url']):
            raise ValueError(f'{key}: incomplete provenance')
        if not entry['reused'] and (entry['build_commit'], entry['run_url']) != (release_commit, run_url):
            raise ValueError(f'{key}: built here, but recorded elsewhere')
    return value


def main():
    parser = argparse.ArgumentParser()
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument('--promote', action='store_true')
    mode.add_argument('--verify', action='store_true')
    parser.add_argument('--repository')
    parser.add_argument('--commit', required=True)
    parser.add_argument('--run-url', required=True)
    parser.add_argument('--directory', type=Path)
    parser.add_argument('--provenance', type=Path, help='--verify writes the checked record here')
    parser.add_argument('--apk', type=Path)
    parser.add_argument('--ios-device', type=Path)
    parser.add_argument('--ios-simulator', type=Path)
    arguments = parser.parse_args()
    version = versions.read(HERE.parent)
    if arguments.verify:
        record = read_ledger(os.environ.get('PROVENANCE'), arguments.commit, arguments.run_url)
        check_android(arguments.apk, record['android']['build_commit'], *version)
        check_ios(arguments.ios_device, arguments.ios_simulator, record['ios']['build_commit'], *version)
        arguments.provenance.write_text(json.dumps(record, sort_keys=True, indent=1) + '\n')
        print(json.dumps(record, sort_keys=True, indent=1))
        return
    now, found, lines = datetime.datetime.now(datetime.timezone.utc), {}, []
    for key, platform in PLATFORMS.items():
        try:
            found[key] = promote(key, arguments.repository, now, arguments.directory, version)
        except Exception as error:  # never let a lookup problem count as a match
            print(f'{platform.title}: could not be checked: {error!r}')
            found[key] = None
        lines.append(f"{platform.title}: reused from commit {found[key]['build_commit']}, {found[key]['run_url']}"
                     if found[key] else f'{platform.title}: nothing reusable, so it is built now')
    outputs = [f"{key}={'true' if found[key] else 'false'}" for key in PLATFORMS]
    outputs.append('provenance=' + json.dumps(ledger(arguments.commit, arguments.run_url, found), sort_keys=True))
    print('\n'.join(lines))
    for variable, text in (('GITHUB_OUTPUT', outputs), ('GITHUB_STEP_SUMMARY', lines)):
        if os.environ.get(variable):
            with open(os.environ[variable], 'a') as stream:
                stream.write('\n'.join(text) + '\n')


if __name__ == '__main__':
    main()
