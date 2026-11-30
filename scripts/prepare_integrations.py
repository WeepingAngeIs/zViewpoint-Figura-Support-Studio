#!/usr/bin/env python3
"""Download exact public integration bytes only on the authorized hosted runner."""
import concurrent.futures
import hashlib
import json
import os
from pathlib import Path
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]


def main():
    if os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted':
        raise SystemExit('This fixture preparation is restricted to standard GitHub-hosted Actions.')
    target = ROOT / 'build/integration-mods'
    target.mkdir(parents=True, exist_ok=True)
    pins = json.loads((ROOT / 'ci/integration-pins.json').read_text())

    def download(pin):
        mod = pin['mods'][0]
        name = f"{mod['id']}-{mod['version']}.jar"
        path = target / name
        if not path.is_file() or hashlib.sha256(path.read_bytes()).hexdigest() != pin['sha256']:
            request = urllib.request.Request(pin['download_url'], headers={'User-Agent': 'ViewpointStudio-HostedCompatibilityFixture/1.0'})
            with urllib.request.urlopen(request, timeout=120) as response:
                data = response.read()
            if len(data) != pin['bytes'] or hashlib.sha256(data).hexdigest() != pin['sha256']:
                raise RuntimeError(f'Exact integration hash mismatch: {name}')
            path.write_bytes(data)
        with zipfile.ZipFile(path) as jar:
            if jar.testzip() is not None:
                raise RuntimeError(f'Invalid dependency archive: {name}')
        return {**pin, 'fixtureFilename': name, 'verified': True}

    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as executor:
        rows = list(executor.map(download, pins))
    (ROOT / 'build/integration-provenance.json').write_text(json.dumps({
        'scope': 'Exact public integration artifacts matched to supplied Unyielding pack manifest and independently audited hashes. Not a full pack or claim of current physical client bytes.',
        'dependencies': rows,
        'notBundledIntoStudio': True,
    }, indent=2) + '\n')
    print(f'Verified {len(rows)} original exact integration artifacts.')


if __name__ == '__main__':
    main()
