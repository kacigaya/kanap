"use client";

import { useEffect, useState } from "react";
import { site } from "./config";
import { latestDownloads, type Apk, type Downloads } from "./release";

const ABI_LABELS: Record<string, string> = {
  "arm64-v8a": "Most phones and tablets",
  "armeabi-v7a": "Older 32-bit phones",
  x86_64: "Emulators and some Chromebooks",
  x86: "Older emulators",
};

function Size({ bytes }: { bytes: number }) {
  return (
    <span className="amount">
      <b>{(bytes / 1e6).toFixed(1)}</b> MB
    </span>
  );
}

export function DownloadIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 -960 960 960" width="24" height="24" fill="currentColor">
      <path d="M480-337q-8 0-15-2.5t-13-8.5L308-492q-12-12-11.5-28t11.5-28q12-12 28.5-12.5T365-549l75 75v-286q0-17 11.5-28.5T480-800q17 0 28.5 11.5T520-760v286l75-75q12-12 28.5-11.5T652-548q11 12 11.5 28T652-492L508-348q-6 6-13 8.5t-15 2.5ZM240-160q-33 0-56.5-23.5T160-240v-80q0-17 11.5-28.5T200-360q17 0 28.5 11.5T240-320v80h480v-80q0-17 11.5-28.5T760-360q17 0 28.5 11.5T800-320v80q0 33-23.5 56.5T720-160H240Z" />
    </svg>
  );
}

function AbiRow({ apk }: { apk: Apk }) {
  return (
    <li>
      <a href={apk.url}>{apk.abi}</a>
      <span>{ABI_LABELS[apk.abi] ?? ""}</span>
      <Size bytes={apk.size} />
    </li>
  );
}

let latest: Promise<Downloads> | null = null;

// The build puts a release into the HTML; the browser asks GitHub once for a newer one.
function useLatest(initial: Downloads) {
  const [d, setD] = useState(initial);
  useEffect(() => {
    latest ??= latestDownloads(site.repo);
    latest.then(setD, () => {});
  }, []);
  return d;
}

export function DownloadButton({ initial }: { initial: Downloads }) {
  const d = useLatest(initial);
  return (
    <a className="button" href={d.main.url}>
      <DownloadIcon />
      Download APK
    </a>
  );
}

const NEWS_SHOWN = 6;

function NewsList({ notes }: { notes: string[] }) {
  return (
    <ul>
      {notes.map((note) => (
        <li key={note}>{note}</li>
      ))}
    </ul>
  );
}

export function News({ initial }: { initial: Downloads }) {
  const d = useLatest(initial);
  const more = d.notes.slice(NEWS_SHOWN);
  return (
    <section className="news" aria-labelledby="news-title" hidden={d.notes.length === 0}>
      <h2 id="news-title" className="rv">
        What’s new in {d.tag.replace(/^v/, "")}
      </h2>
      <div className="rv">
        <NewsList notes={d.notes.slice(0, NEWS_SHOWN)} />
        {more.length > 0 && (
          <details>
            <summary>{more.length === 1 ? "1 more change" : `${more.length} more changes`}</summary>
            <NewsList notes={more} />
          </details>
        )}
      </div>
    </section>
  );
}

export function DownloadCard({ initial }: { initial: Downloads }) {
  const d = useLatest(initial);

  const version = d.tag.replace(/^v/, "");
  const date = d.publishedAt
    ? new Intl.DateTimeFormat("en-GB", { dateStyle: "medium", timeZone: "UTC" }).format(new Date(d.publishedAt))
    : null;

  return (
    <div className="download" id="download">
      <p className="release">
        <b>
          {site.name} {version}
        </b>
        <span>
          {d.prerelease ? "Prerelease" : "Release"}
          {date && <> · {date}</>}
        </span>
      </p>
      <a className="button block" href={d.main.url}>
        <DownloadIcon />
        Download APK
      </a>
      <p className="meta">
        <Size bytes={d.main.size} /> · {site.minAndroid}
      </p>
      {d.main.abi !== "universal" && (
        <p className="note">
          This APK is for {d.main.abi} devices: most phones and tablets. For another CPU type, use the list below.
        </p>
      )}
      {d.main.url.split("/").pop()?.includes("debug") && (
        <p className="note">
          This build uses a debug signing key. A later version can need a reinstall, which deletes the app data.
        </p>
      )}
      {d.perAbi.length > 0 && (
        <details>
          <summary>{d.main.abi === "universal" ? "Smaller APK for your CPU type" : "APK for another CPU type"}</summary>
          <ul className="abis">
            {d.perAbi.map((apk) => (
              <AbiRow key={apk.abi} apk={apk} />
            ))}
          </ul>
        </details>
      )}
      <p className="links">
        <a href={d.notesUrl}>Release notes</a>
      </p>
    </div>
  );
}
