#!/usr/bin/env python3
"""Hash-locked exact original camera JARs; hosted fixture only, no replacements."""
import concurrent.futures
import hashlib
import json
import os
from pathlib import Path
import shutil
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
SETS = {'ssr': {'shouldersurfing', 'ssrcamerafixes'}, 'zume': {'zume'},
        'combined': {'shouldersurfing', 'ssrcamerafixes', 'zume'}}


def main():
    if os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted':
        raise SystemExit('Exact camera fixtures are restricted to standard GitHub-hosted Actions.')
    pins = [pin for pin in json.loads((ROOT / 'docs/installed-integration-pins.json').read_text())['integrations']
            if pin['mod_id'] in SETS['combined']]
    if {pin['mod_id'] for pin in pins} != SETS['combined']:
        raise RuntimeError('The previously audited exact camera pins are incomplete; no substitutions permitted.')
    cache = ROOT / 'build/exact-camera-jars'; cache.mkdir(parents=True, exist_ok=True)

    def download(pin):
        path = cache / pin['installed_filename_in_supplied_log']
        request = urllib.request.Request(pin['download_url'], headers={'User-Agent': 'ViewpointStudio-ExactCoexistenceFixture/1.0'})
        with urllib.request.urlopen(request, timeout=120) as response:
            data = response.read()
        if len(data) != pin['bytes'] or hashlib.sha256(data).hexdigest() != pin['sha256']:
            raise RuntimeError('Exact camera input unavailable or changed: ' + pin['mod_id'])
        path.write_bytes(data)
        with zipfile.ZipFile(path) as jar:
            if jar.testzip() is not None: raise RuntimeError('Invalid original camera archive: ' + pin['mod_id'])
        return pin

    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        verified = list(pool.map(download, pins))
    for name, ids in SETS.items():
        target = ROOT / 'build/camera-fixtures' / name; target.mkdir(parents=True, exist_ok=True)
        for pin in verified:
            if pin['mod_id'] in ids:
                shutil.copy2(cache / pin['installed_filename_in_supplied_log'], target)
    for row in json.loads((ROOT / 'ci/camera-configs/provenance.json').read_text()):
        data = (ROOT / 'ci/camera-configs' / row['file']).read_bytes()
        if len(data) != row['bytes'] or hashlib.sha256(data).hexdigest() != row['sha256']:
            raise RuntimeError('Original supplied camera settings changed: ' + row['file'])
    output = ROOT / 'build/evidence'; output.mkdir(parents=True, exist_ok=True)
    (output / 'camera-input-provenance.json').write_text(json.dumps({
        'cameraJars': verified, 'sets': {name: sorted(ids) for name, ids in SETS.items()},
        'settings': json.loads((ROOT / 'ci/camera-configs/provenance.json').read_text()),
        'scope': 'Exact client camera owners with SSR required addon retained. These JARs remain outside the Studio candidate. Camera-only configuration files were inspected for private data before inclusion.',
        'serverScope': 'Original camera owners are client fixtures. Shared SSR Camera Fixes server crossbow behavior is outside this client coexistence follow-up.',
    }, indent=2) + '\n')
    print('Verified all three exact camera JARs and unchanged supplied camera settings.', flush=True)


if __name__ == '__main__': main()
