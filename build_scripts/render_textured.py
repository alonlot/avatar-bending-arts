"""Headless textured render of structure templates -- no GUI, no preview tool.

Starts the rendering skill's serve.py, drives viewer.html in headless system Chrome through
Playwright, waits for window.__ready, fails on any window.__missing texture, saves the canvas
as PNG, then stops the server.

The .nbt files must already be exported into the viewer build dir:

    python .claude/skills/rendering-minecraft-structures/textured/export_assets.py <nbts...> \
      --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
      --mod src/main/resources/assets/avatarbending

Usage (from the repo root):

    python build_scripts/render_textured.py smoke_test.nbt [more.nbt ...] --out renders/ \
      --yaw 0.7 --pitch 0.55 --cut z [--hide water] [--dist 40] [--maxy N] [--w 1200 --h 900]

yaw/pitch are RADIANS (the skill's defaults are 0.7 and 0.55). Sealed builds need --cut z,
flooded ones --hide water. Output: <out>/<name>[_<suffix>].png, one per structure.
"""

import argparse
import base64
import os
import socket
import subprocess
import sys
import time
import urllib.parse
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXTURED = os.path.join(ROOT, '.claude', 'skills', 'rendering-minecraft-structures', 'textured')
CHROME_CANDIDATES = [
    os.environ.get('CHROME_PATH', ''),
    r'C:\Program Files\Google\Chrome\Application\chrome.exe',
    '/opt/pw-browsers/chromium',  # cloud containers: Playwright's pre-installed Chromium
]
CHROME = next((c for c in CHROME_CANDIDATES if c and os.path.isfile(c)), '')
# Headless Chrome on a GPU-less / sandboxed session: SwiftShader gives a working WebGL context.
CHROME_ARGS = ['--no-sandbox', '--disable-dev-shm-usage', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist']


def _free_port(preferred):
    with socket.socket() as s:
        try:
            s.bind(('127.0.0.1', preferred))
            return preferred
        except OSError:
            s.bind(('127.0.0.1', 0))
            return s.getsockname()[1]


def _wait_for_server(port, proc, timeout=15):
    deadline = time.time() + timeout
    while time.time() < deadline:
        if proc.poll() is not None:
            raise RuntimeError('serve.py exited early with code %s' % proc.returncode)
        try:
            urllib.request.urlopen('http://127.0.0.1:%d/assets.json' % port, timeout=1)
            return
        except Exception:
            time.sleep(0.2)
    raise RuntimeError('serve.py did not come up on port %d' % port)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('nbt', nargs='+', help='structure file name(s) as exported into the build dir')
    ap.add_argument('--out', required=True, help='directory for the PNGs')
    ap.add_argument('--yaw', type=float, default=0.7, help='radians')
    ap.add_argument('--pitch', type=float, default=0.55, help='radians')
    ap.add_argument('--cut', choices=['x', 'z'], help='drop the near half to see inside')
    ap.add_argument('--hide', help='comma-separated block names to hide, e.g. water')
    ap.add_argument('--dist', type=float, help='camera distance override')
    ap.add_argument('--maxy', type=int, help='hide everything above this y')
    ap.add_argument('--centre', help='x,y,z camera target in structure-local coords (tiled renders)')
    ap.add_argument('--w', type=int, help='canvas width')
    ap.add_argument('--h', type=int, help='canvas height')
    ap.add_argument('--suffix', default='', help='appended to each output file name')
    ap.add_argument('--build', default=os.path.join(TEXTURED, 'build'), help='viewer build dir')
    ap.add_argument('--port', type=int, default=8731)
    ap.add_argument('--timeout', type=float, default=180, help='seconds to wait per structure')
    args = ap.parse_args()

    from playwright.sync_api import sync_playwright

    if not os.path.isfile(os.path.join(args.build, 'assets.json')):
        sys.exit('no assets.json in %s -- run export_assets.py first' % args.build)
    os.makedirs(args.out, exist_ok=True)

    port = _free_port(args.port)
    server = subprocess.Popen([sys.executable, os.path.join(TEXTURED, 'serve.py'), args.build, str(port)],
                              stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    failures = 0
    try:
        _wait_for_server(port, server)
        with sync_playwright() as pw:
            launch = dict(headless=True, args=CHROME_ARGS)
            # AVATAR_CHROME (or the Linux cloud container's /opt/pw-browsers/chromium) wins;
            # then the Windows system Chrome; then Playwright's 'chrome' channel.
            linux = '/opt/pw-browsers/chromium'
            override = os.environ.get('AVATAR_CHROME') or (linux if os.path.isfile(linux) else None)
            if override:
                launch['executable_path'] = override
            elif os.path.isfile(CHROME):
                launch['executable_path'] = CHROME
            else:
                launch['channel'] = 'chrome'
            browser = pw.chromium.launch(**launch)
            try:
                for name in args.nbt:
                    params = {'nbt': name, 'yaw': args.yaw, 'pitch': args.pitch}
                    for key in ('cut', 'hide', 'dist', 'maxy', 'w', 'h', 'centre'):
                        if getattr(args, key) is not None:
                            params[key] = getattr(args, key)
                    url = 'http://127.0.0.1:%d/?%s' % (port, urllib.parse.urlencode(params))
                    page = browser.new_page()
                    errors = []
                    page.on('pageerror', lambda e: errors.append(str(e)))
                    page.goto(url)
                    page.wait_for_function('window.__ready === "ok" || window.__ready === "error"',
                                           timeout=args.timeout * 1000)
                    ready = page.evaluate('window.__ready')
                    # __missing is {definitions, models, textures} of Sets; Sets serialize as {}.
                    missing = page.evaluate(
                        'Object.fromEntries(Object.entries(window.__missing || {})'
                        '.map(([k, v]) => [k, [...v]]).filter(([k, v]) => v.length))')
                    if ready != 'ok':
                        print('FAIL %s: __ready=%s %s' % (name, ready, errors))
                        failures += 1
                        page.close()
                        continue
                    data = page.evaluate("document.getElementById('c').toDataURL('image/png')")
                    base = os.path.splitext(os.path.basename(name))[0] + args.suffix + '.png'
                    out = os.path.join(args.out, base)
                    with open(out, 'wb') as fh:
                        fh.write(base64.b64decode(data.split(',', 1)[1]))
                    status = 'ok' if not missing else 'MISSING TEXTURES %s' % missing
                    if missing:
                        failures += 1
                    print('%s -> %s  (%s)  %s' % (name, out, status, url))
                    page.close()
            finally:
                browser.close()
    finally:
        server.terminate()
        try:
            server.wait(timeout=5)
        except subprocess.TimeoutExpired:
            server.kill()
    sys.exit(1 if failures else 0)


if __name__ == '__main__':
    main()
