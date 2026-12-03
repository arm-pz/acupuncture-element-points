const http = require('http');
const fs = require('fs');
const path = require('path');

// Channel charts: /lr, /gb … open the official meridian chart (/lr4 … aliases and *-v4-* file aliases are kept for legacy links); /lu opens the Lung chart.
const pages = {
  "/": "index.html",
  "/lr": "lr-meridian-chart.html", "/lr4": "lr-meridian-chart.html", "/lr-v4-meridian-chart.html": "lr-meridian-chart.html",
  "/gb": "gb-meridian-chart.html", "/gb4": "gb-meridian-chart.html", "/gb-v4-meridian-chart.html": "gb-meridian-chart.html",
  "/ht": "ht-meridian-chart.html", "/ht4": "ht-meridian-chart.html", "/ht-v4-meridian-chart.html": "ht-meridian-chart.html",
  "/si": "si-meridian-chart.html", "/si4": "si-meridian-chart.html", "/si-v4-meridian-chart.html": "si-meridian-chart.html",
  "/pc": "pc-meridian-chart.html", "/pc4": "pc-meridian-chart.html", "/pc-v4-meridian-chart.html": "pc-meridian-chart.html",
  "/tb": "tb-meridian-chart.html", "/tb4": "tb-meridian-chart.html", "/tb-v4-meridian-chart.html": "tb-meridian-chart.html",
  "/sp": "sp-meridian-chart.html", "/sp4": "sp-meridian-chart.html", "/sp-v4-meridian-chart.html": "sp-meridian-chart.html",
  "/st": "st-meridian-chart.html", "/st4": "st-meridian-chart.html", "/st-v4-meridian-chart.html": "st-meridian-chart.html",
  "/lu": "lung-meridian-chart.html", "/lu-meridian-chart.html": "lung-meridian-chart.html",
  "/li": "li-meridian-chart.html", "/li4": "li-meridian-chart.html", "/li-v4-meridian-chart.html": "li-meridian-chart.html",
  "/ki": "ki-meridian-chart.html", "/ki4": "ki-meridian-chart.html", "/ki-v4-meridian-chart.html": "ki-meridian-chart.html",
  "/bl": "bl-meridian-chart.html", "/bl4": "bl-meridian-chart.html", "/bl-v4-meridian-chart.html": "bl-meridian-chart.html",
  "/cv": "cv-meridian-chart.html", "/rn": "cv-meridian-chart.html", "/cv-meridian-chart.html": "cv-meridian-chart.html",
  "/3d": "3d.html", "/3d-leg": "3d-leg.html", "/3d-channels": "3d-channels.html"
};

// The app links between its pages by filename, so serve every routed file, and the
// app's own pages, under their file names as well as their short routes.
// tools/build-site.py reads both blocks, so keep the "path": "target" form on one line each.
Object.assign(pages, {
  "/channels": "channels.html",
  "/points": "points.html",
  "/learn": "learn.html",
  "/learn/practice": "study.html",
  "/basics": "basics.html"
});

// Old addresses that now live elsewhere (301).
const redirects = {
  "/study": "/learn/practice",
  "/study.html": "/learn/practice"
};

const files = new Set(Object.values(pages));

http.createServer((req, res) => {
  const [url, query] = req.url.split('?');
  const leaf = url.slice(url.lastIndexOf('/'));
  const to = redirects[url] ||
    // pages link by file name, so a link from /learn/practice to "points.html" arrives as /learn/points.html
    (url.lastIndexOf('/') > 0 && leaf.endsWith('.html') && files.has(leaf.slice(1)) ? leaf : null);
  if (to) {
    res.writeHead(301, { Location: to + (query ? '?' + query : '') });
    res.end();
    return;
  }
  const name = pages[url] || (files.has(url.slice(1)) ? url.slice(1) : null);
  if (!name) {
    res.writeHead(404);
    res.end('not found: start at /');
    return;
  }
  fs.readFile(path.join(__dirname, name), (e, d) => {
    if (e) {
      res.writeHead(404);
      res.end('not found');
    } else {
      res.writeHead(200, {
        'Content-Type': 'text/html; charset=utf-8',
        'Cache-Control': 'no-store'
      });
      res.end(d);
    }
  });
}).listen(4174, '127.0.0.1', () => console.log('serving on http://127.0.0.1:4174'));
