import assert from "node:assert/strict";
import { test } from "node:test";
import { latestDownloads, pickDownloads, releaseNotes, type Asset, type Release } from "./release.ts";

const asset = (name: string): Asset => ({ name, size: 1, browser_download_url: `https://example.org/${name}` });
const release = (tag: string, names: string[], draft = false): Release => ({
  tag_name: tag,
  html_url: `https://example.org/${tag}`,
  body: `- Notes of ${tag}`,
  published_at: "2026-11-18T18:06:41Z",
  draft,
  prerelease: true,
  assets: names.map(asset),
});

test("picks the newest published release and splits the APKs", () => {
  const d = pickDownloads([
    release("v2.0.0", ["app-2.0.0-universal-release.apk"], true),
    release("v1.2.0", [
      "app-1.2.0-arm64-v8a-debug.apk",
      "app-1.2.0-universal-debug.apk",
      "app-1.2.0-x86_64-debug.apk",
      "SHA256SUMS.txt",
      "demo.mp4",
    ]),
  ]);
  assert.equal(d.tag, "v1.2.0");
  assert.deepEqual(d.notes, ["Notes of v1.2.0"]);
  assert.equal(d.main.url, "https://example.org/app-1.2.0-universal-debug.apk");
  assert.deepEqual(d.perAbi.map((a) => a.abi), ["arm64-v8a", "x86_64"]);
});

test("reads the list items of the release notes as plain text", () => {
  assert.deepEqual(
    releaseNotes("\r\n- One **bold** `code` change.\r\n* See [the docs](https://example.org).\r\n\r\nRequires Android 10.\r\n"),
    ["One bold code change.", "See the docs."],
  );
  assert.deepEqual(releaseNotes(null), []);
});

test("accepts split APK names without a build type suffix", () => {
  const d = pickDownloads([release("v1.0.0", ["app-1.0.0-universal.apk", "app-1.0.0-armeabi-v7a.apk"])]);
  assert.deepEqual(d.perAbi.map((a) => a.abi), ["armeabi-v7a"]);
});

test("offers the arm64-v8a APK when no universal APK exists", () => {
  const d = pickDownloads([release("v1.0.0", ["app-1.0.0-x86_64.apk", "app-1.0.0-arm64-v8a.apk", "app-1.0.0-x86.apk"])]);
  assert.equal(d.main.abi, "arm64-v8a");
  assert.equal(d.main.url, "https://example.org/app-1.0.0-arm64-v8a.apk");
  assert.deepEqual(d.perAbi.map((a) => a.abi), ["x86_64", "x86"]);
});

test("uses a single APK of any name as the universal APK", () => {
  const d = pickDownloads([release("v1.0.0", ["app-release.apk", "mapping.txt"])]);
  assert.equal(d.main.url, "https://example.org/app-release.apk");
  assert.deepEqual(d.perAbi, []);
});

test("fails the build when no universal or arm64-v8a APK exists", () => {
  assert.throws(
    () => pickDownloads([release("v1.0.0", ["app-armeabi-v7a.apk", "app-x86_64.apk"])]),
    /no universal or arm64-v8a APK/,
  );
  assert.throws(() => pickDownloads([]), /No published release/);
});

test("reads split APK names with underscores", () => {
  const d = pickDownloads([release("v1.0.0", ["app_universal.apk", "app_arm64-v8a.apk"])]);
  assert.equal(d.main.url, "https://example.org/app_universal.apk");
  assert.deepEqual(d.perAbi.map((a) => a.abi), ["arm64-v8a"]);
  assert.throws(() => pickDownloads([release("v1.0.0", ["app_x86_64.apk"])]), /no universal or arm64-v8a APK/);
});

test("the build retries a server error, then succeeds", async (t) => {
  const answers = [new Response("", { status: 503 }), Response.json([release("v1.0.0", ["app-universal.apk"])])];
  t.mock.method(globalThis, "fetch", async () => answers.shift()!);
  const d = await latestDownloads("o/r", "token", 1);
  assert.equal(d.tag, "v1.0.0");
  assert.equal(answers.length, 0);
});

test("the browser does not retry, and a 403 fails at once", async (t) => {
  const calls = t.mock.method(globalThis, "fetch", async () => new Response("", { status: 503 }));
  await assert.rejects(latestDownloads("o/r", undefined, 1), /503/);
  assert.equal(calls.mock.callCount(), 1);
  calls.mock.mockImplementation(async () => new Response("", { status: 403 }));
  await assert.rejects(latestDownloads("o/r", "token", 1), /403/);
  assert.equal(calls.mock.callCount(), 2);
});
