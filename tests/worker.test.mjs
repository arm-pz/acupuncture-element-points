// Unit tests for the generated Worker: hosts, redirects, routes, canonical tags, sitemap.
//   python3 tools/build-site.py && node --test tests/
import { test } from "node:test";
import assert from "node:assert/strict";
import worker from "../.build/worker.js";

const get = (url, env = { LEGACY_REDIRECT: "off" }, method = "GET") => worker.fetch(new Request(url, { method }), env);
const ON = { LEGACY_REDIRECT: "on" };

test("shuatlas.com serves the home page with its canonical", async () => {
  const r = await get("https://shuatlas.com/");
  assert.equal(r.status, 200);
  assert.match(await r.text(), /<link rel="canonical" href="https:\/\/shuatlas\.com\/">/);
});

test("www redirects to the apex, keeping path and query", async () => {
  const r = await get("https://www.shuatlas.com/gb?x=1");
  assert.equal(r.status, 301);
  assert.equal(r.headers.get("location"), "https://shuatlas.com/gb?x=1");
});

test("acu.caffeinity.com keeps serving while LEGACY_REDIRECT is off", async () => {
  const r = await get("https://acu.caffeinity.com/lu");
  assert.equal(r.status, 200);
  assert.match(await r.text(), /href="https:\/\/shuatlas\.com\/lu"/);
});

test("acu.caffeinity.com redirects every path once LEGACY_REDIRECT is on", async () => {
  for (const p of ["/", "/lu", "/gb-meridian-chart.html", "/study", "/nope", "/points?el=fire"]) {
    const r = await get("https://acu.caffeinity.com" + p, ON);
    assert.equal(r.status, 301, p);
    assert.equal(r.headers.get("location"), "https://shuatlas.com" + p, p);
  }
  const post = await get("https://acu.caffeinity.com/lu", ON, "POST");
  assert.equal(post.status, 301);
});

test("Study lives at /learn/practice; /study redirects there", async () => {
  const r = await get("https://shuatlas.com/learn/practice");
  assert.equal(r.status, 200);
  const html = await r.text();
  assert.match(html, /<h1>Practice<\/h1>/);
  assert.match(html, /<link rel="canonical" href="https:\/\/shuatlas\.com\/learn\/practice">/);
  for (const p of ["/study", "/study/", "/study.html"]) {
    const s = await get("https://shuatlas.com" + p);
    assert.equal(s.status, 301, p);
    assert.equal(s.headers.get("location"), "https://shuatlas.com/learn/practice", p);
  }
});

test("file-name links from a nested page land on the top-level page", async () => {
  const r = await get("https://shuatlas.com/learn/points.html");
  assert.equal(r.status, 301);
  assert.equal(r.headers.get("location"), "https://shuatlas.com/points.html");
  assert.equal((await get("https://shuatlas.com/learn/nope.html")).status, 404);
});

test("chart pages use their short route as canonical", async () => {
  const html = await (await get("https://shuatlas.com/lr4")).text();
  assert.match(html, /<link rel="canonical" href="https:\/\/shuatlas\.com\/lr">/);
  assert.equal((html.match(/rel="canonical"/g) || []).length, 1);
});

test("robots.txt points at the sitemap, which lists canonical URLs only", async () => {
  assert.match(await (await get("https://shuatlas.com/robots.txt")).text(), /Sitemap: https:\/\/shuatlas\.com\/sitemap\.xml/);
  const xml = await (await get("https://shuatlas.com/sitemap.xml")).text();
  for (const p of ["/", "/channels", "/points", "/learn", "/learn/practice", "/lu", "/lr"]) assert.ok(xml.includes(`<loc>https://shuatlas.com${p}</loc>`), p);
  for (const p of ["/study", "/basics", "/lr4", "/cv", ".html"]) assert.ok(!xml.includes(p + "</loc>"), p);
});

test("unknown paths are 404 and the nav no longer has a Study tab", async () => {
  assert.equal((await get("https://shuatlas.com/missing")).status, 404);
  const html = await (await get("https://shuatlas.com/channels")).text();
  assert.ok(!html.includes('href="study.html">Study</a>'));
});

test("assetlinks.json vouches for the Android app", async () => {
  const r = await get("https://shuatlas.com/.well-known/assetlinks.json");
  assert.equal(r.status, 200);
  assert.equal(r.headers.get("content-type"), "application/json");
  const [stmt] = await r.json();
  assert.deepEqual(stmt.relation, ["delegate_permission/common.handle_all_urls"]);
  assert.equal(stmt.target.package_name, "com.shuatlas.app");
  assert.match(stmt.target.sha256_cert_fingerprints[0], /^([0-9A-F]{2}:){31}[0-9A-F]{2}$/);
});
