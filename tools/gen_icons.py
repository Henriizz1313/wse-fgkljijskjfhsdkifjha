"""Erzeugt die Namens-Icons (Pixel-Schrift) für HenriizzMod: 16x16 Graustufen, wird im Spiel eingefärbt."""
import math, os, struct, sys, zlib, json

S = 24
U = 16  # Formen sind in 16er-Koordinaten beschrieben
SS = 4  # Kantenglättung beim Abtasten


def png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(v for p in px[y * w:(y + 1) * w] for v in p) for y in range(h))
    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def poly(pts):
    def f(x, y):
        inside = False
        j = len(pts) - 1
        for i in range(len(pts)):
            xi, yi = pts[i]; xj, yj = pts[j]
            if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
                inside = not inside
            j = i
        return inside
    return f


def circle(cx, cy, r):
    return lambda x, y: (x - cx) ** 2 + (y - cy) ** 2 <= r * r


def union(*fs):
    return lambda x, y: any(f(x, y) for f in fs)


def minus(a, b):
    return lambda x, y: a(x, y) and not b(x, y)


def star(cx, cy, r1, r2, n=5, rot=-math.pi / 2):
    return poly([(cx + math.cos(rot + i * math.pi / n) * (r1 if i % 2 == 0 else r2),
                  cy + math.sin(rot + i * math.pi / n) * (r1 if i % 2 == 0 else r2)) for i in range(2 * n)])


SHAPES = [
    ("Stern", star(8, 8.6, 7.6, 3.3)),
    ("Krone", union(poly([(1, 13), (1, 4.5), (4.5, 8), (8, 2.5), (11.5, 8), (15, 4.5), (15, 13)]))),
    ("Herz", union(circle(5, 6, 3.7), circle(11, 6, 3.7), poly([(1.5, 7.5), (14.5, 7.5), (8, 14.6)]))),
    ("Blitz", poly([(9.5, 0.6), (3, 9), (7.3, 9), (5.8, 15.4), (13, 6.5), (8.6, 6.5), (11, 0.6)])),
    ("Diamant", poly([(4, 2), (12, 2), (15.2, 6), (8, 15), (0.8, 6)])),
    ("Flamme", union(poly([(8, 0.5), (13, 7), (13.5, 11), (2.5, 11), (3, 7), (5, 8.5)]), circle(8, 10.5, 5))),
    ("Mond", minus(circle(8, 8, 7), circle(11.5, 5.5, 6))),
    ("Schwert", union(poly([(13.6, 1), (15, 2.4), (6, 11.4), (4.6, 10)]), poly([(2.5, 9), (7, 13.5), (6, 14.5), (1.5, 10)]),
                      poly([(1, 13.3), (3.3, 11), (5, 12.7), (2.7, 15)]))),
    ("Totenkopf", minus(union(circle(8, 7, 6.2), poly([(4.5, 10), (11.5, 10), (11, 15), (5, 15)])),
                        union(circle(5.6, 7.5, 1.7), circle(10.4, 7.5, 1.7), poly([(8, 10), (7, 12), (9, 12)]),
                              poly([(6.6, 13.6), (7.2, 13.6), (7.2, 15.2), (6.6, 15.2)]), poly([(8.8, 13.6), (9.4, 13.6), (9.4, 15.2), (8.8, 15.2)])))),
    ("Schild", poly([(2, 1.5), (14, 1.5), (14, 7.5), (8, 15), (2, 7.5)])),
]


def render(fn0, glow=True):
    # Form verkleinert in die Mitte, damit rundherum Platz für den Leucht-Schein bleibt
    K = 0.72
    O = (S - S * K) / 2
    fn = lambda x, y: fn0((x - O) / K * U / S, (y - O) / K * U / S)
    cov = [[0.0] * S for _ in range(S)]
    for y in range(S):
        for x in range(S):
            n = 0
            for sy in range(SS):
                for sx in range(SS):
                    if fn(x + (sx + 0.5) / SS, y + (sy + 0.5) / SS):
                        n += 1
            cov[y][x] = n / (SS * SS)
    inside = [[cov[y][x] >= 0.5 for x in range(S)] for y in range(S)]
    out = [(0, 0, 0, 0)] * (S * S)
    R = 4.2
    for y in range(S):
        for x in range(S):
            if inside[y][x]:
                edge = any(not (0 <= x + dx < S and 0 <= y + dy < S and inside[y + dy][x + dx])
                           for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                v = 255 - (x + y) * 1.6
                if edge:
                    up = not (y > 0 and inside[y - 1][x]) or not (x > 0 and inside[y][x - 1])
                    v = 255 if up else 185
                out[y * S + x] = (int(v), int(v), int(v), 255)
            else:
                best = R + 1
                for yy in range(S):
                    for xx in range(S):
                        if inside[yy][xx]:
                            d = math.hypot(xx - x, yy - y)
                            if d < best:
                                best = d
                if best <= 1.0:
                    out[y * S + x] = (70, 70, 70, 255)  # dunkle Kontur
                elif glow and best <= R:
                    a = 160 * (1 - (best - 1) / (R - 0.5)) ** 1.6
                    out[y * S + x] = (255, 255, 255, int(max(0, a)))
    return out


def main(root):
    tex = os.path.join(root, "textures", "font")
    os.makedirs(tex, exist_ok=True)
    os.makedirs(os.path.join(root, "font"), exist_ok=True)
    # Zeile 1: mit Leucht-Schein (U+E100...), Zeile 2: ohne (U+E120...)
    w = S * len(SHAPES)
    sheet = [(0, 0, 0, 0)] * (w * S * 2)
    for row, glow in ((0, True), (1, False)):
        for i, (_, fn) in enumerate(SHAPES):
            g = render(fn, glow)
            for y in range(S):
                for x in range(S):
                    sheet[(row * S + y) * w + i * S + x] = g[y * S + x]
    png(os.path.join(tex, "name_icons.png"), w, S * 2, sheet)
    chars = ["".join(chr(base + i) for i in range(len(SHAPES))) for base in (0xE100, 0xE120)]
    with open(os.path.join(root, "font", "name_icons.json"), "w", encoding="utf-8") as f:
        json.dump({"providers": [{"type": "bitmap", "file": "henrysmod:font/name_icons.png", "ascent": 9, "height": 11,
                                  "chars": chars}]}, f, ensure_ascii=True, indent=2)
    print("fertig", len(SHAPES))


if __name__ == "__main__":
    main(sys.argv[1])
