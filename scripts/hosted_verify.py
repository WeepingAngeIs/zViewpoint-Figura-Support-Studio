#!/usr/bin/env python3
"""Run the exact packaged mod only in disposable standard hosted game processes."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import signal
import subprocess
import time

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / 'build/evidence/scenarios'
MARKER = '.viewpointstudio-disposable-hosted-fixture'


def guarded_profile(name):
    path = ROOT / name
    if path.exists():
        if not (path / MARKER).is_file():
            raise RuntimeError(f'Refusing to reuse a non-fixture directory: {path}')
        shutil.rmtree(path)
    path.mkdir()
    (path / MARKER).write_text('Original disposable GitHub-hosted fixture; never a live or TEST profile.\n')
    return path


def prepare(integrations):
    server = guarded_profile('run-ci-server')
    client = guarded_profile('run-ci-client')
    (server / 'eula.txt').write_text('eula=true\n')
    (server / 'server.properties').write_text(
        'online-mode=false\nserver-ip=127.0.0.1\nserver-port=25565\nenable-rcon=false\n'
        'enable-query=false\nenforce-secure-profile=false\nwhite-list=false\nmax-players=4\n'
        'level-name=world\nlevel-type=minecraft:flat\nspawn-protection=0\n'
        'view-distance=3\nsimulation-distance=3\nspawn-animals=false\nspawn-monsters=false\n'
        'difficulty=normal\ngamemode=creative\nmax-tick-time=-1\n'
        'generator-settings={"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}],"biome":"minecraft:plains"}\n')
    (server / 'defaultconfigs').mkdir()
    (server / 'defaultconfigs/viewpointstudio-server.toml').write_text(
        '[companion]\npublishZoomCap = true\nmaxThirdPersonDistance = 3.0\n')
    (client / 'options.txt').write_text(
        'onboardAccessibility:false\ntutorialStep:none\npauseOnLostFocus:false\njoinedFirstServer:true\n'
        'renderDistance:4\nsimulationDistance:3\nmaxFps:30\nenableVsync:false\n'
        'guiScale:2\nsoundCategory_master:0.0\nfov:0.0\n')
    (client / 'config').mkdir()
    (client / 'config/viewpointstudio-client.json').write_text(json.dumps({
        'schemaVersion': 1, 'enabled': True, 'visibleBody': False, 'figuraFiltering': True,
        'alignShoulderCrosshair': True, 'rightShoulder': True, 'requestedDistance': 4.0,
        'shoulderOffset': .65, 'verticalOffset': .15, 'transitionSeconds': .16, 'zoomSpeed': 4.0,
        'cycle': ['FIRST_PERSON', 'REAR', 'FRONT', 'SHOULDER'],
    }, indent=2) + '\n')
    if integrations:
        for profile in (server, client):
            config = profile / 'config/bettercombat'
            config.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / 'ci/bettercombat-client.json', config / 'client.json5')
            shutil.copyfile(ROOT / 'ci/bettercombat-server.json', config / 'server.json5')


def kill_process_tree(process):
    if process is None or process.poll() is not None:
        return
    os.killpg(process.pid, signal.SIGTERM)
    try:
        process.wait(timeout=20)
    except subprocess.TimeoutExpired:
        os.killpg(process.pid, signal.SIGKILL)
        process.wait(timeout=10)


def check_report(path, expected_hash, absent=False):
    report = json.loads(path.read_text())
    if report.get('status') != 'PASS':
        raise RuntimeError(f'{path.name}: {report.get("status")}: {report.get("error", report.get("detail"))}')
    artifact = report.get('loadedArtifact', {})
    if absent:
        if artifact.get('absenceByDesign') is not True:
            raise RuntimeError('No-companion server did not prove Studio absent')
    elif artifact.get('verified') is not True or artifact.get('sha256') != expected_hash:
        raise RuntimeError(f'{path.name}: loader-selected production JAR was not the deliverable')
    return report


def run_scenario(name, integrations, expected_hash, avatar='synthetic'):
    prepare(integrations)
    target = OUTPUT / name
    target.mkdir(parents=True, exist_ok=True)
    args = [f'-PstudioScenario={name}', f'-PstudioIntegrations={str(integrations).lower()}', f'-PstudioAvatar={avatar}']
    server_args = ['gradle', '--no-daemon', 'runSmokeServer', *args]
    if not integrations:
        server_args.append('-PwithoutStudio=true')
    server = client = None
    outcome = {'scenario': name, 'status': 'RUNNING', 'exactIntegrations': integrations,
               'avatarFixture': avatar if integrations else 'none',
               'serverCompanionPresent': integrations, 'startedUtc': time.strftime('%Y-%m-%dT%H:%M:%SZ', time.gmtime())}
    try:
        with (target / 'server-launch.log').open('w') as server_log:
            server = subprocess.Popen(server_args, cwd=ROOT, stdout=server_log, stderr=subprocess.STDOUT, start_new_session=True)
            deadline = time.monotonic() + 300
            while not (ROOT / 'run-ci-server/evidence/ready.txt').exists():
                if server.poll() is not None:
                    raise RuntimeError(f'Dedicated server exited before readiness ({server.returncode})')
                if time.monotonic() > deadline:
                    raise RuntimeError('Dedicated server did not become ready within five minutes')
                time.sleep(1)
            with (target / 'client-launch.log').open('w') as client_log:
                client = subprocess.Popen(['xvfb-run', '-a', '-s', '-screen 0 1600x1000x24',
                                           'gradle', '--no-daemon', 'runSmokeClient', '-PstudioClient=true', *args],
                                          cwd=ROOT, stdout=client_log, stderr=subprocess.STDOUT, start_new_session=True)
                code = client.wait(timeout=900)
                if code:
                    raise RuntimeError(f'Client launcher exited with {code}')
            check_report(ROOT / 'run-ci-client/evidence/client.json', expected_hash)
            if server.wait(timeout=90):
                raise RuntimeError('Dedicated server launcher failed after completion')
            check_report(ROOT / 'run-ci-server/evidence/server.json', expected_hash, absent=not integrations)
            outcome['status'] = 'PASS'
    except Exception as error:
        outcome['status'] = 'FAIL'; outcome['error'] = str(error)
        print(f'{name}: FAIL: {error}', flush=True)
    finally:
        kill_process_tree(client); kill_process_tree(server)
        for role in ('client', 'server'):
            profile = ROOT / ('run-ci-' + role)
            for relative in ('evidence', 'logs', 'crash-reports'):
                source = profile / relative
                if source.is_dir():
                    shutil.copytree(source, target / role / relative, dirs_exist_ok=True)
        outcome['finishedUtc'] = time.strftime('%Y-%m-%dT%H:%M:%SZ', time.gmtime())
        (target / 'outcome.json').write_text(json.dumps(outcome, indent=2) + '\n')
    if outcome['status'] == 'FAIL':
        # The useful cause is often the start of a native client crash, while a
        # Gradle log ends with only its generic nonzero-exit summary.
        for crash in sorted((target / 'client/crash-reports').glob('*.txt')):
            print(crash.name + '\n' + '\n'.join(crash.read_text(errors='replace').splitlines()[:45]), flush=True)
        for name in ('server-launch.log', 'client-launch.log'):
            path = target / name
            if path.is_file():
                print('\n'.join(path.read_text(errors='replace').splitlines()[-55:]), flush=True)
    return outcome


def main():
    if os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted':
        raise SystemExit('Hosted-only verification; no local game builds or launches are authorized.')
    jars = list((ROOT / 'build/libs').glob('*.jar'))
    if len(jars) != 1:
        raise RuntimeError('Expected one original playable Studio JAR')
    sha = hashlib.sha256(jars[0].read_bytes()).hexdigest()
    OUTPUT.mkdir(parents=True, exist_ok=True)
    outcomes = [run_scenario('no-integrations-no-server-companion', False, sha),
                run_scenario('exact-integrations-server-cap', True, sha),
                run_scenario('jackalope-purple-exact-integrations', True, sha, avatar='jackalope-purple')]
    if any(row['status'] != 'PASS' for row in outcomes):
        raise SystemExit('At least one real packaged runtime scenario did not pass; preserved evidence identifies its scope and failure.')
    print('All three exact packaged runtime scenarios passed.', flush=True)


if __name__ == '__main__':
    main()
