#!/usr/bin/env python3
"""Count what CI really used, and what Stage 2 would have done. It only reads, and decides nothing.

  --branch NAME [--branch NAME]   the CI efficiency table for a release report (docs/assurance/RELEASE_REPORT_TEMPLATE.md)
  --observe RUN --base COMMIT     one ready pull request run, compared with the proposed Stage 2 rules

When failed jobs are run again GitHub lists the finished jobs once more under the new attempt. Adding those copies up made
the figures published before December 2026 too high, so each execution is counted once here.
Minutes are machine time added together. They are neither waiting time nor a bill: the repository is public and pays nothing.
"""
import argparse, collections, datetime, importlib.util, json, re, sys
from pathlib import Path

spec = importlib.util.spec_from_file_location('planning', Path(__file__).resolve().parent / 'validation-plan.py')
planning = importlib.util.module_from_spec(spec)
spec.loader.exec_module(planning)
evidence = planning.evidence
WALKS = '.github/workflows/audit-walks.yml'
# Changes for which Android 9 and 16 must never wait, taken from docs/testing-strategy/07-ROUTINE-MATRIX.md.
VERSION_RISK = re.compile(r'.*(widget|record|health|permission|manifest|notification|alarm|background|service|backup|storage'
                          r'|schema|migration|database|sqlite|gradle|proguard|workflows/|scripts/).*', re.I)


def moment(text):
    return datetime.datetime.fromisoformat(text.replace('Z', '+00:00'))


def minutes(job):
    if not (job.get('runner_name') and job.get('started_at') and job.get('completed_at')):
        return 0.0
    return max(0.0, (moment(job['completed_at']) - moment(job['started_at'])).total_seconds() / 60)


def machine(job):
    return 'mac' if any('macos' in label for label in job.get('labels') or []) else 'linux'


def executions(jobs):
    """Each execution once: a copy listed under a later attempt has the same run, name and start time."""
    seen, kept = set(), []
    for job in sorted(jobs, key=lambda job: job.get('run_attempt', 1)):
        key = job['run_id'], job['name'], job['started_at']
        if minutes(job) and key in seen:
            continue
        seen.add(key)
        kept.append(job)
    return kept


def pages(api, path, field):
    found, page = [], 1
    while True:
        part = api(f"{path}{'&' if '?' in path else '?'}per_page=100&page={page}")[field]
        found += part
        if len(part) < 100:
            return found
        page += 1


def summary(runs, jobs):
    """The figures of one release. jobs may hold repeated copies."""
    once = executions(jobs)
    path = {run['id']: run['path'].split('@')[0] for run in runs}
    used = collections.Counter()
    for job in once:
        used['walks' if path[job['run_id']] == WALKS else 'checks', machine(job)] += minutes(job)
    ran = [job for job in once if minutes(job) and path[job['run_id']] != WALKS]
    again = collections.Counter((job['run_id'], job['name']) for job in ran)
    heavy = {evidence.SUITES[key].name for key in evidence.SUITES}
    ready = [run for run in runs if path[run['id']] == evidence.ANDROID
             and any(job['run_id'] == run['id'] and job['name'] in heavy - {'host-tests', 'code-check'} for job in ran)]
    return {
        'linux': used['checks', 'linux'], 'mac': used['checks', 'mac'],
        'walks_linux': used['walks', 'linux'], 'walks_mac': used['walks', 'mac'],
        'copies': len(jobs) - len(once),
        'copied_minutes': sum(map(minutes, jobs)) - sum(map(minutes, once)),
        'full_runs': len(ready),
        'failed': [job for job in ran if job['conclusion'] in ('failure', 'timed_out')],
        'cancelled': [job for job in ran if job['conclusion'] == 'cancelled'],
        'never_started': [job for job in once if job['conclusion'] == 'cancelled' and not minutes(job)],
        'repeated': [key for key, count in again.items() if count > 1],
        'first': min((run['created_at'] for run in ready), default=None),
        'last': max((job['completed_at'] for job in ran), default=None),
    }


def efficiency(figures):
    total = figures['linux'] + figures['mac']
    lost = sum(map(minutes, figures['failed'])), sum(map(minutes, figures['cancelled']))
    waited = ''
    if figures['first'] and figures['last']:
        waited = f"{(moment(figures['last']) - moment(figures['first'])).total_seconds() / 3600:.1f} h"
    rows = [
        ('Checks, Linux', f"{figures['linux']:.0f} min"), ('Checks, Mac', f"{figures['mac']:.0f} min"),
        ('Checks, together', f'{total:.0f} min'),
        ('Walks, Linux / Mac', f"{figures['walks_linux']:.0f} / {figures['walks_mac']:.0f} min"),
        ('First device or Mac job to the last job (elapsed)', waited or 'none ran'),
        ('Runs that used a device or a Mac', figures['full_runs']),
        ('Failed jobs', f"{len(figures['failed'])} ({lost[0]:.0f} min): "
                        + (', '.join(f"{name} ×{n}" for name, n in collections.Counter(j['name'] for j in figures['failed']).items()) or 'none')),
        ('Cancelled while running', f"{len(figures['cancelled'])} ({lost[1]:.0f} min)"),
        ('Never given a machine', len(figures['never_started'])),
        ('Jobs repeated inside one run', len(figures['repeated'])),
        ('Copies left out of these figures', f"{figures['copies']} ({figures['copied_minutes']:.0f} min)"),
        ('Billed', 'nothing: public repository'),
    ]
    return '\n'.join(['| CI efficiency | |', '| --- | --- |'] + [f'| {a} | {b} |' for a, b in rows])


def stage_two(changed):
    """{check: (decision, reason)} under the proposed Stage 2 rules: run, skip, or could wait for the release."""
    keys = planning.required('pull_request')
    if planning.documents_only(changed):
        return {key: ('skip', 'only documents changed') for key in keys}
    if not changed or evidence.unclassified(changed) or 'iosApp/Info.plist' in changed:
        why = 'the app version changed' if changed and 'iosApp/Info.plist' in changed else 'the change cannot be classified'
        return {key: ('run', why) for key in keys}
    result = {}
    risky = next((path for path in changed if VERSION_RISK.fullmatch(path)), None)
    for key in keys:
        suite = evidence.SUITES[key]
        hit = next((path for path in changed if path == suite.workflow or suite.affected_by(path)), None)
        if hit is None:
            result[key] = 'skip', 'no changed file can affect it'
        elif key in ('android-28', 'android-36') and risky is None:
            result[key] = 'could wait', 'nothing here depends on the Android version; the release still runs it'
        else:
            result[key] = 'run', f'affected by {hit}'
    return result


def observe(run, jobs, changed):
    """What really happened in one ready run beside what Stage 2 would have done, and any mistake it would have made."""
    decisions, once = stage_two(changed), executions(jobs)
    first = evidence.one(once, evidence.SUITES['android-35'].name)
    first_failed = first is not None and minutes(first) and first['conclusion'] != 'success'
    rows, saved, mistakes, lengths = [], 0.0, [], {}
    for key, (decision, reason) in decisions.items():
        suite = evidence.SUITES[key]
        job = evidence.one(once, suite.name)
        ran = job is not None and minutes(job) > 0
        state = evidence.job_state(suite, job)[0] if ran else 'reused or not started'
        lengths[key] = minutes(job) if ran else 0.0
        if decision == 'run' and first_failed and key in ('android-28', 'android-36', 'ios', 'ios-files'):
            decision, reason = 'held back', 'Android 15 runs first, and it failed'
        if ran and decision != 'run':
            saved += lengths[key]
            if state == 'failed':
                mistakes.append(f"{suite.title} failed, but Stage 2 would have answered \"{decision}\" ({reason})")
        rows.append(f'| {suite.title} | {state} | {lengths[key]:.0f} | {decision} | {reason} |')
    others = [lengths[key] for key in ('android-28', 'android-36', 'ios', 'ios-files') if key in lengths]
    together = max([lengths['android-35'], *others])
    in_turn = lengths['android-35'] + (0 if first_failed else max(others, default=0))
    return '\n'.join([
        '### Stage 2, observation only', '',
        f"Run [{run['id']}]({run['html_url']}), commit `{run['head_sha'][:9]}`, {len(changed)} files changed since the base.", '',
        '| Check | What happened | Minutes | Stage 2 would | Why |', '| --- | --- | ---: | --- | --- |', *rows, '',
        f'- Machine time Stage 2 would have saved here: **{saved:.0f} min**.',
        f'- Longest wait after the quick checks: {together:.0f} min side by side (now), {in_turn:.0f} min with Android 15 first.',
        '- Mistakes: ' + ('; '.join(mistakes) if mistakes else 'none seen in this run') + '.'])


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--repository', default='mmwiza1/Race-day-dreams')
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument('--branch', action='append')
    mode.add_argument('--observe', type=int)
    parser.add_argument('--base')
    arguments = parser.parse_args()
    actions = f'repos/{arguments.repository}/actions'

    def jobs_of(run):
        return pages(evidence.api, f'{actions}/runs/{run}/jobs?filter=all', 'jobs')
    if arguments.observe:
        run = evidence.api(f'{actions}/runs/{arguments.observe}')
        head = run['head_sha']
        evidence.git('fetch', '--quiet', '--no-tags', '--depth=1', 'origin', head)
        print(observe(run, jobs_of(arguments.observe), evidence.changed_since(arguments.base, head=head)))
        return
    runs = [run for branch in arguments.branch for run in pages(evidence.api, f'{actions}/runs?branch={branch}', 'workflow_runs')]
    print(efficiency(summary(runs, [job for run in runs for job in jobs_of(run['id'])])))


if __name__ == '__main__':
    main()
