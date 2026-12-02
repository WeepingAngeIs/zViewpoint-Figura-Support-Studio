#!/usr/bin/env python3
"""One rendered UI-only scenario using the approved exact retained camera stack."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import time

from hosted_followup import prepare, verify_integrations
from hosted_verify import kill_process_tree, check_report

ROOT = Path(__file__).resolve().parents[1]
PLAN = json.loads((ROOT / 'ci/ui-visibility.json').read_text())


def main():
    if os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted':
        raise SystemExit('No local builds or game launches are authorized.')
    jar = ROOT / 'build/libs' / PLAN['candidateFilename']
    sha = hashlib.sha256(jar.read_bytes()).hexdigest()
    name, camera = PLAN['scenario'], PLAN['cameraFixture']
    root, server_dir, client_dir = prepare(name, camera)
    target = ROOT / 'build/evidence/scenarios' / name; target.mkdir(parents=True, exist_ok=False)
    args = [f'-PstudioScenario={name}', '-PstudioIntegrations=true', '-PstudioAvatar=jackalope-purple',
            '-PstudioFollowup=true', '-PstudioUiVisibility=true', f'-PstudioCameraFixture={camera}',
            f'-PstudioProfileRoot={root}', f'-PstudioCandidateJar={jar}']
    server = client = None
    outcome = {'scenario': name, 'status': 'RUNNING', 'scope': PLAN['purpose'], 'cameraFixture': camera,
               'serverCompanionPresent': False, 'startedUtc': time.strftime('%Y-%m-%dT%H:%M:%SZ', time.gmtime())}
    try:
        with (target / 'server-launch.log').open('w') as server_log:
            server = subprocess.Popen(['gradle', '--no-daemon', 'runSmokeServer', '-PwithoutStudio=true', *args], cwd=ROOT,
                                      stdout=server_log, stderr=subprocess.STDOUT, start_new_session=True)
            deadline = time.monotonic() + 300
            while not (server_dir / 'evidence/ready.txt').is_file():
                if server.poll() is not None: raise RuntimeError('UI fixture server exited before readiness')
                if time.monotonic() > deadline: raise RuntimeError('UI fixture server readiness timeout')
                time.sleep(1)
            with (target / 'client-launch.log').open('w') as client_log:
                client = subprocess.Popen(['xvfb-run', '-a', '-s', '-screen 0 1600x1000x24', 'gradle', '--no-daemon',
                                           'runSmokeClient', '-PstudioClient=true', *args], cwd=ROOT,
                                          stdout=client_log, stderr=subprocess.STDOUT, start_new_session=True)
                deadline = time.monotonic() + 720
                while client.poll() is None:
                    if list((client_dir / 'crash-reports').glob('*.txt')): raise RuntimeError('Native UI client produced a crash report')
                    report = client_dir / 'evidence/client.json'
                    if report.is_file():
                        try: current = json.loads(report.read_text())
                        except json.JSONDecodeError: current = {}
                        if current.get('status') == 'FAIL': raise RuntimeError('UI client failed: ' + str(current.get('error')))
                    if time.monotonic() > deadline: raise RuntimeError('UI client exceeded hosted deadline')
                    time.sleep(1)
                if client.returncode: raise RuntimeError('UI client launcher failed')
            result = check_report(client_dir / 'evidence/client.json', sha)
            verify_integrations(result, camera)
            if server.wait(timeout=90): raise RuntimeError('UI fixture server failed after completion')
            check_report(server_dir / 'evidence/server.json', sha, absent=True)
            overlays = [row for row in result['screenshots'] if row.get('captureStage') == 'after-screen-overlay']
            if len(overlays) != 10 or {row['guiScale'] for row in overlays} != {2.0, 3.0}:
                raise RuntimeError('Missing required actual UI captures at both scales')
            if any(len(row.get('outsidePanel', [])) != 2 for row in overlays):
                raise RuntimeError('A captured screen did not establish both world margins')
            outcome['status'] = 'PASS'
    except Exception as error:
        outcome['status'] = 'FAIL'; outcome['error'] = str(error)
    finally:
        kill_process_tree(client); kill_process_tree(server)
        for role, directory in [('client', client_dir), ('server', server_dir)]:
            for relative in ['evidence', 'logs', 'crash-reports']:
                if (directory / relative).is_dir(): shutil.copytree(directory / relative, target / role / relative, dirs_exist_ok=True)
        outcome['finishedUtc'] = time.strftime('%Y-%m-%dT%H:%M:%SZ', time.gmtime())
        (target / 'outcome.json').write_text(json.dumps(outcome, indent=2) + '\n')
    print(json.dumps(outcome), flush=True)
    if outcome['status'] != 'PASS':
        for crash in sorted((target / 'client/crash-reports').glob('*.txt')):
            print('\n'.join(crash.read_text(errors='replace').splitlines()[:55]), flush=True)
        for path in [target / 'client-launch.log', target / 'server-launch.log']:
            if path.is_file(): print('\n'.join(path.read_text(errors='replace').splitlines()[-65:]), flush=True)
        raise SystemExit('UI-only runtime failed; original diagnostics retained. No collision cases were rerun.')
    print('UI_ONLY_RUNTIME_PASS: normal and compact native menus; original retained camera stack unchanged.', flush=True)


if __name__ == '__main__': main()
