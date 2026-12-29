#!/usr/bin/env python3
"""Arma ubuntu-med.apk con la pagina de ../ubuntu-med adentro.

  CLAVE=... python3 -I compilar.py --llave ubuntu-med.p12 --salida ubuntu-med.apk

Solo necesita Python 3 y Java 11 a 21 en Linux. Las herramientas se bajan de Maven Central y se
comprueban con su SHA-256. La llave de firma no va en el repositorio."""
import argparse, hashlib, json, os, re, shutil, struct, subprocess, sys, urllib.request, zipfile
from pathlib import Path

MIN, TARGET = 26, 36                  # Android 8 en adelante
AQUI = Path(__file__).resolve().parent
PAGINA = AQUI.parent / 'ubuntu-med'
ULTIMA = json.loads((AQUI / 'version.json').read_text('utf8'))['versiones'][0]    # lo que la app anuncia; agregar arriba cada version nueva
CENTRAL = 'https://repo1.maven.org/maven2/'
HERRAMIENTAS = {
    'android.jar': ('org/robolectric/android-all/16-robolectric-13921718/android-all-16-robolectric-13921718.jar', '8b74a0a137330658d2f33f0dc715d42734f74ba8b2d7014fc2e95aa40d3f682d'),
    'apktool.jar': ('org/apktool/apktool-lib/3.0.3/apktool-lib-3.0.3.jar', '983773879fd89ede2cd938858e3efce2a90ac1123f6a5140e9d949dcf4464e3e'),   # trae aapt2 adentro
    'dx.jar': ('com/jakewharton/android/repackaged/dalvik-dx/16.0.1/dalvik-dx-16.0.1.jar', '1e4b645628e3bdb097b5331d669e177ef235a551582a8c646dbe36865e541907'),
    'apksig.jar': ('com/android/tools/build/apksig/2.3.0/apksig-2.3.0.jar', '9637078c0016244e4be0941836295365a7e2e5b164c59cb7885783c40460bfee'),
}


def sha(f):
    h = hashlib.sha256()
    with open(f, 'rb') as s:
        for b in iter(lambda: s.read(1 << 20), b''):
            h.update(b)
    return h.hexdigest()


def corre(*a, **k):
    r = subprocess.run([str(x) for x in a], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, **k)
    if r.returncode:
        sys.exit(f'Fallo {Path(str(a[0])).name}:\n{r.stdout}')
    return r.stdout


def herramientas(d):
    d.mkdir(parents=True, exist_ok=True)
    for n, (u, s) in HERRAMIENTAS.items():
        if not (d / n).exists() or sha(d / n) != s:
            urllib.request.urlretrieve(CENTRAL + u, d / n)
        if sha(d / n) != s:
            sys.exit(f'{n} no coincide con el archivo esperado')
    if not (d / 'aapt2').exists():
        with zipfile.ZipFile(d / 'apktool.jar') as z:
            (d / 'aapt2').write_bytes(z.read('prebuilt/linux/aapt2'))
        (d / 'aapt2').chmod(0o755)


def activos(t):
    """La pagina publicada, sin lo que la app no usa."""
    w = t / 'activos/web'
    shutil.copytree(PAGINA, w, ignore=shutil.ignore_patterns('README.md', 'sw.js', '*maskable*', 'icon-512.png'))
    shutil.copy(AQUI / 'puente.js', t / 'activos')
    oficial = re.search(r"const OFICIAL='([^']+)'", (w / 'index.html').read_text('utf8'))[1]
    if [f.name for f in w.glob('biblioteca-*.json')] != [oficial]:
        sys.exit(f'La biblioteca de la carpeta no es {oficial}')


def empaqueta(base, dex, salida):
    """Junta todo. Lo que va sin comprimir queda alineado a 4 bytes, como pide Android."""
    crudo = re.compile(r'(^resources\.arsc|\.png|\.woff2)$')
    with zipfile.ZipFile(base) as z, zipfile.ZipFile(salida, 'w') as o:
        cosas = sorted([(i.filename, z.read(i)) for i in z.infolist()] + [('classes.dex', dex.read_bytes())],
                       key=lambda c: (c[0] != 'AndroidManifest.xml', c[0]))
        for n, b in cosas:
            i = zipfile.ZipInfo(n, (2020, 1, 1, 0, 0, 0))
            i.external_attr = 0o644 << 16
            if crudo.search(n):
                i.compress_type = zipfile.ZIP_STORED
                resto = (o.fp.tell() + 30 + len(n.encode()) + 6) % 4
                i.extra = struct.pack('<HHH', 0xD935, 2 + (4 - resto) % 4, 4) + b'\0' * ((4 - resto) % 4)
            else:
                i.compress_type = zipfile.ZIP_DEFLATED
            o.writestr(i, b, compresslevel=9)


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--llave', type=Path, required=True)
    p.add_argument('--salida', type=Path, default=Path('ubuntu-med.apk'))
    p.add_argument('--herramientas', type=Path, default=Path.home() / '.cache/ubuntu-med-android')
    p.add_argument('--trabajo', type=Path, default=Path('/tmp/ubuntu-med-android'))
    a = p.parse_args()
    if 'CLAVE' not in os.environ:
        sys.exit('Falta la variable CLAVE')
    h, t = a.herramientas, a.trabajo
    herramientas(h)
    shutil.rmtree(t, ignore_errors=True)
    for d in ('java', 'clases'):
        (t / d).mkdir(parents=True)
    activos(t)
    corre(h / 'aapt2', 'compile', '--dir', AQUI / 'res', '-o', t / 'res.zip')
    corre(h / 'aapt2', 'link', '-o', t / 'base.apk', '-I', h / 'android.jar', '--manifest', AQUI / 'AndroidManifest.xml',
          '--java', t / 'java', '-A', t / 'activos', '--min-sdk-version', MIN, '--target-sdk-version', TARGET,
          '--version-code', ULTIMA['numero'], '--version-name', ULTIMA['version'], t / 'res.zip')
    fuentes = [*(AQUI / 'src').rglob('*.java'), *(t / 'java').rglob('*.java')]
    corre('javac', '-nowarn', '-encoding', 'UTF-8', '--release', '8', '-classpath', h / 'android.jar',
          '-d', t / 'clases', *fuentes)
    corre('java', '-cp', h / 'dx.jar', 'com.android.dx.command.Main', '--dex', f'--min-sdk-version={MIN}',
          f'--output={t / "classes.dex"}', t / 'clases')
    empaqueta(t / 'base.apk', t / 'classes.dex', t / 'sin-firmar.apk')
    abre = [f'--add-exports=java.base/sun.security.{m}=ALL-UNNAMED' for m in ('x509', 'pkcs', 'util')]
    print(corre('java', *abre, '-cp', h / 'apksig.jar', AQUI / 'Firmar.java', t / 'sin-firmar.apk', a.salida, a.llave)
          .strip().splitlines()[-1])
    print(a.salida, a.salida.stat().st_size, 'bytes')


main()
