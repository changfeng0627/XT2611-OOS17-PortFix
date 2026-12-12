#!/usr/bin/env python3
"""Build existing sources without generating, installing, or restarting anything."""
import argparse
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parent
p = argparse.ArgumentParser(description=__doc__)
p.add_argument('--tools-dir', type=Path, required=True,
               help='Contains aapt2.exe, framework-res.apk, r8.jar, apksig.jar and libxposed/*-102.0.0/classes.jar')
p.add_argument('--jdk', type=Path, default=os.environ.get('JAVA_HOME'), required=not bool(os.environ.get('JAVA_HOME')))
p.add_argument('--keystore', type=Path, required=True, help='Existing AVR signing key; never commit this file')
p.add_argument('--out', type=Path, required=True)
p.add_argument('--work-dir', type=Path, required=True, help='ASCII build directory (aapt2 on Windows requires this)')
args = p.parse_args()
tools = args.tools_dir.resolve()
args.work_dir.mkdir(parents=True, exist_ok=True)
out = args.out.resolve()
out.parent.mkdir(parents=True, exist_ok=True)
def run(*cmd):
    subprocess.run([str(x) for x in cmd], check=True)
with tempfile.TemporaryDirectory(prefix='avr_', dir=args.work_dir.resolve()) as name:
    b = Path(name)
    for sub in ('stubs', 'app', 'dex', 'sign'):
        (b/sub).mkdir()
    api = tools/'libxposed/api-102.0.0/classes.jar'
    svc = tools/'libxposed/service-102.0.0/classes.jar'
    interface = tools/'libxposed/interface-102.0.0/classes.jar'
    javac = args.jdk/'bin/javac.exe'
    java = args.jdk/'bin/java.exe'
    run(javac, '-encoding', 'UTF-8', '--release', '11', '-d', b/'stubs', *sorted((ROOT/'stubs').rglob('*.java')))
    run(javac, '-encoding', 'UTF-8', '--release', '11', '-cp', os.pathsep.join(map(str, [b/'stubs', api, svc, interface])),
        '-d', b/'app', *sorted((ROOT/'src').rglob('*.java')))
    run(java, '-cp', tools/'r8.jar', 'com.android.tools.r8.D8', '--min-api', '31', '--classpath', b/'stubs',
        '--classpath', api, '--output', b/'dex', *sorted((b/'app').rglob('*.class')), svc, interface)
    run(tools/'aapt2.exe', 'compile', '--dir', ROOT/'res', '-o', b/'res.zip')
    run(tools/'aapt2.exe', 'link', '-I', tools/'framework-res.apk', '--manifest', ROOT/'AndroidManifest.xml',
        '-o', b/'unsigned.apk', b/'res.zip')
    with zipfile.ZipFile(b/'unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
        z.write(b/'dex/classes.dex', 'classes.dex')
        for f in sorted((ROOT/'META-INF/xposed').iterdir()):
            z.write(f, 'META-INF/xposed/'+f.name)
    run(javac, '-encoding', 'UTF-8', '--release', '11', '-cp', tools/'apksig.jar', '-d', b/'sign', ROOT/'tools/SignApk.java')
    run(java, '-cp', os.pathsep.join(map(str, [b/'sign', tools/'apksig.jar'])), 'SignApk',
        args.keystore.resolve(), b/'unsigned.apk', out)
with zipfile.ZipFile(out) as z:
    assert z.testzip() is None and z.getinfo('classes.dex').file_size > 10000
print(f'Built: {out} ({out.stat().st_size} bytes)')
