#!/usr/bin/env python3
"""Reuse the prior green JAR in fresh, hosted-only paired camera fixtures."""
import hashlib
import json
import math
import os
from pathlib import Path
import shutil
import subprocess
import time

from hosted_verify import kill_process_tree, check_report

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / 'build/evidence/scenarios'
PLAN = json.loads((ROOT / 'ci/followup.json').read_text())
CAMERA_FILES = {'ssr': ['shouldersurfing-client.toml', 'ssrcamerafixes-client.toml'],
                'zume': ['zume.json5'],
                'combined': ['shouldersurfing-client.toml', 'ssrcamerafixes-client.toml', 'zume.json5'], 'none': []}


def prepare(name, camera):
    root = ROOT / 'build/followup-profiles' / name
    # Each scenario has a new owned profile; never delete or reuse any existing one.
    root.mkdir(parents=True, exist_ok=False)
    server, client = root / 'run-ci-server', root / 'run-ci-client'
    server.mkdir(); client.mkdir()
    for profile in (server, client):
        (profile / '.viewpointstudio-disposable-hosted-fixture').write_text('Original GitHub-hosted disposable follow-up only.\n')
        config = profile / 'config/bettercombat'; config.mkdir(parents=True)
        shutil.copyfile(ROOT / 'ci/bettercombat-client.json', config / 'client.json5')
        shutil.copyfile(ROOT / 'ci/bettercombat-server.json', config / 'server.json5')
    (server / 'eula.txt').write_text('eula=true\n')
    (server / 'server.properties').write_text(
        'online-mode=false\nserver-ip=127.0.0.1\nserver-port=25565\nenable-rcon=false\n'
        'enable-query=false\nenforce-secure-profile=false\nwhite-list=false\nmax-players=2\n'
        'level-name=world\nlevel-type=minecraft:flat\nlevel-seed=184121249\nspawn-protection=0\n'
        'view-distance=3\nsimulation-distance=3\nspawn-animals=false\nspawn-monsters=false\n'
        'difficulty=normal\ngamemode=creative\nmax-tick-time=-1\n'
        'generator-settings={"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}],"biome":"minecraft:plains"}\n')
    (client / 'options.txt').write_text(
        'onboardAccessibility:false\ntutorialStep:none\npauseOnLostFocus:false\njoinedFirstServer:true\n'
        'renderDistance:4\nsimulationDistance:3\nmaxFps:30\nenableVsync:false\n'
        'guiScale:2\nsoundCategory_master:0.0\nfov:0.0\n')
    (client / 'config/viewpointstudio-client.json').write_text(json.dumps({
        'schemaVersion': 1, 'enabled': True, 'visibleBody': False, 'figuraFiltering': True,
        'alignShoulderCrosshair': True, 'rightShoulder': True, 'requestedDistance': 4.0,
        'shoulderOffset': .65, 'verticalOffset': .15, 'transitionSeconds': .16, 'zoomSpeed': 4.0,
        'cycle': ['FIRST_PERSON', 'REAR', 'FRONT', 'SHOULDER'],
    }, indent=2) + '\n')
    for name in CAMERA_FILES[camera]: shutil.copyfile(ROOT / 'ci/camera-configs' / name, client / 'config' / name)
    return root, server, client


def verify_integrations(report, camera):
    pins = {p['mods'][0]['id']: p for p in json.loads((ROOT / 'ci/integration-pins.json').read_text())}
    camera_ids = {'ssr': {'shouldersurfing', 'ssrcamerafixes'}, 'zume': {'zume'},
                  'combined': {'shouldersurfing', 'ssrcamerafixes', 'zume'}, 'none': set()}[camera]
    pins.update({p['mod_id']: p for p in json.loads((ROOT / 'docs/installed-integration-pins.json').read_text())['integrations'] if p['mod_id'] in camera_ids})
    loaded = report['loadedIntegrationFiles']
    if set(loaded) != set(pins): raise RuntimeError('Loader-selected integrations differ from the exact intended fixture')
    for mod, pin in pins.items():
        if loaded[mod]['sha256'] != pin['sha256'] or loaded[mod]['bytes'] != pin['bytes']:
            raise RuntimeError('Runtime selected different dependency bytes: ' + mod)
    if report['minecraft'] != '1.21.1' or report['neoforge'] != '21.1.249' or not report['java'].startswith('21.'):
        raise RuntimeError('Actual runtime differs from the verified target')


def run_scenario(name, camera, studio):
    root, server_dir, client_dir = prepare(name, camera)
    target = OUTPUT / name; target.mkdir(parents=True, exist_ok=True)
    args = [f'-PstudioScenario={name}', '-PstudioIntegrations=true', '-PstudioAvatar=jackalope-purple',
            '-PstudioFollowup=true', f'-PstudioCameraFixture={camera}', f'-PstudioProfileRoot={root}',
            f'-PstudioCandidateJar={ROOT / "build/libs" / PLAN["filename"]}']
    server = client = None
    outcome = {'scenario': name, 'status': 'RUNNING', 'studioClientPresent': studio, 'cameraFixture': camera,
               'serverCompanionPresent': False, 'candidateReusedFromRun': PLAN['priorGreenRun'],
               'startedUtc': time.strftime('%Y-%m-%dT%H:%M:%SZ', time.gmtime())}
    try:
        with (target / 'server-launch.log').open('w') as log:
            server = subprocess.Popen(['gradle', '--no-daemon', 'runSmokeServer', '-PwithoutStudio=true', *args],
                                      cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, start_new_session=True)
            deadline = time.monotonic() + 300
            while not (server_dir / 'evidence/ready.txt').exists():
                if server.poll() is not None: raise RuntimeError(f'Server exited before readiness ({server.returncode})')
                if time.monotonic() > deadline: raise RuntimeError('Server readiness deadline exceeded')
                time.sleep(1)
            with (target / 'client-launch.log').open('w') as log:
                client = subprocess.Popen(['xvfb-run', '-a', '-s', '-screen 0 1600x1000x24', 'gradle', '--no-daemon',
                                           'runSmokeClient', '-PstudioClient=true', f'-PwithoutStudio={str(not studio).lower()}', *args],
                                          cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, start_new_session=True)
                deadline = time.monotonic() + 780
                while client.poll() is None:
                    if list((client_dir / 'crash-reports').glob('*.txt')):
                        raise RuntimeError('Native client wrote a fatal crash report; retaining it without waiting on its error screen')
                    report_file = client_dir / 'evidence/client.json'
                    if report_file.is_file():
                        try: current_report = json.loads(report_file.read_text())
                        except json.JSONDecodeError: current_report = {}
                        if current_report.get('status') == 'FAIL':
                            raise RuntimeError('Client fixture failed: ' + str(current_report.get('error')))
                    if time.monotonic() > deadline: raise RuntimeError('Client launcher deadline exceeded')
                    time.sleep(1)
                if client.returncode: raise RuntimeError('Client launcher failed')
            report = check_report(client_dir / 'evidence/client.json', PLAN['sha256'], absent=not studio)
            verify_integrations(report, camera)
            if server.wait(timeout=90): raise RuntimeError('Server launcher failed after fixture completion')
            check_report(server_dir / 'evidence/server.json', PLAN['sha256'], absent=True)
            outcome['status'] = 'PASS'
    except Exception as error:
        outcome['status'] = 'FAIL'; outcome['error'] = str(error)
    finally:
        kill_process_tree(client); kill_process_tree(server)
        for role, profile in (('client', client_dir), ('server', server_dir)):
            for relative in ('evidence', 'logs', 'crash-reports'):
                if (profile / relative).is_dir(): shutil.copytree(profile / relative, target / role / relative, dirs_exist_ok=True)
        outcome['finishedUtc'] = time.strftime('%Y-%m-%dT%H:%M:%SZ', time.gmtime())
        (target / 'outcome.json').write_text(json.dumps(outcome, indent=2) + '\n')
    print(name + ': ' + outcome['status'] + (': ' + outcome['error'] if 'error' in outcome else ''), flush=True)
    if outcome['status'] != 'PASS':
        for crash in sorted((target / 'client/crash-reports').glob('*.txt')):
            print('\n'.join(crash.read_text(errors='replace').splitlines()[:50]), flush=True)
        for name in ('server-launch.log', 'client-launch.log'):
            path = target / name
            if path.is_file(): print('\n'.join(path.read_text(errors='replace').splitlines()[-70:]), flush=True)
    return outcome


def final_wall_failure(report):
    """Recognize a completed strict safety failure, never promote it to a pass."""
    if report.get('status') != 'FAIL' or report.get('lastStep') != 'assert captured native owner wall safety': return False
    if 'Exact owner ' not in report.get('error', '') or 'wall' not in report.get('error', ''): return False
    checks = {row['name']: row['status'] for row in report.get('checks', [])}
    if any(checks.get(name) != 'PASS' for name in ('native-original-avatar', 'paused-studio-input', 'camera-owner-coexistence')): return False
    frames = report.get('screenshots', [])
    if not frames or frames[-1].get('filename') != 'screenshots/07-owner-wall.png' or frames[-1].get('screen') != 'in-game': return False
    wall = frames[-1].get('cameraCollision', {})
    return wall.get('lineClear') is False or wall.get('volumeClear') is False


def compare_pair(camera):
    result = {'cameraFixture': camera, 'status': 'BLOCKED', 'comparisons': []}
    try:
        reports = [json.loads((OUTPUT / f'{camera}-{suffix}/client/evidence/client.json').read_text()) for suffix in ('control', 'studio')]
        if any(report.get('status') != 'PASS' and not final_wall_failure(report) for report in reports):
            raise RuntimeError('Both native clients must complete their controls before observations can be compared')
        by_file = [{row['filename']: row for row in report['screenshots']} for report in reports]
        for filename, control in by_file[0].items():
            if 'wardrobe' in filename or 'active' in filename: continue
            with_studio = by_file[1][filename]
            errors = []
            if control.get('screen') != 'in-game' or with_studio.get('screen') != 'in-game': errors.append('unexpectedScreen')
            for key in ('nativePerspective', 'cameraType', 'zumeActive', 'nativeTarget', 'fovOption',
                        'blockInteractionRange', 'entityInteractionRange', 'avatarNativeVisibility'):
                if control[key] != with_studio[key]: errors.append(key)
            for key in ('camera', 'eye'):
                if math.dist(control[key], with_studio[key]) > .03: errors.append(key)
            for key in ('cameraYaw', 'cameraPitch', 'playerYaw', 'playerPitch', 'renderedVerticalFov'):
                if abs(control[key] - with_studio[key]) > .05: errors.append(key)
            result['comparisons'].append({'frame': filename, 'status': 'FAIL' if errors else 'PASS', 'differentFields': errors,
                                          'controlSha256': control['sha256'], 'withStudioSha256': with_studio['sha256'],
                                          'controlRunId': reports[0]['runId'], 'withStudioRunId': reports[1]['runId'],
                                          'controlCamera': control['camera'], 'withStudioCamera': with_studio['camera']})
        if not result['comparisons']: raise RuntimeError('No paired original frames')
        result['cameraBehaviorComparison'] = 'MATCH' if all(row['status'] == 'PASS' for row in result['comparisons']) else 'DIFFERENT'
        wall_frames = [frames['screenshots/07-owner-wall.png'] for frames in by_file]
        result['wallSafety'] = [{'sourceRunId': report['runId'], 'camera': frame['camera'], 'eye': frame['eye'],
                                **frame['cameraCollision']} for report, frame in zip(reports, wall_frames)]
        unsafe = any(row['lineClear'] is not True or row['volumeClear'] is not True for row in result['wallSafety'])
        result['status'] = ('FAIL' if result['cameraBehaviorComparison'] != 'MATCH' else 'BLOCKED_COLLISION' if unsafe else 'PASS')
        if unsafe: result['safetyGap'] = 'Strict native-owner collision safety failed. Matching the absent-Studio control does not clear this failure or authorize removal.'
    except Exception as error: result['error'] = str(error)
    result['scope'] = ('Same exact owner/dependency JARs and camera settings, absent/present Studio clients in separate disposable worlds. '
                       'Camera/eye tolerance 0.03 blocks; rotation/rendered FOV tolerance 0.05 degrees. Native perspective, target, reach, '
                       'FOV option and per-part visibility must match exactly. Original pixels are retained for human review, not claimed byte-identical across animation time.')
    return result


def reuse_scenario(name, camera, studio):
    reuse = PLAN.get('reuseFollowupEvidence')
    if not reuse: raise RuntimeError('No exact prior evidence was supplied for ' + name)
    source_identity = reuse.get('sourceByScenario', {}).get(name, reuse)
    source = ROOT / 'build/reused-followup/scenarios' / name
    outcome = json.loads((source / 'outcome.json').read_text())
    diagnostic = name in reuse.get('retainDiagnosticScenarios', [])
    if diagnostic:
        report = json.loads((source / 'client/evidence/client.json').read_text())
        if outcome.get('status') != 'FAIL' or not final_wall_failure(report):
            raise RuntimeError('Expected a completed strict wall failure, not incomplete or unrelated failed evidence: ' + name)
        artifact = report.get('loadedArtifact', {})
        if artifact.get('verified') is not True or (artifact.get('sha256') != PLAN['sha256'] if studio else artifact.get('absenceByDesign') is not True):
            raise RuntimeError('Diagnostic evidence does not identify the exact candidate or its deliberate absence')
        server = json.loads((source / 'server/evidence/server.json').read_text())
        if server.get('status') != 'RUNNING' or server.get('joins', 0) < 1 or server.get('loadedArtifact', {}).get('absenceByDesign') is not True:
            raise RuntimeError('Diagnostic evidence did not retain the actual joined no-companion server')
        outcome['diagnosticOnly'] = True
        outcome['retainedFailureScope'] = 'Original strict wall failure retained as FAIL; server was terminated after the client failure and is not a passing server completion.'
    else:
        if outcome.get('status') != 'PASS': raise RuntimeError('Refusing to reuse a non-passing scenario as acceptance: ' + name)
        report = check_report(source / 'client/evidence/client.json', PLAN['sha256'], absent=not studio)
        check_report(source / 'server/evidence/server.json', PLAN['sha256'], absent=True)
    verify_integrations(report, camera)
    if str(report['runId']) != str(source_identity['runId']) or report['commit'] != source_identity['commit']:
        raise RuntimeError('Unexpected source run/commit in reused evidence')
    for capture in report['screenshots']:
        path = source / 'client/evidence' / capture['filename']
        if hashlib.sha256(path.read_bytes()).hexdigest() != capture['sha256']:
            raise RuntimeError('Reused original screenshot hash mismatch')
        if 'wardrobe' not in capture['filename'] and 'settings' not in capture['filename'] and capture.get('screen') != 'in-game':
            raise RuntimeError('Refusing a purported gameplay frame obscured by a menu: ' + capture['filename'])
    shutil.copytree(source, OUTPUT / name)
    outcome['reusedFromRun'] = source_identity['runId']; outcome['reusedFromCommit'] = source_identity['commit']
    outcome['retainedFromArtifactRun'] = reuse['runId']
    (OUTPUT / name / 'outcome.json').write_text(json.dumps(outcome, indent=2) + '\n')
    print(name + ': ' + outcome['status'] + (' retained diagnostic failure from ' if diagnostic else ' reused from ') + 'exact source run ' + str(source_identity['runId']), flush=True)
    return outcome


def main():
    if os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted':
        raise SystemExit('Hosted-only follow-up; local builds and launches are not authorized.')
    jar = ROOT / 'build/libs' / PLAN['filename']
    if jar.stat().st_size != PLAN['bytes'] or hashlib.sha256(jar.read_bytes()).hexdigest() != PLAN['sha256']:
        raise SystemExit('Exact prior green candidate unavailable; do not substitute or build a replacement.')
    OUTPUT.mkdir(parents=True, exist_ok=True)
    cases = [('jackalope-active-f5', 'none', True)]
    for camera in PLAN['cameraCases']:
        cases += [(camera + '-control', camera, False), (camera + '-studio', camera, True)]
    selected = set(PLAN.get('runScenarios', [name for name, _, _ in cases]))
    if selected - {name for name, _, _ in cases}: raise RuntimeError('Unknown follow-up scenario selection')
    outcomes = []
    for name, camera, studio in cases:
        outcomes.append(run_scenario(name, camera, studio) if name in selected else reuse_scenario(name, camera, studio))
    comparisons = []
    for camera in PLAN['cameraCases']:
        comparisons.append(compare_pair(camera))
        print(camera + ' paired comparison: ' + comparisons[-1]['status'], flush=True)
    (ROOT / 'build/evidence/coexistence-comparison.json').write_text(json.dumps(comparisons, indent=2) + '\n')
    if any(row['status'] != 'PASS' for row in [*outcomes, *comparisons]):
        raise SystemExit('Targeted follow-up has a failure or blocked comparison; original evidence retained.')
    print('All targeted follow-up clients and paired coexistence comparisons passed.', flush=True)


if __name__ == '__main__': main()
