#!/usr/bin/env python3
"""Exact beta.2 and the approved SSR fixture; one native off/on wall comparison."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tomllib
import urllib.request
import zipfile

import hosted_followup

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / 'build/evidence'
PLAN = json.loads((ROOT / 'ci/beta2-ssr-fallback.json').read_text())
ORIGINAL_PREPARE = hosted_followup.prepare


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def exact(path):
    if not path.is_file() or path.stat().st_size != PLAN['bytes'] or sha(path) != PLAN['sha256']:
        raise RuntimeError('Exact original beta.2 JAR unavailable; no rebuild or substitution allowed')


def verify_scope():
    if os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted':
        raise SystemExit('Only standard free GitHub-hosted Actions may compile or launch this fixture')
    protected = ['src', 'build.gradle', 'gradle.properties', 'settings.gradle', 'LICENSE',
                 'ci/integration-pins.json', 'ci/bettercombat-client.json', 'ci/bettercombat-server.json',
                 'ci/camera-configs', 'docs/installed-integration-pins.json', 'fixtures/avatar',
                 'scripts/hosted_followup.py', 'scripts/hosted_verify.py', 'scripts/prepare_integrations.py',
                 'scripts/prepare_camera_fixtures.py',
                 ':(exclude)src/smoke/java/dev/anya/viewpoint/smoke/FollowupClient.java']
    changed = subprocess.check_output(['git', 'diff', '--name-only', PLAN['fixtureReferenceCommit'], 'HEAD', '--', *protected], cwd=ROOT).decode().strip()
    if changed:
        raise RuntimeError('Protected product, fixture infrastructure or exact approved inputs changed: ' + changed)
    if PLAN['scenarios'] != ['beta2-ssr-fallback-off', 'beta2-ssr-fallback-on'] or PLAN['cameraFixture'] != 'ssr':
        raise RuntimeError('Only the requested exact SSR off/on comparison is authorized')
    if sha(ROOT / 'fixtures/avatar/jackalope-purple.zip') != PLAN['avatarSha256']:
        raise RuntimeError('Original authorized Jackalope changed')
    for row in json.loads((ROOT / 'ci/camera-configs/provenance.json').read_text()):
        path = ROOT / 'ci/camera-configs' / row['file']
        if path.stat().st_size != row['bytes'] or sha(path) != row['sha256']:
            raise RuntimeError('Original camera settings changed: ' + row['file'])


def prepare():
    verify_scope()
    source = ROOT / 'build/reused-beta2/deliverables' / PLAN['filename']
    exact(source)
    provenance = json.loads((ROOT / 'build/reused-beta2/provenance.json').read_text())
    candidate = {k: PLAN[k] for k in ('filename', 'bytes', 'sha256')}
    if provenance['commit'] != PLAN['candidateTestedCommit'] or provenance['jars'] != [candidate] or not provenance['run'].endswith('/' + str(PLAN['priorGreenRun'])):
        raise RuntimeError('Downloaded artifact is not the approved original beta.2 source')
    target = ROOT / 'build/libs' / PLAN['filename']
    target.parent.mkdir(parents=True, exist_ok=True)
    if target.exists():
        raise RuntimeError('Fresh fixture unexpectedly already has a product JAR')
    shutil.copy2(source, target)
    exact(target)
    OUTPUT.mkdir(parents=True, exist_ok=True)
    proof = {'candidate': candidate, 'sourceRunId': PLAN['priorGreenRun'], 'sourceCommit': PLAN['candidateTestedCommit'],
             'productionJarRebuilt': False, 'protectedInputsUnchanged': True, 'fixtureReferenceCommit': PLAN['fixtureReferenceCommit'],
             'scenarios': PLAN['scenarios'], 'onlyConfigurationDelta': PLAN['onlyConfigurationDelta'],
             'scope': 'Only the excluded FollowupClient adds the requested native fallback observations; product, original wall world, input helpers, dependencies and original source settings remain unchanged.'}
    (OUTPUT / 'beta2-ssr-fallback-scope.json').write_text(json.dumps(proof, indent=2) + '\n')
    print('EXACT_BETA2_SSR_SCOPE_PASS', json.dumps(proof), flush=True)


def inputs():
    verify_scope()
    ids = {'shouldersurfing', 'ssrcamerafixes'}
    pins = [p for p in json.loads((ROOT / 'docs/installed-integration-pins.json').read_text())['integrations'] if p['mod_id'] in ids]
    if {p['mod_id'] for p in pins} != ids:
        raise RuntimeError('The approved exact SSR pair is incomplete')
    target = ROOT / 'build/camera-fixtures/ssr'
    target.mkdir(parents=True, exist_ok=False)
    for pin in pins:
        request = urllib.request.Request(pin['download_url'], headers={'User-Agent': 'ViewpointStudio-ExactCoexistenceFixture/1.0'})
        with urllib.request.urlopen(request, timeout=120) as response:
            data = response.read()
        if len(data) != pin['bytes'] or hashlib.sha256(data).hexdigest() != pin['sha256']:
            raise RuntimeError('Exact approved camera JAR unavailable or changed: ' + pin['mod_id'])
        path = target / pin['installed_filename_in_supplied_log']
        path.write_bytes(data)
        with zipfile.ZipFile(path) as jar:
            if jar.testzip() is not None:
                raise RuntimeError('Invalid approved camera JAR: ' + pin['mod_id'])
    (OUTPUT / 'camera-input-provenance.json').write_text(json.dumps({'cameraJars': pins, 'sets': {'ssr': sorted(ids)},
        'settings': json.loads((ROOT / 'ci/camera-configs/provenance.json').read_text()),
        'scope': 'Only the existing approved SSR 5.2.0 plus required Camera Fixes 2.1.1 set; no Zume or new dependency loaded.'}, indent=2) + '\n')
    print('EXACT_SSR_PAIR_INPUTS_PASS', flush=True)


def prepare_copy(name, camera):
    if name not in PLAN['scenarios'] or camera != 'ssr':
        raise RuntimeError('Unexpected case outside the authorized comparison')
    root, server, client = ORIGINAL_PREPARE(name, camera)
    path = client / 'config/shouldersurfing-client.toml'
    before = path.read_bytes()
    original = (ROOT / 'ci/camera-configs/shouldersurfing-client.toml').read_bytes()
    if before != original:
        raise RuntimeError('Disposable copy did not start from the original approved settings')
    expected = tomllib.loads(before.decode())
    enabled = name.endswith('-on')
    expected['perspective']['temporary_first_person_in_constrained_spaces']['enabled'] = enabled
    after = before
    if enabled:
        marker = b'[perspective.temporary_first_person_in_constrained_spaces]'
        prefix, suffix = before.split(marker, 1)
        if b'\t\tenabled = false' not in suffix:
            raise RuntimeError('Exact documented fallback key missing')
        after = prefix + marker + suffix.replace(b'\t\tenabled = false', b'\t\tenabled = true', 1)
        path.write_bytes(after)
    if tomllib.loads(after.decode()) != expected:
        raise RuntimeError('Disposable settings differ beyond the one authorized fallback flag')
    proof = {'scenario': name, 'enabled': enabled, 'beforeSha256': hashlib.sha256(before).hexdigest(),
             'afterSha256': hashlib.sha256(after).hexdigest(), 'onlyConfigurationDelta': PLAN['onlyConfigurationDelta'] if enabled else 'none',
             'sourceSettingsUnchanged': True}
    destination = OUTPUT / 'scenarios' / name
    destination.mkdir(parents=True, exist_ok=True)
    (destination / 'disposable-config-proof.json').write_text(json.dumps(proof, indent=2) + '\n')
    return root, server, client


def clear(row):
    c = row['cameraCollision']
    return c['lineClear'] is True and c['volumeClear'] is True


def run():
    verify_scope()
    exact(ROOT / 'build/libs' / PLAN['filename'])
    hosted_followup.PLAN = PLAN
    hosted_followup.prepare = prepare_copy
    clients = {}
    for name in PLAN['scenarios']:
        outcome = hosted_followup.run_scenario(name, 'ssr', True)
        if outcome['status'] != 'PASS':
            raise SystemExit('Fixture did not complete; retain diagnostics and stop without repeating it: ' + name)
        folder = OUTPUT / 'scenarios' / name
        client = json.loads((folder / 'client/evidence/client.json').read_text())
        server = json.loads((folder / 'server/evidence/server.json').read_text())
        if server['scenes'] != PLAN['expectedScenes'] or server['joins'] != 1 or not server['loadedArtifact']['absenceByDesign']:
            raise RuntimeError('Unexpected world/connection/companion outside the authorized fixture')
        if client['nativeFallbackSettings']['enabled'] != name.endswith('-on'):
            raise RuntimeError('Actual native setting differs from the intended off/on case')
        if not client.get('fallbackFrames') or any(f['screen'] != 'in-game' or f['studioActive'] for f in client['fallbackFrames']):
            raise RuntimeError('Unobscured native-owner frame evidence missing or Studio stopped deferring')
        clients['on' if name.endswith('-on') else 'off'] = client
    off, on = clients['off'], clients['on']
    a, b = off['settledWallObservation'], on['settledWallObservation']
    if any(abs(x-y) > .0001 for x, y in zip(a['eye'], b['eye'])):
        raise RuntimeError('Off/on wall observations do not have the same player eye position')
    if any(abs(a[key]-b[key]) > .05 for key in ('cameraYaw', 'cameraPitch')):
        raise RuntimeError('Off/on wall observations use different viewing angles')
    summaries = {}
    for role, c in clients.items():
        wall, after = c['settledWallObservation'], c['afterExitObservation']
        unsafe = [f for f in c['fallbackFrames'] if not clear(f)]
        restored = after['nativePerspective'] == 'SHOULDER_SURFING' and after['cameraType'] == 'THIRD_PERSON_BACK' and not after['temporaryFirstPerson'] and after['playerPosition'][2] >= 6.5
        summaries[role] = {'wallClearance': 'PASS' if clear(wall) else 'FAIL', 'wall': wall,
                           'returnedSelectedView': restored, 'afterNativeExitClear': clear(after), 'afterNativeExit': after,
                           'renderedFrames': len(c['fallbackFrames']), 'unsafeRenderedFrames': len(unsafe),
                           'firstUnsafeFrame': unsafe[0] if unsafe else None, 'originalCaptures': len(c['screenshots'])}
    control_reproduced = (not clear(a) and not a['temporaryFirstPerson'] and a['nativePerspective'] == 'SHOULDER_SURFING'
                          and a['cameraType'] == 'THIRD_PERSON_BACK' and summaries['off']['returnedSelectedView'])
    stable_avoidance = (control_reproduced and clear(b) and b['temporaryFirstPerson'] and b['cameraType'] == 'FIRST_PERSON'
                        and summaries['on']['returnedSelectedView'] and summaries['on']['afterNativeExitClear'])
    strict = stable_avoidance and summaries['on']['unsafeRenderedFrames'] == 0
    result = {'status': 'PASS' if strict else 'PARTIAL' if stable_avoidance else 'BLOCKED',
              'offControlReproduced': control_reproduced, 'settledFallbackAvoidanceAndReturn': stable_avoidance,
              'allObservedEnabledFramesClear': summaries['on']['unsafeRenderedFrames'] == 0,
              'candidateSha256': PLAN['sha256'], 'productionJarRebuilt': False, 'cameraFixture': 'ssr',
              'offOn': summaries, 'sourceRunId': os.environ['GITHUB_RUN_ID'], 'sourceCommit': os.environ['GITHUB_SHA'],
              'scope': 'A PASS establishes only this configured SSR fallback case, not repaired third-person collision or combined/Zume/full-pack acceptance.'}
    (OUTPUT / 'beta2-ssr-fallback-result.json').write_text(json.dumps(result, indent=2) + '\n')
    print('EXACT_BETA2_SSR_FALLBACK_RESULT', json.dumps(result), flush=True)
    if not strict:
        raise SystemExit('Strict clearance remains open; preserve the completed off/on observations without rerunning')


if __name__ == '__main__':
    if len(sys.argv) != 2 or sys.argv[1] not in ('prepare', 'inputs', 'run'):
        raise SystemExit('Expected prepare, inputs or run')
    {'prepare': prepare, 'inputs': inputs, 'run': run}[sys.argv[1]]()
