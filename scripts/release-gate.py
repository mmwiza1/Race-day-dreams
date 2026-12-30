#!/usr/bin/env python3
"""The one check that says whether everything this change needs has really been verified.

It trusts neither GitHub's colours nor the plan. GitHub reports a job that was skipped by its `if`, or because an earlier
job failed, as a success; here a skipped job is never a pass. For every required check it asks GitHub what happened and
gives one of these answers:

  accepted   passed        the job ran in this run and every listed step passed
             reused        an earlier job is still valid; its origin, age and source are judged again here
             not_needed    only documents changed, worked out again here
  refused    failed, cancelled, missing, skipped, expired, incompatible, untrusted, unclassified, outdated

Any answer it cannot work out is a refusal.
"""
import argparse, datetime, importlib.util, json, os, sys, time
from pathlib import Path

HERE = Path(__file__).resolve().parent


def sibling(name):
    spec = importlib.util.spec_from_file_location(name.replace('-', '_'), HERE / (name + '.py'))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


planning = sibling('validation-plan')
evidence = planning.evidence
ACCEPTED = ('passed', 'reused', 'not_needed')
# Cheap checks that always run here and are never reused.
ALWAYS = {'Version, release notes, publishing and gate scripts': 'release-ready', 'Formatting': 'formatting'}


def plain_job(jobs, name):
    job = evidence.one(jobs, name)
    suite = evidence.Suite(name, evidence.ANDROID, name, name, ())
    return evidence.job_state(suite, job)


def assess(event, plan, jobs, changed, repository, now, fetch, git=evidence.git, base=''):
    """[(title, answer, reason)] for every required check. fetch(run, job) returns both records from GitHub."""
    results = []
    for title, name in ALWAYS.items():
        results.append((title, *plain_job(jobs, name)))
    for key in planning.required(event):
        suite, entry = evidence.SUITES[key], plan.get(key)
        here = evidence.job_state(suite, evidence.one(jobs, suite.name))
        if not isinstance(entry, dict) or 'answer' not in entry:
            answer = 'missing', 'the plan does not mention it'
        elif here[0] in ('passed', 'failed', 'cancelled'):
            # What happened in this run always counts, whatever was planned. A failure is never covered by older evidence.
            # An Android 15 job that only rebuilt the files on main skipped its tests, so it does not arrive here for them.
            answer = here
        elif entry['answer'] == 'run':
            answer = here
        elif entry['answer'] == 'not_needed':
            reason = planning.unneeded(key, changed, base, git) if event == 'pull_request' else ''
            if reason:
                answer = 'not_needed', reason
            else:
                strange = evidence.unclassified(changed or [])
                answer = ('unclassified', f'nobody has classified {strange[0]}') if strange else \
                    ('skipped', 'left out, but something it depends on changed')
        elif entry['answer'] == 'reused':
            try:
                run, job = fetch(entry['run'], entry['job'])
                answer = evidence.judge(suite, run, job, repository, now, git)
                if answer[0] == 'reused' and job['name'] != suite.name:
                    answer = 'untrusted', f"the record is for the job {job['name']}"
                elif answer[0] == 'reused':
                    answer = 'reused', f"{answer[1]}: {run['html_url']}/job/{job['id']}"
            except Exception as error:
                answer = 'missing', f'the evidence could not be read: {error!r}'
        else:
            answer = 'missing', f"not checked ({entry['answer']})"
        results.append((suite.title, answer[0], answer[1]))
    return results


def pictures(event, changed, base, branch, git=evidence.git, source=None, complete=None):
    """(title, answer, reason) for the pictures that belong to the release. It reads files; it never starts anything."""
    title = 'Release pictures'
    source = source or sibling('screenshot-source')
    complete = complete or (lambda: sibling('verify-dream-screenshots').validate_captures(HERE.parent / source.PICTURES))
    try:
        if event == 'pull_request' and changed and base and not any(p.startswith(source.PICTURES + '/') for p in changed):
            if not source.touches(changed, git('show', f'{base}:{source.WORKFLOW}'), git('show', f'HEAD:{source.WORKFLOW}')):
                return title, 'not_needed', 'nothing that these pictures show has changed'
        reason = source.problem()
        if not reason:
            complete()
            return title, 'passed', f"they show this source, taken from {source.recorded('source-commit.txt')[:9]}"
        if event == 'pull_request' and branch:
            # The job canonical-screenshots adds them as a commit on top of the one tested here.
            git('fetch', '--quiet', '--no-tags', '--depth=1', 'origin', f'refs/heads/{branch}')
            if git('show', f'FETCH_HEAD:{source.PICTURES}/source.sha256').strip() == source.fingerprint():
                return title, 'passed', f'this run added them to the branch {branch}; pull before you go on'
        return title, 'outdated', reason
    except Exception as error:
        return title, 'missing', f'they could not be checked: {error}'


def requirements(event, base, git=evidence.git, source=None):
    """(title, answer, reason): everything asked for in this release is done, or left out by the owner."""
    title = 'Every requirement of the release'
    source = source or sibling('release-requirements')
    try:
        versions = sibling('app-version')
        if event == 'pull_request' and base and \
                versions.one(versions.NAME, git('show', f'{base}:{versions.GRADLE}')) == source.version(HERE.parent):
            return title, 'not_needed', 'this pull request does not raise the app version'
        found, count, later = source.problems(HERE.parent)
        if found:
            return title, 'missing', '; '.join(found[:6]) + (f'; and {len(found) - 6} more' if len(found) > 6 else '')
        return title, 'passed', f'{count} requirements answered' + (f"; proved by publishing: {', '.join(later)}" if later else '')
    except Exception as error:
        return title, 'missing', f'the list could not be checked: {error}'


def report(results):
    lines = ['| Check | Result | Detail |', '| --- | --- | --- |']
    for title, answer, reason in results:
        lines.append(f"| {title} | {'✅' if answer in ACCEPTED else '❌'} {answer.replace('_', ' ')} | {reason} |")
    return '\n'.join(lines)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--repository', required=True)
    parser.add_argument('--event', required=True)
    parser.add_argument('--run', type=int, required=True)
    parser.add_argument('--base', default='')
    parser.add_argument('--branch', default='', help="the pull request's branch")
    arguments = parser.parse_args()
    actions = f'repos/{arguments.repository}/actions'
    try:
        plan = json.loads(os.environ.get('PLAN') or '{}')
        for attempt in range(6):  # the last job may need a moment to be recorded as finished
            jobs = evidence.api(f'{actions}/runs/{arguments.run}/jobs?per_page=100')['jobs']
            names = {evidence.SUITES[key].name for key in planning.required(arguments.event)} | set(ALWAYS.values())
            if all(job['status'] == 'completed' for job in jobs if job['name'] in names):
                break
            time.sleep(10)
        changed = evidence.changed_since(arguments.base) if arguments.base else None
        results = assess(arguments.event, plan, jobs, changed, arguments.repository,
                         datetime.datetime.now(datetime.timezone.utc),
                         lambda run, job: (evidence.api(f'{actions}/runs/{run}'), evidence.api(f'{actions}/jobs/{job}')),
                         base=arguments.base)
        results.append(pictures(arguments.event, changed, arguments.base, arguments.branch))
        results.append(requirements(arguments.event, arguments.base))
    except Exception as error:
        results = [('Release gate', 'missing', f'the gate could not finish: {error!r}')]
    refused = [title for title, answer, _ in results if answer not in ACCEPTED]
    text = report(results) + '\n\n' + (
        f"**Refused:** {', '.join(refused)}." if refused else 'Every required check passed or has valid evidence.')
    if any(answer == 'outdated' for _, answer, _ in results):
        text += '\n\n' + sibling('screenshot-source').REMEDY
    print(text)
    if os.environ.get('GITHUB_STEP_SUMMARY'):
        with open(os.environ['GITHUB_STEP_SUMMARY'], 'a') as stream:
            stream.write('### Release gate\n\n' + text + '\n')
    sys.exit(1 if refused else 0)


if __name__ == '__main__':
    main()
