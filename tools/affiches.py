#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
"""Monte les images du README et des boutiques à partir de vraies photos d'écran (tools/visite.py).

    python3 tools/affiches.py <dossier des photos> <langue>
"""
import pathlib, sys
from PIL import Image, ImageDraw, ImageFilter
SRC, LANG = pathlib.Path(sys.argv[1]), sys.argv[2]; ROOT = pathlib.Path(__file__).parent.parent; OUT = ROOT / "docs/images" / LANG; OUT.mkdir(parents=True, exist_ok=True)
def back(w, h, a=(206, 240, 250), b=(120, 190, 228)):
    g = Image.new("RGB", (w, h)); d = ImageDraw.Draw(g)
    for y in range(h): d.line([(0, y), (w, y)], tuple(round(a[i] + (b[i] - a[i]) * y / h) for i in range(3)))
    return g
def phone(f, w):
    s = Image.open(f).convert("RGB"); h = round(s.height * w / s.width); s = s.resize((w, h), Image.LANCZOS); r = round(w * .11); e = round(w * .028)
    m = Image.new("L", (w * 2, h * 2)); ImageDraw.Draw(m).rounded_rectangle((0, 0, w * 2 - 1, h * 2 - 1), r * 2, 255); m = m.resize((w, h), Image.LANCZOS)
    b = Image.new("RGBA", ((w + 2 * e) * 2, (h + 2 * e) * 2)); ImageDraw.Draw(b).rounded_rectangle((0, 0, b.width - 1, b.height - 1), (r + e) * 2, (18, 26, 32, 255)); b = b.resize((w + 2 * e, h + 2 * e), Image.LANCZOS); b.paste(s, (e, e), m); return b
def sheet(name, photos, lift=(0, -50, 0)):
    have = [next(iter(sorted(SRC.glob(p + "*.png"))), None) for p in photos]
    if None in have: print(name, ": photo absente", photos); return
    ps = [phone(f, 480) for f in have]; gap = 70; W = sum(p.width for p in ps) + gap * (len(ps) + 1); H = ps[0].height + 200; g = back(W, H).convert("RGBA"); x = gap
    for i, p in enumerate(ps):
        y = 100 + lift[i % len(lift)]; sh = Image.new("RGBA", g.size); ImageDraw.Draw(sh).rounded_rectangle((x + 8, y + 30, x + p.width - 8, y + p.height + 24), 60, (10, 50, 80, 110)); g = Image.alpha_composite(g, sh.filter(ImageFilter.GaussianBlur(28))); g.alpha_composite(p, (x, y)); x += p.width + gap
    m = Image.new("L", g.size); ImageDraw.Draw(m).rounded_rectangle((0, 0, g.width - 1, g.height - 1), 56, 255); o = Image.new("RGBA", g.size); o.paste(g, (0, 0), m); o.save(OUT / f"{name}.webp", quality=86); print(name, o.size)
sheet("accueil", ["10", "20", "40"]); sheet("reglages", ["11", "12", "42"]); sheet("verifier", ["30", "52", "50"]); sheet("widgets", ["91", "92"] + ([] if LANG == "fr" else ["94"])); sheet("nuit", ["80", "81", "60"])
shop = ROOT / "fastlane/metadata/android" / {"fr": "fr-FR", "en": "en-US"}[LANG] / "images/phoneScreenshots"; shop.mkdir(parents=True, exist_ok=True)
for old in shop.glob("*.png"): old.unlink()
for i, p in enumerate(["10", "20", "30", "40", "12", "52", "92", "80"], 1):
    f = next(iter(sorted(SRC.glob(p + "*.png"))), None)
    if f: s = Image.open(f).convert("RGB"); s = s.crop((0, 0, s.width, min(s.height, s.width * 2 - 2))); s.save(shop / f"{i}.png", optimize=True)
