#!/usr/bin/env python3
"""Copy tools/shell-snippet.html (the app header, the scene backdrop and the view router) into the five app pages.

Elements, Channels, Points, Learn and Practice are views of one app: whichever of them loads first keeps running and swaps
the others in without a page load. Pages stay self-contained, so the shell is copied into each. The copy differs
only in which page it names as its own (data-view, data-page and aria-current).
    python3 tools/sync-shell.py           # rewrite the shell blocks
    python3 tools/sync-shell.py --check   # report pages that are out of date, change nothing
"""
import pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SNIP = (ROOT / 'tools' / 'shell-snippet.html').read_text(encoding='utf-8').strip()
PAGES = {'index': 'index.html', 'channels': 'channels.html', 'points': 'points.html', 'learn': 'learn.html', 'practice': 'study.html'}
# Practice has no tab of its own: it is part of Learn, so Learn's tab is the current one there.
TAB = {'practice': 'learn.html'}
BLOCK = re.compile(r'<!-- shell:start.*?<!-- shell:end -->', re.S)
HEAD_TAGS = {r'<!doctype[\s>]': (1, 1), r'<head[\s>]': (0, 1), r'<title[\s>]': (1, 1),
             r'<meta[^>]*name="theme-color"': (1, 1), r'<meta[^>]*name="description"': (0, 1)}
check = '--check' in sys.argv
stale = []
for key, name in PAGES.items():
    # The router takes each view's title and theme-color from its page, so a page needs exactly one head.
    # A stacked head (a script prepending a new one) would otherwise go unnoticed: browsers read it as CSS text.
    lower = (ROOT / name).read_text(encoding='utf-8').lower()
    for tag, (lo, hi) in HEAD_TAGS.items():
        n = len(re.findall(tag, lower))
        if not lo <= n <= hi:
            sys.exit(f'{name}: {n} × {tag.split("[")[0]}, expected {lo if lo == hi else f"at most {hi}"}; the page has a duplicated head')
    block = (SNIP.replace('data-view="index"', f'data-view="{key}"')
                 .replace('data-page="index"', f'data-page="{key}"')
                 .replace(f'<a class="l" href="{TAB.get(key, name)}">', f'<a class="l" href="{TAB.get(key, name)}" aria-current="page">'))
    p = ROOT / name
    s = p.read_text(encoding='utf-8')
    if not BLOCK.search(s):
        sys.exit(f'{name}: no shell block; add "<!-- shell:start --><!-- shell:end -->" where the header belongs')
    new = BLOCK.sub(lambda m: block, s, count=1)
    if new != s:
        stale.append(name)
        if not check:
            p.write_text(new, encoding='utf-8')
if check:
    if stale:
        sys.exit('out of date: ' + ', '.join(stale) + ' (run python3 tools/sync-shell.py)')
    print('shell blocks are up to date')
else:
    print(f'{len(stale)} page(s) updated')
