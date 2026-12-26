#!/usr/bin/env python3
"""Ship only reviewed runtime/build sources to home-dev, preserving other destination files."""
from pathlib import Path
import argparse, hashlib, json, shutil, subprocess, tempfile
parser=argparse.ArgumentParser()
mode = parser.add_mutually_exclusive_group(required=True)
mode.add_argument("--host")
mode.add_argument("--manifest-only", action="store_true", help="print the source manifest SHA-256 without transferring anything")
args=parser.parse_args()
if not args.manifest_only and (not args.host or args.host.startswith("-") or not all(c.isalnum() or c in "._-@" for c in args.host)): parser.error("invalid SSH host alias")
root=Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory(prefix='routebook-source-') as tmp:
    target=Path(tmp)
    for name in ['package.json','package-lock.json','tsconfig.json','README.md']:
        shutil.copy2(root/name,target/name)
    (target/'contract').mkdir()
    shutil.copy2(root/'contract/analytics.d.ts',target/'contract/analytics.d.ts')
    for area in ['backend','ui']:
        (target/area).mkdir()
        for name in ['package.json','tsconfig.json','index.html','vite.config.ts']:
            path=root/area/name
            if path.is_file(): shutil.copy2(path,target/area/name)
        for name in ['src','sql']:
            path=root/area/name
            if path.is_dir(): shutil.copytree(path,target/area/name)
    (target/'deploy').mkdir()
    for path in (root/'deploy').iterdir():
        if path.is_file() and (path.suffix in ['.py','.sh','.mjs','.yaml'] or path.name=='Dockerfile'):
            shutil.copy2(path,target/'deploy'/path.name)
    shutil.copytree(root/'deploy/templates',target/'deploy/templates')
    (target/'docs').mkdir()
    shutil.copy2(root/'docs/HOME_DEV.md',target/'docs/HOME_DEV.md')
    manifest={str(path.relative_to(target)):hashlib.sha256(path.read_bytes()).hexdigest() for path in sorted(target.rglob('*')) if path.is_file()}
    payload = (json.dumps(manifest, indent=2) + '\n').encode()
    if args.manifest_only:
        print(hashlib.sha256(payload).hexdigest())
        raise SystemExit(0)
    (target/'deploy/source-manifest.json').write_bytes(payload)
    subprocess.run(['ssh',args.host,'mkdir -p ~/personal/routebook'],check=True)
    subprocess.run(['rsync','-a','--checksum',str(target)+'/', args.host+':personal/routebook/'],check=True)
    print(f'Sent {len(manifest)} reviewed files and checksum manifest; no delete, secrets, APK or private GPS.')
