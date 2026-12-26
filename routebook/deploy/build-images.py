#!/usr/bin/env python3
"""Copy only application sources into a scratch context; never send checkout/private files."""
from pathlib import Path
import argparse, hashlib, json, re, shutil, subprocess, tempfile

parser = argparse.ArgumentParser(allow_abbrev=False)
parser.add_argument('--web-only', nargs=2, metavar=('REVISION', 'MANIFEST_SHA256'))
args = parser.parse_args()
root=Path(__file__).resolve().parents[1]
labels = []
if args.web_only:
    revision, digest = args.web_only
    if not re.fullmatch('[a-f0-9]{40}', revision) or not re.fullmatch('[a-f0-9]{64}', digest):
        parser.error('expected a full source revision and manifest SHA-256')
    payload = (root / 'deploy/source-manifest.json').read_bytes()
    if hashlib.sha256(payload).hexdigest() != digest:
        raise SystemExit('Source manifest differs from the reviewed checkout')
    manifest = json.loads(payload)
    for name, expected in manifest.items():
        path = root / name
        if (path.resolve() != path or root not in path.resolve().parents or not path.is_file()
                or hashlib.sha256(path.read_bytes()).hexdigest() != expected):
            raise SystemExit('Transferred source does not match the reviewed manifest')
    labels = ['--label', f'org.opencontainers.image.revision={revision}',
              '--label', f'routebook.source-manifest-sha256={digest}']
if not (root/'package-lock.json').is_file():
    raise SystemExit('BLOCKED: integrator must supply reviewed root package-lock.json first')
with tempfile.TemporaryDirectory(prefix='routebook-build-') as tmp:
    target=Path(tmp)
    for name in ['package.json','package-lock.json','tsconfig.json']:
        shutil.copy2(root/name,target/name)
    (target/'contract').mkdir()
    shutil.copy2(root/'contract/analytics.d.ts',target/'contract/analytics.d.ts')
    for area in ['backend','ui']:
        (target/area).mkdir()
        for name in ['package.json','tsconfig.json','index.html','vite.config.ts']:
            p=root/area/name
            if p.is_file(): shutil.copy2(p,target/area/name)
        for name in ['src','sql']:
            p=root/area/name
            if p.is_dir(): shutil.copytree(p,target/area/name)
    (target/'deploy/templates').mkdir(parents=True)
    shutil.copy2(root/'deploy/Dockerfile',target/'deploy/Dockerfile')
    shutil.copy2(root/'deploy/templates/nginx.conf',target/'deploy/templates/nginx.conf')
    if args.web_only:
        # sync-source intentionally preserves unrelated host files. Refuse stale
        # files under copied directories even if all named sources match.
        for path in target.rglob('*'):
            if path.is_file() and manifest.get(str(path.relative_to(target))) != hashlib.sha256(path.read_bytes()).hexdigest():
                raise SystemExit('Unreviewed file in web build context')
    stages = ['web'] if args.web_only else ['backend', 'web']
    for stage in stages:
        subprocess.run(['docker','build','--target',stage,*labels,'-t',f'routebook-{stage}:local','-f',str(target/'deploy/Dockerfile'),str(target)],check=True)
