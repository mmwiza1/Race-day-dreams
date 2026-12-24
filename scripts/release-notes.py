#!/usr/bin/env python3
"""Render maintained user-facing notes plus verified build identity. No user data/logs."""
from pathlib import Path
import argparse
import importlib.util
import json
import re

spec = importlib.util.spec_from_file_location('development_assets', Path(__file__).with_name('development-assets.py'))
assets = importlib.util.module_from_spec(spec)
spec.loader.exec_module(assets)

# The files people download, in the order the page shows them.
DOWNLOADS = ('apk', 'ipa', 'ipa-widgets')


def file_name(version, kind):
    return assets.names(version)[0] if kind == 'apk' else assets.ios_names(version, kind)[0]


def megabytes(count):
    return f'{count / 1_048_576:.1f} MB'


def size_text(count):
    return f'{megabytes(count)} ({count:,} bytes)'


def change_text(count, before):
    if before is None:
        return '–'
    difference = count - before
    sign = '+' if difference > 0 else '−' if difference < 0 else ''
    return f'{sign}{abs(difference) / 1_048_576:.1f} MB'


def prepared_sizes(directory, version):
    sizes = {kind: (Path(directory) / file_name(version, kind)).stat().st_size for kind in DOWNLOADS}
    if any(size == 0 for size in sizes.values()):
        raise ValueError('An empty download cannot be published')
    return sizes


def previous_sizes(listing_text, manifest_text, version):
    """Sizes of the version being replaced. Nothing is guessed: a missing file has no change shown."""
    before = json.loads(manifest_text)['versionName']
    if before == version:
        return None, {}
    live = {asset['name']: int(asset['size']) for asset in json.loads(listing_text)['assets']}
    found = {kind: live.get(file_name(before, kind)) for kind in DOWNLOADS}
    return before, {kind: size for kind, size in found.items() if size}


def size_table(version, code, url, sizes, before=None, previous=None):
    label = {'apk': 'Android', 'ipa': 'iPhone', 'ipa-widgets': 'iPhone with widgets (experimental)'}
    signing = {'apk': 'Release key; installs directly', 'ipa': 'Unsigned; sign it yourself first',
               'ipa-widgets': 'Unsigned; sign the app and its widget yourself first'}
    change = f' | Change from {before}' if before else ''
    rows = [f'| Download | Size{change} | Signing |', '| --- | ---' + (' | ---' if before else '') + ' | --- |']
    for kind in DOWNLOADS:
        cells = [f'**[{label[kind]}]({url}/{file_name(version, kind)})**', size_text(sizes[kind])]
        if before:
            cells.append(change_text(sizes[kind], (previous or {}).get(kind)))
        rows.append('| ' + ' | '.join(cells + [signing[kind]]) + ' |')
    return f'Version **{version}**, build {code}.\n\n' + '\n'.join(rows) + '\n'


def render(root, commit, run_url, development=False, tag=None, signing_certificate=None,
           sizes=None, before=None, previous=None, provenance=None):
    build = (root / 'app/build.gradle').read_text()
    name = re.search(r"versionName\s+'([^']+)'", build).group(1)
    code = re.search(r'versionCode\s+(\d+)', build).group(1)
    if not re.fullmatch(r'[a-zA-Z0-9.-]+', name):
        raise ValueError('Unsafe version name')
    if not re.fullmatch(r'[0-9a-f]{40}', commit):
        raise ValueError('Full commit SHA required')
    if not re.fullmatch(r'https://github.com/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+/actions/runs/\d+', run_url):
        raise ValueError('Actions evidence link required')
    if not development and tag != 'v' + name:
        raise ValueError('Tag must match the built app version')
    if signing_certificate is not None and not re.fullmatch(r'[0-9a-f]{64}', signing_certificate):
        raise ValueError('Release certificate SHA-256 required')

    release = re.match(r'(\d+)\.(\d+)\.(\d+)', name)
    source = root / ('docs/RELEASE_' + '_'.join(release.groups()) + '.md')
    notes = source.read_text().strip()

    expected_title = r'^# Race Day Dreams ' + re.escape(name) + r'\s*$'
    if not re.search(expected_title, notes, re.M):
        raise ValueError('Release title must match the built app version')

    required = ("What's new", 'Improvements', 'Fixes', 'Known limitations')
    for section in required:
        if not re.search(r'^## ' + re.escape(section) + r'\s*$', notes, re.M):
            raise ValueError('Missing human-readable section: ' + section)

    generated = ('Download', 'Installation and first launch', 'Build information')
    for section in generated:
        if re.search(r'^## ' + re.escape(section) + r'\s*$', notes, re.M):
            raise ValueError('Section is generated automatically: ' + section)

    intro, sections = re.compile(r'(?=^## )', re.M).split(notes, maxsplit=1)
    status = (
        '> **Latest Development Build — pre-release.** This rolling download tracks '
        'verified `main`; it is not a permanent release.'
        if development else
        '> **Test pre-release.** This is not a Play Store/production package.'
    )

    repository_url = run_url.split('/actions/runs/')[0]
    repository = repository_url.removeprefix('https://github.com/')
    release_tag = 'development' if development else tag
    assets_url = f'{repository_url}/releases/download/{release_tag}'
    preview_files = (
        ('home-material-brand-light.png', 'Today’s running session'),
        ('exercise-library-refined-dark.png', 'Illustrated exercise library'),
        ('running-trends-distance.png', 'Recorded running progress'),
        ('training-recovery.png', 'Optional recovery guidance'),
    )
    preview = ''
    screenshots = root / 'docs/screenshots'
    if screenshots.exists():
        if any(not (screenshots / name).is_file() for name, _ in preview_files):
            raise ValueError('Release preview screenshot is missing')
        rows = []
        for offset in (0, 2):
            images = []
            for filename, label in preview_files[offset:offset + 2]:
                image_url = f'https://raw.githubusercontent.com/{repository}/{commit}/docs/screenshots/{filename}'
                images.append(f'<a href="{image_url}"><img src="{image_url}" width="240" alt="{label}"></a>')
            rows.append(' '.join(images))
        preview = '\n### See the app\n\nGenuine production screens with synthetic demonstration records, not real athlete results.\n\n' + '\n\n'.join(rows) + '\n'

    signing_line = (
        'debug-signed Android test build (cannot update other installations in place)'
        if signing_certificate is None else
        'Android build signed with the Race Day Dreams release key (certificate SHA-256 '
        f'`{signing_certificate}`)'
    )
    table = '' if sizes is None else size_table(name, code, assets_url, sizes, before, previous) + '\n'
    download = f'''## Download

{table}- **[Download for Android]({assets_url}/Race-Day-Dreams-{name}.apk)** — `Race-Day-Dreams-{name}.apk`
- **[SHA-256 checksum]({assets_url}/Race-Day-Dreams-{name}.apk.sha256)** — `Race-Day-Dreams-{name}.apk.sha256`
- **Build:** {signing_line}

Open **Assets** at the bottom of this GitHub release to download the APK and its
checksum. The checksum file can be used to verify download integrity.
'''
    if development:
        download += f'''
### Unsigned iOS developer/test builds

These are **unsigned engineering builds, not installable consumer apps**. There is no App Store
or TestFlight version. **Build information** below names the commit they were built from.

- **[iOS Simulator app]({assets_url}/Race-Day-Dreams-{name}-ios-simulator.zip)** — universal
  arm64 + x86_64, for Xcode's iOS Simulator on a Mac
  ([SHA-256]({assets_url}/Race-Day-Dreams-{name}-ios-simulator.zip.sha256))
- **[Unsigned iPhone arm64 app]({assets_url}/Race-Day-Dreams-{name}-iphoneos-unsigned.zip)** — for
  developers who can sign and provision it with their own Apple developer account
  ([SHA-256]({assets_url}/Race-Day-Dreams-{name}-iphoneos-unsigned.zip.sha256))
- **[Unsigned iPhone .ipa]({assets_url}/Race-Day-Dreams-{name}-unsigned.ipa)** — the same app
  packaged as an `.ipa`, for sideloading tools such as AltStore or Sideloadly that re-sign it with
  your own Apple ID; it cannot be installed as-is. It has no widgets
  ([SHA-256]({assets_url}/Race-Day-Dreams-{name}-unsigned.ipa.sha256))
- **[Unsigned iPhone .ipa with widgets, experimental]({assets_url}/{file_name(name, 'ipa-widgets')})** —
  the same app plus its home-screen widgets. Your signing tool must also sign the widget and give both
  the same App Group. Not tested on a physical iPhone; if it does not install, use the standard file
  ([SHA-256]({assets_url}/{file_name(name, 'ipa-widgets')}.sha256))
- **[Build information]({assets_url}/Race-Day-Dreams-{name}-build-info.txt)** — version, commits,
  CI runs and SHA-256 of every binary

Simulator: unzip, boot a simulator in Xcode, then run
`xcrun simctl install booted RaceDayDreams.app`. The iPhone build cannot be installed on a phone
until you re-sign it; see TEST_BUILD.md.
'''

    if signing_certificate is None:
        installation = f'''## Installation and first launch

1. Download `Race-Day-Dreams-{name}.apk` from **Assets**.
2. Open the APK. If Android blocks the install, allow **Install unknown apps** only
   for the browser or file manager you are using, then retry.
3. Existing testers should export a complete local backup before upgrading.
4. Install and open Race Day Dreams. No account, subscription, analytics or Internet
   connection is required by the app.
5. If Android reports a signing conflict, back up your data, uninstall the previous
   debug build, install this APK, then restore your backup.

This test build is signed with a temporary CI key, so it cannot be updated in place and
Settings › App updates cannot install newer versions over it. Upgrades use the
backup/reinstall/restore path above.
'''
    else:
        installation = f'''## Installation and first launch

1. **Already using a Race Day Dreams build signed with the release key?** Open
   **Settings › App updates** to download and install this version over your current one,
   keeping your data. Android asks you to approve the update.
2. To install manually, download `Race-Day-Dreams-{name}.apk` from **Assets** and open it.
   If Android blocks the install, allow **Install unknown apps** only for the browser or
   file manager you are using, then retry.
3. **Moving from an older test build** (signed with a temporary key)? Android reports a
   signing conflict because the keys differ. Do this once: in **Record a run**, choose
   **Complete backup (app + recordings)** and keep the file safe; uninstall the old copy;
   install this APK; then use **Restore complete backup…** and **Validate and restore**.
   Later versions then install as normal updates.
4. No account, subscription or analytics. The app works without an Internet connection; it
   only contacts GitHub to check for and download updates (optional, in Settings).
'''

    origins = (assets.origin_lines(provenance, commit, run_url) if provenance else
               ['Published files: built from this commit in the publishing run.'])
    built = ''.join(f'- {line}\n' for line in origins)
    build_info = f'''## Build information

- Version: {name} / versionCode {code}
- Commit: `{commit}`
- [Publishing run]({run_url}): signed the Android app, checked every published file and tested the update from
  the previous version.
{built}- Android 9, 15 and 16, shared code and backup tests passed in that run or, when no Android source or test
  changed since, in the earlier run named by its `release-ready` job.
- Physical Galaxy S24 acceptance remains a separate human checklist in TEST_BUILD.md;
  emulator success does not establish outdoor GNSS, BLE, audio or battery behaviour.
'''
    if development:
        build_info += '''- iOS: the Native tests, simulator
  startup and XCUITests passed in this run or, when no iOS source or test changed since, in the
  earlier run named by its `ios-evidence` job. iOS builds are unsigned and untested on physical iPhones.
'''

    return (
        intro.rstrip() + '\n\n' + status + '\n\n' +
        download.rstrip() + '\n\n' +
        installation.rstrip() + '\n\n' + preview + '\n' +
        sections.lstrip().rstrip() + '\n\n' +
        build_info.rstrip() + '\n'
    )


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--commit', required=True)
    parser.add_argument('--run-url', required=True)
    parser.add_argument('--tag')
    parser.add_argument('--development', action='store_true')
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--signing-certificate')
    parser.add_argument('--assets', type=Path, help='the files about to be published')
    parser.add_argument('--provenance', type=Path, help='checked record from release-artifacts.py --verify')
    parser.add_argument('--live-assets', type=Path)
    parser.add_argument('--live-manifest', type=Path)
    args = parser.parse_args()
    extra = {'provenance': json.loads(args.provenance.read_text())} if args.provenance else {}
    if args.development:
        if not args.assets:
            parser.error('--development needs --assets, so the page shows real sizes')
        version = re.search(r"versionName\s+'([^']+)'",
                            (Path(__file__).resolve().parents[1] / 'app/build.gradle').read_text()).group(1)
        extra['sizes'] = prepared_sizes(args.assets, version)
        if args.live_assets and args.live_manifest:
            extra['before'], extra['previous'] = previous_sizes(
                args.live_assets.read_text(), args.live_manifest.read_text(), version)
    output = render(
        Path(__file__).resolve().parents[1],
        args.commit,
        args.run_url,
        args.development,
        args.tag,
        args.signing_certificate or None,
        **extra,
    )
    args.output.write_text(output)
