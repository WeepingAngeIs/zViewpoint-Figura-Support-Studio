#!/usr/bin/env python3
"""Reuse the exact beta.2 JAR and the unchanged, approved active-combat driver."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys

import hosted_followup

ROOT = Path(__file__).resolve().parents[1]
PLAN = json.loads((ROOT / 'ci/beta2-combat.json').read_text())
OUTPUT = ROOT / 'build/evidence'


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def exact(path):
    if not path.is_file() or path.stat().st_size != PLAN['bytes'] or sha(path) != PLAN['sha256']:
        raise RuntimeError('The exact beta.2 candidate is unavailable; do not rebuild or substitute it')


def verify_scope():
    if os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted':
        raise SystemExit('Only the approved free GitHub-hosted fixture may compile or launch this check')
    protected = ['src', 'build.gradle', 'gradle.properties', 'settings.gradle', 'LICENSE',
                 'ci/integration-pins.json', 'ci/bettercombat-client.json', 'ci/bettercombat-server.json',
                 'ci/camera-configs', 'docs/installed-integration-pins.json', 'fixtures/avatar',
                 'scripts/hosted_followup.py', 'scripts/hosted_verify.py', 'scripts/prepare_integrations.py']
    changed = subprocess.check_output(['git', 'diff', '--name-only', PLAN['fixtureReferenceCommit'],
                                       'HEAD', '--', *protected], cwd=ROOT).decode().strip()
    if changed:
        raise RuntimeError('The approved production source, fixture or exact inputs changed: ' + changed)
    if PLAN['cameraFixture'] != 'none' or PLAN['expectedScenes'] != ['open', 'combat']:
        raise RuntimeError('This work order authorizes only the existing standalone active-combat case')
    if sha(ROOT / 'fixtures/avatar/jackalope-purple.zip') != PLAN['avatarSha256']:
        raise RuntimeError('The approved original avatar input changed')


def prepare():
    verify_scope()
    source = ROOT / 'build/reused-beta2/deliverables' / PLAN['filename']
    exact(source)
    provenance = json.loads((ROOT / 'build/reused-beta2/provenance.json').read_text())
    origin = {'filename': PLAN['filename'], 'bytes': PLAN['bytes'], 'sha256': PLAN['sha256']}
    if provenance['commit'] != PLAN['candidateTestedCommit'] or provenance['jars'] != [origin]:
        raise RuntimeError('Downloaded candidate provenance differs from the approved beta.2 artifact')
    if not provenance['run'].endswith('/' + str(PLAN['priorGreenRun'])):
        raise RuntimeError('Downloaded candidate came from an unexpected hosted run')
    target = ROOT / 'build/libs' / PLAN['filename']
    target.parent.mkdir(parents=True, exist_ok=True)
    if target.exists():
        raise RuntimeError('Fresh fixture unexpectedly already contains a production JAR')
    shutil.copy2(source, target)
    exact(target)
    OUTPUT.mkdir(parents=True, exist_ok=True)
    proof = {'candidate': origin, 'candidateSourceRun': PLAN['priorGreenRun'],
             'candidateSourceCommit': PLAN['candidateTestedCommit'], 'candidateSourceArtifact': PLAN['priorArtifactId'],
             'fixtureReferenceCommit': PLAN['fixtureReferenceCommit'], 'protectedInputsUnchanged': True,
             'productionJarRebuilt': False, 'scenario': PLAN['scenario'], 'cameraFixture': 'none',
             'scope': 'Fresh exact beta.2 active-combat/F5 evidence only; previous UI and beta.1 evidence retain their original identities.'}
    (OUTPUT / 'beta2-combat-scope.json').write_text(json.dumps(proof, indent=2) + '\n')
    print('EXACT_BETA2_REUSE_PASS', json.dumps(proof), flush=True)


def run():
    verify_scope()
    exact(ROOT / 'build/libs' / PLAN['filename'])
    # Invoke one existing case directly. Never call the old multi-case main(),
    # its camera-owner controls, collision scenarios, comparisons or reuse loop.
    hosted_followup.PLAN = PLAN
    outcome = hosted_followup.run_scenario(PLAN['scenario'], 'none', True)
    if outcome['status'] != 'PASS':
        raise SystemExit('Exact beta.2 combat case did not pass; retain the precise diagnostics without rerunning')
    scenario = OUTPUT / 'scenarios' / PLAN['scenario']
    client = json.loads((scenario / 'client/evidence/client.json').read_text())
    server = json.loads((scenario / 'server/evidence/server.json').read_text())
    if server['scenes'] != PLAN['expectedScenes'] or server['joins'] != 1:
        raise RuntimeError('Unexpected scene or connection outside the single approved combat check')
    captures = client['screenshots']
    transitions = [row for row in captures if 'attackBeforePhysicalF5' in row]
    expected_modes = ['REAR', 'FRONT', 'SHOULDER', 'FIRST_PERSON']
    if len(captures) != PLAN['expectedOriginalCaptures'] or [row['studioMode'] for row in transitions] != expected_modes:
        raise RuntimeError('Missing original combat frames or physical F5 transition coverage')
    for row in transitions:
        before, after = row['attackBeforePhysicalF5'], row['betterCombatAttackState']
        if not (row['screen'] == 'in-game' and row['attackBindingDown'] and before['active'] and after['active']
                and before['identity'] == after['identity']):
            raise RuntimeError('F5 did not preserve the same actual active held-input attack')
    checks = {row['name']: row['status'] for row in client['checks']}
    for name in ['native-original-avatar', 'third-person-active-combat-filter-scope',
                 'f5-during-better-combat', 'original-lua-health']:
        if checks.get(name) != 'PASS':
            raise RuntimeError('Required existing gameplay assertion missing: ' + name)
    if 'native-owner-wall-safety' in checks:
        raise RuntimeError('An excluded native-owner collision case ran')
    result = {'status': 'PASS', 'scenario': PLAN['scenario'], 'originalCaptures': len(captures),
              'physicalF5Transitions': len(transitions), 'serverScenes': server['scenes'], 'serverJoins': server['joins'],
              'candidateSha256': PLAN['sha256'], 'productionJarRebuilt': False,
              'excludedCasesRun': [], 'sourceRunId': os.environ['GITHUB_RUN_ID'], 'sourceCommit': os.environ['GITHUB_SHA']}
    (OUTPUT / 'beta2-combat-result.json').write_text(json.dumps(result, indent=2) + '\n')
    print('EXACT_BETA2_COMBAT_PASS', json.dumps(result), flush=True)


if __name__ == '__main__':
    if len(sys.argv) != 2 or sys.argv[1] not in ('prepare', 'run'):
        raise SystemExit('Expected prepare or run')
    {'prepare': prepare, 'run': run}[sys.argv[1]]()
