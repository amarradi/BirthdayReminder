#!/usr/bin/env python3
"""Creates the Google Play graphics from the fastlane screenshots.

Needs Pillow, rsvg-convert and the Noto Sans fonts. Output:
  store/play/<lang>/1..8.png                    1080x1920 phone screenshots
  fastlane/.../<lang>/images/featureGraphic.png 1024x500
"""
import io
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
META = ROOT / "fastlane/metadata/android"
FONT = "/usr/share/fonts/noto/NotoSans-%s.ttf"
LIGHT = ("#D6E3FF", "#284777")
DARK = ("#284777", "#FFFFFF")

# source screenshot, colors, caption per language
SHOTS = [
    (1, LIGHT, {"de-DE": "Alle Geburtstage\nauf einen Blick", "en-US": "All birthdays\nat a glance"}),
    (2, LIGHT, {"de-DE": "Gratulieren\nmit einem Tipp", "en-US": "Congratulate\nin one tap"}),
    (10, DARK, {"de-DE": "Tägliche\nErinnerungen", "en-US": "Daily\nreminders"}),
    (3, LIGHT, {"de-DE": "Geburtstage direkt\nbearbeiten", "en-US": "Edit birthdays\ndirectly"}),
    (7, DARK, {"de-DE": "Auch im\ndunklen Design", "en-US": "Dark theme\nincluded"}),
    (11, DARK, {"de-DE": "Erinnerungen,\nwie du sie willst", "en-US": "Reminders\nthe way you like"}),
    (8, DARK, {"de-DE": "Glückwunsch\nschon vorbereitet", "en-US": "Your message\nis ready to send"}),
    (6, LIGHT, {"de-DE": "Ohne Werbung,\nohne Datenversand", "en-US": "No ads,\nno data sent"}),
]
TAGLINE = {"de-DE": "Nie wieder einen\nGeburtstag vergessen", "en-US": "Never miss\na birthday again"}


def font(style, size):
    return ImageFont.truetype(FONT % style, size)


def screenshot(lang, number, colors, caption):
    background, foreground = colors
    canvas = Image.new("RGB", (1080, 1920), background)
    ImageDraw.Draw(canvas).multiline_text((540, 145), caption, fill=foreground,
            font=font("Bold", 68), anchor="mm", align="center", spacing=8)
    shot = Image.open(META / lang / "images/phoneScreenshots" / f"{number}.png").convert("RGB")
    if shot.height < 1000:  # notifications only
        shot = shot.resize((920, round(shot.height * 920 / shot.width)), Image.LANCZOS)
        top = 620
    else:
        top = 290
    mask = Image.new("L", (shot.width * 4, shot.height * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, mask.width - 1, mask.height - 1), 160, fill=255)
    canvas.paste(shot, ((1080 - shot.width) // 2, top), mask.resize(shot.size, Image.LANCZOS))
    return canvas


def balloon(x, y, color, dark):
    return f"""<path d="M{x} {y+118} Q{x-12} {y+190} 800 440" stroke="#fff" stroke-opacity=".7" stroke-width="3" fill="none"/>
<path d="M{x} {y+108} l-11 20 h22z" fill="{dark}"/>
<path d="M{x} {y-110} C{x+118} {y-110} {x+104} {y+55} {x} {y+112} C{x-104} {y+55} {x-118} {y-110} {x} {y-110}z" fill="{color}" fill-opacity=".95"/>
<ellipse cx="{x-32}" cy="{y-58}" rx="15" ry="25" fill="#fff" fill-opacity=".5" transform="rotate(25 {x-32} {y-58})"/>"""


def feature_graphic(lang):
    svg = f"""<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="500">
<defs><linearGradient id="g" x2="1" y2="1"><stop stop-color="#284777"/><stop offset="1" stop-color="#5B7DB5"/></linearGradient></defs>
<rect width="1024" height="500" fill="url(#g)"/>
{balloon(800, 150, "#3D8BE8", "#2465B5")}{balloon(885, 195, "#8FD52B", "#64A010")}{balloon(715, 205, "#E53935", "#A81F1C")}</svg>"""
    png = subprocess.run(["rsvg-convert"], input=svg.encode(), capture_output=True, check=True).stdout
    image = Image.open(io.BytesIO(png)).convert("RGB")
    draw = ImageDraw.Draw(image)
    draw.text((70, 185), "Birthday Reminder", fill="#FFFFFF", font=font("Bold", 54), anchor="lm")
    draw.multiline_text((70, 240), TAGLINE[lang], fill="#D6E3FF", font=font("Regular", 36), spacing=6)
    return image


for lang in TAGLINE:
    out = ROOT / "store/play" / lang
    out.mkdir(parents=True, exist_ok=True)
    for index, (number, colors, captions) in enumerate(SHOTS, 1):
        screenshot(lang, number, colors, captions[lang]).save(out / f"{index}.png", optimize=True)
    feature_graphic(lang).save(META / lang / "images/featureGraphic.png", optimize=True)
