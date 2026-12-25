#!/usr/bin/env python3
# /// script
# requires-python = ">=3.10"
# dependencies = ["uharfbuzz==0.57.0"]
# ///
"""Builds the README images in assets/readme/light/ and assets/readme/dark/.

Adapted from the same script in github.com/kacigaya/muzik and github.com/kacigaya/light-sky. GitHub
shows README SVGs as images, and an SVG image cannot load a font, so each text is shaped with
HarfBuzz and written as outlines of the app's own typeface, Allo. Colors are the fallback schemes in
KanapBrand.kt. Icons are the app's vector drawables; the badge glyphs are
Material Symbols Rounded.

Run it from the repository root after a change to the texts, colors, or icons:

    uv run tools/readme-art.py

A text that does not fit its box stops the script. Shorten the text or change the layout.
"""
import hashlib
import re
from pathlib import Path
from urllib.request import urlopen

import uharfbuzz as hb

FONT = "https://raw.githubusercontent.com/kacigaya/kit/v0.1.0/theme/src/main/res/font/allo_variable.ttf"
FONT_SHA256 = "216d1457416fe16c097c5d803f0e13e623f29d099b137defb2789d0131c93c75"
DRAWABLES = Path("core/src/main/res/drawable")
OUT = Path("assets/readme")

THEMES = {
    "light": {
        "banner": "#17110F", "banner_ink": "#FFFFFF", "banner_tagline": "#FFDAD2",
        "primary": "#904B3B",
        "on_primary": "#FFFFFF",
        "primary_container": "#FFDAD2",
        "on_primary_container": "#733426",
        "secondary_container": "#FFDAD2",
        "on_secondary_container": "#5D3F39",
        "surface_container_low": "#FFF0ED",
        "on_surface": "#231917",
        "on_surface_variant": "#534340",
        "outline_variant": "#D8C2BD",
    },
    "dark": {
        "banner": "#17110F", "banner_ink": "#FFFFFF", "banner_tagline": "#FFDAD2",
        "primary": "#FFB4A3",
        "on_primary": "#561F12",
        "primary_container": "#733426",
        "on_primary_container": "#FFDAD2",
        "secondary_container": "#5D3F39",
        "on_secondary_container": "#FFDAD2",
        "surface_container_low": "#231917",
        "on_surface": "#F1DFDB",
        "on_surface_variant": "#D8C2BD",
        "outline_variant": "#534340",
    },
}

NAME = "Kanap"
TAGLINE = "Jellyfin and Seerr for Android"
HEADINGS = {
    "features": "Features", "install": "Install", "seerr": "Connect Seerr", "build": "Build from source",
    "privacy": "Privacy", "faq": "FAQ", "credits": "Credits",
}
BUTTONS = {"download": ("Download APK", True), "scope": ("Project scope", False)}
BADGES = {
    "adfree": ("No ads", "ad_off"), "tracking": ("No tracking", "cloud_off"),
    "m3e": ("Material 3 Expressive", "palette"), "gpl": ("GPL-3.0", "license"),
}
SYMBOLS = {
    "ad_off": "M200-120q-33 0-56.5-23.5T120-200v-527l-37-37q-11-11-11-27.5T84-820q11-11 28-11t28 11l680 680q12 12 11.5 28T819-84q-12 11-28 11.5T763-84l-36-36H200Zm0-80h447L200-647v447Zm600-80q-15 0-27.5-10.5T760-321v-319H466q-16 0-30.5-6T410-663L301-772q-10-10-11.5-21t3.5-22q5-11 14-18t23-7h430q33 0 56.5 23.5T840-760v440q0 20-12.5 30T800-280Z",
    "cloud_off": "M260-160q-92 0-156-64T40-380q0-77 47.5-137T210-594q3-8 6-15.5t6-16.5L84-764q-11-11-11-28t11-28q11-11 28-11t28 11l680 680q11 11 11.5 27.5T820-84q-11 11-27.5 11.5T764-83l-78-77H260Zm604-50L322-751q35-24 74.5-36.5T480-800q117 0 198.5 81.5T760-520q69 8 114.5 59.5T920-340q0 39-15 72.5T864-210Z",
    "palette": "M480-80q-82 0-155-31.5t-127.5-86Q143-252 111.5-325T80-480q0-83 32.5-156t88-127Q256-817 330-848.5T488-880q80 0 151 27.5t124.5 76q53.5 48.5 85 115T880-518q0 115-70 176.5T640-280h-74q-9 0-12.5 5t-3.5 11q0 12 15 34.5t15 51.5q0 50-27.5 74T480-80ZM260-440q26 0 43-17t17-43q0-26-17-43t-43-17q-26 0-43 17t-17 43q0 26 17 43t43 17Zm120-160q26 0 43-17t17-43q0-26-17-43t-43-17q-26 0-43 17t-17 43q0 26 17 43t43 17Zm200 0q26 0 43-17t17-43q0-26-17-43t-43-17q-26 0-43 17t-17 43q0 26 17 43t43 17Zm120 160q26 0 43-17t17-43q0-26-17-43t-43-17q-26 0-43 17t-17 43q0 26 17 43t43 17Z",
    "license": "M480-440q-50 0-85-35t-35-85q0-50 35-85t85-35q50 0 85 35t35 85q0 50-35 85t-85 35Zm0 320L293-58q-20 7-36.5-5T240-95v-254q-38-42-59-96t-21-115q0-134 93-227t227-93q134 0 227 93t93 227q0 61-21 115t-59 96v254q0 20-16.5 32T667-58l-187-62Zm0-200q100 0 170-70t70-170q0-100-70-170t-170-70q-100 0-170 70t-70 170q0 100 70 170t170 70Z",
}

FEATURES = [
    ("library", "Your Jellyfin library", "Movies, shows, collections, and favorites in a native interface."),
    ("inbox", "Seerr requests", "Search for a title you do not have yet, and request it or chosen seasons."),
    ("play", "Two players", "ExoPlayer or mpv, with chapters, trickplay, and segment skipping."),
    ("download", "Offline downloads", "Download movies and episodes. Watch state syncs back later."),
    ("user", "Several servers and users", "Switch between servers and accounts, or sign in with Quick Connect."),
    ("lock", "Private by design", "No ads, analytics, or extra account. Kanap talks only to your servers."),
]


def font_data() -> bytes:
    data = urlopen(FONT, timeout=60).read()
    if hashlib.sha256(data).hexdigest() != FONT_SHA256:
        raise SystemExit(f"The SHA-256 of {FONT} does not match the bundled Allo 1.2.4.")
    return data


_face = hb.Face(hb.Blob(font_data()))
_fonts: dict[tuple[int, int], hb.Font] = {}
_glyphs: dict[tuple[int, float, int], str] = {}
UPEM = _face.upem


def num(v: float) -> str:
    s = f"{v:.1f}".rstrip("0").rstrip(".")
    return "0" if s == "-0" else s


def font(wght: int, size: float) -> hb.Font:
    key = (wght, min(144, max(6, round(size))))
    if key not in _fonts:
        f = hb.Font(_face)
        f.set_variations({"wght": wght, "ROND": 50, "opsz": min(32, max(9, key[1]))})
        _fonts[key] = f
    return _fonts[key]


def shape(text: str, size: float, wght: int):
    f = font(wght, size)
    buf = hb.Buffer()
    buf.add_str(text)
    buf.guess_segment_properties()
    hb.shape(f, buf, {"kern": True, "liga": True})
    return f, buf.glyph_infos, buf.glyph_positions


def width(text: str, size: float, wght: int) -> float:
    _, _, pos = shape(text, size, wght)
    return sum(p.x_advance for p in pos) * size / UPEM


class PathPen:
    def __init__(self, ox: float, oy: float, s: float):
        self.ox, self.oy, self.s, self.d = ox, oy, s, []

    def _p(self, pt) -> str:
        return f"{num(self.ox + pt[0] * self.s)} {num(self.oy - pt[1] * self.s)}"

    def moveTo(self, p):
        self.d.append("M" + self._p(p))

    def lineTo(self, p):
        self.d.append("L" + self._p(p))

    def qCurveTo(self, *pts):
        self.d.append("Q" + " ".join(self._p(p) for p in pts))

    def curveTo(self, *pts):
        self.d.append("C" + " ".join(self._p(p) for p in pts))

    def closePath(self):
        self.d.append("Z")

    endPath = closePath


def text(s: str, x: float, baseline: float, size: float, wght: int, fill: str, anchor: str = "start") -> str:
    f, infos, pos = shape(s, size, wght)
    scale = size / UPEM
    if anchor == "middle":
        x -= sum(p.x_advance for p in pos) * scale / 2
    pen_x, uses = x, []
    for info, p in zip(infos, pos):
        key = (wght, size, info.codepoint)
        if key not in _glyphs:
            pen = PathPen(0, 0, scale)
            f.draw_glyph_with_pen(info.codepoint, pen)
            _glyphs[key] = "".join(pen.d)
        if _glyphs[key]:
            gid = f"g{list(_glyphs).index(key)}"
            uses.append(f'<use href="#{gid}" x="{num(pen_x + p.x_offset * scale)}" y="{num(baseline - p.y_offset * scale)}"/>')
        pen_x += p.x_advance * scale
    return f'<g fill="{fill}">{"".join(uses)}</g>'


def wrap(s: str, size: float, wght: int, max_w: float) -> list[str]:
    lines = greedy(s, size, wght, max_w)
    for ln in lines:
        if width(ln, size, wght) > max_w:
            raise SystemExit(f"Text does not fit in {max_w}px: {ln!r}")
    count = len(lines)
    lo, hi = 0.0, max_w
    while hi - lo > 1:
        mid = (lo + hi) / 2
        lo, hi = (lo, mid) if len(greedy(s, size, wght, mid)) <= count else (mid, hi)
    return greedy(s, size, wght, hi)


def greedy(s: str, size: float, wght: int, max_w: float) -> list[str]:
    lines, line = [], ""
    for word in s.split():
        trial = f"{line} {word}".strip()
        if line and width(trial, size, wght) > max_w:
            lines.append(line)
            line = word
        else:
            line = trial
    lines.append(line)
    return lines


def vector_paths(xml: str, color: str) -> str:
    out = []
    for attrs in re.findall(r"<path(.*?)/>", xml, re.S):
        d = re.search(r'pathData="([^"]+)"', attrs).group(1)
        stroke = re.search(r'strokeWidth="([\d.]+)"', attrs)
        paint = (f'fill="none" stroke="{color}" stroke-width="{stroke.group(1)}" stroke-linecap="round" stroke-linejoin="round"'
                 if stroke else f'fill="{color}"')
        out.append(f'<path d="{d}" {paint}/>')
    return "".join(out)


def icon(name: str, x: float, y: float, size: float, fill: str) -> str:
    if name in SYMBOLS:
        vw, paths = 960, f'<path transform="translate(0 960)" d="{SYMBOLS[name]}"/>'
    else:
        xml = (DRAWABLES / f"ic_{name}.xml").read_text()
        vw = float(re.search(r'viewportWidth="([\d.]+)"', xml).group(1))
        paths = vector_paths(xml, fill)
    return f'<g fill="{fill}" transform="translate({num(x)} {num(y)}) scale({size / vw:.5f})">{paths}</g>'


def logo(x: float, y: float, size: float) -> str:
    xml = (DRAWABLES / "ic_logo.xml").read_text()
    d = re.search(r'pathData="([^"]+)"', xml).group(1)
    colors = (DRAWABLES.parent / "values/colors.xml").read_text()
    start, end = ("#" + re.search(rf'name="logo_{n}">#FF(\w{{6}})', colors).group(1) for n in ("primary", "secondary"))
    return (f'<linearGradient id="logo" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="100" y2="72">'
            f'<stop stop-color="{start}"/><stop offset="1" stop-color="{end}"/></linearGradient>'
            f'<path transform="translate({num(x)} {num(y + size * 0.14)}) scale({size / 100:.5f})" '
            f'fill="url(#logo)" fill-rule="evenodd" d="{d}"/>')


def svg(w: float, h: float, label: str, body: str) -> str:
    w, h = round(w), round(h)
    defs = "".join(f'<path id="g{i}" d="{d}"/>' for i, d in enumerate(_glyphs.values()) if d)
    _glyphs.clear()
    body = f"<defs>{defs}</defs>{body}" if defs else body
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}" '
            f'role="img" aria-label="{label}">{body}</svg>\n')


def banner(c: dict, mobile: bool) -> str:
    ink, tag_ink = c["banner_ink"], c["banner_tagline"]
    if mobile:
        w, logo_size, word, tag, pad = 640, 128, 76, 30, 48
        lines = wrap(TAGLINE, tag, 400, w - 2 * pad)
        y = pad
        parts = [logo((w - logo_size) / 2, y, logo_size)]
        y += logo_size + 24 + word * 0.74
        parts.append(text(NAME, w / 2, y, word, 800, ink, "middle"))
        for i, ln in enumerate(lines):
            parts.append(text(ln, w / 2, y + 52 + i * 42, tag, 400, tag_ink, "middle"))
        h = y + 52 + (len(lines) - 1) * 42 + pad
    else:
        w, h, logo_size, word, tag, pad = 1200, 256, 144, 84, 28, 56
        tx = pad + logo_size + 28
        if tx + width(TAGLINE, tag, 400) > w - pad:
            raise SystemExit("The tagline does not fit in the banner")
        parts = [logo(pad, (h - logo_size) / 2, logo_size),
                 text(NAME, tx, 134, word, 800, ink),
                 text(TAGLINE, tx + 2, 184, tag, 400, tag_ink)]
    return svg(w, h, NAME, f'<rect width="{w}" height="{round(h)}" rx="32" fill="{c["banner"]}"/>' + "".join(parts))


def heading(c: dict, label: str) -> str:
    size = 32
    w = width(label, size, 700)
    return svg(w + 2, size * 1.3, label, text(label, 0, size, size, 700, c["on_surface"]))


def pill(label: str, height: float, size: float, wght: int, pad: float, fill: str, ink: str,
         stroke: str | None = None, glyph: str | None = None) -> str:
    ico = round(size * 1.2)
    lead = pad - 2 + ico + 6 if glyph else pad
    w = round(lead + width(label, size, wght) + pad)
    baseline = height / 2 + size * 0.716 / 2
    edge = f' stroke="{stroke}" stroke-width="1.5"' if stroke else ""
    inset = 0.75 if stroke else 0
    shape_ = (f'<rect x="{inset}" y="{inset}" width="{num(w - 2 * inset)}" height="{num(height - 2 * inset)}" '
              f'rx="{num(height / 2 - inset)}" fill="{fill}"{edge}/>')
    mark = icon(glyph, pad - 2, (height - ico) / 2, ico, ink) if glyph else ""
    return svg(w, height, label, shape_ + mark + text(label, lead, baseline, size, wght, ink))


def features(c: dict, mobile: bool) -> str:
    if mobile:
        cols, w, gap, pad, chip, ico, ts, bs, lh = 1, 640, 20, 36, 64, 34, 36, 28, 40
    else:
        cols, w, gap, pad, chip, ico, ts, bs, lh = 2, 1200, 24, 32, 56, 30, 28, 22, 32
    cw = (w - gap * (cols - 1)) / cols
    cards = [(name, title, wrap(body, bs, 400, cw - 2 * pad)) for name, title, body in FEATURES]
    rows = [cards[i:i + cols] for i in range(0, len(cards), cols)]
    title_y = pad + chip + 20 + ts * 0.95
    body_y = title_y + lh * 0.45 + bs
    parts, y = [], 0.0
    for row in rows:
        ch = body_y + (max(len(b) for _, _, b in row) - 1) * lh + pad - bs * 0.1
        for i, (name, title, body) in enumerate(row):
            x = i * (cw + gap)
            parts.append(f'<rect x="{num(x)}" y="{num(y)}" width="{num(cw)}" height="{num(ch)}" rx="28" fill="{c["surface_container_low"]}"/>')
            parts.append(f'<circle cx="{num(x + pad + chip / 2)}" cy="{num(y + pad + chip / 2)}" r="{chip / 2}" fill="{c["primary_container"]}"/>')
            parts.append(icon(name, x + pad + (chip - ico) / 2, y + pad + (chip - ico) / 2, ico, c["on_primary_container"]))
            parts.append(text(title, x + pad, y + title_y, ts, 700, c["on_surface"]))
            for j, ln in enumerate(body):
                parts.append(text(ln, x + pad, y + body_y + j * lh, bs, 400, c["on_surface_variant"]))
        y += ch + gap
    label = "Features: " + ", ".join(t for _, t, _ in FEATURES)
    return svg(w, y - gap, label, "".join(parts))


def main():
    for theme, c in THEMES.items():
        out = OUT / theme
        out.mkdir(parents=True, exist_ok=True)
        for old in out.glob("*.svg"):
            old.unlink()
        files = {"banner.svg": banner(c, False), "banner-m.svg": banner(c, True),
                 "features.svg": features(c, False), "features-m.svg": features(c, True)}
        for key, label in HEADINGS.items():
            files[f"h-{key}.svg"] = heading(c, label)
        for key, (label, filled) in BUTTONS.items():
            fill, ink = (c["primary"], c["on_primary"]) if filled else (c["secondary_container"], c["on_secondary_container"])
            files[f"btn-{key}.svg"] = pill(label, 48, 17, 600, 24, fill, ink)
        for key, (label, glyph) in BADGES.items():
            files[f"badge-{key}.svg"] = pill(label, 28, 14, 500, 12, "none", c["on_surface_variant"], c["outline_variant"], glyph)
        for name, content in files.items():
            (out / name).write_text(content)
        print(f"{out}: {len(files)} files")


if __name__ == "__main__":
    main()
