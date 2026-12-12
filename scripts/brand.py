#!/usr/bin/env python3
"""Rebrand a checked-out NewPipe tree for the non-commercial ZK_CORP personal build.

Keep upstream source code, licenses and credits intact.
"""
from __future__ import annotations

from pathlib import Path
import re
import struct
import zlib
import binascii

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "app"


def replace_text(path: Path, pattern: str, replacement: str, *, required: bool = True) -> None:
    source = path.read_text(encoding="utf-8")
    updated, count = re.subn(pattern, replacement, source, flags=re.MULTILINE)
    if required and count == 0:
        raise RuntimeError(f"Expected setting missing: {path}: {pattern}")
    if updated != source:
        path.write_text(updated, encoding="utf-8")


shared_build = ROOT / "shared/build.gradle.kts"
replace_text(shared_build, r'const val APP_NAME = "NewPipe"', 'const val APP_NAME = "ZK_CORP"', required=False)

build_file = APP / "build.gradle.kts"
replace_text(build_file, r'^(\s*applicationId\s*=\s*)[^\n]+', r'\1"com.zkcorp.tube"')
replace_text(
    build_file,
    r'^(\s*resValue\("string",\s*"app_name",\s*")[^"]*(".*)$',
    r'\1ZK_CORP\2',
)

# Preserve the internal Gradle root name: Compose-generated resources depend on it.


def replace_color(path: Path, key: str, value: str) -> None:
    replace_text(
        path,
        rf'(<color name="{re.escape(key)}">)[^<]+(</color>)',
        rf'\g<1>{value}\g<2>',
        required=False,
    )


colors = APP / "src/main/res/values/colors.xml"
services = APP / "src/main/res/values/colors_services.xml"
for name, value in {
    "ic_launcher_background": "#FA365E",
    "light_background_color": "#F6F5F8",
    "light_settings_accent_color": "#D91D4B",
    "dark_background_color": "#101014",
    "dark_dialog_background_color": "#25252D",
    "dark_settings_accent_color": "#FF5278",
    "dark_card_item_background_color": "#1C1C24",
    "dark_card_item_contrast_color": "#30303B",
}.items():
    replace_color(colors, name, value)

for name, value in {
    "light_youtube_primary_color": "#D91D4B",
    "dark_youtube_primary_color": "#19191F",
}.items():
    replace_color(services, name, value)


# Use only standard-library PNG encoding: no pip dependency in GitHub Actions.
LETTER_Z = ["11111", "00001", "00010", "00100", "01000", "10000", "11111"]
LETTER_K = ["10001", "10010", "10100", "11000", "10100", "10010", "10001"]


def write_png(path: Path, size: int, *, foreground: bool) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    pixels = bytearray(size * size * 4)
    cell = max(1, round(size / 18))
    start_x = (size - cell * 11) // 2
    start_y = (size - cell * 7) // 2

    for y in range(size):
        for x in range(size):
            p = (y * size + x) * 4
            if foreground:
                color = (0, 0, 0, 0)
            else:
                corner = size * .20
                cx = max(corner, min(size - corner, x))
                cy = max(corner, min(size - corner, y))
                inside = (x-cx)**2 + (y-cy)**2 <= corner**2
                color = (min(255, 220 + 25*x//size), 30 + 35*y//size, 86 + 25*y//size, 255 if inside else 0)
            for letter, offset in ((LETTER_Z, 0), (LETTER_K, 6)):
                gx = (x - start_x - offset * cell) // cell
                gy = (y - start_y) // cell
                if 0 <= gx < 5 and 0 <= gy < 7 and letter[gy][gx] == "1":
                    color = (255, 255, 255, 255)
                    break
            pixels[p:p+4] = bytes(color)

    raw = b"".join(b"\x00" + pixels[y*size*4:(y+1)*size*4] for y in range(size))

    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(
            ">I", binascii.crc32(tag + data) & 0xffffffff
        )

    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0))
        + chunk(b"IDAT", zlib.compress(raw, 9))
        + chunk(b"IEND", b"")
    )
    path.write_bytes(png)


mipmap_sizes = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
res = APP / "src/main/res"
for density, size in mipmap_sizes.items():
    folder = res / ("mipmap-" + density)
    write_png(folder / "ic_launcher.png", size, foreground=False)
    write_png(folder / "ic_launcher_foreground.png", size, foreground=True)

print("ZK_CORP branding: package, display name, colors and icons updated.")
print("NewPipe licenses and original copyright credits retained.")
