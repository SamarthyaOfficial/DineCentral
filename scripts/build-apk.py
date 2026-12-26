"""Builds DineCentral.apk (a Trusted Web Activity) with only the Android SDK tools and Java; no Gradle.

    python scripts/build-apk.py

Needs: Android SDK (build-tools + a platform), a JDK, and the signing key in ~/DineCentral-signing/
(keystore.properties with storeFile, storePassword, keyAlias, keyPassword). The key is never in this repo.
Libraries are downloaded once, from Google's and Maven Central's repositories, into ~/.cache/dinecentral-apk.
The APK is written to your Desktop.
"""
import glob, os, re, shutil, subprocess, sys, urllib.request, zipfile
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
HOME = os.path.expanduser('~')
CACHE = os.path.join(HOME, '.cache', 'dinecentral-apk')
LIBS, WORK = os.path.join(CACHE, 'libs'), os.path.join(CACHE, 'build')
SRC = os.path.join(ROOT, 'android', 'app', 'src', 'main')
SDK = os.environ.get('ANDROID_HOME') or os.path.join(os.environ['LOCALAPPDATA'], 'Android', 'Sdk')
PACKAGE = 'io.github.samarthyaofficial.dinecentral'
VERSION_CODE, VERSION_NAME, MIN_SDK, TARGET_SDK = 1, '1.0', 23, 36
REPOS = ['https://dl.google.com/dl/android/maven2/', 'https://repo.maven.apache.org/maven2/']
WANTED = [('com.google.androidbrowserhelper', 'androidbrowserhelper', '2.5.0')]


def newest(path):
    found = sorted(glob.glob(path), key=lambda p: [int(n) for n in re.findall(r'\d+', os.path.basename(p))])
    if not found:
        sys.exit('Android SDK part not found: ' + path)
    return found[-1]


TOOLS = newest(os.path.join(SDK, 'build-tools', '*'))
ANDROID_JAR = os.path.join(newest(os.path.join(SDK, 'platforms', 'android-*')), 'android.jar')


def run(args, **kw):
    r = subprocess.run(args, capture_output=True, text=True, **kw)
    if r.returncode:
        sys.exit('FAILED: %s\n%s%s' % (os.path.basename(args[0]), r.stdout[-3000:], r.stderr[-3000:]))
    return r.stdout


def fetch(relative, to):
    if os.path.exists(to):
        return True
    for repo in REPOS:
        try:
            data = urllib.request.urlopen(repo + relative, timeout=60).read()
        except Exception:
            continue
        with open(to + '.part', 'wb') as f:
            f.write(data)
        os.replace(to + '.part', to)
        return True
    return False


def version_key(v):
    return [int(n) for n in re.findall(r'\d+', v)]


def pom(group, artifact, version):
    name = '%s-%s.pom' % (artifact, version)
    path = os.path.join(LIBS, name)
    if not fetch('%s/%s/%s/%s' % (group.replace('.', '/'), artifact, version, name), path):
        sys.exit('Not found: %s:%s:%s' % (group, artifact, version))
    root = ET.parse(path).getroot()
    for el in root.iter():
        el.tag = el.tag.split('}')[-1]
    return root


def resolve():
    """Walks the dependency lists; where two versions of a library are asked for, the newest wins."""
    chosen, queue = {}, list(WANTED)
    while queue:
        g, a, v = queue.pop(0)
        if (g, a) in chosen and version_key(chosen[(g, a)]) >= version_key(v):
            continue
        chosen[(g, a)] = v
        for d in pom(g, a, v).findall('./dependencies/dependency'):
            if d.findtext('scope', 'compile') not in ('compile', 'runtime') or d.findtext('optional') == 'true':
                continue
            dv = d.findtext('version', '').strip('[]() ').split(',')[0]
            if dv and '${' not in dv:
                queue.append((d.findtext('groupId'), d.findtext('artifactId'), dv))
    files = []
    for (g, a), v in sorted(chosen.items()):
        ext = 'aar' if pom(g, a, v).findtext('packaging', 'jar') == 'aar' else 'jar'
        path = os.path.join(LIBS, '%s-%s.%s' % (a, v, ext))
        if not fetch('%s/%s/%s/%s' % (g.replace('.', '/'), a, v, os.path.basename(path)), path):
            sys.exit('Could not download ' + os.path.basename(path))
        files.append(path)
    return files


def main():
    os.makedirs(LIBS, exist_ok=True)
    shutil.rmtree(WORK, ignore_errors=True)
    os.makedirs(os.path.join(WORK, 'classes'))
    libs = resolve()
    print('%d libraries, %.1f MB' % (len(libs), sum(os.path.getsize(p) for p in libs) / 1e6))

    # 1. unpack the libraries: their code, their resources, and the package each one's R class belongs to
    jars, res_dirs, packages = [], [], []
    for i, lib in enumerate(libs):
        if lib.endswith('.jar'):
            jars.append(lib)
            continue
        out = os.path.join(WORK, 'aar', str(i))
        with zipfile.ZipFile(lib) as z:
            z.extractall(out)
        jars += glob.glob(os.path.join(out, 'classes.jar')) + glob.glob(os.path.join(out, 'libs', '*.jar'))
        if os.path.isdir(os.path.join(out, 'res')) and os.listdir(os.path.join(out, 'res')):
            res_dirs.append(os.path.join(out, 'res'))
            manifest = ET.parse(os.path.join(out, 'AndroidManifest.xml')).getroot()
            packages.append(manifest.get('package'))

    # 2. compile resources and link them with our manifest
    compiled = []
    for i, d in enumerate(res_dirs + [os.path.join(SRC, 'res')]):
        flat = os.path.join(WORK, 'res%d.zip' % i)
        run([os.path.join(TOOLS, 'aapt2.exe'), 'compile', '--dir', d, '-o', flat])
        compiled.append(flat)
    manifest = open(os.path.join(SRC, 'AndroidManifest.xml'), encoding='utf-8').read()
    manifest = manifest.replace('<manifest ', '<manifest package="%s" ' % PACKAGE, 1)
    linked_manifest = os.path.join(WORK, 'AndroidManifest.xml')
    open(linked_manifest, 'w', encoding='utf-8').write(manifest)
    base = os.path.join(WORK, 'base.apk')
    link = [os.path.join(TOOLS, 'aapt2.exe'), 'link', '-o', base, '-I', ANDROID_JAR, '--manifest', linked_manifest,
            '--java', os.path.join(WORK, 'gen'), '--auto-add-overlay', '--min-sdk-version', str(MIN_SDK),
            '--target-sdk-version', str(TARGET_SDK), '--version-code', str(VERSION_CODE), '--version-name', VERSION_NAME]
    if packages:
        link += ['--extra-packages', ':'.join(packages)]
    for flat in compiled:
        link += ['-R', flat]
    run(link)

    # 3. compile the generated R classes, then turn all code into Android's format (dex)
    sources = glob.glob(os.path.join(WORK, 'gen', '**', '*.java'), recursive=True)
    run(['javac', '-nowarn', '--release', '11', '-d', os.path.join(WORK, 'classes')] + sources)
    r_jar = os.path.join(WORK, 'r.jar')
    with zipfile.ZipFile(r_jar, 'w') as z:
        for f in glob.glob(os.path.join(WORK, 'classes', '**', '*.class'), recursive=True):
            z.write(f, os.path.relpath(f, os.path.join(WORK, 'classes')).replace(os.sep, '/'))
    dex = os.path.join(WORK, 'dex')
    os.makedirs(dex)
    args = os.path.join(WORK, 'd8.args')
    open(args, 'w').write('\n'.join(['--release', '--min-api', str(MIN_SDK), '--lib', ANDROID_JAR, '--output', dex, r_jar] + jars))
    run(['java', '-Xmx512m', '-cp', os.path.join(TOOLS, 'lib', 'd8.jar'), 'com.android.tools.r8.D8', '@' + args])
    with zipfile.ZipFile(base, 'a', zipfile.ZIP_DEFLATED) as z:
        for f in sorted(glob.glob(os.path.join(dex, '*.dex'))):
            z.write(f, os.path.basename(f))

    # 4. align and sign
    aligned = os.path.join(WORK, 'aligned.apk')
    run([os.path.join(TOOLS, 'zipalign.exe'), '-f', '4', base, aligned])
    keys = dict(line.split('=', 1) for line in
                open(os.path.join(HOME, 'DineCentral-signing', 'keystore.properties'), encoding='utf-8').read().splitlines() if '=' in line)
    apk = os.path.join(HOME, 'Desktop', 'DineCentral.apk')
    signer = ['java', '-jar', os.path.join(TOOLS, 'lib', 'apksigner.jar')]
    run(signer + ['sign', '--ks', keys['storeFile'], '--ks-key-alias', keys['keyAlias'], '--ks-pass', 'env:DC_PW',
                  '--key-pass', 'env:DC_PW', '--v4-signing-enabled', 'false', '--out', apk, aligned],
        env=dict(os.environ, DC_PW=keys['storePassword']))
    print(run(signer + ['verify', '--print-certs', apk]).split('\n')[1])
    print(run([os.path.join(TOOLS, 'aapt2.exe'), 'dump', 'badging', apk]).split('\n')[0])
    print('Wrote %s (%.1f MB)' % (apk, os.path.getsize(apk) / 1e6))


if __name__ == '__main__':
    main()
