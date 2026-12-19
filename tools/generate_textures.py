#!/usr/bin/env python3
"""Generates the Mars and Moon icons used by the planet selection GUI.

Usage:
    python3 tools/generate_textures.py

Needs Pillow (PIL). Result is written to
src/main/resources/assets/oremine_dimension/textures/gui/{mars,moon}_icon.png (64x64).
"""
from __future__ import annotations

import math
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GUI_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "oremine_dimension", "textures", "gui")


def lerp(a: float, b: float, t: float) -> float:
    return a + (b - a) * t


def clamp(v: float, lo: float = 0.0, hi: float = 255.0) -> int:
    return int(max(lo, min(hi, round(v))))


def mix(c1, c2, t):
    return tuple(clamp(lerp(c1[i], c2[i], t)) for i in range(3))


def make_planet_icon(size: int, base_dark, base_mid, base_light, craters: int, seed: int,
                     pole_color=None, atmosphere=None) -> Image.Image:
    """Draws a shaded, cratered planet sphere as a square RGBA sprite."""
    rnd = random.Random(seed)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()

    cx = (size - 1) / 2.0
    cy = (size - 1) / 2.0
    radius = size * 0.46

    crater_list = []
    for _ in range(craters):
        for _attempt in range(40):
            ang = rnd.uniform(0, math.tau)
            rr = math.sqrt(rnd.uniform(0.0, 0.82))
            u = rr * math.cos(ang)
            v = rr * math.sin(ang)
            cr = rnd.uniform(0.07, 0.19)
            if all((u - cu) ** 2 + (v - cv) ** 2 > (cr + ccr + 0.02) ** 2 for cu, cv, ccr in crater_list):
                crater_list.append((u, v, cr))
                break

    # light direction (upper-left front)
    lx, ly, lz = -0.45, -0.55, 0.70
    ln = math.sqrt(lx * lx + ly * ly + lz * lz)
    lx, ly, lz = lx / ln, ly / ln, lz / ln

    for y in range(size):
        for x in range(size):
            dx = (x - cx) / radius
            dy = (y - cy) / radius
            r2 = dx * dx + dy * dy
            if r2 > 1.0:
                continue
            dz = math.sqrt(max(0.0, 1.0 - r2))
            lit = max(0.0, dx * lx + dy * ly + dz * lz)
            lit = 0.22 + 0.85 * (lit ** 0.9)

            mott = 0.5 + 0.5 * math.sin(dx * 9.0 + dy * 5.0 + seed) * math.cos(dy * 7.0 - dx * 3.0)
            mott = 0.55 + 0.45 * mott
            if mott < 0.35:
                col = base_dark
            elif mott < 0.72:
                col = base_mid
            else:
                col = base_light

            if pole_color is not None:
                pole = max(0.0, (-dy - 0.55) / 0.45)
                if pole > 0:
                    col = mix(col, pole_color, min(1.0, pole))

            for cu, cv, cr in crater_list:
                d = math.sqrt((dx - cu) ** 2 + (dy - cv) ** 2)
                if d < cr:
                    edge = d / cr
                    if edge > 0.78:
                        col = mix(col, base_light, 0.55)
                    else:
                        col = mix(col, base_dark, 0.55 + 0.25 * (1.0 - edge))
                elif d < cr * 1.25:
                    col = mix(col, base_light, 0.20)

            shaded = tuple(clamp(col[i] * lit) for i in range(3))
            if atmosphere is not None and r2 > 0.86:
                t = (r2 - 0.86) / 0.14
                shaded = mix(shaded, atmosphere, 0.35 * t)

            alpha = 255 if r2 <= 0.985 else 200
            px[x, y] = (*shaded, alpha)

    return img


def main() -> None:
    os.makedirs(GUI_DIR, exist_ok=True)

    make_planet_icon(64, (112, 46, 16), (184, 88, 32), (226, 138, 62), craters=13, seed=11,
                     pole_color=(238, 206, 150), atmosphere=(255, 196, 96)).save(
        os.path.join(GUI_DIR, "mars_icon.png"))

    make_planet_icon(64, (72, 78, 92), (140, 148, 164), (198, 206, 220), craters=17, seed=29,
                     pole_color=(226, 232, 242), atmosphere=(140, 180, 230)).save(
        os.path.join(GUI_DIR, "moon_icon.png"))

    print("GUI icons written to", GUI_DIR)


if __name__ == "__main__":
    main()
