#!/usr/bin/env python3
"""Find the iPhone simulator app the checks already built, for the walks, so that a Mac need not build it again.

  python3 scripts/audit/ios_app.py find OUT_FOLDER     Linux: look, download, check. Prints run=NUMBER, or run= to build.
  python3 scripts/audit/ios_app.py check APP_FOLDER    Mac: the app fits this Mac and this simulator system.

An app is used only if test-evidence.py's own rules hold for the job that built it (our pull request run, passed, at most
14 days old, nothing that goes into the app changed) and the file is what that job made: commit, checksum, version,
architecture. Anything else, or any error, means "build it". This chooses which app a walk opens. It is never evidence
for a release: no plan and no gate reads it.
"""
import datetime, hashlib, importlib.util, io, json, os, plistlib, re, struct, subprocess, sys, zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
spec = importlib.util.spec_from_file_location('evidence', ROOT / 'scripts/test-evidence.py')
evidence = importlib.util.module_from_spec(spec)
spec.loader.exec_module(evidence)

ARTIFACT, ZIP, XCODE = 'experimental-ios-simulator-app', 'RaceDayDreams-simulator.zip', '17F113'
ios = evidence.SUITES['ios']
# The app itself, not its tests: a changed test needs no new app, exactly as for the iPhone release files.
APP = evidence.Suite('iPhone simulator app', ios.workflow, ios.job, ios.name, (
    'Inspect actual Apple toolchain and simulator availability',  # refuses any other Xcode
    'Build the iOS simulator application',
    'Launch the iOS app and verify local database startup',
))
APP.unrelated = evidence.SUITES['ios-files'].unrelated


def architectures(binary):
    """The processor types in a Mach-O file, read without a Mac."""
    names = {0x0100000C: 'arm64', 0x01000007: 'x86_64'}
    magic = struct.unpack('>I', binary[:4])[0]
    if magic == 0xCAFEBABE:
        count = struct.unpack('>I', binary[4:8])[0]
        return {names.get(struct.unpack('>I', binary[8 + 20 * i:12 + 20 * i])[0], '?') for i in range(count)}
    if magic == 0xCFFAEDFE:
        return {names.get(struct.unpack('<I', binary[4:8])[0], '?')}
    return set()


def problem(artifact, commit, version):
    """Why these downloaded bytes may not be used, or ''. version: (name, build) of the current source."""
    try:
        with zipfile.ZipFile(io.BytesIO(artifact)) as outer:
            app, listed, made = (outer.read(n) for n in (ZIP, 'simulator-app.sha256', 'source-commit.txt'))
        if made.decode().strip() != commit:
            return 'made from another commit than its run'
        if listed.decode().split()[:1] != [hashlib.sha256(app).hexdigest()]:
            return 'the checksum does not fit'
        with zipfile.ZipFile(io.BytesIO(app)) as inner:
            info = plistlib.loads(inner.read('RaceDayDreams.app/Info.plist'))
            kinds = architectures(inner.read('RaceDayDreams.app/RaceDayDreams'))
        if info.get('CFBundleIdentifier') != 'org.racedaydreams.ios' or info.get('DTPlatformName') != 'iphonesimulator':
            return 'not our simulator app'
        if info.get('DTXcodeBuild') != XCODE:
            return f"built with Xcode {info.get('DTXcodeBuild')}"
        if (info.get('CFBundleShortVersionString'), info.get('CFBundleVersion')) != version:
            return 'another app version'
        if 'arm64' not in kinds:
            return f'built for {sorted(kinds)}, the walks use arm64'
        return ''
    except (KeyError, ValueError, OSError, struct.error, zipfile.BadZipFile) as error:
        return f'cannot be read: {error!r}'


def the_artifact(listed, commit):
    found = [a for a in listed if a['name'] == ARTIFACT and not a['expired']
             and (a.get('workflow_run') or {}).get('head_sha') == commit]
    return found[0] if len(found) == 1 else None


def download(repository, number):
    return subprocess.run(['gh', 'api', f'repos/{repository}/actions/artifacts/{number}/zip'], check=True, capture_output=True).stdout


def find(repository, version, now, api=evidence.api, git=evidence.git, download=download, say=print):
    """(run, bytes), or (None, None) when the app must be built."""
    evidence.SUITES['ios-app'] = APP
    try:
        record = evidence.search(['ios-app'], repository, now, api, git, say).get('ios-app')
        if not record:
            say('No earlier job still fits: build the app')
            return None, None
        artifact = the_artifact(api(f"repos/{repository}/actions/runs/{record['run']}/artifacts?per_page=100")['artifacts'], record['commit'])
        if not artifact:
            say('The app of that run is missing or expired: build it')
            return None, None
        content = download(repository, artifact['id'])
        wrong = problem(content, record['commit'], version)
        if wrong:
            say(f'The app of run {record["run"]} is refused, {wrong}: build it')
            return None, None
        say(f'Use the app of run {record["run"]}, commit {record["commit"]}, {record["url"]}')
        return record['run'], content
    except Exception as error:  # a walk must never fail because reuse could not be decided
        say(f'Could not be decided, {error!r}: build the app')
        return None, None
    finally:
        del evidence.SUITES['ios-app']


def fits(info, runtime, machine, kinds):
    """On the Mac: does the app run on this simulator system and processor?"""
    number = lambda text: tuple(int(part) for part in re.findall(r'\d+', text)[:2])
    if machine not in kinds:
        return f'the app is for {sorted(kinds)}, this Mac is {machine}'
    if number(info['MinimumOSVersion']) > number(runtime):
        return f"the app needs iOS {info['MinimumOSVersion']}, the simulator has {runtime}"
    return ''


def main():
    command, folder = sys.argv[1], Path(sys.argv[2])
    if command == 'check':
        info = plistlib.loads((folder / 'Info.plist').read_bytes())
        runtimes = json.loads(subprocess.run(['xcrun', 'simctl', 'list', 'runtimes', '-j'], check=True, capture_output=True).stdout)['runtimes']
        system = [r['version'] for r in runtimes if r['isAvailable'] and r['platform'] == 'iOS'][-1]
        wrong = fits(info, system, os.uname().machine, architectures((folder / 'RaceDayDreams').read_bytes()[:4096]))
        sys.exit(wrong or print(f"fits iOS {system}, built with Xcode {info['DTXcodeBuild']} and {info['DTSDKName']}"))
    source = plistlib.loads((ROOT / 'iosApp/Info.plist').read_bytes())
    run, content = find(os.environ['GITHUB_REPOSITORY'], (source['CFBundleShortVersionString'], source['CFBundleVersion']),
                        datetime.datetime.now(datetime.timezone.utc), say=lambda text: print(text, file=sys.stderr))
    if run:
        folder.mkdir(parents=True, exist_ok=True)
        zipfile.ZipFile(io.BytesIO(content)).extractall(folder)
    print(f"run={run or ''}")


if __name__ == '__main__':
    main()
