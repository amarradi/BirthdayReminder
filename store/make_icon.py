#!/usr/bin/env python3
"""Creates all icon files from logo draft F ("Gedankenblase mit Datum").

Needs Pillow and rsvg-convert. Output:
  store/icon.svg, store/icon-512.png and the fastlane icon (full square, Google
  Play rounds the corners), the layers of the adaptive launcher icon, and round
  PNGs for Android 6 and 7.
"""
import io
import math
import subprocess
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
BACKGROUND = "#415F91"

BUBBLE = [(42, 47, 13), (56, 40, 15), (70, 48, 12), (50, 58, 11), (64, 58, 11)]
BEADS = [(38, 72, 4.2), (32.5, 79, 2.6)]
DAY = (55, 52, 4.2)


def num(value):
    return f"{value:.3f}".rstrip("0").rstrip(".")


def circle(cx, cy, r):
    return f"M{num(cx-r)},{num(cy)}a{r},{r} 0 1 1 {num(2*r)},0a{r},{r} 0 1 1 {num(-2*r)},0z"


def rect(x, y, w, h, r):
    return (f"M{num(x+r)},{num(y)}h{num(w-2*r)}a{r},{r} 0 0 1 {r},{r}v{num(h-2*r)}a{r},{r} 0 0 1 -{r},{r}"
            f"h{num(-(w-2*r))}a{r},{r} 0 0 1 -{r},-{r}v{num(-(h-2*r))}a{r},{r} 0 0 1 {r},-{r}z")


def outline(circles):
    """Outer outline of overlapping circles, as one path of arcs."""
    arcs = []
    for i, (x, y, r) in enumerate(circles):
        cuts = []
        for j, (x2, y2, r2) in enumerate(circles):
            d = math.hypot(x2 - x, y2 - y)
            if i != j and d < r + r2:
                middle = math.atan2(y2 - y, x2 - x)
                half = math.acos((d * d + r * r - r2 * r2) / (2 * d * r))
                cuts += [(middle - half) % math.tau, (middle + half) % math.tau]
        cuts.sort()
        for a, b in zip(cuts, cuts[1:] + [cuts[0] + math.tau]):
            m = (a + b) / 2
            px, py = x + r * math.cos(m), y + r * math.sin(m)
            if all(k == i or math.hypot(px - c[0], py - c[1]) >= c[2] for k, c in enumerate(circles)):
                point = lambda t: (x + r * math.cos(t), y + r * math.sin(t))
                arcs.append((point(a), point(b), r, int(b - a > math.pi)))
    loops = []
    while arcs:
        loop = [arcs.pop(0)]
        while math.dist(loop[-1][1], loop[0][0]) > 1e-6:
            following = next(a for a in arcs if math.dist(a[0], loop[-1][1]) < 1e-6)
            arcs.remove(following)
            loop.append(following)
        loops.append(loop)
    # inner gaps lie behind the calendar sheet: keep only the outer loop
    loop = max(loops, key=lambda l: max(a[0][0] for a in l) - min(a[0][0] for a in l))
    path = f"M{num(loop[0][0][0])},{num(loop[0][0][1])}"
    for _, end, r, large in loop:
        path += f"A{r},{r} 0 {large} 1 {num(end[0])},{num(end[1])}"
    return path + "z"


FOREGROUND = [
    ("#FFFFFF", "".join(circle(*c) for c in BUBBLE + BEADS)),
    ("#D6E3FF", rect(44, 38, 22, 21, 4)),
    ("#415F91", "M48,38h14a4,4 0 0 1 4,4v2.5h-22v-2.5a4,4 0 0 1 4,-4z"),
    ("#284777", rect(48.5, 35, 2.6, 6, 1.3) + rect(58.9, 35, 2.6, 6, 1.3)),
    ("#705575", circle(*DAY)),
]
# the calendar sheet is cut out of the bubble
MONOCHROME = [
    ("#FFFFFF", outline(BUBBLE) + rect(43, 37, 24, 23, 4.5)),
    ("#FFFFFF", "".join(circle(*c) for c in BEADS + [DAY]) + rect(45.5, 39.5, 19, 4.5, 1.5)),
]


def vector(paths, even_odd=False):
    xml = ['<vector xmlns:android="http://schemas.android.com/apk/res/android"',
           '    android:width="108dp"', '    android:height="108dp"',
           '    android:viewportWidth="108"', '    android:viewportHeight="108">']
    for index, (color, data) in enumerate(paths):
        rule = '\n        android:fillType="evenOdd"' if even_odd and index == 0 else ""
        xml.append(f'    <path\n        android:fillColor="{color}"{rule}\n        android:pathData="{data}" />')
    return "\n".join(xml + ["</vector>", ""])


def svg(shape):
    paths = "\n".join(f'<path fill="{c}" d="{d}"/>' for c, d in FOREGROUND)
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="18 18 72 72">\n{shape}\n{paths}\n</svg>\n'


def render(source, size):
    png = subprocess.run(["rsvg-convert", "-w", str(size), "-h", str(size)], input=source.encode(),
            capture_output=True, check=True).stdout
    return Image.open(io.BytesIO(png)).convert("RGBA")


SQUARE = svg(f'<path fill="{BACKGROUND}" d="M18,18h72v72h-72z"/>')
ROUND = svg(f'<circle fill="{BACKGROUND}" cx="54" cy="54" r="36"/>')


def main():
    (ROOT / "store/icon.svg").write_text(SQUARE)
    for target in ("store/icon-512.png", "fastlane/metadata/android/en-US/images/icon.png"):
        render(SQUARE, 512).save(ROOT / target, optimize=True)
    (RES / "drawable/ic_launcher_foreground.xml").write_text(vector(FOREGROUND))
    (RES / "drawable/ic_launcher_monochrome.xml").write_text(vector(MONOCHROME, even_odd=True))
    adaptive = RES / "mipmap-anydpi-v26/ic_launcher.xml"
    adaptive.parent.mkdir(exist_ok=True)
    adaptive.write_text("""<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
""")
    for density, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(exist_ok=True)
        # small margin, like other round launcher icons
        icon = Image.new("RGBA", (size, size))
        inner = round(size * 44 / 48)
        icon.paste(render(ROUND, inner), ((size - inner) // 2,) * 2)
        icon.save(folder / "ic_launcher.png", optimize=True)


if __name__ == "__main__":
    main()
