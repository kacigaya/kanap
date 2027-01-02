export type Link = { text: string; href: string };

export type Part = string | Link;

export type SiteConfig = {
  name: string;
  repo: string;
  title: string;
  description: string;
  headline: { before: string; mark: string; after: string };
  lead: string;
  minAndroid: string;
  themeColor: { light: string; dark: string };
  preview: "light" | "dark";
  screen: { src: string; alt: string; width: number; height: number } | null;
  demo: { title: string; caption: string; video: string; poster: string; width: number; height: number } | null;
  features: { title: string; items: { name: string; text: string; icon: string }[]; aside: Part[] | null };
  privacy: {
    title: string;
    intro: string;
    services: { name: string; href: string; use: string; sent: string }[];
    outro: Part[];
  } | null;
  install: string[];
  closing: string;
  footer: { license: Part[]; links: Link[]; credits: Part[][] };
};

export const site: SiteConfig = {
  name: "Kanap",
  repo: "kacigaya/kanap",
  title: "Kanap: Jellyfin and Seerr for Android",
  description:
    "A third-party Android app for Jellyfin. It plays your movies and shows, and requests new ones through Seerr. Open source, no ads, no analytics.",
  headline: { before: "Watch your Jellyfin ", mark: "movies", after: " and request more." },
  lead: "Play movies and shows from your Jellyfin server, download them for offline, and request new ones through Seerr. Open source, no ads, no analytics.",
  minAndroid: "Android 10 or later",
  themeColor: { light: "#fff8f6", dark: "#1a110f" },
  preview: "dark",
  screen: {
    src: "screen.jpg",
    alt: "The Kanap home screen in the dark theme: a stack of suggestions with Sahara and its logo in front, Continue Watching with a button that resumes Caminandes: Gran Dillama, Latest Movies, and a navigation bar with Search beside it.",
    width: 564,
    height: 1254,
  },
  demo: null,
  features: {
    title: "What it does",
    items: [
      {
        name: "Your library",
        text: "Home starts with suggestions, and Continue Watching resumes a title in one tap. Hold a poster to play it, mark it as watched, or download it.",
        icon: "M701-535q14-9 14-25t-14-25L506-710q-15-10-30.5-1.5T460-685v250q0 18 15.5 26.5T506-410l195-125ZM320-240q-33 0-56.5-23.5T240-320v-480q0-33 23.5-56.5T320-880h480q33 0 56.5 23.5T880-800v480q0 33-23.5 56.5T800-240H320Zm0-80h480v-480H320v480ZM160-80q-33 0-56.5-23.5T80-160v-520q0-17 11.5-28.5T120-720q17 0 28.5 11.5T160-680v520h520q17 0 28.5 11.5T720-120q0 17-11.5 28.5T680-80H160Zm160-720v480-480Z",
      },
      {
        name: "Search and request",
        text: "One search covers your library and Seerr. Request a movie or the seasons you choose, then follow its progress on the Library page.",
        icon: "M480-440q-17 0-28.5-11.5T440-480q0-17 11.5-28.5T480-520q17 0 28.5 11.5T520-480q0 17-11.5 28.5T480-440Zm0 360q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm0-320ZM297-277l250-117q6-3 11-8t8-11l117-250q5-10-2.5-17.5T663-683L413-566q-6 3-11 8t-8 11L277-297q-5 10 2.5 17.5T297-277Z",
      },
      {
        name: "Offline downloads",
        text: "Download movies and episodes, and play them in offline mode. A bar shows the space they use, and watch state syncs back to your server.",
        icon: "M320-280h320q17 0 28.5-11.5T680-320q0-17-11.5-28.5T640-360H320q-17 0-28.5 11.5T280-320q0 17 11.5 28.5T320-280Zm120-274-36-35q-11-11-27.5-11T348-588q-11 11-11 28t11 28l104 104q12 12 28 12t28-12l104-104q11-11 11.5-27.5T612-588q-11-11-27.5-11.5T556-589l-36 35v-126q0-17-11.5-28.5T480-720q-17 0-28.5 11.5T440-680v126Zm40 474q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm0-320Z",
      },
      {
        name: "Two players",
        text: "ExoPlayer or mpv, with the same controls. Both play the original file: Kanap does not ask the server to transcode.",
        icon: "M426-330l195-125q14-9 14-25t-14-25L426-630q-15-10-30.5-1.5T380-605v250q0 18 15.5 26.5T426-330Zm54 250q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm0-320Z",
      },
      {
        name: "Skip and seek",
        text: "Skip intros and open the next episode if your server marks them. Chapters, preview images on the seek bar, and picture-in-picture.",
        icon: "M660-280v-400q0-17 11.5-28.5T700-720q17 0 28.5 11.5T740-680v400q0 17-11.5 28.5T700-240q-17 0-28.5-11.5T660-280Zm-440-35v-330q0-18 12-29t28-11q5 0 11 1t11 5l248 166q9 6 13.5 14.5T548-480q0 10-4.5 18.5T530-447L282-281q-5 4-11 5t-11 1q-16 0-28-11t-12-29Zm80-165Zm0 90 136-90-136-90v180Z",
      },
      {
        name: "Several servers",
        text: "Save more than one Jellyfin server and user. Sign in with a password or with Quick Connect.",
        icon: "M300-720q-25 0-42.5 17.5T240-660q0 25 17.5 42.5T300-600q25 0 42.5-17.5T360-660q0-25-17.5-42.5T300-720Zm0 400q-25 0-42.5 17.5T240-260q0 25 17.5 42.5T300-200q25 0 42.5-17.5T360-260q0-25-17.5-42.5T300-320ZM160-840h640q17 0 28.5 11.5T840-800v280q0 17-11.5 28.5T800-480H160q-17 0-28.5-11.5T120-520v-280q0-17 11.5-28.5T160-840Zm40 80v200h560v-200H200Zm-40 320h640q17 0 28.5 11.5T840-400v280q0 17-11.5 28.5T800-80H160q-17 0-28.5-11.5T120-120v-280q0-17 11.5-28.5T160-440Zm40 80v200h560v-200H200Zm0-400v200-200Zm0 400v200-200Z",
      },
    ],
    aside: [
      "Kanap needs a Jellyfin server, version 12.0 or later. Seerr is optional and needs version 3.4.0 or later. The ",
      { text: "project scope", href: "file:docs/scope.md" },
      " lists what may come next.",
    ],
  },
  privacy: {
    title: "What leaves your phone",
    intro: "Kanap has no server and no Kanap account. It connects only to the servers that you enter:",
    services: [
      {
        name: "Your Jellyfin server",
        href: "https://jellyfin.org/",
        use: "Library, playback, downloads, watch state",
        sent: "Your sign-in details, and what you browse, search, play, and download",
      },
      {
        name: "Your Seerr server",
        href: "https://github.com/seerr-team/seerr",
        use: "Trending titles, search, requests, posters. Optional",
        sent: "Your searches and requests, and a Quick Connect sign-in that gives it an access token for your Jellyfin account",
      },
    ],
    outro: [
      "Read the ",
      { text: "privacy policy", href: "file:PRIVACY.md" },
      " for what Kanap stores on your phone and what it deletes when you disconnect.",
    ],
  },
  install: [
    "Open the file. If Android asks, allow installs from your browser or file manager.",
    "Open Kanap and connect your Jellyfin server. To request titles, connect your Seerr server in Kanap.",
  ],
  closing: "Pick your next movie.",
  footer: {
    license: ["Kanap is free software under the ", { text: "GNU GPL, version 3", href: "file:LICENSE" }, "."],
    links: [
      { text: "Source code", href: "repo:" },
      { text: "Privacy policy", href: "file:PRIVACY.md" },
      { text: "Changelog", href: "file:CHANGELOG.md" },
      { text: "All releases", href: "repo:releases" },
    ],
    credits: [
      ["Based on ", { text: "Findroid", href: "https://github.com/jarnedemeulemeester/findroid" }, " by Jarne Demeulemeester and contributors."],
      ["Not affiliated with Jellyfin, Seerr, or Findroid."],
      ["Typeface: Google Sans Flex, ", { text: "SIL Open Font License 1.1", href: "file:site/app/fonts/OFL.txt" }, "."],
    ],
  },
};
