#!/usr/bin/env python3
"""Index the original hosted captures without rewriting or compositing them."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import zipfile

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / 'build/evidence'


def load(path):
    return json.loads(path.read_text()) if path.is_file() else None


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    deliverables = OUTPUT / 'deliverables'
    deliverables.mkdir(exist_ok=True)
    jars = []
    for source in (ROOT / 'build/libs').glob('*.jar'):
        with zipfile.ZipFile(source) as archive:
            if archive.testzip() is not None:
                raise RuntimeError('Packaged JAR archive is invalid')
            if any('/smoke/' in name or name.startswith(('org/figuramc/', 'net/bettercombat/')) for name in archive.namelist()):
                raise RuntimeError('Test driver or upstream implementation was bundled into Studio')
        sha = hashlib.sha256(source.read_bytes()).hexdigest()
        dest = deliverables / source.name
        shutil.copy2(source, dest)
        jars.append({'filename': source.name, 'sha256': sha, 'bytes': source.stat().st_size})
    (deliverables / 'SHA256SUMS.txt').write_text(''.join(row['sha256'] + '  ' + row['filename'] + '\n' for row in jars))
    for source, dest in ((ROOT / 'build/reports/tests', OUTPUT / 'unit-test-reports'),
                         (ROOT / 'build/test-results', OUTPUT / 'unit-test-results')):
        if source.is_dir(): shutil.copytree(source, dest, dirs_exist_ok=True)
    pin_provenance = ROOT / 'build/integration-provenance.json'
    if pin_provenance.is_file(): shutil.copyfile(pin_provenance, OUTPUT / 'integration-provenance.json')
    docs = OUTPUT / 'documentation'; docs.mkdir(exist_ok=True)
    for source in [ROOT / 'README.md', *(ROOT / 'docs').glob('*.md')]:
        if source.is_file(): shutil.copy2(source, docs / source.name)
    avatar_notice = ROOT / 'fixtures/avatar/README.md'
    if avatar_notice.is_file(): shutil.copy2(avatar_notice, docs / 'AVATAR_FIXTURE.md')
    outcomes = []
    captures = []
    for scenario in sorted((OUTPUT / 'scenarios').glob('*')):
        if not scenario.is_dir(): continue
        outcome = load(scenario / 'outcome.json') or {'scenario': scenario.name, 'status': 'INCOMPLETE'}
        client = load(scenario / 'client/evidence/client.json')
        server = load(scenario / 'server/evidence/server.json')
        outcome['clientStatus'] = client.get('status') if client else 'NOT_RUN_OR_INCOMPLETE'
        outcome['serverStatus'] = server.get('status') if server else 'NOT_RUN_OR_INCOMPLETE'
        outcome['clientJarVerified'] = bool(client and client.get('loadedArtifact', {}).get('sha256') in {j['sha256'] for j in jars}
                                         and client.get('loadedArtifact', {}).get('verified') is True)
        outcome['avatarEvidence'] = (client or {}).get('avatarFixture')
        for entry in (client or {}).get('screenshots', []):
            source = scenario / 'client/evidence' / entry['filename']
            if not source.is_file() or hashlib.sha256(source.read_bytes()).hexdigest() != entry['sha256']:
                raise RuntimeError(f'Original screenshot hash mismatch: {source}')
            captures.append({**entry, 'path': str(source.relative_to(OUTPUT)), 'runtimeScenario': scenario.name,
                             'jarVerified': outcome['clientJarVerified'], 'sourceClientStatus': outcome['clientStatus']})
        outcomes.append(outcome)
    run = 'https://github.com/' + os.environ.get('GITHUB_REPOSITORY', 'unknown') + '/actions/runs/' + os.environ.get('GITHUB_RUN_ID', 'unknown')
    report = {'commit': os.environ.get('GITHUB_SHA'), 'branch': os.environ.get('GITHUB_REF_NAME'), 'run': run,
              'runAttempt': os.environ.get('GITHUB_RUN_ATTEMPT'), 'target': {'minecraft': '1.21.1', 'neoforge': '21.1.249', 'javaMajor': 21},
              'jars': jars, 'runtimeOutcomes': outcomes, 'originalCaptures': captures,
              'scope': 'Actual packaged Studio JAR through the NeoForge development launcher with an excluded separate test driver and disposable localhost world. Three distinct scenarios: missing optional integrations/no server companion; exact installed integrations with an original synthetic occlusion avatar; exact integrations with the unchanged user-authorized Jackalope Purple avatar loaded through native Figura Wardrobe input. Standard free GitHub-hosted runner only.',
              'limitations': ['Not a full Unyielding runtime or current physical client-file audit.',
                              'Only the expressly authorized Jackalope Purple archive is used from the user. No player accounts, existing live/TEST profiles, world or player files are used.',
                              'A screenshot proves its named frame and scenario; it is not a screenshot of any headless test.',
                              'Collision tests retain default native-target reticle projection and assert fixed camera/player rotation. Captured-frame projection diagnostics identify fallback cases.',
                              'The synthetic avatar deliberately overlaps vanilla geometry and is an occlusion fixture, not an authored appearance reference. Jackalope retains its own render-context-dependent Lua visibility; a redundant selected rule is reported instead of forcing hidden geometry visible.',
                              'Active attack phase captures can come from different successive physical held-input attacks; native attack activity and keyframe progress are recorded for each actual frame.',
                              'Exact Figura clears its local avatar selection on disconnect. The real-avatar scenario records that native behavior and cap reconnection first, then explicitly reselects the same avatar through Wardrobe to test local rule persistence; Studio does not add automatic avatar reload.',
                              'Other-client avatar visibility is checked through unchanged model visibility state and local third-person rendering; no real remote account/avatar backend is exercised.']}
    (OUTPUT / 'provenance.json').write_text(json.dumps(report, indent=2) + '\n')
    lines = ['# Viewpoint Studio hosted evidence', '', f'- Run: {run}', f'- Commit: `{report["commit"]}`', '',
             report['scope'], '', '## Exact packaged JAR', '', '| File | Bytes | SHA-256 |', '|---|---:|---|']
    for jar in jars: lines.append(f'| {jar["filename"]} | {jar["bytes"]} | `{jar["sha256"]}` |')
    lines += ['', '## Runtime outcomes', '', '| Scenario | Outcome | Client | Server | JAR verified in client |', '|---|---|---|---|---|']
    for item in outcomes: lines.append(f'| {item["scenario"]} | {item["status"]} | {item["clientStatus"]} | {item["serverStatus"]} | {item["clientJarVerified"]} |')
    lines += ['', '## Original framebuffer captures', '', '| Original PNG | Scenario | Runtime |', '|---|---|---|']
    for item in captures: lines.append(f'| [{Path(item["path"]).name}]({item["path"]}) | {item["scenario"]} | {item["runtimeScenario"]} |')
    lines += ['', '## Scope and gaps', ''] + ['- ' + gap for gap in report['limitations']]
    lines += ['', 'Headless server checks and unit tests have logs/results only. All captures retain their original byte hashes in provenance.json.', '']
    (OUTPUT / 'EVIDENCE.md').write_text('\n'.join(lines))
    for jar in jars: print(jar['filename'], jar['bytes'], jar['sha256'])
    print('Original framebuffer captures:', len(captures))


if __name__ == '__main__':
    main()
