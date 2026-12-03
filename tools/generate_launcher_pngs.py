#!/usr/bin/env python3
"""Generate legacy launcher PNGs (mipmap-mdpi..xxxhdpi) from the vector shape.

The repo keeps only the adaptive icon (mipmap-anydpi-v26) so no binary files
need to be committed. Run this once if you build for API < 26 devices
(the adaptive icon alone covers API 26+).

Usage:  python3 tools/generate_launcher_pngs.py
Requires: Pillow (pip install pillow)
"""
import os
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "app", "src", "main", "res")

# "M" polygon in a 108x108 viewport (same shape as ic_launcher_foreground.xml)
M = [(30, 78), (30, 30), (40, 30), (54, 50), (68, 30), (78, 30),
     (78, 78), (68, 78), (68, 48), (54, 66), (40, 48), (40, 78)]

for dpi, size in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
                  ("xxhdpi", 144), ("xxxhdpi", 192)]:
    img = Image.new("RGB", (size, size), (31, 111, 235))
    d = ImageDraw.Draw(img)
    s = size / 108.0
    d.polygon([(x * s, y * s) for x, y in M], fill=(255, 255, 255))
    outdir = os.path.join(RES, f"mipmap-{dpi}")
    os.makedirs(outdir, exist_ok=True)
    img.save(os.path.join(outdir, "ic_launcher.png"))
    print(dpi, size, "ok")
