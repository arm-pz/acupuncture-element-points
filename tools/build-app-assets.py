#!/usr/bin/env python3
"""Pack the site into the Android app so it works offline: android/app/src/main/assets/.
    python3 tools/build-site.py && python3 tools/build-app-assets.py

Writes site/site.json (routes and redirects), site/pages/*.html, site/favicon.svg, and the Google
Fonts the pages link to: fonts/index.json maps each stylesheet URL in the pages to a local copy whose
font files are served from https://shuatlas.com/_fonts/. Only the latin subsets are kept, and Noto
Sans SC is cut down to the Chinese characters the pages actually use.
"""
import hashlib, html, json, pathlib, re, shutil, urllib.parse, urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / '.build' / 'site.json'
OUT = ROOT / 'android' / 'app' / 'src' / 'main' / 'assets'
UA = 'Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36'
KEEP_SUBSETS = {'latin', 'latin-ext'}

site = json.loads(SRC.read_text(encoding='utf-8'))
shutil.rmtree(OUT, ignore_errors=True)
(OUT / 'site' / 'pages').mkdir(parents=True)
(OUT / 'fonts').mkdir()
for name, text in site['pages'].items():
    (OUT / 'site' / 'pages' / name).write_text(text, encoding='utf-8')
(OUT / 'site' / 'favicon.svg').write_text(site['favicon'], encoding='utf-8')
(OUT / 'site' / 'site.json').write_text(json.dumps({'routes': site['routes'], 'redirects': site['redirects']}), encoding='utf-8')


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': UA}), timeout=60) as r:
        return r.read()


all_text = ''.join(site['pages'].values())
cjk = ''.join(sorted({c for c in all_text if ord(c) >= 0x2E80}))
css_urls = sorted({html.unescape(u) for u in re.findall(r'href="(https://fonts\.googleapis\.com/css2\?[^"]+)"', all_text)})

index, files = {}, {}
for url in css_urls:
    blocks = []
    # Each @font-face is preceded by a /* subset */ comment; numbered CJK slices ([0], [1], ...) are dropped.
    for subset, block in re.findall(r'/\* ([^*]+) \*/\s*(@font-face \{[^}]+\})', get(url).decode()):
        if subset.strip() in KEEP_SUBSETS:
            blocks.append(block)
    q = urllib.parse.parse_qs(urllib.parse.urlsplit(url).query)
    for fam in q.get('family', []):
        if fam.startswith('Noto Sans SC') and cjk:
            sc = 'https://fonts.googleapis.com/css2?' + urllib.parse.urlencode({'family': fam, 'text': cjk, 'display': 'swap'})
            blocks += re.findall(r'@font-face \{[^}]+\}', get(sc).decode())
    css = '\n'.join(blocks)
    for font_url in sorted(set(re.findall(r'url\((https://fonts\.gstatic\.com/[^)]+)\)', css))):
        if font_url not in files:
            ext = pathlib.PurePath(urllib.parse.urlsplit(font_url).path).suffix or '.woff2'
            name = hashlib.sha1(font_url.encode()).hexdigest()[:16] + ext
            (OUT / 'fonts' / name).write_bytes(get(font_url))
            files[font_url] = name
        css = css.replace(font_url, 'https://shuatlas.com/_fonts/' + files[font_url])
    name = hashlib.sha1(url.encode()).hexdigest()[:16] + '.css'
    (OUT / 'fonts' / name).write_text(css, encoding='utf-8')
    index[url] = name
(OUT / 'fonts' / 'index.json').write_text(json.dumps(index, indent=1), encoding='utf-8')

size = sum(f.stat().st_size for f in OUT.rglob('*') if f.is_file())
print(f'{OUT.relative_to(ROOT)}: {len(site["pages"])} pages, {len(index)} font stylesheets, '
      f'{len(files)} font files, {len(cjk)} CJK characters, {size // 1024} KiB')
