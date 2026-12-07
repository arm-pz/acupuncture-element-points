# Shu Atlas

Interactive atlas of the five Shu points across the twelve primary channels of acupuncture. Each channel page is a self-contained HTML reference: an authentic anatomy chart with clickable dots on the five Shu points, and a panel showing the point's Shu category, Five Shu element, pinyin/English name, and textbook location.

**Status: private working repository.** Only the Lung page has cleared imagery for public release (see [Licensing](#licensing)). Do not publish or deploy this repository until the remaining image licences are settled.

## Pages

| Route | File | Channel |
|---|---|---|
| `/` | `index.html` | App home — the Five Elements ring, linking into each element's channels |
| `/channels` | `channels.html` | Twelve-channel launcher, filterable by element |
| `/points` | `points.html` | Searchable index of all sixty Shu points |
| `/learn` | `learn.html` | Ten-module course and reference: the five names (with the Lung hand figure and Nan Jing indications), the element cycle, an element per module, cun, landmarks and a closing read |
| `/basics` | `basics.html` | Redirect into `/learn` (old section anchors map to the matching module) |
| `/learn/practice` | `study.html` | Practice: recall quiz on Shu category, element and finding the point. `/study` redirects here. |
| `/3d` | `3d.html` | 3D right arm: the five Shu points of the six hand channels, turnable and clickable |
| `/3d-leg` | `3d-leg.html` | 3D right leg: the five Shu points of the six foot channels |
| `/3d-channels` | `3d-channels.html` | 3D figure tracing each channel's full course (`#LU`, `#ST` … picks the channel) |
| `/lu` | `lung-meridian-chart.html` | Lung (LU) — arm, palm view |
| `/li` | `li-meridian-chart.html` | Large Intestine (LI) — arm, side view with the thumb forward |
| `/st` | `st-meridian-chart.html` | Stomach (ST) — leg, front view |
| `/sp` | `sp-meridian-chart.html` | Spleen (SP) — leg, inner side |
| `/ht` | `ht-meridian-chart.html` | Heart (HT) — arm, palm view |
| `/si` | `si-meridian-chart.html` | Small Intestine (SI) — arm, back view |
| `/bl` | `bl-meridian-chart.html` | Bladder (BL) — leg, outer side |
| `/ki` | `ki-meridian-chart.html` | Kidney (KI) — leg, inner side |
| `/pc` | `pc-meridian-chart.html` | Pericardium (PC) — arm, palm view |
| `/tb` | `tb-meridian-chart.html` | Triple Burner (TB) — arm, back view |
| `/gb` | `gb-meridian-chart.html` | Gallbladder (GB) — leg, outer side |
| `/lr` | `lr-meridian-chart.html` | Liver (LR) — leg, front view |

## Footer and favicon

Every scrolling page ends in the Caffeinity wordmark only. Edit `tools/footer-snippet.html` and run `python3 tools/sync-footer.py`. The yin-yang tab icon lives in `favicon.svg`; run `python3 tools/sync-favicon.py` to inline it into every page.

## Deploy

Production is the Cloudflare Worker `shu-atlas`, which serves <https://shuatlas.com>. The build is `python3 tools/build-site.py` (pages, short routes, redirects, 404, favicon, `robots.txt` and `sitemap.xml` embedded in `.build/worker.js`; `wrangler.jsonc` points at it), the checks are `node --test tests/*.test.mjs`, and the deploy is `npx wrangler deploy`.

**Domains.** `wrangler.jsonc` attaches three custom domains to the Worker. The build adds a `<link rel="canonical">` to every page, pointing at its short route on `shuatlas.com`.

| Host | Behaviour |
|---|---|
| `shuatlas.com` | Serves the site |
| `www.shuatlas.com` | 301 to the same path on `shuatlas.com` |
| `acu.caffeinity.com` | The old address. Serves the site while `LEGACY_REDIRECT` in `wrangler.jsonc` is `"off"`; 301 to the same path on `shuatlas.com` once it is `"on"` |

Moving from the old address:
1. Before the first deploy with these domains, delete any DNS records for `shuatlas.com` and `www` in that zone (registrar parking records, for example). Wrangler can't attach a custom domain over an existing record.
2. Deploy, then run `python3 tests/test_playwright_e2e.py https://shuatlas.com`.
3. Set `LEGACY_REDIRECT` to `"on"` and deploy again. Every `acu.caffeinity.com` link, including `#GB34`-style point links, then lands on the same page at `shuatlas.com`.
4. In Google Search Console, verify both domains and file a Change of address from `caffeinity.com`. Keep the redirect, and keep `caffeinity.com` renewed, for at least a year.

**Auto-deploy on merge** uses Cloudflare's Git integration, so no credentials live in GitHub: in the Cloudflare dashboard open Workers & Pages → `shu-atlas` → Settings → Builds → Connect, choose `arm-pz/acupuncture-element-points`, production branch `main`, build command `python3 tools/build-site.py && node --test tests/*.test.mjs`, deploy command `npx wrangler deploy`. Every merge to `main` then deploys.

**Manual deploy** from a trusted machine: `tools/deploy.sh`, with `CLOUDFLARE_API_TOKEN` (Workers Scripts → Edit) and `CLOUDFLARE_ACCOUNT_ID` in `~/.config/shu-atlas/cf.env`, never in the repo.

## Android app

`android/` is an offline Android app (`com.shuatlas.app`, "Shu Atlas by Caffeinity"). Every page, the short routes and the fonts are packed into the app, and a WebView shows them as if they came from `https://shuatlas.com` (`MainActivity.java` mirrors the Worker's routing). The app needs no connection, even on first launch, and keeps the site's links, Back button and saved progress. Outside links (references) open in the phone's browser.

**Packing the site.** `python3 tools/build-site.py` also writes `.build/site.json`; `python3 tools/build-app-assets.py` turns it into `android/app/src/main/assets/` (generated, not committed). It downloads the Google Fonts the pages link to, keeping the latin subsets and only the Chinese characters the pages use. The app build stops with that command if the assets are missing.

**Release on every merge.** `.github/workflows/android-release.yml` runs on each push to `main` (and by hand from the Actions tab). It packs the site, runs the Worker tests, builds a signed `shu-atlas.apk` (install directly) and `shu-atlas.aab` (Google Play), and publishes them as a GitHub Release "Shu Atlas by Caffeinity" tagged `android-v1.0.<run>`. The run number is the `versionCode`, so each release installs over the last and keeps the user's progress. The content is fixed at build time: a phone gets new content by installing a newer release (Google Play does this automatically). The newest APK is always at <https://github.com/arm-pz/acupuncture-element-points/releases/latest/download/shu-atlas.apk>.

**Signing.** The workflow reads four repository secrets: `ANDROID_KEYSTORE_BASE64` (the `.jks` file, base64), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`. Keep the keystore backed up outside GitHub: installed copies only accept updates signed with the same key.

**Opening shuatlas.com links in the app.** The Worker serves `android/assetlinks.json` at `/.well-known/assetlinks.json`, listing the signing certificate's SHA-256, so Android can send shuatlas.com links to the app. If you publish on Google Play with Play App Signing, add Play's app-signing certificate SHA-256 (Play Console → Test and release → App integrity) there and deploy the site.

**Build locally** (Android SDK required): `python3 tools/build-site.py && python3 tools/build-app-assets.py && cd android && ./gradlew assembleRelease`. Without the signing variables the release APK comes out unsigned.

## App shell

Elements, Channels, Points, Learn and Practice are five views of one app. Whichever of them loads first keeps running: a click on another view's tab (or on "Explore the … channels") fetches that page once, mounts it in place and keeps it alive, so there is no page load, the header never moves, and each view keeps its filters, search and scroll on a round trip. The address and the Back button follow along, and `/`, `/channels` and `/points` each still open directly. Practice sits one folder down at `/learn/practice` and has no tab of its own (Learn's tab stays lit there); the shell reads every link from the site root, so it can swap in from, and out to, any view. The chart pages stay ordinary standalone pages.

Learn shows one module at a time. The course map, the "Next" links and the start button page between modules in place: the old module steps aside, the new one slides in from the side it lies on, and the page settles on its heading. Each module has its own address (`/learn#m4`), so Back and Forward step through the modules visited and a link or a reload lands on the right one. Find-in-page still searches every module (they are hidden with `hidden=until-found`), and without JavaScript the course reads as one long page.

The shell is `tools/shell-snippet.html`: the fixed header, the view router, and the scene painters. The element on stage at the ring (or picked in a filter) stays behind Channels, Points, Learn and Practice as a full-height backdrop, blurred and dimmed, and leaving the ring zooms through it into that scene. On phones (700px and under) the four tabs (Elements, Channels, Points, Learn) sit in a dock at the bottom of the screen; Practice (`/learn/practice`) is part of Learn, so it has no tab of its own.

The ring itself (`index.html`) adds three things on top of the painted scenes: moving weather for each element (fireflies, embers, dust, glints, rain) on a canvas, the two relations of the element on stage written beside their arrows (“feeds Fire”, “parts Earth”), and a little depth, the scene and the ring drifting at different rates with the pointer or the tilt of a phone (the title and its button stay still). All three switch off under reduced motion. After editing the snippet, run `python3 tools/sync-shell.py` to copy it into `index.html`, `channels.html` and `points.html` (`--check` reports stale copies). Opened from disk, or without JavaScript, the tabs are plain links and every page still works on its own.

## 3D views

`/3d`, `/3d-leg` and `/3d-channels` are three study models switched by the Arm / Leg / Channels pill under the title. They use the app's look (midnight ground, Jost and Plex Mono, phase tints for the UI dots, deep phase inks for the 3D point markers, the app nav and the phone dock) and are one fixed screen: the model on a stage, the picked point and point lists in a rail beside it (below it on phones). They load three.js from a CDN (`three@0.159.0` from jsDelivr for the arm, r128 from cdnjs for the leg and the figure), so unlike the other pages they need a network connection to draw the model; the point lists still work without WebGL. The arm is built from a signed distance field, the leg is sculpted the same way, and the full figure is the MakeHuman base mesh (CC0) embedded in the page. Point positions are schematic; the Shu category and element of all sixty points match `data/points.json`.

## Shared styling

The twelve chart pages share one stylesheet, `tools/chart.css`, and one script, `tools/chart-app.js`. After editing the stylesheet run `python3 tools/sync-chart-style.py`; after editing the script, the scene painters, or a channel's facts in `data/points.json`, run `python3 tools/sync-chart-app.py` (`--check` reports stale pages). The Conception Vessel page keeps its own template and is left alone by both.

Every chart page is laid out the same way. The plate is on screen on arrival. Above it, one line draws the whole channel to scale, origin to terminus, with the five Shu points where they fall. The point's details (name, element, location, cun) sit beside the plate with its location diagram; the route stages, origin and terminus cards and relations are folded under “Route and relations”. On a phone the page is one fixed screen: the plate is a card that turns over to the chosen point's location diagram (tap a dot, or use the Channel map / Point location switch), and the details are a sheet that pulls up from the bottom. The channel's element scene sits behind the page, painted by the same code as the ring.

## Run

```
node shu-serve.js
```

Then open <http://127.0.0.1:4174>. The server maps the routes above to files and also serves each page under its file name, which is how the app pages link to one another. Pages are self-contained (styles and images embedded; the app pages load their fonts from Google Fonts), so they also open directly from disk.

Checks: `python3 tools/build-site.py && node --test tests/*.test.mjs` tests the Worker (hosts, redirects, routes, canonical tags, sitemap) without a network. `python3 tests/test_playwright_e2e.py <url>` runs the browser suite against a running site.

The twelve chart pages are the official meridian charts (they remain in git history). The `/lr4`-style routes still work as aliases. A point code after `#` opens the chart with that point selected, e.g. `gb-meridian-chart.html#GB34`.

## Data

- **Single source:** all sixty points (code, pinyin, hanzi, English name, category, element, location, Lung cun notes) and the twelve channels live in `data/points.json`. Pages stay self-contained, so the data is copied into them: after editing the JSON, run
  ```
  python3 tools/sync-points.py
  ```
  It rewrites the marked `/* points:start … */` blocks in the app chart pages (V4 + Lung), Practice (`study.html`), Points and the home page, and the `data-pt` / `data-f` tagged names, elements and locations in Learn. It refuses to write if a channel breaks the station or element sequence, or doesn't have exactly one horary point. `python3 tools/sync-points.py --check` reports any page that is out of date without changing it.
- Five Shu assignments verified against classical 五輸穴 tables and WHO-standard point lists.
- Yin channels follow Wood → Fire → Earth → Metal → Water; Yang channels follow Metal → Water → Wood → Fire → Earth. Luo-Connecting and Xi-Cleft points are always skipped.
- Named traps confirmed: TE Sea = TE10, LR River = LR4 and Sea = LR8, GB set = GB44/43/41/38/34.
- Every chart's details panel has a **Cun** row (`cun` in `data/points.json`): the cun distance from a named landmark, or, for points found by a joint, bone or crease, that landmark. The distances (GB38, HT4, PC5, TB6, TB10, KI7, ST36, the 0.1-cun Wells and KI1's proportion) were checked against meandqi, acufinder and americandragon. `/learn` explains the five Shu categories, element mapping and cun measurement.
- **Glossary tooltips:** anatomical and Shu terms (cun, proximal, malleolus, Jing-Well, horary point…) get a dotted underline and a hover/tap definition in chart-panel locations, Learn and Practice. The terms live in one place, `tools/glossary-snippet.html`; after editing it, run `python3 tools/sync-glossary.py` to copy it into every page (pages stay self-contained).
- No per-point outbound links, by design.

## Licensing

- **Lung (LU):** based on [“Points of lung channel” by Dimitrius, Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Points_of_lung_channel.svg), CC BY-SA 3.0. Relabelled P → LU and non-Shu points removed. That derivative imagery remains CC BY-SA 3.0.
- **Arm plates (`/ht4`, `/pc4`, `/si4`, `/tb4`):** reuse the same Dimitrius arm drawing (mirrored for the back view, palm creases removed there), CC BY-SA 3.0. Channel lines and Shu points are drawn for this project.
- **Leg plates (`/st4`, `/sp4`, `/lr4`, `/gb4`, `/bl4`, `/ki4`):** line art traced from the user-supplied leg charts (Kidney chart for the inner side, Gallbladder chart for the outer side, Stomach charts for the front bones and foot; provenance to be confirmed). The front-view shin outline is traced from “Homo sapiens” by Ivy Livingstone, BIODIDAC (https://omeka.uottawa.ca/biodidac/items/show/5101), CC BY-NC 4.0 — non-commercial use only. Channel lines and Shu points are drawn for this project.
- **LI arm plate (`/li4`):** side-view line art made from a user-supplied LI illustration, provenance to be confirmed.
- **3D views:** the arm outline is traced from the same Dimitrius drawing (CC BY-SA 3.0); the full figure is the MakeHuman base mesh (CC0); three.js is MIT.
- **`commons/`:** standalone SVG files of the arm plates built on the CC BY-SA lung drawing (LU, HT, PC, SI, TB), with sources and licences in `commons/README.md`.
- **All other channel charts:** user-supplied, provenance to be confirmed. Not licensed for redistribution.
- **Per-point location diagrams:** nalaayan.com, provisional source; licensing review pending.
- Point categories were cross-checked against nalaayan.com per-point badges (provisional source).
- No blanket licence is granted for this repository. Code and design © 2026 Abdul Rahman P Z; third-party imagery remains the property of its respective sources.

## Related

- [`arm-pz/shu-points`](https://github.com/arm-pz/shu-points) — the public, LU-only predecessor.
