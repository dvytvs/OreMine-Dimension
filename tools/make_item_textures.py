#!/usr/bin/env python3
"""Builds the Beacon Vector item sprites from the source art in the project root.

Usage:
    python3 tools/make_item_textures.py

Reads `red.png` / `blue.png` from the project root (the "lantern" renders), removes the white
background, crops the art, downscales it to a Minecraft friendly item texture and sharpens it
a little so the lantern still reads well at 16x16.
"""
from __future__ import annotations

import os

from PIL import Image, ImageEnhance, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "oremine_dimension", "textures", "item")

SIZE = 16
# Anything brighter than this on all channels is treated as background.
WHITE_THRESHOLD = 230


def remove_white_background(img: Image.Image) -> Image.Image:
    img = img.convert("RGBA")
    px = img.load()
    w, h = img.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if r >= WHITE_THRESHOLD and g >= WHITE_THRESHOLD and b >= WHITE_THRESHOLD:
                px[x, y] = (r, g, b, 0)
    return img


def build(src_name: str, dst_name: str) -> None:
    img = remove_white_background(Image.open(os.path.join(ROOT, src_name)))
    bbox = img.getbbox()
    if bbox:
        img = img.crop(bbox)

    # Square canvas with a small margin so the sprite is not clipped by the item slot.
    side = max(img.size)
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    canvas.paste(img, ((side - img.width) // 2, (side - img.height) // 2))

    # Work on the RGB part only (keeps the alpha channel intact).
    rgb = canvas.convert("RGB")
    rgb = rgb.resize((SIZE, SIZE), Image.Resampling.LANCZOS)
    rgb = rgb.filter(ImageFilter.UnsharpMask(radius=1.2, percent=140, threshold=2))
    rgb = ImageEnhance.Color(rgb).enhance(1.35)
    rgb = ImageEnhance.Contrast(rgb).enhance(1.12)

    alpha = canvas.getchannel("A").resize((SIZE, SIZE), Image.Resampling.LANCZOS)
    sprite = Image.merge("RGBA", (*rgb.split(), alpha))

    px = sprite.load()
    for y in range(SIZE):
        for x in range(SIZE):
            r, g, b, a = px[x, y]
            if a < 48:
                px[x, y] = (r, g, b, 0)

    dst = os.path.join(OUT_DIR, dst_name)
    sprite.save(dst)
    print("written", dst, sprite.size)


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    build("red.png", "beacon_vector_red.png")
    build("blue.png", "beacon_vector_blue.png")


if __name__ == "__main__":
    main()
