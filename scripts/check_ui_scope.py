#!/usr/bin/env python3
"""Hosted source/byte identity gate for the bounded UI-only change."""
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[1]
PLAN = json.loads((ROOT / 'ci/ui-visibility.json').read_text())


def git(*args):
    return subprocess.check_output(['git', *args], cwd=ROOT)


def main():
    if os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted':
        raise SystemExit('Hosted-only candidate verification.')
    changed = git('diff', '--name-only', PLAN['baselineCommit'], 'HEAD', '--', 'src/main').decode().splitlines()
    if not set(changed).issubset(set(PLAN['allowedProductionFiles'])):
        raise RuntimeError('UI-only gate found unrelated production changes: ' + repr(changed))
    before = git('show', PLAN['baselineCommit'] + ':gradle.properties').decode()
    after = (ROOT / 'gradle.properties').read_text()
    if before.replace('mod_version=0.1.0-beta.1', 'mod_version=0.1.0-beta.2') != after:
        raise RuntimeError('Runtime/version pins changed outside the candidate version label')
    protected = ['ci/integration-pins.json', 'ci/camera-configs', 'docs/installed-integration-pins.json', 'fixtures/avatar', 'settings.gradle', 'LICENSE']
    if git('diff', '--name-only', PLAN['previousReportCommit'], 'HEAD', '--', *protected).strip():
        raise RuntimeError('A retained integration, camera setting, original avatar or build pin changed')
    report = {'productionSourceChanges': changed, 'protectedInputsUnchanged': True,
              'baselineCommit': PLAN['baselineCommit'], 'previousReportCommit': PLAN['previousReportCommit'],
              'scope': 'Only Viewpoint-owned screen presentation changes. Prior runtime evidence retains its original beta.1 JAR identity.'}
    if sys.argv[1] == 'packaged':
        old = ROOT / 'build/reused-green/deliverables' / PLAN['priorFilename']
        new = ROOT / 'build/libs' / PLAN['candidateFilename']
        if old.stat().st_size != PLAN['priorBytes'] or hashlib.sha256(old.read_bytes()).hexdigest() != PLAN['priorSha256']:
            raise RuntimeError('Prior exact beta.1 artifact is unavailable')
        allowed = ('dev/anya/viewpoint/client/StudioScreen', 'dev/anya/viewpoint/client/CycleScreen',
                   'dev/anya/viewpoint/client/FiguraScreen', 'dev/anya/viewpoint/client/WorldVisibleScreen')
        def is_ui(name):
            return any(name == stem + '.class' or name.startswith(stem + '$') for stem in allowed)
        with zipfile.ZipFile(old) as a, zipfile.ZipFile(new) as b:
            a_classes = {name for name in a.namelist() if name.endswith('.class') and not is_ui(name)}
            b_classes = {name for name in b.namelist() if name.endswith('.class') and not is_ui(name)}
            if a_classes != b_classes: raise RuntimeError('Non-UI class inventory changed')
            class_hashes = {}
            for name in sorted(a_classes):
                if a.read(name) != b.read(name): raise RuntimeError('Non-UI class bytes changed: ' + name)
                class_hashes[name] = hashlib.sha256(b.read(name)).hexdigest()
            resources = {name for name in a.namelist() if not name.endswith(('/', '.class'))
                         and name not in ('META-INF/MANIFEST.MF', 'META-INF/neoforge.mods.toml')}
            for name in resources:
                if a.read(name) != b.read(name): raise RuntimeError('Unrelated packaged resource changed: ' + name)
            if a.read('META-INF/neoforge.mods.toml').replace(b'0.1.0-beta.1', b'0.1.0-beta.2') != b.read('META-INF/neoforge.mods.toml'):
                raise RuntimeError('Dependency metadata changed outside the candidate version')
        report.update({'nonUiClassBytesIdentical': True, 'unchangedClassCount': len(class_hashes), 'unchangedClassesSha256': class_hashes,
                       'candidate': {'filename': new.name, 'bytes': new.stat().st_size, 'sha256': hashlib.sha256(new.read_bytes()).hexdigest()},
                       'priorCandidateSha256': PLAN['priorSha256'], 'priorGreenRun': PLAN['priorGreenRun'], 'priorFollowupRun': PLAN['priorFollowupRun']})
    out = ROOT / 'build/evidence'; out.mkdir(parents=True, exist_ok=True)
    (out / 'ui-scope-proof.json').write_text(json.dumps(report, indent=2) + '\n')
    print('UI_SCOPE_PASS', sys.argv[1], json.dumps({k: v for k, v in report.items() if k != 'unchangedClassesSha256'}), flush=True)


if __name__ == '__main__': main()
