"""
Erzeugt alle Cosmetic-Texturen der HenriizzMod (ohne Pillow).

Capes:  <id>.png       Basis, FRAMES Bilder untereinander (Animation)
        <id>_glow.png  Leucht-Ebene, schwarz = kein Leuchten (wird im Spiel additiv gezeichnet)
Flügel: <id>.png und <id>_glow.png, ein Bild, rechter Flügel, Ansatz links bei (2, 80)

Aufruf: python tools/gen_cosmetics.py src/main/resources/assets/henrysmod/textures/cosmetic
"""
import math, os, random, struct, sys, zlib

OUT = sys.argv[1]
ONLY = sys.argv[2] if len(sys.argv) > 2 else None
os.makedirs(OUT, exist_ok=True)

CW, CH, FRAMES = 120, 192, 8
WS = 128


# ---------------------------------------------------------------- PNG
def save(name, w, h, px):
    rows = []
    for y in range(h):
        row = bytearray(b"\x00")
        for p in px[y * w:(y + 1) * w]:
            row += bytes((max(0, min(255, int(p[0]))), max(0, min(255, int(p[1]))), max(0, min(255, int(p[2]))),
                          max(0, min(255, int(p[3])))))
        rows.append(bytes(row))
    raw = b"".join(rows)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) \
        + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    with open(os.path.join(OUT, name + ".png"), "wb") as f:
        f.write(data)
    with open(os.path.join(OUT, name + ".png.mcmeta"), "w") as f:
        smooth = "true" if name.startswith(("cape_", "wings_")) else "false"
        f.write('{"texture":{"blur":%s,"clamp":true}}' % smooth)


# ---------------------------------------------------------------- Helfer
def glow_px(g, boost=1.0):
    """Leucht-Pixel mit Transparenz: Helligkeit = Deckkraft, Farbe auf volle Helligkeit normiert."""
    m = max(g[0], g[1], g[2])
    if m <= 1:
        return (0, 0, 0, 0)
    a = min(255, m * boost)
    return (g[0] * 255 / m, g[1] * 255 / m, g[2] * 255 / m, a)


def clamp(v, a=0.0, b=1.0):
    return a if v < a else b if v > b else v


def mix(a, b, t):
    t = clamp(t)
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)


def add(a, b, k=1.0):
    return (a[0] + b[0] * k, a[1] + b[1] * k, a[2] + b[2] * k)


def scale(c, k):
    return (c[0] * k, c[1] * k, c[2] * k)


def grad(stops, t):
    t = clamp(t)
    for i in range(len(stops) - 1):
        t0, c0 = stops[i]
        t1, c1 = stops[i + 1]
        if t <= t1:
            return mix(c0, c1, (t - t0) / (t1 - t0) if t1 > t0 else 0)
    return stops[-1][1]


def hexc(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255)


class Noise:
    """Glatte, kachelbare Wertrauschen-Funktion."""

    def __init__(self, seed, n=32):
        r = random.Random(seed)
        self.n = n
        self.g = [[r.random() for _ in range(n)] for _ in range(n)]

    def __call__(self, x, y):
        n = self.n
        x0, y0 = math.floor(x), math.floor(y)
        fx, fy = x - x0, y - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        x0 %= n
        y0 %= n
        x1, y1 = (x0 + 1) % n, (y0 + 1) % n
        g = self.g
        a = g[y0][x0] + (g[y0][x1] - g[y0][x0]) * fx
        b = g[y1][x0] + (g[y1][x1] - g[y1][x0]) * fx
        return a + (b - a) * fy

    def fbm(self, x, y, oct=4):
        v, amp, f, tot = 0.0, 0.5, 1.0, 0.0
        for _ in range(oct):
            v += self(x * f, y * f) * amp
            tot += amp
            amp *= 0.5
            f *= 2.03
        return v / tot


def in_poly(x, y, pts):
    inside = False
    j = len(pts) - 1
    for i in range(len(pts)):
        xi, yi = pts[i]
        xj, yj = pts[j]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
            inside = not inside
        j = i
    return inside


def seg_dist(px, py, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    l2 = dx * dx + dy * dy
    t = 0 if l2 == 0 else clamp(((px - ax) * dx + (py - ay) * dy) / l2)
    qx, qy = ax + dx * t, ay + dy * t
    return math.hypot(px - qx, py - qy), t


def poly_dist(x, y, pts, closed=True):
    best = 1e9
    n = len(pts)
    for i in range(n if closed else n - 1):
        a, b = pts[i], pts[(i + 1) % n]
        d, _ = seg_dist(x, y, a[0], a[1], b[0], b[1])
        best = min(best, d)
    return best


BLACK = (0, 0, 0)


# ---------------------------------------------------------------- Capes
def make_cape(cid, fn):
    base = []
    glow = []
    for f in range(FRAMES):
        t = f / FRAMES
        for y in range(CH):
            for x in range(CW):
                b, g = fn(x, y, t)
                # Rand: dunkle Kante, wirkt wie Stoffsaum
                if x < 2 or y < 2 or x >= CW - 2 or y >= CH - 2:
                    b = scale(b, 0.55)
                base.append((b[0], b[1], b[2], 255))
                glow.append(glow_px(g))
    save(cid, CW, CH * FRAMES, base)
    save(cid + "_glow", CW, CH * FRAMES, glow)
    print("cape", cid)


def bolt_poly(cx, top, s):
    pts = [(10, 0), (-6, 22), (3, 22), (-10, 50), (14, 16), (4, 16), (16, 0)]
    return [(cx + (px - 3) * s, top + py * s) for px, py in pts]


def cape_neon(cid, col, seed):
    col = hexc(col)
    nz = Noise(seed)
    bolt = bolt_poly(CW / 2, 26, 1.5)

    def fn(x, y, t):
        smoke = nz.fbm(x / 26.0, y / 26.0 + t * 4, 4)
        b = mix((8, 8, 12), scale(col, 0.28), clamp((smoke - 0.45) * 2.2))
        g = BLACK
        # leuchtender Rahmen
        d = min(x - 5, y - 5, CW - 6 - x, CH - 6 - y)
        flick = 0.75 + 0.25 * math.sin(t * math.pi * 2 * 2 + nz(y / 9.0, 3.3) * 6)
        if d >= -1:
            e = math.exp(-abs(d) / 1.3) * flick
            g = add(g, col, e)
            b = mix(b, mix(col, (255, 255, 255), 0.5), e)
        # Blitz
        bd = poly_dist(x, y, bolt)
        ins = in_poly(x, y, bolt)
        bf = 0.65 + 0.35 * abs(math.sin(t * math.pi * 2 * 3))
        if ins:
            b = mix((255, 255, 255), col, 0.25)
            g = add(g, mix(col, (255, 255, 255), 0.6), bf)
        else:
            e = math.exp(-bd / 4.0) * bf
            g = add(g, col, e)
            b = mix(b, col, e * 0.6)
        # Funken im Rauch
        sp = nz(x / 3.0 + 50, y / 3.0 - t * 32)
        if sp > 0.86:
            k = (sp - 0.86) / 0.14
            g = add(g, col, k)
            b = mix(b, col, k)
        return b, g

    make_cape(cid, fn)


def cape_galaxy(cid):
    r = random.Random(cid)
    stars = [(r.uniform(4, CW - 4), r.uniform(4, CH - 4), r.random(), r.random()) for _ in range(70)]
    nz = Noise(7)

    def fn(x, y, t):
        cx, cy = CW / 2, CH * 0.45
        dx, dy = x - cx, y - cy
        rr = math.hypot(dx, dy) / 70.0
        a = math.atan2(dy, dx)
        arm = math.sin(a * 2 - rr * 7 + t * math.pi * 2) * 0.5 + 0.5
        dens = arm * math.exp(-rr * 1.4) + nz.fbm(x / 30.0, y / 30.0, 3) * 0.25
        b = grad([(0, (6, 4, 22)), (0.35, (40, 20, 90)), (0.65, (150, 70, 200)), (1, (255, 200, 255))], dens)
        g = scale(b, clamp(dens - 0.45) * 1.6)
        for sx, sy, s, ph in stars:
            d = math.hypot(x - sx, y - sy)
            if d < 2.2:
                tw = 0.5 + 0.5 * math.sin((t + ph) * math.pi * 2)
                k = (1 - d / 2.2) * (0.4 + 0.6 * tw)
                b = mix(b, (255, 255, 255), k)
                g = add(g, (255, 240, 255), k * 0.8)
        return b, g

    make_cape(cid, fn)


def cape_ocean(cid):
    r = random.Random(cid)
    bubbles = [(r.uniform(8, CW - 8), r.uniform(0, CH), r.uniform(1.2, 2.8), r.random()) for _ in range(18)]
    nz = Noise(11)

    def fn(x, y, t):
        b = grad([(0, (60, 200, 235)), (0.4, (20, 110, 190)), (1, (6, 25, 70))], y / CH)
        caust = nz.fbm(x / 18.0 + t * 2, y / 18.0 + math.sin(t * math.pi * 2) * 0.6, 3)
        lines = math.exp(-abs(caust - 0.5) * 40) * (1 - y / CH)
        b = mix(b, (200, 250, 255), lines * 0.8)
        g = scale((80, 220, 255), lines * 0.7)
        # Sandboden mit Riff
        floor = CH - 26 + 5 * math.sin(x / 9.0)
        if y > floor:
            b = mix((200, 170, 110), (120, 90, 60), (y - floor) / 26)
            if nz(x / 5.0, 9) > 0.7:
                b = (230, 90, 120)
        for bx, by0, rad, ph in bubbles:
            by = (by0 - t * CH) % CH
            d = math.hypot(x - bx, y - by)
            if abs(d - rad) < 0.8:
                b = mix(b, (230, 255, 255), 0.85)
                g = add(g, (120, 230, 255), 0.5)
        return b, g

    make_cape(cid, fn)


def cape_inferno(cid):
    nz = Noise(23)

    def fn(x, y, t):
        h = 1 - y / CH
        n = nz.fbm(x / 16.0, y / 16.0 + t * 8, 4)
        heat = clamp((n * 1.15 - h * 0.95 - 0.12) * 1.9)
        b = grad([(0, (18, 4, 4)), (0.3, (120, 15, 5)), (0.6, (240, 90, 10)), (0.85, (255, 200, 60)), (1, (255, 250, 210))], heat)
        g = scale(b, clamp(heat - 0.35) * 1.4)
        # Glutfunken
        sp = nz(x / 2.5 + 30, y / 2.5 + t * 48)
        if sp > 0.9 and h < 0.85:
            k = (sp - 0.9) / 0.1
            b = mix(b, (255, 220, 120), k)
            g = add(g, (255, 160, 40), k)
        return b, g

    make_cape(cid, fn)


def cape_sakura(cid):
    r = random.Random(cid)
    petals = [(r.uniform(0, CW), r.uniform(0, CH), r.random(), r.uniform(2.0, 3.2)) for _ in range(26)]
    nz = Noise(5)
    branch = [(CW + 4, 30), (80, 46), (58, 52), (34, 70), (14, 74)]
    twig = [(80, 46), (70, 24), (60, 14)]

    def fn(x, y, t):
        b = grad([(0, (255, 232, 240)), (0.6, (250, 190, 215)), (1, (225, 140, 180))], y / CH)
        g = BLACK
        # Mond
        dm = math.hypot(x - 32, y - 28)
        if dm < 14:
            b = mix(b, (255, 255, 240), 0.9)
            g = add(g, (255, 220, 230), 0.25)
        # Ast
        db = min(poly_dist(x, y, branch, False) - (4.5 - x / CW * 2), poly_dist(x, y, twig, False) - 1.6)
        if db < 0:
            b = (70, 35, 40)
        # Blüten am Ast
        blossom = nz(x / 4.0, y / 4.0)
        if db < 9 and blossom > 0.55 and db >= 0:
            b = mix((255, 150, 190), (255, 230, 240), blossom)
            g = add(g, (255, 120, 170), 0.15)
        # fallende Blätter
        for px0, py0, ph, s in petals:
            py = (py0 + t * CH) % CH
            px = px0 + math.sin((t + ph) * math.pi * 2) * 6
            dx, dy = x - px, y - py
            if (dx / s) ** 2 + (dy / (s * 0.6)) ** 2 < 1:
                b = (255, 130, 175)
                g = add(g, (255, 100, 160), 0.35)
        return b, g

    make_cape(cid, fn)


def cape_snow(cid):
    r = random.Random(cid)
    cells = [(r.uniform(0, CW), r.uniform(0, CH)) for _ in range(22)]
    flakes = [(r.uniform(0, CW), r.uniform(0, CH), r.uniform(1.0, 2.2)) for _ in range(40)]

    def flake_big(x, y, cx, cy, rad):
        dx, dy = x - cx, y - cy
        d = math.hypot(dx, dy)
        if d > rad:
            return 0
        a = (math.atan2(dy, dx) + math.pi) % (math.pi / 3)
        a = min(a, math.pi / 3 - a)
        return 1 if d * math.sin(a) < 1.3 or d < 3 else 0

    def fn(x, y, t):
        b = grad([(0, (180, 230, 255)), (0.5, (70, 150, 230)), (1, (20, 60, 150))], y / CH)
        # Eisrisse (Voronoi-Kanten)
        ds = sorted(math.hypot(x - cx, y - cy) for cx, cy in cells)
        edge = ds[1] - ds[0]
        pulse = 0.6 + 0.4 * math.sin(t * math.pi * 2)
        g = BLACK
        if edge < 2.2:
            k = (1 - edge / 2.2)
            b = mix(b, (235, 250, 255), k)
            g = add(g, (150, 220, 255), k * pulse)
        if flake_big(x, y, CW / 2, CH * 0.42, 26):
            b = (245, 252, 255)
            g = add(g, (200, 240, 255), 0.6 + 0.4 * pulse)
        for fx, fy0, s in flakes:
            fy = (fy0 + t * CH * 0.5 * s) % CH
            if math.hypot(x - fx, y - fy) < s:
                b = (255, 255, 255)
                g = add(g, (180, 230, 255), 0.5)
        return b, g

    make_cape(cid, fn)


def cape_matrix(cid):
    r = random.Random(cid)
    cols = [(r.random(), r.uniform(0.6, 1.4)) for _ in range(CW // 6 + 1)]
    glyph = Noise(99, 64)

    def fn(x, y, t):
        b = (4, 10, 6)
        g = BLACK
        ci = x // 6
        ph, sp = cols[ci]
        head = ((ph + t * sp) % 1.0) * (CH + 60) - 30
        cell_y = y // 7
        on = glyph(ci * 1.7, cell_y * 1.3 + math.floor(t * 8) * 0.37) > 0.45 and (x % 6) in (1, 2, 3, 4) and (y % 7) < 6
        dist = head - y
        if on and dist >= 0:
            k = math.exp(-dist / 40.0)
            c = (190, 255, 200) if dist < 7 else (40, 230, 90)
            b = mix(b, c, k)
            g = add(g, (40, 255, 100), k * 0.9)
        return b, g

    make_cape(cid, fn)


def cape_plasma(cid, c1, c2, bright):
    nz = Noise(sum(map(ord, cid)))
    c1, c2 = hexc(c1), hexc(c2)

    def fn(x, y, t):
        a = nz.fbm(x / 22.0 + math.cos(t * math.pi * 2) * 0.8, y / 22.0 + math.sin(t * math.pi * 2) * 0.8, 5)
        vein = math.exp(-abs(a - 0.5) * 30)
        b = mix(c1, c2, a * 0.6)
        b = mix(b, bright and (255, 255, 255) or c2, vein * 0.9)
        g = scale(c2 if not bright else (255, 255, 255), vein * 0.8)
        d = min(x - 4, y - 4, CW - 5 - x, CH - 5 - y)
        e = math.exp(-abs(d) / 1.5)
        g = add(g, c2, e * 0.9)
        b = mix(b, c2, e * 0.7)
        return b, g

    make_cape(cid, fn)


def cape_aurora(cid):
    r = random.Random(cid)
    stars = [(r.uniform(0, CW), r.uniform(0, CH * 0.7)) for _ in range(30)]

    def fn(x, y, t):
        b = grad([(0, (4, 8, 26)), (1, (10, 30, 50))], y / CH)
        ph = t * math.pi * 2
        band1 = math.exp(-((y - 70 - math.sin(x * 0.08 + ph) * 18) ** 2) / 140)
        band2 = math.exp(-((y - 110 - math.cos(x * 0.06 - ph) * 14) ** 2) / 90)
        b = mix(b, (60, 255, 170), band1 * 0.85)
        b = mix(b, (160, 90, 255), band2 * 0.75)
        g = add(scale((60, 255, 170), band1 * 0.8), (160, 90, 255), band2 * 0.7)
        for sx, sy in stars:
            if math.hypot(x - sx, y - sy) < 1.1:
                b = (255, 255, 255)
        if y > CH - 30 + 6 * math.sin(x / 11.0):
            b = (6, 14, 20)
            g = BLACK
        return b, g

    make_cape(cid, fn)


def cape_ghost(cid):
    nz = Noise(3)

    def fn(x, y, t):
        b = grad([(0, (6, 28, 38)), (1, (2, 10, 16))], y / CH)
        g = BLACK
        d = min(x - 4, y - 4, CW - 5 - x, CH - 5 - y)
        e = math.exp(-abs(d) / 1.6)
        b = mix(b, (60, 220, 255), e * 0.8)
        g = add(g, (40, 200, 255), e * 0.8)
        bob = math.sin(t * math.pi * 2) * 5
        cx, cy = CW / 2, 80 + bob
        dx, dy = x - cx, y - cy
        body = (dx / 26) ** 2 + (dy / 30) ** 2 < 1 and dy < 4
        skirt = abs(dx) < 26 and 0 <= dy < 30 - 6 * abs(math.sin(dx / 5.0 + t * math.pi * 2))
        if body or skirt:
            b = (240, 250, 255)
            g = add(g, (120, 200, 230), 0.25)
            for ex in (-10, 10):
                if math.hypot(x - (cx + ex), y - (cy - 6)) < 5:
                    b = (90, 230, 255)
                    g = add(g, (90, 230, 255), 1.0)
            if abs(dx) < 9 and 4 < dy < 9 and dy > 4 + (dx / 9) ** 2 * 3:
                b = (40, 50, 70)
        # Leuchtring darunter
        rr = ((x - cx) / 30) ** 2 + ((y - 150) / 6) ** 2
        if abs(rr - 1) < 0.18:
            k = 1 - abs(rr - 1) / 0.18
            b = mix(b, (90, 220, 255), k)
            g = add(g, (60, 200, 255), k * (0.6 + 0.4 * math.sin(t * math.pi * 4)))
        return b, g

    make_cape(cid, fn)


def cape_pumpkin(cid):
    nz = Noise(31)

    def fn(x, y, t):
        smoke = nz.fbm(x / 20.0, y / 20.0 - t * 3, 4)
        b = mix((6, 3, 2), (40, 12, 4), smoke)
        flick = 0.7 + 0.3 * math.sin(t * math.pi * 2 * 3 + 1) * math.sin(t * math.pi * 2 * 5)
        g = BLACK
        cx, cy = CW / 2, 92
        eyes = [[(cx - 30, cy - 10), (cx - 8, cy - 22), (cx - 8, cy - 4)], [(cx + 30, cy - 10), (cx + 8, cy - 22), (cx + 8, cy - 4)]]
        lit = any(in_poly(x, y, e) for e in eyes)
        dx = x - cx
        mouth = abs(dx) < 36 and (y - cy - 16) > (dx / 36) ** 2 * -2 and (y - cy - 16) < 14 - (dx / 36) ** 2 * 14 \
            and not (abs(((dx + 36) % 18) - 9) < 3 and (y - cy - 16) < 5)
        if lit or mouth:
            b = mix((255, 140, 20), (255, 230, 120), flick - 0.4)
            g = add(g, (255, 120, 10), flick)
        else:
            dd = min(abs(y - cy - 22), 40)
            g = add(g, (255, 90, 0), math.exp(-dd / 18.0) * 0.25 * flick)
        return b, g

    make_cape(cid, fn)


def cape_ender(cid):
    r = random.Random(cid)
    layers = [[(r.uniform(0, CW), r.uniform(0, CH), r.choice([(140, 255, 200), (180, 120, 255), (120, 200, 255)])) for _ in range(40)] for _ in range(3)]

    def fn(x, y, t):
        b = (6, 6, 14)
        g = BLACK
        for li, stars in enumerate(layers):
            sp = (li + 1) * 0.5
            for sx, sy0, c in stars:
                sy = (sy0 + t * CH * sp) % CH
                d = math.hypot(x - sx, y - sy)
                if d < 1.4 + li * 0.4:
                    k = 1 - d / (1.4 + li * 0.4)
                    b = mix(b, c, k)
                    g = add(g, c, k * 0.9)
        d = min(x - 4, y - 4, CW - 5 - x, CH - 5 - y)
        e = math.exp(-abs(d) / 2.0)
        b = mix(b, (60, 20, 90), e)
        return b, g

    make_cape(cid, fn)


def cape_rainbow(cid):
    def fn(x, y, t):
        h = ((x + y) / 160.0 - t) % 1.0
        i = int(h * 6)
        f = h * 6 - i
        q = 1 - f
        c = [(1, f, 0), (q, 1, 0), (0, 1, f), (0, q, 1), (f, 0, 1), (1, 0, q)][i % 6]
        b = (c[0] * 255, c[1] * 255, c[2] * 255)
        stripe = 0.5 + 0.5 * math.sin((x - y) / 5.0)
        b = mix(b, (255, 255, 255), stripe * 0.15)
        return b, scale(b, 0.35)

    make_cape(cid, fn)


def cape_henriizz(cid):
    def fn(x, y, t):
        b = grad([(0, (20, 10, 40)), (1, (6, 4, 16))], y / CH)
        g = BLACK
        pulse = 0.6 + 0.4 * math.sin(t * math.pi * 2)
        cx, cy = CW / 2, CH / 2
        # Buchstabe H
        hx, hy = abs(x - cx), y - cy
        inH = (16 <= hx <= 26 and abs(hy) <= 40) or (hx <= 16 and abs(hy) <= 5)
        dH = 99
        for (ax, ay, bx, by) in [(cx - 21, cy - 40, cx - 21, cy + 40), (cx + 21, cy - 40, cx + 21, cy + 40), (cx - 21, cy, cx + 21, cy)]:
            d, _ = seg_dist(x, y, ax, ay, bx, by)
            dH = min(dH, d)
        col = mix((170, 80, 255), (60, 230, 255), (y - cy + 40) / 80)
        if inH:
            b = mix(col, (255, 255, 255), 0.4)
            g = add(g, col, pulse)
        else:
            k = math.exp(-max(0, dH - 5) / 5.0) * pulse
            b = mix(b, col, k * 0.5)
            g = add(g, col, k * 0.6)
        # umkreisende Punkte
        for i in range(6):
            a = t * math.pi * 2 + i * math.pi / 3
            px, py = cx + math.cos(a) * 44, cy + math.sin(a) * 66
            d = math.hypot(x - px, y - py)
            if d < 3:
                b = (255, 255, 255)
                g = add(g, (200, 150, 255), 1 - d / 3)
        return b, g

    make_cape(cid, fn)


def cape_sunflower(cid):
    def fn(x, y, t):
        b = grad([(0, (255, 248, 225)), (1, (240, 225, 185))], y / CH)
        g = BLACK
        sway = math.sin(t * math.pi * 2) * 4
        cx, cy = CW / 2 + sway, 70
        # Stiel und Blätter
        sx = CW / 2 + sway * (1 - (y - cy) / (CH - cy)) if y > cy else cx
        if abs(x - sx) < 2.5 and y > cy:
            b = (80, 140, 50)
        for lx, ly, side in [(CW / 2, 125, -1), (CW / 2, 145, 1)]:
            dx, dy = x - (lx + side * 14), y - ly
            if (dx / 14) ** 2 + (dy / 6) ** 2 < 1:
                b = (100, 170, 60)
        d = math.hypot(x - cx, y - cy)
        a = math.atan2(y - cy, x - cx)
        petal = 30 + 6 * abs(math.cos(a * 8))
        if d < petal:
            b = mix((255, 200, 30), (255, 230, 90), (d - 14) / 16)
        if d < 15:
            b = mix((90, 50, 20), (50, 25, 10), d / 15)
            if (int(x) + int(y)) % 3 == 0:
                b = (120, 70, 30)
        if 15 <= d < petal:
            g = add(g, (255, 180, 20), 0.15)
        return b, g

    make_cape(cid, fn)


def cape_synth(cid):
    def fn(x, y, t):
        hor = 104
        if y < hor:
            b = grad([(0, (20, 0, 50)), (1, (180, 40, 140))], y / hor)
            g = BLACK
            d = math.hypot(x - CW / 2, y - 80)
            if d < 30 and not (y > 74 and (y % 6) < 2):
                b = mix((255, 220, 80), (255, 60, 150), (y - 50) / 60)
                g = add(g, (255, 100, 120), 0.6)
        else:
            b = (14, 0, 30)
            g = BLACK
            z = (y - hor + 1)
            depth = 300.0 / z
            line_y = (depth + t * 10) % 10 < 0.9 * (z / 40 + 0.3)
            px = (x - CW / 2) * depth / 40
            line_x = abs(px - round(px)) < 0.04 * depth / 2 + 0.03
            if line_y or line_x:
                b = (255, 60, 220)
                g = add(g, (255, 40, 200), 0.9)
        return b, g

    make_cape(cid, fn)


# ---------------------------------------------------------------- Flügel
ROOT = (2, 80)


def wing_out(wid, base_fn, glow_fn=None, outline=(0, 0, 0)):
    px = [None] * (WS * WS)
    gl = [(0, 0, 0, 0)] * (WS * WS)
    for y in range(WS):
        for x in range(WS):
            c = base_fn(x + 0.5, y + 0.5)
            px[y * WS + x] = c
            if glow_fn and c is not None:
                g = glow_fn(x + 0.5, y + 0.5)
                gl[y * WS + x] = glow_px(g, 1.3)
    out = []
    for y in range(WS):
        for x in range(WS):
            c = px[y * WS + x]
            if c is None:
                edge = False
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < WS and 0 <= ny < WS and px[ny * WS + nx] is not None:
                        edge = True
                        break
                out.append((outline[0], outline[1], outline[2], 255) if edge else (0, 0, 0, 0))
            else:
                out.append((c[0], c[1], c[2], c[3] if len(c) > 3 else 255))
    save(wid, WS, WS, out)
    # Farbe des Scheins: Durchschnitt der hellen Flügelpixel, aufgehellt
    cols = [c[:3] for c in px if c is not None]
    cols.sort(key=lambda c: -(c[0] + c[1] + c[2]))
    top = cols[:max(1, len(cols) // 3)]
    hc = tuple(sum(c[i] for c in top) / len(top) for i in range(3))
    m = max(hc) or 1
    hc = (hc[0] * 255 / m, hc[1] * 255 / m, hc[2] * 255 / m)
    R = 7
    mask = [c is not None for c in px]
    for y in range(WS):
        for x in range(WS):
            if mask[y * WS + x]:
                continue
            best = R + 1
            for dy in range(-R, R + 1):
                yy = y + dy
                if yy < 0 or yy >= WS:
                    continue
                for dx in range(-R, R + 1):
                    xx = x + dx
                    if 0 <= xx < WS and mask[yy * WS + xx]:
                        d = math.hypot(dx, dy)
                        if d < best:
                            best = d
            if best <= R:
                a = 170 * (1 - best / (R + 1)) ** 1.6
                gl[y * WS + x] = (hc[0], hc[1], hc[2], a)
    save(wid + "_glow", WS, WS, gl)
    print("wing", wid)


def feather_wing(wid, c_root, c_tip, c_edge, glow=None, long=1.0, sweep=0.0, outline=(30, 30, 40), ragged=0.0, alpha=255):
    """Gefiederter Flügel: Armknochen-Bogen, darunter drei Reihen Federn."""
    bone = [(ROOT[0] + 4, ROOT[1] - 6), (38, 44 - sweep * 12), (76, 28 - sweep * 16), (108, 30 - sweep * 20)]
    feathers = []  # (ax, ay, bx, by, width, row)
    for row, (count, lenmul, wmul) in enumerate([(11, 1.0, 1.0), (9, 0.62, 1.05), (7, 0.34, 1.15)]):
        for i in range(count):
            u = (i + 0.5) / count
            # Punkt auf dem Knochen
            seg = min(2, int(u * 3))
            lu = u * 3 - seg
            ax = bone[seg][0] + (bone[seg + 1][0] - bone[seg][0]) * lu
            ay = bone[seg][1] + (bone[seg + 1][1] - bone[seg][1]) * lu
            ln = (28 + 58 * u) * lenmul * long
            if ragged:
                ln *= 1 - ragged * random.Random(wid + str(row * 100 + i)).random()
            ang = math.radians(97 - 42 * u - sweep * 22)
            bx, by = ax + math.cos(ang) * ln, ay + math.sin(ang) * ln
            bx, by = min(bx, 123.0), min(by, 124.0)
            feathers.append((ax, ay, bx, by, (4.2 + 2.5 * u) * wmul, row, u))

    def base(x, y):
        col = None
        for (ax, ay, bx, by, w, row, u) in feathers:  # Reihe 0 zuerst (hinten), dann vorne drüber
            d, tt = seg_dist(x, y, ax, ay, bx, by)
            ww = w * (0.55 + 0.45 * math.sin(math.pi * clamp(tt * 0.92 + 0.08)))
            if d < ww:
                c = mix(c_root, c_tip, tt * (0.6 + 0.4 * (1 - row / 2)))
                shade = 0.82 + 0.18 * (1 - d / ww)
                if d > ww - 1.2:
                    c = mix(c, c_edge, 0.8)
                if abs(d) < 0.5 and tt < 0.85:
                    c = mix(c, c_edge, 0.35)  # Federkiel
                c = scale(c, shade * (0.88 + 0.12 * row))
                if ragged and tt > 0.7 and int(d * 3 + tt * 17) % 4 == 0:
                    continue  # ausgefranste Federspitzen
                col = c if alpha >= 255 else (c[0], c[1], c[2], alpha * (0.55 + 0.45 * tt))
        d, _ = seg_dist(x, y, bone[0][0], bone[0][1], bone[1][0], bone[1][1])
        d = min(d, seg_dist(x, y, bone[1][0], bone[1][1], bone[2][0], bone[2][1])[0], seg_dist(x, y, bone[2][0], bone[2][1], bone[3][0], bone[3][1])[0])
        if d < 4.5:
            col = mix(c_root, (255, 255, 255), 0.15) if d < 3.3 else c_edge
        return col

    def gl(x, y):
        if not glow:
            return BLACK
        c = base(x, y)
        if c is None:
            return BLACK
        lum = (c[0] + c[1] + c[2]) / 765
        return scale(hexc(glow), lum * 0.7)

    wing_out(wid, base, gl, outline)


def dragon_wing(wid, membrane1, membrane2, bone_c, glow_bones=None, glow_mem=None, spikes=True, tattered=False):
    holes = Noise(len(wid) * 7, 16)
    elbow = (46, 34)
    tip = (120, 8)
    fingers = [(124, 58), (104, 96), (74, 118), (42, 116)]
    low = (8, 100)
    outline = [ROOT, elbow, tip] + fingers + [low]

    def scallop(x, y):
        # Einbuchtungen zwischen den Fingerspitzen
        pts = [tip] + fingers + [low]
        for i in range(len(pts) - 1):
            a, b = pts[i], pts[i + 1]
            mx, my = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2
            r = math.hypot(b[0] - a[0], b[1] - a[1]) * 0.32
            if math.hypot(x - mx, y - my) < r:
                return True
        return False

    bones = [(ROOT, elbow, 4.0), (elbow, tip, 3.0)] + [(elbow, f, 2.2) for f in fingers]

    def base(x, y):
        bd = 99
        for a, b, w in bones:
            d, tt = seg_dist(x, y, a[0], a[1], b[0], b[1])
            bd = min(bd, d - w * (1 - 0.4 * tt))
        if bd < 0:
            return mix(bone_c, (255, 255, 255), 0.25) if bd < -1.2 else scale(bone_c, 0.7)
        if spikes:
            for sx, sy in [(elbow[0] - 2, elbow[1] - 6), (tip[0] - 3, tip[1] - 3)]:
                if math.hypot(x - sx, y - sy) < 3.2:
                    return bone_c
        if in_poly(x, y, outline) and not scallop(x, y):
            if tattered and holes(x / 9, y / 9) > 0.66 and math.hypot(x - ROOT[0], y - ROOT[1]) > 40:
                return None
            d = math.hypot(x - elbow[0], y - elbow[1]) / 110
            c = mix(membrane1, membrane2, d)
            vein = min(seg_dist(x, y, elbow[0], elbow[1], f[0] * 0.6 + tip[0] * 0.4, f[1] * 0.6 + tip[1] * 0.4)[0] for f in fingers)
            if vein < 0.8:
                c = mix(c, membrane2, 0.6)
            return c
        return None

    def gl(x, y):
        bd = 99
        for a, b, w in bones:
            d, tt = seg_dist(x, y, a[0], a[1], b[0], b[1])
            bd = min(bd, d - w * (1 - 0.4 * tt))
        if glow_bones and bd < 0:
            return hexc(glow_bones)
        if glow_mem and base(x, y) is not None:
            return scale(hexc(glow_mem), 0.35)
        return BLACK

    wing_out(wid, base, gl, scale(bone_c, 0.5))


def butterfly_wing(wid, c_in, c_out, c_edge, spots=(255, 255, 255), glow=None):
    up = ((54, 46), 52, 30, math.radians(-35))
    lo = ((36, 96), 34, 22, math.radians(25))

    def ell(x, y, e):
        (cx, cy), a, b, rot = e
        dx, dy = x - cx, y - cy
        rx = dx * math.cos(rot) + dy * math.sin(rot)
        ry = -dx * math.sin(rot) + dy * math.cos(rot)
        return (rx / a) ** 2 + (ry / b) ** 2

    def base(x, y):
        e1, e2 = ell(x, y, up), ell(x, y, lo)
        e = min(e1, e2)
        if e > 1 and math.hypot(x - ROOT[0], y - ROOT[1]) > 6:
            return None
        if e > 1:
            return c_edge
        d = math.hypot(x - ROOT[0], y - ROOT[1]) / 120
        c = mix(c_in, c_out, d * 1.4)
        if e > 0.72:
            c = c_edge
            if 0.8 < e < 0.9 and int(math.atan2(y - 60, x - 20) * 12) % 2 == 0:
                c = spots
        for ang in (-60, -35, -10, 15, 40):
            a = math.radians(ang)
            d2 = abs((x - ROOT[0]) * math.sin(a) - (y - ROOT[1]) * math.cos(a))
            if d2 < 0.7 and e < 0.72:
                c = mix(c, c_edge, 0.6)
        return c

    def gl(x, y):
        c = base(x, y)
        if c is None or not glow:
            return BLACK
        e = min(ell(x, y, up), ell(x, y, lo))
        return scale(hexc(glow), 0.25 + (0.6 if e < 0.72 else 0.1))

    wing_out(wid, base, gl, scale(c_edge, 0.6))


def blade_wing(wid, c_body, c_neon):
    blades = []
    for i in range(6):
        a = math.radians(-58 + i * 21)
        ln = 70 + 22 * math.sin(i / 5 * math.pi)
        sx, sy = ROOT[0] + 14 + i * 2, ROOT[1] - 6 + i * 4
        blades.append((sx, sy, sx + math.cos(a) * ln, sy + math.sin(a) * ln))
    hub = [(ROOT[0], ROOT[1] - 16), (ROOT[0] + 18, ROOT[1] - 14), (ROOT[0] + 18, ROOT[1] + 20), (ROOT[0], ROOT[1] + 18)]

    def info(x, y):
        best = None
        for (ax, ay, bx, by) in blades:
            d, tt = seg_dist(x, y, ax, ay, bx, by)
            w = 7.0 * (1 - 0.45 * tt)
            if d < w and tt > 0.04:
                side = (x - ax) * (by - ay) - (y - ay) * (bx - ax)
                best = (d, w, side, tt)
        return best

    def base(x, y):
        if in_poly(x, y, hub):
            return c_neon if abs(x - (ROOT[0] + 9)) < 2 else c_body
        b = info(x, y)
        if b is None:
            return None
        d, w, side, tt = b
        return c_neon if (side > 0 and d > w - 2.4) or tt > 0.93 else c_body

    def gl(x, y):
        c = base(x, y)
        if c is None:
            return BLACK
        return hexc(0) if c == c_body else c_neon

    wing_out(wid, base, gl, scale(c_body, 0.5))


def crystal_wing(wid, c_dark, c_light, c_glow):
    r = random.Random(wid)
    shards = []
    for i in range(9):
        u = i / 8
        a = math.radians(-70 + u * 110)
        ln = 50 + 48 * math.sin(u * math.pi) + r.uniform(-6, 6)
        bx, by = ROOT[0] + 8 + math.cos(a) * ln, ROOT[1] + math.sin(a) * ln
        w = 11 + r.uniform(-2, 3)
        nx, ny = -math.sin(a), math.cos(a)
        mx, my = ROOT[0] + 8 + math.cos(a) * ln * 0.45, ROOT[1] + math.sin(a) * ln * 0.45
        shards.append([(ROOT[0] + 6, ROOT[1]), (mx + nx * w, my + ny * w), (bx, by), (mx - nx * w * 0.6, my - ny * w * 0.6)])

    def base(x, y):
        col = None
        for i, s in enumerate(shards):
            if in_poly(x, y, s):
                # Facette: Seite links/rechts der Mittellinie
                ax, ay = s[0]
                bx, by = s[2]
                side = (x - ax) * (by - ay) - (y - ay) * (bx - ax)
                d = math.hypot(x - ax, y - ay) / 110
                c = mix(c_dark, c_light, d + (0.25 if side > 0 else -0.05))
                if poly_dist(x, y, s) < 1.1:
                    c = scale(c_dark, 0.5)
                col = c
        return col

    def gl(x, y):
        c = base(x, y)
        if c is None:
            return BLACK
        lum = (c[0] + c[1] + c[2]) / 765
        return scale(hexc(c_glow), clamp(lum * 1.2 - 0.2))

    wing_out(wid, base, gl, scale(c_dark, 0.4))


SIL = [ROOT, (16, 52), (44, 28), (84, 12), (124, 6), (120, 26), (106, 44), (114, 56), (96, 72), (102, 86), (80, 98),
       (82, 112), (56, 112), (34, 108), (10, 98)]


def flame_wing(wid, c_core, c_mid, c_tip):
    """Flügel aus Flammenzungen."""
    tongues = []
    for i in range(10):
        u = i / 9
        a = math.radians(-62 + u * 120)
        ln = 58 + 46 * math.sin(u * math.pi * 0.9 + 0.2)
        tongues.append((a, ln, 9 + 3 * math.sin(u * 3.1)))

    def base(x, y):
        dx, dy = x - ROOT[0], y - ROOT[1]
        r = math.hypot(dx, dy)
        if r < 6:
            return c_core
        ang = math.atan2(dy, dx)
        best = None
        for a, ln, w in tongues:
            da = ang - a
            lat = r * math.sin(da)
            along = r * math.cos(da)
            if along <= 0 or along > ln:
                continue
            f = along / ln
            ww = w * (1 - f) ** 0.8 * (1 + 0.25 * math.sin(along * 0.35 + a * 5))
            wav = lat + math.sin(along * 0.18 + a * 4) * 4 * f
            if abs(wav) < ww:
                k = f + abs(wav) / max(ww, 0.1) * 0.25
                c = grad([(0, c_core), (0.45, c_mid), (1.0, c_tip)], k)
                if best is None or k < best[0]:
                    best = (k, c)
        return None if best is None else best[1]

    def gl(x, y):
        c = base(x, y)
        return BLACK if c is None else scale(c, 0.9)

    wing_out(wid, base, gl, scale(c_tip, 0.45))


def bone_wing(wid, bone_c, mem_c, glow):
    elbow, tip = (46, 34), (120, 8)
    fingers = [(124, 58), (104, 96), (74, 118), (42, 116)]
    bones = [(ROOT, elbow, 5.0), (elbow, tip, 3.6)] + [(elbow, f, 2.6) for f in fingers]
    joints = [elbow, tip] + fingers
    outline = [ROOT, elbow, tip] + fingers + [(8, 100)]

    def base(x, y):
        for jx, jy in joints:
            if math.hypot(x - jx, y - jy) < 4.2:
                return mix(bone_c, (255, 255, 255), 0.3)
        for a, b, w in bones:
            d, tt = seg_dist(x, y, a[0], a[1], b[0], b[1])
            ww = w * (1 - 0.35 * tt) * (1 + 0.25 * math.cos(tt * math.pi * 2))
            if d < ww:
                return scale(bone_c, 0.7 + 0.3 * (1 - d / ww))
        if in_poly(x, y, outline):
            n = math.hypot(x - elbow[0], y - elbow[1]) / 110
            return (mem_c[0], mem_c[1], mem_c[2], 70 + 60 * n)
        return None

    def gl(x, y):
        for jx, jy in joints:
            if math.hypot(x - jx, y - jy) < 3.0:
                return hexc(glow)
        c = base(x, y)
        if c is not None and len(c) > 3:
            return scale(hexc(glow), 0.3)
        return BLACK

    wing_out(wid, base, gl, scale(bone_c, 0.35))


def fairy_wing(wid, c_fill, c_edge, glow):
    lobes = [((62, 40), 62, 17, math.radians(-28)), ((42, 96), 40, 13, math.radians(28))]

    def ell(x, y, e):
        (cx, cy), a, b, rot = e
        dx, dy = x - cx, y - cy
        rx = dx * math.cos(rot) + dy * math.sin(rot)
        ry = -dx * math.sin(rot) + dy * math.cos(rot)
        return (rx / a) ** 2 + (ry / b) ** 2, rx, ry

    def base(x, y):
        best = None
        for e in lobes:
            v, rx, ry = ell(x, y, e)
            if v <= 1 and (best is None or v < best[0]):
                best = (v, rx, ry)
        if best is None:
            return None
        v, rx, ry = best
        if v > 0.86:
            return (c_edge[0], c_edge[1], c_edge[2], 235)
        if abs(ry) < 0.7 or abs(ry - rx * 0.25) < 0.6 or abs(ry + rx * 0.25) < 0.6:
            return (c_edge[0], c_edge[1], c_edge[2], 200)  # Adern
        if (int(x * 7.3) * 31 + int(y * 3.7) * 17) % 97 == 0:
            return (255, 255, 255, 255)  # Glitzer
        return (c_fill[0], c_fill[1], c_fill[2], 95 + 70 * v)

    def gl(x, y):
        c = base(x, y)
        if c is None:
            return BLACK
        return scale(hexc(glow), 1.0 if c[3] >= 200 else 0.35)

    wing_out(wid, base, gl, scale(c_edge, 0.6))


def mech_wing(wid, c_metal, c_dark, c_neon):
    plates = []
    for i in range(7):
        u = i / 6
        a = math.radians(-50 + u * 95)
        ln = 60 + 40 * math.sin(u * math.pi * 0.85 + 0.25)
        sx, sy = ROOT[0] + 16, ROOT[1] - 4 + i * 2
        plates.append((sx, sy, a, ln, 7.5 - u * 1.5))

    def base(x, y):
        # Gelenkarm
        d, _ = seg_dist(x, y, ROOT[0], ROOT[1], ROOT[0] + 18, ROOT[1] - 6)
        if d < 5:
            return c_neon if d < 1.2 else c_dark
        col = None
        for sx, sy, a, ln, w in plates:
            dx, dy = x - sx, y - sy
            along = dx * math.cos(a) + dy * math.sin(a)
            lat = -dx * math.sin(a) + dy * math.cos(a)
            if 0 <= along <= ln and abs(lat) <= w * (1 - 0.25 * along / ln):
                ww = w * (1 - 0.25 * along / ln)
                c = mix(c_metal, scale(c_metal, 0.7), along / ln)
                if abs(lat) > ww - 1.3 or along > ln - 1.3:
                    c = c_dark
                elif lat > ww - 3.2:
                    c = c_neon
                elif int(along) % 14 == 0:
                    c = scale(c_metal, 0.6)  # Plattenfugen
                col = c
        return col

    def gl(x, y):
        c = base(x, y)
        return c_neon if c == c_neon else BLACK

    wing_out(wid, base, gl, scale(c_dark, 0.6))


def leaf_wing(wid, c_leaf1, c_leaf2, c_vine, c_flower):
    def curve(t):
        x = (1 - t) ** 2 * 6 + 2 * (1 - t) * t * 50 + t * t * 122
        y = (1 - t) ** 2 * 78 + 2 * (1 - t) * t * 10 + t * t * 20
        return x, y

    pts = [curve(i / 40) for i in range(41)]
    leaves = []
    r = random.Random(wid)
    for i in range(16):
        t = 0.08 + i / 16 * 0.9
        x, y = curve(t)
        a = math.radians(70 + r.uniform(-25, 25) - t * 30)
        ln = 22 + 22 * math.sin(t * math.pi) + r.uniform(-4, 4)
        leaves.append((x, y, a, ln, ln * 0.33, r.random()))

    def base(x, y):
        if poly_dist(x, y, pts, closed=False) < 2.4:
            return c_vine
        col = None
        for lx, ly, a, ln, w, k in leaves:
            dx, dy = x - lx, y - ly
            along = dx * math.cos(a) + dy * math.sin(a)
            lat = -dx * math.sin(a) + dy * math.cos(a)
            if 0 < along < ln:
                ww = w * math.sin(along / ln * math.pi) ** 0.8
                if abs(lat) < ww:
                    c = mix(c_leaf1, c_leaf2, k * 0.6 + along / ln * 0.4)
                    if abs(lat) < 0.6:
                        c = scale(c, 0.7)
                    elif lat > 0:
                        c = scale(c, 0.85)
                    col = c
        for lx, ly, a, ln, w, k in leaves[::3]:
            if math.hypot(x - lx, y - ly) < 3.2:
                return (255, 240, 120) if math.hypot(x - lx, y - ly) < 1.3 else c_flower
        return col

    def gl(x, y):
        c = base(x, y)
        return scale(c_flower, 0.8) if c == c_flower or c == (255, 240, 120) else BLACK

    wing_out(wid, base, gl, scale(c_vine, 0.6))


def star_wing(wid, c_a, c_b, glow):
    neb = Noise(len(wid) * 3, 16)
    r = random.Random(wid)
    stars = [(r.uniform(14, 118), r.uniform(10, 108)) for _ in range(70)]
    stars = [p for p in stars if in_poly(p[0], p[1], SIL)]
    big = stars[:9]

    def base(x, y):
        if not in_poly(x, y, SIL):
            return None
        if poly_dist(x, y, SIL) < 1.6:
            return (255, 255, 255, 230)
        for sx, sy in big:
            if math.hypot(x - sx, y - sy) < 1.8:
                return (255, 255, 255, 255)
        for i in range(len(big) - 1):
            d, _ = seg_dist(x, y, big[i][0], big[i][1], big[i + 1][0], big[i + 1][1])
            if d < 0.45:
                return (220, 230, 255, 200)
        for sx, sy in stars:
            if abs(x - sx) < 0.6 and abs(y - sy) < 0.6:
                return (255, 255, 255, 230)
        n = neb.fbm(x / 22, y / 22)
        c = mix(c_a, c_b, n * 1.4 - 0.2)
        return (c[0], c[1], c[2], 150 + 70 * n)

    def gl(x, y):
        c = base(x, y)
        if c is None:
            return BLACK
        return hexc(glow) if c[3] >= 200 and c[0] > 200 else scale(hexc(glow), 0.15)

    wing_out(wid, base, gl, (20, 20, 40))


def hex_wing(wid, c_fill, c_line):
    S3 = math.sqrt(3)

    def hexd(x, y):
        size = 7.0
        q = (x * S3 / 3 - y / 3) / size
        rr = y * 2 / 3 / size
        cx, cz = q, rr
        cy = -cx - cz
        rx, ry, rz = round(cx), round(cy), round(cz)
        dx, dy, dz = abs(rx - cx), abs(ry - cy), abs(rz - cz)
        if dx > dy and dx > dz:
            rx = -ry - rz
        elif dy > dz:
            ry = -rx - rz
        else:
            rz = -rx - ry
        hx = size * S3 * (rx + rz / 2)
        hy = size * 1.5 * rz
        dx, dy = abs(x - hx), abs(y - hy)
        return max(dx / (size * S3 / 2), (dy + dx / S3) / size)

    def base(x, y):
        if not in_poly(x, y, SIL):
            return None
        if poly_dist(x, y, SIL) < 1.8:
            return (c_line[0], c_line[1], c_line[2], 255)
        h = hexd(x, y)
        if h > 0.84:
            return (c_line[0], c_line[1], c_line[2], 240)
        fade = math.hypot(x - ROOT[0], y - ROOT[1]) / 120
        return (c_fill[0], c_fill[1], c_fill[2], 70 + 80 * (1 - fade))

    def gl(x, y):
        c = base(x, y)
        if c is None:
            return BLACK
        return c_line if c[3] >= 240 else scale(c_line, 0.2)

    wing_out(wid, base, gl, scale(c_line, 0.4))


# ---------------------------------------------------------------- Bandanas (128x16, waagrecht kachelbar)
BW, BH = 128, 16


def bandana(bid, kind, c1, c2, c3):
    n = Noise(len(bid) * 11, 32)
    out, glo = [], []
    for y in range(BH):
        for x in range(BW):
            nx, ny = x / BW * 32, y / BH * 4
            v = n.fbm(nx / 2, ny / 2 + 3)
            edge = y < 1 or y >= BH - 1
            if kind == "ice":
                crack = abs(n.fbm(nx / 1.3, ny * 0.9) - 0.5) < 0.03
                c = mix(c1, c2, v * 1.3 - 0.2)
                g = BLACK
                if crack:
                    c, g = c3, scale(c3, 0.9)
                fx, fy = (x % 32) - 16, y - 8
                if (abs(fx) < 0.6 or abs(fy) < 0.6 or abs(abs(fx) - abs(fy)) < 0.7) and abs(fx) < 5 and abs(fy) < 5 and (x // 32) % 2 == 0:
                    c, g = (255, 255, 255), (230, 245, 255)
            elif kind == "fire":
                h = (y / BH)
                f = n.fbm(nx / 1.5, ny * 1.5)
                c = grad([(0, c3), (0.5, c2), (1, c1)], f * 1.2 - h * 0.3 + 0.1)
                g = scale(c, 0.8) if f > 0.55 else BLACK
            elif kind == "galaxy":
                c = mix(c1, c2, v * 1.5 - 0.3)
                g = scale(c, 0.25)
                if (x * 37 + y * 91) % 53 == 0:
                    c, g = (255, 255, 255), (255, 255, 255)
            elif kind == "toxic":
                c = mix(c1, c2, v * 1.4 - 0.2)
                g = BLACK
                if abs(n.fbm(nx / 1.2, ny * 1.2) - 0.5) < 0.04:
                    c, g = c3, c3
            else:  # Blüten
                c = mix(c1, c2, v)
                g = BLACK
                fx, fy = (x % 16) - 8, (y % 16) - 8
                if fx * fx + fy * fy < 7 and ((x // 16) + (y // 16)) % 2 == 0:
                    c = c3 if fx * fx + fy * fy > 2 else (255, 240, 140)
                    g = scale(c3, 0.6)
            if edge:
                c = scale(c, 0.6)
            out.append((c[0], c[1], c[2], 255))
            glo.append(glow_px(g))
    save(bid, BW, BH, out)
    save(bid + "_glow", BW, BH, glo)
    print("bandana", bid)


# ---------------------------------------------------------------- Overlays (64x64 kachelbar, schwarz = nichts)
def overlay(oid, kind, c1, c2):
    n = Noise(len(oid) * 13, 16)
    out = []
    for y in range(64):
        for x in range(64):
            u, v = x / 64 * 16, y / 64 * 16
            if kind == "swirl":
                a = n.fbm(u / 2, v / 2)
                b = n.fbm(u / 2 + 7, v / 2 + 3)
                band = math.sin((a * 2.5 + x / 64 + y / 128) * math.pi * 2)
                k = clamp(band * 0.9 - 0.15)
                c = scale(mix(c1, c2, b), k)
            elif kind == "snow":
                k = clamp(n.fbm(u / 2, v / 2) * 1.2 - 0.45)
                c = scale(c1, k * 0.7)
                for cx, cy in ((12, 14), (44, 8), (30, 40), (56, 50), (6, 52)):
                    fx, fy = (x - cx + 32) % 64 - 32, (y - cy + 32) % 64 - 32
                    if max(abs(fx), abs(fy)) < 5 and (fx == 0 or fy == 0 or abs(fx) == abs(fy)):
                        c = c2
            elif kind == "flower":
                k = clamp(n.fbm(u / 2, v / 2) * 1.3 - 0.4)
                c = scale(c1, k * 0.6)
                for cx, cy in ((10, 12), (42, 20), (24, 46), (54, 54)):
                    fx, fy = (x - cx + 32) % 64 - 32, (y - cy + 32) % 64 - 32
                    d = fx * fx + fy * fy
                    if d < 10:
                        c = c2 if d > 2 else (255, 240, 160)
            elif kind == "bolt":
                k = abs(n.fbm(u / 1.5, v / 1.5) - 0.5)
                c = scale(c1, clamp(1 - k * 14)) if k < 0.07 else scale(c2, 0.12)
            elif kind == "stars":
                k = clamp(n.fbm(u / 2, v / 2) * 1.4 - 0.5)
                c = scale(mix(c1, c2, n(u, v)), k * 0.8)
                if (x * 37 + y * 91) % 41 == 0:
                    c = (255, 255, 255)
            else:  # Regenbogen
                hh = (x + y) / 64.0
                c = (127 + 127 * math.sin(hh * 6.28), 127 + 127 * math.sin(hh * 6.28 + 2.1), 127 + 127 * math.sin(hh * 6.28 + 4.2))
                c = scale(c, 0.35 + 0.65 * clamp(n.fbm(u / 2, v / 2) * 1.5 - 0.4))
            out.append((c[0], c[1], c[2], 255))
    save(oid, 64, 64, out)
    # Menü-Version: Helligkeit wird Deckkraft, 2x2 gekachelt
    gui = [glow_px(out[((y % 64) * 64) + (x % 64)], 1.6) for y in range(128) for x in range(128)]
    save(oid + "_gui", 128, 128, gui)
    with open(os.path.join(OUT, oid + ".png.mcmeta"), "w") as f:
        f.write('{"texture":{"blur":false,"clamp":false}}')
    print("overlay", oid)


BANDANAS = [
    ("bandana_frost", lambda i: bandana(i, "ice", (40, 110, 200), (120, 200, 255), (220, 245, 255))),
    ("bandana_flame", lambda i: bandana(i, "fire", (255, 240, 140), (255, 120, 20), (140, 20, 10))),
    ("bandana_galaxy", lambda i: bandana(i, "galaxy", (30, 10, 70), (150, 60, 230), (255, 255, 255))),
    ("bandana_toxic", lambda i: bandana(i, "toxic", (20, 60, 20), (60, 170, 40), (190, 255, 90))),
    ("bandana_blossom", lambda i: bandana(i, "bloom", (255, 205, 220), (255, 170, 195), (255, 90, 150))),
    ("bandana_classic", lambda i: bandana(i, "bloom", (180, 20, 30), (150, 15, 25), (255, 255, 255))),
]

OVERLAYS = [
    ("overlay_aurora", lambda i: overlay(i, "swirl", (40, 255, 170), (120, 80, 255))),
    ("overlay_heavenly", lambda i: overlay(i, "swirl", (255, 220, 90), (255, 255, 210))),
    ("overlay_frost", lambda i: overlay(i, "snow", (120, 200, 255), (255, 255, 255))),
    ("overlay_lotus", lambda i: overlay(i, "flower", (255, 120, 190), (255, 170, 220))),
    ("overlay_poppy", lambda i: overlay(i, "flower", (255, 60, 50), (255, 90, 70))),
    ("overlay_cornflower", lambda i: overlay(i, "flower", (70, 120, 255), (120, 170, 255))),
    ("overlay_clover", lambda i: overlay(i, "swirl", (60, 255, 90), (180, 255, 120))),
    ("overlay_marigold", lambda i: overlay(i, "swirl", (255, 140, 30), (255, 210, 80))),
    ("overlay_lightning", lambda i: overlay(i, "bolt", (150, 220, 255), (60, 120, 255))),
    ("overlay_galaxy", lambda i: overlay(i, "stars", (170, 70, 255), (60, 120, 255))),
    ("overlay_rainbow", lambda i: overlay(i, "rainbow", (0, 0, 0), (0, 0, 0))),
    ("overlay_ember", lambda i: overlay(i, "swirl", (255, 70, 20), (255, 160, 40))),
]


# ---------------------------------------------------------------- Liste
CAPES = [
    ("cape_neon_purple", lambda i: cape_neon(i, 0xB055FF, 1)),
    ("cape_neon_blue", lambda i: cape_neon(i, 0x3DB7FF, 2)),
    ("cape_neon_green", lambda i: cape_neon(i, 0x4AFF7A, 3)),
    ("cape_neon_red", lambda i: cape_neon(i, 0xFF3B3B, 4)),
    ("cape_galaxy2", cape_galaxy),
    ("cape_ocean2", cape_ocean),
    ("cape_inferno", cape_inferno),
    ("cape_sakura2", cape_sakura),
    ("cape_snowstorm", cape_snow),
    ("cape_matrix", cape_matrix),
    ("cape_plasma_pink", lambda i: cape_plasma(i, 0xFFE0F0, 0xFF3FB0, False)),
    ("cape_plasma_white", lambda i: cape_plasma(i, 0xF4F4F8, 0x8C8C9A, False)),
    ("cape_plasma_cyan", lambda i: cape_plasma(i, 0x072A36, 0x46E6FF, True)),
    ("cape_aurora2", cape_aurora),
    ("cape_ghost", cape_ghost),
    ("cape_pumpkin", cape_pumpkin),
    ("cape_ender2", cape_ender),
    ("cape_rainbow2", cape_rainbow),
    ("cape_henriizz2", cape_henriizz),
    ("cape_sunflower", cape_sunflower),
    ("cape_synthwave", cape_synth),
]

WINGS = [
    ("wings_seraph", lambda i: feather_wing(i, (255, 252, 240), (240, 200, 110), (170, 120, 40), glow=0xFFE08A, long=1.15, sweep=0.6)),
    ("wings_sky_angel", lambda i: feather_wing(i, (250, 252, 255), (140, 190, 245), (110, 150, 210), glow=0x9FD0FF)),
    ("wings_light", lambda i: feather_wing(i, (255, 255, 255), (190, 235, 255), (140, 210, 255), glow=0xCFF4FF, long=1.05, sweep=0.3, alpha=170)),
    ("wings_raven", lambda i: feather_wing(i, (70, 70, 78), (25, 25, 30), (10, 10, 12), outline=(5, 5, 8), ragged=0.35, sweep=0.2)),
    ("wings_phoenix", lambda i: flame_wing(i, (255, 250, 190), (255, 130, 20), (200, 20, 10))),
    ("wings_soulfire", lambda i: flame_wing(i, (220, 255, 255), (60, 200, 255), (30, 60, 200))),
    ("wings_sapphire_dragon", lambda i: dragon_wing(i, (110, 190, 255), (20, 80, 200), (30, 32, 45))),
    ("wings_void_wyvern", lambda i: dragon_wing(i, (170, 70, 255), (50, 10, 90), (25, 22, 30), glow_mem=0x9B3BFF, tattered=True)),
    ("wings_bone", lambda i: bone_wing(i, (230, 225, 210), (120, 40, 200), 0xC070FF)),
    ("wings_azure_butterfly", lambda i: butterfly_wing(i, (120, 200, 255), (30, 110, 230), (15, 30, 60), glow=0x55B8FF)),
    ("wings_frost_fairy", lambda i: fairy_wing(i, (190, 230, 255), (230, 250, 255), 0xBFEAFF)),
    ("wings_rose_fairy", lambda i: fairy_wing(i, (255, 170, 210), (255, 220, 235), 0xFF8CC8)),
    ("wings_neonblade", lambda i: blade_wing(i, (34, 38, 70), (40, 220, 255))),
    ("wings_mecha", lambda i: mech_wing(i, (170, 175, 190), (40, 42, 52), (255, 70, 60))),
    ("wings_tansanit", lambda i: crystal_wing(i, (50, 40, 140), (170, 160, 255), 0x8C7CFF)),
    ("wings_leaf", lambda i: leaf_wing(i, (70, 170, 60), (150, 220, 80), (80, 55, 30), (255, 130, 180))),
    ("wings_constellation", lambda i: star_wing(i, (10, 10, 50), (70, 30, 140), 0xBFD8FF)),
    ("wings_hex", lambda i: hex_wing(i, (20, 120, 150), (60, 255, 230))),
]

for cid, f in CAPES:
    if ONLY is None or ONLY in cid:
        f(cid)
for wid, f in WINGS:
    if ONLY is None or ONLY in wid:
        f(wid)
for bid, f in BANDANAS + OVERLAYS:
    if ONLY is None or ONLY in bid:
        f(bid)
print("fertig")
