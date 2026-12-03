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
        outcome['clientStudioAbsentByDesign'] = bool(client and client.get('loadedArtifact', {}).get('absenceByDesign') is True)
        outcome['avatarEvidence'] = (client or {}).get('avatarFixture')
        for entry in (client or {}).get('screenshots', []):
            source = scenario / 'client/evidence' / entry['filename']
            if not source.is_file() or hashlib.sha256(source.read_bytes()).hexdigest() != entry['sha256']:
                raise RuntimeError(f'Original screenshot hash mismatch: {source}')
            captures.append({**entry, 'path': str(source.relative_to(OUTPUT)), 'runtimeScenario': scenario.name,
                             'sourceRunId': (client or {}).get('runId'), 'sourceCommit': (client or {}).get('commit'),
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
                              'The real-avatar scenario records native Figura state after cap reconnection and before any explicit Wardrobe re-selection, then clicks the same avatar to test local rule persistence. Studio does not add automatic avatar reload.',
                              'Other-client avatar visibility is checked through unchanged model visibility state and local third-person rendering; no real remote account/avatar backend is exercised.']}
    if os.environ.get('STUDIO_TARGETED_FOLLOWUP') == 'true':
        plan = load(ROOT / 'ci/followup.json')
        report['scope'] = ('Targeted hosted follow-up loading the identical prior green production JAR through the NeoForge development launcher. '
                           'Original authorized Jackalope avatar and exact integration JARs retained. One active-combat F5 scenario and three '
                           'paired camera-owner comparisons: exact SSR plus required Camera Fixes, exact Zume, and both together, each with Studio absent and present. '
                           'The fixture was compiled against unchanged production APIs; no replacement production JAR was built. Previous baseline tests are reused, not rerun. '
                           'Reused passing cases and explicitly retained failed collision diagnostics keep their original run/commit and frame hashes. '
                           'Retained failures remain FAIL and never count as passing acceptance. Standard free GitHub-hosted runner only.')
        report['reusedCandidate'] = plan
        report['reusedGreenRun'] = 'https://github.com/' + os.environ['GITHUB_REPOSITORY'] + '/actions/runs/' + str(plan['priorGreenRun'])
        report['coexistenceComparisons'] = load(OUTPUT / 'coexistence-comparison.json')
        report['limitations'] = [
            'This is not full Unyielding pack parity or a current physical-client inventory. The prior full-pack gap, including exact unavailable companion pin 1766517/9807756, remains.',
            'The three camera configuration files match the supplied 1.0.15 export byte for byte before native loading. Their provenance is included. This is not a claim about current live settings.',
            'The unchanged authorized Jackalope avatar is selected through native Figura Wardrobe. No historical private avatar, account, live/TEST profile, or private log is used.',
            'Coexistence uses a dedicated server without Studio, isolating camera-owner behavior. Server cap, clearing and reconnect tests are reused from the exact same JAR in the prior green run.',
            'Controls are physical hosted XTEST keyboard/mouse inputs. Test-only key assignments, scene commands and initial head-filter settings are disclosed fixture setup.',
            'Same-animation F5 captures record native animation identity immediately before the physical input and in the actual captured frame. Separate phase captures may come from successive held-input attacks.',
            'Paired control captures are original frames from separate runs, not pixel-identical snapshots. Numeric camera, target, reach, actual rendered FOV and native part visibility comparisons are in coexistence-comparison.json.',
            'Coexistence passes, if obtained, establish deferral for these cases only. They do not certify camera removal, SSR replacement parity, its server crossbow helper, optional integrations, shaders, controllers or other avatar models.',
            'Headless server logs have no screenshots. Every PNG is an actual client framebuffer capture tied to its run and loaded-JAR evidence. No second player/avatar backend observer is exercised.',
        ]
    if os.environ.get('STUDIO_UI_VISIBILITY') == 'true':
        report['scope'] = ('UI-only verification of the new packaged beta.2 candidate in an actual connected Minecraft client. '
                           'Exact retained Figura/Better Combat/bridge/libraries, SSR plus required Camera Fixes, and Zume are loaded unchanged. '
                           'Only Viewpoint settings, perspective-cycle and own Figura-part menus are exercised, at 1280x800 GUI scale 2 '
                           'and 1280x720 GUI scale 3. Every PNG is an original framebuffer, including same-frame references before the overlay. '
                           'No native-owner collision, Better Combat/F5 matrix, server cap or reconnect retest is run.')
        report['uiPlan'] = load(ROOT / 'ci/ui-visibility.json')
        report['uiScopeProof'] = load(OUTPUT / 'ui-scope-proof.json')
        report['priorEvidence'] = {
            'baselineRun': 'https://github.com/' + os.environ['GITHUB_REPOSITORY'] + '/actions/runs/46541752203',
            'followupRun': 'https://github.com/' + os.environ['GITHUB_REPOSITORY'] + '/actions/runs/46849548919',
            'policy': 'Prior passing and failed results retain their beta.1 JAR, commit and original captures. Non-UI class-byte identity is recorded separately; these are not claimed fresh beta.2 runtime tests.'}
        report['limitations'] = [
            'The old native-owner strict wall clearance failure remains open with and without Studio. No collision threshold or retained camera behavior was changed.',
            'The unavailable exact companion 1766517/9807756 remains a separate full-pack parity blocker; no neighboring version is substituted.',
            'This rendered exact-integration fixture is not the complete Unyielding pack or a current physical-client inventory.',
            'Native UI interaction covers the three Viewpoint-owned screens at the two stated sizes; other mods and vanilla screens are not changed.',
            'The one actual client uses the authorized unchanged Jackalope model; no second remote avatar observer, shader stack or physical controller is exercised.',
            'Same-frame side-margin checks establish unchanged world pixels outside the panel; original captures still require human readability review.',
            'Old combat, cap, reset and reconnect evidence remains attached to its original beta.1 candidate; it is not a new runtime result for beta.2.',
        ]
    if os.environ.get('STUDIO_BETA2_COMBAT') == 'true':
        plan = load(ROOT / 'ci/beta2-combat.json')
        report['scope'] = ('Fresh exact beta.2 Better Combat/F5 gameplay evidence using the original unchanged packaged JAR from run 46941183918. '
                           'Only the existing approved Jackalope active-combat case is run through native player connection, Wardrobe, held attack, '
                           'physical F5 and shoulder-swap inputs. The six exact integrations remain unchanged. The product JAR is reused, not rebuilt. '
                           'This is the standalone Studio-owned camera fixture; no native-owner controls or collision cases, UI matrix, baseline, cap or reconnect rerun. '
                           'Standard free GitHub-hosted Ubuntu runner only.')
        report['reusedCandidate'] = plan
        report['beta2CombatScope'] = load(OUTPUT / 'beta2-combat-scope.json')
        report['beta2CombatResult'] = load(OUTPUT / 'beta2-combat-result.json')
        report['priorEvidence'] = {
            'exactBeta2UiRun': 'https://github.com/' + os.environ['GITHUB_REPOSITORY'] + '/actions/runs/46941183918',
            'historicalBeta1CombatRun': 'https://github.com/' + os.environ['GITHUB_REPOSITORY'] + '/actions/runs/46845481311',
            'policy': 'Prior UI, baseline and camera-owner evidence retains its source binary and run identity. Only this new single combat scenario supplies fresh beta.2 combat evidence.'}
        report['limitations'] = [
            'This is the existing approved standalone Studio camera and exact Better Combat/Figura integration subset, not complete Unyielding pack parity or a fresh physical-client inventory.',
            'Retained camera mods are not modified or cleared for removal. Their native-owner strict-clearance failure remains open and is not rerun.',
            'Exact unavailable companion 1766517/9807756 remains a separate input/parity blocker. No neighboring version or new companion is introduced.',
            'Native player inputs use the approved hosted XTEST path. Generated scenes, assigned test keys and the previously verified local avatar head rule are disclosed fixture setup.',
            'The same active animation identity is asserted across each individual F5 input. Different transitions and phase frames can occur during successive attacks; later held inputs may be air swings after the target dies.',
            'First-person filtering scope and original avatar health are observed. Original images still require visual review; no all-weapons/all-poses or second remote avatar-observer claim is made.',
            'Prior beta.1 cap/reconnect results retain their original binary identity. The unchanged server driver uses generic follow-up wording; this run does not establish beta.2 cap or reconnect behavior.',
            'Each PNG is an unchanged client framebuffer capture tied to this test commit/run and exact beta.2 JAR. Dedicated-server completion has logs/reports only.',
        ]
    if os.environ.get('STUDIO_BETA2_SSR_FALLBACK') == 'true':
        report['scope'] = ('One exact beta.2 SSR 5.2.0 plus required Camera Fixes 2.1.1 wall comparison, with the documented constrained-space '
                           'first-person fallback off/on in two fresh copies of the existing approved disposable fixture. Only that config flag differs at launch. '
                           'The original candidate is reused without rebuilding; native F5 selects the owner view, then native D/W movement leaves the wall. '
                           'Rendered transition clearance and automatic view restoration are recorded. Standard free GitHub-hosted Actions only.')
        report['reusedCandidate'] = load(ROOT / 'ci/beta2-ssr-fallback.json')
        report['fallbackScope'] = load(OUTPUT / 'beta2-ssr-fallback-scope.json')
        report['fallbackResult'] = load(OUTPUT / 'beta2-ssr-fallback-result.json')
        report['limitations'] = [
            'Client/server completion indicates successful observation, not that every view is safe. The off control retains its actual FAIL clearance; fallbackResult separately reports enabled safety, unsafe transition frames and return to the selected view.',
            'A fallback changes the constrained view to first person. Even a passing fallback case would not repair native third-person collision or establish combined-stack/Zume clearance.',
            'Only the existing generated solid wall, exact SSR pair and unchanged authorized Jackalope are used. Not full Unyielding parity, current physical settings, all wall shapes, shaders, weapons, poses or a second observer.',
            'The beta.1 native-owner paired failures retain their original identity and failed status. The prior beta.2 UI and Better Combat/F5 passes are reused without rerunning those matrices.',
            'Exact companion 1766517/9807756 remains an independent unavailable input. No substitute, new companion, camera removal, live/TEST/PC change, merge or release is performed.',
            'The server has no Studio by design and one actual join. Its unchanged generic follow-up text about earlier reconnect evidence is historical; this run does not test cap or reconnect.',
            'Every PNG is an original framebuffer capture tied to this run/commit and exact JAR; headless server completion has reports/logs only. Scene setup is disclosed; exiting the wall uses native movement, not teleportation.',
        ]
    (OUTPUT / 'provenance.json').write_text(json.dumps(report, indent=2) + '\n')
    lines = ['# Viewpoint Studio hosted evidence', '', f'- Run: {run}', f'- Commit: `{report["commit"]}`', '',
             report['scope'], '', '## Exact packaged JAR', '', '| File | Bytes | SHA-256 |', '|---|---:|---|']
    for jar in jars: lines.append(f'| {jar["filename"]} | {jar["bytes"]} | `{jar["sha256"]}` |')
    lines += ['', '## Runtime outcomes', '', '| Scenario | Outcome | Client | Server | JAR verified in client | Source run |', '|---|---|---|---|---|---|']
    for item in outcomes:
        label = item['status'] + (' (retained diagnostic)' if item.get('diagnosticOnly') else '')
        source_run = item.get('reusedFromRun', os.environ.get('GITHUB_RUN_ID'))
        lines.append(f'| {item["scenario"]} | {label} | {item["clientStatus"]} | {item["serverStatus"]} | {item["clientJarVerified"]} | {source_run} |')
    lines += ['', '## Original framebuffer captures', '', '| Original PNG | Scenario | Runtime | Source run |', '|---|---|---|---|']
    for item in captures: lines.append(f'| [{Path(item["path"]).name}]({item["path"]}) | {item["scenario"]} | {item["runtimeScenario"]} | {item["sourceRunId"]} |')
    lines += ['', '## Scope and gaps', ''] + ['- ' + gap for gap in report['limitations']]
    lines += ['', 'Headless server checks and unit tests have logs/results only. All captures retain their original byte hashes in provenance.json.', '']
    (OUTPUT / 'EVIDENCE.md').write_text('\n'.join(lines))
    for jar in jars: print(jar['filename'], jar['bytes'], jar['sha256'])
    print('Original framebuffer captures:', len(captures))


if __name__ == '__main__':
    main()
