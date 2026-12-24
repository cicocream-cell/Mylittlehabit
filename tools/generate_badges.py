#!/usr/bin/env python3
"""Membuat ilustrasi lencana pencapaian (.webp) untuk My Little Progress.

Semua gambar digambar dari bentuk sederhana lewat kode, jadi bebas hak cipta.
Hasilnya ditulis ke app/src/main/res/drawable-nodpi/badge_<id>.webp (768 x 768).
Butuh: python3, numpy, Pillow.
"""
import math
import os

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

S = 768            # ukuran akhir (piksel)
SS = 2             # gambar glyph 2x lebih besar lalu diperkecil, supaya tepinya halus
G = S * SS
U = G / 100.0      # 1 satuan = 1% dari lebar kanvas glyph
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "app", "src", "main", "res", "drawable-nodpi"))

CREAM = (255, 246, 224)
WHITE = (255, 255, 255)


def hexc(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3))


# ------------------------------------------------------------------ bentuk
def chaikin(pts, n=3):
    """Haluskan poligon tertutup dengan memotong sudutnya."""
    for _ in range(n):
        new = []
        m = len(pts)
        for i in range(m):
            p, q = pts[i], pts[(i + 1) % m]
            new.append((0.75 * p[0] + 0.25 * q[0], 0.75 * p[1] + 0.25 * q[1]))
            new.append((0.25 * p[0] + 0.75 * q[0], 0.25 * p[1] + 0.75 * q[1]))
        pts = new
    return pts


def xf(pts, cx, cy, sx, sy=None, ang=0.0):
    """Skala, putar, lalu geser titik berkoordinat 0..1 (pusat 0.5) ke kanvas glyph."""
    sy = sx if sy is None else sy
    c, s = math.cos(ang), math.sin(ang)
    out = []
    for x, y in pts:
        x, y = (x - 0.5) * sx, (y - 0.5) * sy
        out.append(((cx + x * c - y * s) * U, (cy + x * s + y * c) * U))
    return out


def poly(d, pts, fill):
    d.polygon(pts, fill=fill)


def disc(d, cx, cy, r, fill):
    d.ellipse([(cx - r) * U, (cy - r) * U, (cx + r) * U, (cy + r) * U], fill=fill)


def thick_line(d, pts, width, fill):
    p = [(x * U, y * U) for x, y in pts]
    d.line(p, fill=fill, width=int(width * U), joint="curve")
    for x, y in (p[0], p[-1]):
        r = width * U / 2
        d.ellipse([x - r, y - r, x + r, y + r], fill=fill)


def check(d, cx, cy, size, width, fill):
    thick_line(d, [(cx - 0.50 * size, cy + 0.02 * size),
                   (cx - 0.15 * size, cy + 0.38 * size),
                   (cx + 0.52 * size, cy - 0.38 * size)], width, fill)


def sparkle(d, cx, cy, r, fill):
    pts = [(0, -r), (0.22 * r, -0.22 * r), (r, 0), (0.22 * r, 0.22 * r),
           (0, r), (-0.22 * r, 0.22 * r), (-r, 0), (-0.22 * r, -0.22 * r)]
    poly(d, [((cx + x) * U, (cy + y) * U) for x, y in pts], fill)


def leaf(d, x, y, length, width, ang, fill):
    """Daun: pangkal di (x, y), menunjuk ke atas lalu diputar sebesar ang (radian)."""
    pts = []
    for i in range(0, 11):
        t = i / 10
        pts.append((0.5 + 0.5 * math.sin(math.pi * t) ** 0.8 * 1.0, t))
    for i in range(10, -1, -1):
        t = i / 10
        pts.append((0.5 - 0.5 * math.sin(math.pi * t) ** 0.8 * 1.0, t))
    pts = chaikin(pts, 1)
    c, s = math.cos(ang), math.sin(ang)
    out = []
    for px, py in pts:
        lx, ly = (px - 0.5) * width, -py * length
        out.append(((x + lx * c - ly * s) * U, (y + lx * s + ly * c) * U))
    poly(d, out, fill)


def footprint(d, cx, cy, scale, ang, fill):
    sole = [(0.50, 0.26), (0.80, 0.34), (0.88, 0.52), (0.72, 0.66), (0.66, 0.82),
            (0.70, 0.94), (0.50, 1.0), (0.30, 0.94), (0.30, 0.80), (0.22, 0.64),
            (0.14, 0.50), (0.22, 0.34)]
    poly(d, xf(chaikin(sole, 3), cx, cy, 0.6 * scale, 1.0 * scale, ang), fill)
    c, s = math.cos(ang), math.sin(ang)
    for tx, ty, r in [(0.19, 0.19, 0.068), (0.37, 0.10, 0.060), (0.55, 0.07, 0.054),
                      (0.72, 0.10, 0.048), (0.85, 0.19, 0.042)]:
        px, py = (tx - 0.5) * 0.6 * scale, (ty - 0.5) * scale
        disc(d, cx + px * c - py * s, cy + px * s + py * c, r * scale, fill)


def flame(d, cx, cy, h, outer, inner):
    body = [(0.50, 0.00), (0.60, 0.20), (0.76, 0.38), (0.84, 0.60), (0.78, 0.82),
            (0.62, 0.97), (0.50, 1.00), (0.38, 0.97), (0.22, 0.82), (0.16, 0.60),
            (0.24, 0.42), (0.36, 0.52), (0.40, 0.28)]
    poly(d, xf(chaikin(body, 3), cx, cy, 0.78 * h, h), outer)
    core = [(0.50, 0.38), (0.62, 0.56), (0.68, 0.74), (0.60, 0.90), (0.50, 0.95),
            (0.40, 0.90), (0.32, 0.74), (0.38, 0.58)]
    poly(d, xf(chaikin(core, 3), cx, cy + 0.12 * h, 0.5 * h, 0.62 * h), inner)


def crown(d, cx, cy, w, fill):
    pts = [(0, 1), (0, 0.30), (0.22, 0.58), (0.5, 0.05), (0.78, 0.58), (1, 0.30), (1, 1)]
    poly(d, xf(pts, cx, cy, w, 0.55 * w), fill)
    for tx, ty in [(0, 0.30), (0.5, 0.05), (1, 0.30)]:
        disc(d, cx + (tx - 0.5) * w, cy + (ty - 0.5) * 0.55 * w, 0.045 * w, fill)


def laurel(d, cx, cy, r, n, fill):
    """Karangan daun: dua cabang naik dari bawah, daunnya mengikuti lengkungan."""
    for side in (1, -1):
        for i in range(n):
            t = i / (n - 1)
            a = math.radians(84 - 125 * t)                  # 84 derajat = dasar, makin kecil = makin naik
            px, py = r * math.cos(a), r * math.sin(a) * 0.96
            tx, ty = math.sin(a), -math.cos(a)               # arah jalan sepanjang busur
            ox, oy = math.cos(a), math.sin(a)                # arah keluar dari pusat
            k = math.radians(38)
            dx = tx * math.cos(k) + ox * math.sin(k)
            dy = ty * math.cos(k) + oy * math.sin(k)
            ang = math.atan2(dx, -dy)
            leaf(d, cx + side * px, cy + py, 10.5 - 3.0 * t, 6.0 - 1.4 * t, side * ang, fill)


def sun(d, cx, cy, r, rays, fill):
    for i in range(rays):
        a = 2 * math.pi * i / rays
        p0 = (cx + math.cos(a) * r * 1.35, cy + math.sin(a) * r * 1.35)
        p1 = (cx + math.cos(a) * r * 1.95, cy + math.sin(a) * r * 1.95)
        thick_line(d, [p0, p1], r * 0.22, fill)
    disc(d, cx, cy, r, fill)


def dots_ring(d, cx, cy, r, n, rad, fill):
    for i in range(n):
        a = -math.pi / 2 + 2 * math.pi * i / n
        disc(d, cx + r * math.cos(a), cy + r * math.sin(a), rad, fill)


def sprout(d, x, base_y, h, fill, soil, lean=0.0):
    thick_line(d, [(x, base_y), (x + lean * 0.3, base_y - h * 0.5), (x + lean, base_y - h)], h * 0.08, fill)
    leaf(d, x + lean, base_y - h, h * 0.52, h * 0.30, math.radians(-52), fill)
    leaf(d, x + lean, base_y - h * 0.97, h * 0.62, h * 0.34, math.radians(50), fill)


# ----------------------------------------------------------------- lencana
def glyph_langkah(d, tint):
    footprint(d, 40, 56, 40, math.radians(-14), CREAM)
    footprint(d, 61, 44, 40, math.radians(12), mix(CREAM, tint, 0.10))
    sparkle(d, 27, 28, 4.5, WHITE)


def glyph_check10(d, tint):
    check(d, 50, 52, 36, 7.5, CREAM)
    sparkle(d, 71, 27, 4, WHITE)


def glyph_check100(d, tint):
    d.ellipse([27 * U, 29 * U, 73 * U, 75 * U], outline=mix(CREAM, tint, 0.2), width=int(3.2 * U))
    check(d, 50, 53, 28, 7, CREAM)
    for x, y, r in [(30, 24, 3.6), (70, 24, 3.6), (50, 20, 4.4)]:
        sparkle(d, x, y, r, WHITE)


def glyph_check500(d, tint):
    laurel(d, 50, 49, 27, 6, CREAM)
    check(d, 50, 51, 27, 6.5, CREAM)
    sparkle(d, 50, 19, 5.5, WHITE)


def glyph_flame(d, tint, size, side, crowned):
    if side:
        flame(d, 31, 58, size * 0.55, mix(CREAM, tint, 0.2), hexc("#FFD36B"))
        flame(d, 69, 58, size * 0.55, mix(CREAM, tint, 0.2), hexc("#FFD36B"))
    flame(d, 50, 53, size, CREAM, hexc("#FFC247"))
    if crowned:
        crown(d, 50, 23, 20, WHITE)


def glyph_perfect(d, tint, rays, n_dots):
    dots_ring(d, 50, 50, 31.5, n_dots, 1.9 if n_dots > 10 else 2.8, mix(CREAM, tint, 0.1))
    sun(d, 50, 50, 11.5, rays, CREAM)
    check(d, 50, 51, 11.5, 3.4, tint)


def glyph_bangkit(d, tint, count):
    soil = mix(tint, (20, 20, 20), 0.35)
    d.ellipse([22 * U, 66 * U, 78 * U, 80 * U], fill=soil)
    if count == 1:
        sprout(d, 50, 70, 36, CREAM, soil)
    else:
        sprout(d, 50, 70, 38, CREAM, soil)
        sprout(d, 33, 71, 24, mix(CREAM, tint, 0.15), soil, lean=-3)
        sprout(d, 67, 71, 24, mix(CREAM, tint, 0.15), soil, lean=3)
    sparkle(d, 70, 28, 4, WHITE)


BADGES = [
    ("langkah",     "#7CCB9B", "#2F7A55", glyph_langkah),
    ("centang_10",  "#6FD0CF", "#237F86", glyph_check10),
    ("centang_100", "#7FB2F0", "#2D62B5", glyph_check100),
    ("centang_500", "#A99AF0", "#5338B0", glyph_check500),
    ("streak_7",    "#FFC768", "#E0801F", lambda d, t: glyph_flame(d, t, 46, False, False)),
    ("streak_30",   "#FF9F5E", "#D9481F", lambda d, t: glyph_flame(d, t, 40, True, False)),
    ("streak_100",  "#FF7C70", "#B3202F", lambda d, t: glyph_flame(d, t, 38, True, True)),
    ("sempurna_7",  "#FFDC7A", "#C79A1E", lambda d, t: glyph_perfect(d, t, 8, 7)),
    ("sempurna_30", "#FFD04D", "#A8730F", lambda d, t: glyph_perfect(d, t, 16, 30)),
    ("bangkit_1",   "#9BDB8A", "#3C8A47", lambda d, t: glyph_bangkit(d, t, 1)),
    ("bangkit_3",   "#6FD3A5", "#1F7C63", lambda d, t: glyph_bangkit(d, t, 3)),
]


# ------------------------------------------------------------------ render
def medallion(light, dark):
    yy, xx = np.mgrid[0:S, 0:S].astype(np.float64)
    c = (S - 1) / 2.0
    dist = np.hypot(xx - c, yy - c)
    R_OUT, R_IN = S * 0.44, S * 0.395
    g = np.clip(np.hypot(xx - (c - 0.12 * S), yy - (c - 0.14 * S)) / (S * 0.62), 0, 1)[..., None]
    grad = np.array(light) * (1 - g) + np.array(dark) * g
    ring_t = np.clip((yy - c) / (S * 0.44) * 0.5 + 0.5, 0, 1)[..., None]       # terang di atas
    ring = np.array(mix(light, WHITE, 0.45)) * (1 - ring_t) + np.array(mix(dark, (0, 0, 0), 0.15)) * ring_t
    inner = np.clip(R_IN - dist, 0, 1)[..., None]
    rgb = grad * inner + ring * (1 - inner)
    alpha = np.clip(R_OUT - dist, 0, 1)
    img = np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8)
    return Image.fromarray(img, "RGBA")


def render(light_hex, dark_hex, glyph_fn, seed):
    light, dark = hexc(light_hex), hexc(dark_hex)
    base = Image.new("RGBA", (S, S), (0, 0, 0, 0))

    # Bayangan jatuh di bawah medalion.
    sh = Image.new("L", (S, S), 0)
    ImageDraw.Draw(sh).ellipse([S * 0.07, S * 0.09, S * 0.93, S * 0.95], fill=95)
    sh = sh.filter(ImageFilter.GaussianBlur(S * 0.02))
    base.alpha_composite(Image.merge("RGBA", [Image.new("L", (S, S), 0)] * 3 + [sh]))
    base.alpha_composite(medallion(light, dark))

    # Glyph, digambar besar lalu diperkecil.
    layer = Image.new("RGBA", (G, G), (0, 0, 0, 0))
    glyph_fn(ImageDraw.Draw(layer), mix(dark, (0, 0, 0), 0.1))
    layer = layer.resize((S, S), Image.LANCZOS)
    a = layer.split()[3]
    gs = a.filter(ImageFilter.GaussianBlur(S * 0.008))
    gs = ImageChops.offset(gs, 0, int(S * 0.010)).point(lambda v: int(v * 0.40))
    base.alpha_composite(Image.merge("RGBA", [Image.new("L", (S, S), 0)] * 3 + [gs]))
    base.alpha_composite(layer)

    # Butiran halus supaya gradasi tidak berpita setelah dikompres.
    arr = np.array(base).astype(np.float64)
    noise = np.random.default_rng(seed).normal(0, 1.4, (S, S, 1))
    arr[..., :3] = np.clip(arr[..., :3] + noise * (arr[..., 3:4] > 0), 0, 255)
    return Image.fromarray(arr.astype(np.uint8), "RGBA")


def main():
    os.makedirs(OUT, exist_ok=True)
    total = 0
    for i, (bid, light, dark, fn) in enumerate(BADGES):
        path = os.path.join(OUT, "badge_%s.webp" % bid)
        render(light, dark, fn, 200 + i).save(path, "WEBP", quality=92, method=6)
        size = os.path.getsize(path)
        total += size
        print("%-26s %6.0f KB" % (os.path.basename(path), size / 1e3))
    print("TOTAL %.2f MB" % (total / 1e6))


if __name__ == "__main__":
    main()
