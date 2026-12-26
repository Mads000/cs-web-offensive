#!/usr/bin/env python3
"""Rechnet eine Clutch-Karte (altstadt.json, aus game.js exportiert) in Minecraft-Blöcke um.
Ein Feld = 2x2 Blöcke. Ergebnis: karten/altstadt.blk.gz (Blöcke) und karten/altstadt.json (Plätze für die Mission).
Aufruf: python3 karte.py [vorschau.png]"""
import json, gzip, struct, random, sys, os
from collections import deque
HIER = os.path.dirname(os.path.abspath(__file__)); ZIEL = os.path.join(HIER, '../src/main/resources/karten')
K = json.load(open(os.path.join(HIER, 'altstadt.json')))
lo, hi, top, N = K['lo'], K['hi'], K['top'], len(K['lo'])
RAND, F = 6, 2                       # Felder Rand ringsum, Blöcke je Feld
SX = SZ = (N + 2 * RAND) * F; SY = 48
B0, EG, OG, DA = 3, 4, 9, 14         # Bodenblock, Lauffläche EG, OG, Dach (y im Block-Raster)
zufall = random.Random(7)
V = {}                               # (x, y, z) -> Blockzustand
def s(x, y, z, b):
    if 0 <= x < SX and 0 <= y < SY and 0 <= z < SZ:
        if b is None: V.pop((x, y, z), None)
        else: V[x, y, z] = b
def g(x, y, z): return V.get((x, y, z))
def q(x0, y0, z0, x1, y1, z1, b):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1): s(x, y, z, b() if callable(b) else b)
bx = lambda c: (c + RAND) * F
mix = lambda *a: (lambda: zufall.choice(a))
def ch(r, x, y): return r[y][x] if 0 <= y < N and 0 <= x < N else '#'

PUTZ = ['smooth_sandstone', 'white_terracotta', 'calcite', 'mushroom_stem']
BALKEN = 'dark_oak_log'
HAUS = K['haus']; BEGEHBAR = [h for h in HAUS if not h[4]]; KULISSE = [h for h in HAUS if h[4]]
def haus(x, y):
    for h in BEGEHBAR:
        if h[0] <= x <= h[2] and h[1] <= y <= h[3]: return h
def putz(x, y):
    h = haus(x, y); return PUTZ[h[5]] if h else 'stone_bricks'
def zone(l, x, y):
    for z in reversed(K['zonen']):
        if z[0] == l and z[1] <= x <= z[3] and z[2] <= y <= z[4]: return z[5]

# ── Boden ──
pflaster = mix('cobblestone', 'stone_bricks', 'andesite', 'stone_bricks', 'cracked_stone_bricks', 'stone')
markt = mix('polished_andesite', 'polished_andesite', 'stone_bricks', 'andesite')
q(0, 0, 0, SX - 1, B0 - 1, SZ - 1, 'stone'); q(0, B0, 0, SX - 1, B0, SZ - 1, pflaster)
for y in range(N):
    for x in range(N):
        X, Z = bx(x), bx(y); a = ch(lo, x, y); innen = haus(x, y) and ch(hi, x, y) not in ' ='
        zn = zone(0, x, y)
        bod = (['spruce_planks', 'oak_planks', 'dark_oak_planks', 'birch_planks'][haus(x, y)[5]] if innen else
               markt if zn in ('Marktplatz', 'CT-Spawn') else mix('mud_bricks', 'packed_mud') if zn == 'Gewölbe' else pflaster)
        q(X, B0, Z, X + 1, B0, Z + 1, bod)

# ── Wände und Decken je Ebene ──
def treppe(r, x, y, y0, stufe):
    """Ziffern 1-5: zwei halbe Stufen je Feld, steigt in Richtung der nächsthöheren Ziffer."""
    n = int(ch(r, x, y))
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        if ch(r, x + dx, y + dy) == str(n + 1) or ch(r, x - dx, y - dy) == str(n - 1): break
    X, Z = bx(x), bx(y)
    for i in (0, 1):
        for j in (0, 1):
            k = (i if dx + dy > 0 else 1 - i); h2 = (n - 1) * 2 + k + 1     # Höhe in halben Blöcken
            px, pz = (X + i, Z + j) if dx else (X + j, Z + i)
            for h in range(h2 // 2): s(px, y0 + h, pz, stufe + '_planks')
            if h2 % 2: s(px, y0 + h2 // 2, pz, stufe + '_slab[type=bottom]')
def fenster(x, y, y0, r):
    X, Z = bx(x), bx(y); w = putz(x, y); q(X, y0, Z, X + 1, y0 + 5, Z + 1, w)
    quer = ch(r, x - 1, y) in '#WD' or ch(r, x + 1, y) in '#WD'               # Wand läuft in x-Richtung
    h = haus(x, y) or [x, y, x, y]
    for i in (0, 1):
        aussen = (0 if (y - h[1]) < (h[3] - y) else 1) if quer else (0 if (x - h[0]) < (h[2] - x) else 1)
        for j in (0, 1):
            for yy in (y0 + 2, y0 + 3):
                p = (X + i, yy, Z + j) if quer else (X + j, yy, Z + i); s(*p, 'glass_pane' if j == aussen else None)
def ebene(r, l):
    y0 = OG if l else EG
    for y in range(N):
        for x in range(N):
            a = ch(r, x, y); X, Z = bx(x), bx(y); w = putz(x, y)
            if l:
                if a in ' :': continue
                draussen = a in '=iAB' or (a in 'pchfb' and not (haus(x, y)))
                bod = 'dark_oak_planks' if haus(x, y) and a not in '#W' else w if a in '#W' else mix('stone_bricks', 'stone_bricks', 'cracked_stone_bricks') if draussen else 'stone_bricks'
                q(X, y0 - 1, Z, X + 1, y0 - 1, Z + 1, bod)
            if a == '#': q(X, y0, Z, X + 1, y0 + 4, Z + 1, w); (not l) and q(X, y0, Z, X + 1, y0, Z + 1, 'stone_bricks')
            elif a == 'W': fenster(x, y, y0, r)
            elif a == 'D': q(X, y0 + 3, Z, X + 1, y0 + 4, Z + 1, w); q(X, y0 + 3, Z, X + 1, y0 + 3, Z + 1, 'stripped_dark_oak_log[axis=%s]' % ('x' if ch(r, x - 1, y) in '#DW' and ch(r, x + 1, y) in '#DW' else 'z'))
            elif a.isdigit(): treppe(r, x, y, y0, 'spruce')
            elif a in 'ri':
                offen = lambda dx, dy: ch(hi, x + dx, y + dy) in ' :'
                for i in (0, 1):
                    for j in (0, 1):
                        if (offen(-1, 0) and i == 0) or (offen(1, 0) and i == 1) or (offen(0, -1) and j == 0) or (offen(0, 1) and j == 1) or (offen(1 if i else -1, 1 if j else -1)):
                            s(X + i, y0, Z + j, 'dark_oak_fence')
ebene(lo, 0); ebene(hi, 1)

# ── Decken, Dächer ──
def giebel(x0, z0, x1, z1, y, achse, dach, wand):
    """Satteldach: achse 1 = First ost-west, 2 = First nord-süd. Breite Häuser flacher (halbe Stufen)."""
    b = (z1 - z0 if achse == 1 else x1 - x0) + 1; flach = b > 18
    for a in range(-1, b + 1):
        i = min(a, b - 1 - a) + 1; h = (i + 1) // 2 if flach else i; links = a < b / 2
        for t in range((x0 if achse == 1 else z0) - 1, (x1 if achse == 1 else z1) + 2):
            px, pz = (t, z0 + a) if achse == 1 else (x0 + a, t)
            rand = t in ((x0 if achse == 1 else z0), (x1 if achse == 1 else z1))
            if rand and 0 <= a < b: q(px, y, pz, px, y + h - 2, pz, wand)
            if flach: s(px, y - 1 + (i + 1) // 2, pz, dach + '_slab[type=%s]' % ('bottom' if i % 2 else 'top'))
            else:
                f = ('south' if links else 'north') if achse == 1 else ('east' if links else 'west')
                s(px, y - 1 + h, pz, '%s_stairs[facing=%s]' % (dach, f))
DACH = ['deepslate_tile', 'brick', 'deepslate_tile', 'dark_oak']
for h in BEGEHBAR:
    x0, z0, x1, z1 = bx(h[0]), bx(h[1]), bx(h[2]) + 1, bx(h[3]) + 1
    for y in range(h[1], h[3] + 1):
        for x in range(h[0], h[2] + 1):
            X, Z = bx(x), bx(y)
            if h[6] == 0:
                t = ch(top, x, y)
                if t in '=#': q(X, DA - 1, Z, X + 1, DA - 1, Z + 1, 'smooth_stone')
                if t == '#': q(X, DA, Z, X + 1, DA + 1, Z + 1, 'bricks')
            else: q(X, DA - 1, Z, X + 1, DA - 1, Z + 1, 'spruce_planks')
    if h[6] == 0:                                                              # Brüstung und Geländer um das Treppenloch
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if x in (x0, x1) or z in (z0, z1): s(x, DA, z, 'stone_brick_wall')
        ziff = [(x, y) for y in range(h[1], h[3] + 1) for x in range(h[0], h[2] + 1) if ch(hi, x, y).isdigit()]
        for x, y in ziff:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                n = ch(hi, x + dx, y + dy)
                if ch(top, x + dx, y + dy) != '=' or (ch(hi, x, y) == '5' and ch(hi, x - dx, y - dy) == '4'): continue
                for k in (0, 1): s(bx(x + dx) + (k if dy else (0 if dx > 0 else 1)), DA, bx(y + dy) + (k if dx else (0 if dy > 0 else 1)), 'dark_oak_fence')
    else: giebel(x0, z0, x1, z1, DA, h[6], DACH[h[5]], PUTZ[h[5]])
    for x in range(x0, x1 + 1):                                                 # Fachwerk: Ringbalken, Ständer
        for z in range(z0, z1 + 1):
            if not (x in (x0, x1) or z in (z0, z1)): continue
            laengs = 'x' if z in (z0, z1) else 'z'; t = x - x0 if laengs == 'x' else z - z0; ecke = x in (x0, x1) and z in (z0, z1); b = PUTZ[h[5]]
            for yb in (OG - 1, DA - 1):
                if g(x, yb, z) in (b, 'dark_oak_planks', 'spruce_planks'): s(x, yb, z, BALKEN + '[axis=%s]' % laengs)
            for y in range(EG + 1, DA - 1):
                if y != OG - 1 and g(x, y, z) == b and (ecke or (h[7] and y >= OG and t % 6 == 0)): s(x, y, z, BALKEN + '[axis=y]')

# ── Häuser am Rand (nur Kulisse) ──
for i, h in enumerate(KULISSE):
    x0, z0, x1, z1 = bx(h[0]), bx(h[1]), bx(h[2]) + 1, bx(h[3]) + 1; H = round(h[4] * 1.1); w = PUTZ[h[5]]
    q(x0, EG, z0, x1, SY - 1, z1, None)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if not (x in (x0, x1) or z in (z0, z1)): continue
            lx = z in (z0, z1); t = x - x0 if lx else z - z0; ecke = x in (x0, x1) and z in (z0, z1); L = (x1 - x0 if lx else z1 - z0)
            for y in range(EG, EG + H):
                k = (y - EG) % 5
                s(x, y, z, 'stone_bricks' if y == EG else BALKEN + '[axis=y]' if ecke else BALKEN + '[axis=%s]' % ('x' if lx else 'z') if k == 4 else BALKEN + '[axis=y]' if h[7] and y > EG + 4 and t % 4 == 0 else w)
            for e in range(EG, EG + H - 3, 5):                                  # Fenster, ein Teil erleuchtet
                if t % 4 == 2 and 0 < t < L:
                    licht = zufall.random() < .3; tx = x + (0 if lx else 1 if x == x0 else -1); tz = z + ((1 if z == z0 else -1) if lx else 0)
                    for y in (e + 1, e + 2): s(x, y, z, 'orange_stained_glass' if licht else 'black_stained_glass'); s(tx, y, tz, 'glowstone' if licht else 'black_concrete')
    y = EG + H; q(x0, y - 1, z0, x1, y - 1, z1, lambda: 'spruce_planks')
    if h[6] == 3:
        n = 0
        while x0 + n <= x1 - n and y + 2 * n < SY - 2: q(x0 + n, y + 2 * n, z0 + n, x1 - n, y + 2 * n + 1, z1 - n, 'deepslate_tiles'); n += 1
    else: giebel(x0, z0, x1, z1, y, h[6], DACH[h[5]], w)
for x0, y0, x1, y1 in K['luecken']:                                            # Stadttore statt Blick aufs Studiogelände
    a, b, c, d = bx(x0), bx(y0), bx(x1) + 1, bx(y1) + 1; q(a, EG, b, c, EG + 6, d, mix('stone_bricks', 'stone_bricks', 'mossy_stone_bricks', 'cracked_stone_bricks'))
    m = (a + c) // 2; vz = d if y0 < 9 else b
    for x in range(m - 3, m + 5): q(x, EG, vz, x, EG + 4, vz, 'dark_oak_planks' if x in range(m - 2, m + 4) else BALKEN + '[axis=y]')
    for x in range(a, c + 1, 2): s(x, EG + 7, vz, 'stone_bricks')

# ── Deckung aus dem Raster ──
def deckung(r, l):
    y0 = OG if l else EG
    for y in range(N):
        for x in range(N):
            a = ch(r, x, y); X, Z = bx(x), bx(y)
            if a == 'c': q(X, y0, Z, X + 1, y0, Z + 1, mix('barrel[facing=up]', 'spruce_planks')); s(X + zufall.randint(0, 1), y0 + 1, Z + zufall.randint(0, 1), 'barrel[facing=up]')
            elif a == 'C': q(X, y0, Z, X + 1, y0 + 1, Z + 1, mix('spruce_planks', 'stripped_spruce_log[axis=y]', 'barrel[facing=up]'))
            elif a == 'b': q(X, y0, Z, X + 1, y0, Z + 1, 'barrel[facing=up]')
            elif a == 'h': q(X, y0, Z, X + 1, y0, Z + 1, 'stone_bricks')
            elif a == 'p': q(X, y0, Z, X + 1, y0 + 4, Z + 1, 'stone_bricks')
            elif a == 'v':
                for i, j in ((0, 0), (1, 0), (0, 1), (1, 1)): s(X + i, y0, Z + j, 'spruce_planks' if j else 'hay_block'); s(X + i, y0 + 1, Z + j, None); s(X + i, y0 + 2, Z + j, ('red_wool' if (x + i) % 2 else 'white_wool'))
                if (x + 1 >= N) or ch(r, x - 1, y) != 'v': s(X, y0 + 1, Z, 'spruce_fence')
                if ch(r, x + 1, y) != 'v': s(X + 1, y0 + 1, Z, 'spruce_fence')
deckung(lo, 0); deckung(hi, 1)
bru = [(x, y) for y in range(N) for x in range(N) if ch(lo, x, y) == 'o']
x0, z0, x1, z1 = bx(min(b[0] for b in bru)), bx(min(b[1] for b in bru)), bx(max(b[0] for b in bru)) + 1, bx(max(b[1] for b in bru)) + 1
q(x0, EG, z0, x1, EG, z1, 'stone_bricks'); q(x0 + 1, EG, z0 + 1, x1 - 1, EG, z1 - 1, 'water'); q(x0 + 2, EG, z0 + 2, x1 - 2, EG + 1, z1 - 2, 'chiseled_stone_bricks'); q(x0 + 2, EG + 2, z0 + 2, x1 - 2, EG + 2, z1 - 2, 'sea_lantern')

# ── Möbel ──
DIR = {'n': ('south', (1, 0), (0, 1)), 's': ('north', (1, 0), (0, -1)), 'w': ('east', (0, 1), (1, 0)), 'o': ('west', (0, 1), (-1, 0))}
GEGEN = {'south': 'north', 'north': 'south', 'east': 'west', 'west': 'east'}
def moebel(l, art, x, y, w, n, d):
    f, du, dv = DIR[w]; y0 = OG if l else EG; D = max(d, 1); quer = w in 'ns'
    w0, h0 = (n, D) if quer else (D, n); X, Z = bx(x), bx(y); XE, ZE = bx(x + w0 - 1) + 1, bx(y + h0 - 1) + 1
    if d and any(ch(hi if l else lo, a, b) not in 'f' for a in range(x, x + w0) for b in range(y, y + h0)): return
    ox = XE if w == 'o' else X; oz = ZE if w == 's' else Z; L, T = n * 2, D * 2
    def P(u, v, h, b): s(ox + du[0] * u + dv[0] * v, y0 + h, oz + du[1] * u + dv[1] * v, b)
    rueck = GEGEN[f]
    if art in ('ofen', 'kueche'):
        for u in range(L): P(u, 0, 0, ['furnace[facing=%s,lit=%s]' % (f, 'true' if art == 'ofen' else 'false'), 'smoker[facing=%s]' % f, 'barrel[facing=up]', 'water_cauldron[level=3]'][u % 4]); art == 'ofen' and P(u, 0, 1, 'bricks')
    elif art in ('theke', 'bistro'):
        for u in range(L): P(u, 1, 0, 'stripped_spruce_log[axis=%s]' % ('x' if quer else 'z')); P(u, 0, 0, None)
        P(L - 1, 1, 1, 'lantern')
    elif art == 'werktisch':
        for u in range(L): P(u, 0, 0, ['crafting_table', 'smithing_table', 'fletching_table'][u % 3])
    elif art in ('schreibtisch', 'regie', 'spiegel'):
        for u in range(L): P(u, 1 if T > 2 else 0, 0, ('polished_blackstone' if art == 'regie' else 'dark_oak') + '_slab[type=top]')
        for u in range(0, L, 2): P(u, 2 if T > 2 else 1, 0, 'dark_oak_stairs[facing=%s]' % (f))
        if art == 'spiegel':
            for u in range(L): P(u, 0, 1, 'light_blue_stained_glass')
        if art == 'regie':
            for u in range(1, L, 2): P(u, 1, 1, 'daylight_detector')
    elif art in ('tisch', 'lounge'):
        a, b = (L - 2) // 2, (T - 2) // 2
        for u in range(a, a + 2):
            for v in range(b, b + 2): P(u, v, 0, 'spruce_slab[type=top]')
        for u in range(a, a + 2): P(u, b - 1, 0, 'spruce_stairs[facing=%s]' % rueck); P(u, b + 2, 0, 'spruce_stairs[facing=%s]' % f)
    elif art in ('sofa', 'couch', 'sessel', 'bank'):
        for u in range(L if art != 'sessel' else 2): P(u, 0, 0, ('oak' if art == 'bank' else 'mangrove') + '_stairs[facing=%s]' % rueck)
    elif art == 'bett':
        for u in (0, 1): P(u, 0, 0, 'red_bed[facing=%s,part=head]' % rueck); P(u, 1, 0, 'red_bed[facing=%s,part=foot]' % rueck)
        P(2, 0, 0, 'barrel[facing=up]'); P(2, 0, 1, 'lantern')
    elif art == 'kommode': P(0, 0, 0, 'barrel[facing=%s]' % f); P(1, 0, 0, 'barrel[facing=%s]' % f); P(0, 0, 1, 'potted_fern')
    elif art in ('schrank', 'kleider'):
        for u in range(L):
            for h in range(3): P(u, 0, h, 'stripped_dark_oak_log[axis=y]' if art == 'schrank' else ['red_wool', 'blue_wool', 'black_wool', 'yellow_wool'][u % 4] if h == 1 else 'dark_oak_planks')
    elif art == 'buecher':
        for u in range(L):
            for h in range(3): P(u, 0, h, 'bookshelf')
    elif art == 'buchinsel':
        for u in range(L): P(u, 0, 0, 'bookshelf'); P(u, 0, 1, 'bookshelf')
    elif art in ('wand', 'paravent'):
        for u in range(L):
            for h in range(4 if art == 'wand' else 2): P(u, 0, h, 'birch_planks' if h else 'spruce_planks')
    elif art in ('brote', 'saecke'):
        for u in range(L): P(u, 0, 0, 'hay_block' if u % 2 == 0 else 'barrel[facing=up]')
        art == 'brote' and P(0, 0, 1, 'hay_block')
    elif art in ('stoffe', 'webstuhl'):
        fa = ['red_wool', 'light_blue_wool', 'yellow_wool', 'green_wool', 'white_wool']
        for u in range(L): P(u, 0, 0, 'loom[facing=%s]' % f if art == 'webstuhl' else fa[u % 5]); (u % 3 != 1) and P(u, 0, 1, fa[(u * 2 + 1) % 5])
    elif art == 'kamin':
        for u in range(L):
            for h in range(4): P(u, 0, h, 'bricks')
        P(1, 0, 0, 'campfire[lit=true,facing=%s]' % f); P(2, 0, 0, 'campfire[lit=true,facing=%s]' % f)
    elif art in ('pflanze', 'kuebel'):
        for u in range(0, L, 2): P(u, 0, 0, 'composter'); P(u, 0, 1, 'flowering_azalea')
    elif art in ('case', 'rack', 'tresor'):
        for u in range(L):
            for h in range(3 if art == 'rack' else 1 if art == 'case' else 2): P(u, 0, h, 'iron_block' if art == 'tresor' else 'black_concrete' if (u + h) % 2 or art == 'case' else 'redstone_lamp[lit=true]')
    elif art == 'monitore':
        for u in range(L): P(u, 0, 0, 'black_concrete'); P(u, 0, 1, 'sea_lantern' if u % 3 else 'black_concrete'); P(u, 0, 2, 'black_concrete')
    elif art == 'vitrine':
        for u in range(L): P(u, 0, 0, 'dark_oak_planks'); P(u, 0, 1, 'glass')
    elif art == 'faesser':
        for u in range(L): P(u, 0, 0, 'barrel[facing=%s]' % f); (u % 3) and P(u, 0, 1, 'barrel[facing=%s]' % f)
    elif art in ('leuchte', 'stehlampe'): P(0, 0, 0, 'dark_oak_fence'); P(0, 0, 1, 'dark_oak_fence'); P(0, 0, 2, 'lantern')
    elif art == 'mast': [P(0, 0, h, 'iron_bars') for h in range(5)]; P(0, 0, 5, 'ochre_froglight[axis=y]')
    elif art == 'kamera': P(0, 0, 0, 'dark_oak_fence'); P(0, 0, 1, 'observer[facing=%s]' % f)
    elif art == 'saeule': [P(0, 0, h, 'quartz_pillar[axis=y]') for h in range(4)]
    elif art == 'statue': P(0, 0, 0, 'chiseled_quartz_block'); P(0, 0, 1, 'quartz_pillar[axis=y]'); P(0, 0, 2, 'end_rod[facing=up]')
    elif art == 'teppich':
        for u in range(L):
            for v in range(4):
                p = (ox + du[0] * u + dv[0] * v, y0, oz + du[1] * u + dv[1] * v)
                if not g(*p) and voll(g(p[0], p[1] - 1, p[2])): s(*p, 'red_carpet' if 0 < v < 3 else 'yellow_carpet')
NICHTVOLL = ('slab', 'stairs', 'fence', 'pane', 'lantern', 'carpet', 'bed', 'potted', 'azalea', 'campfire', 'end_rod', 'bars', '_wall', 'water', 'daylight', 'cauldron', 'composter')
def voll(b): return b is not None and (not any(n in b for n in NICHTVOLL) or 'type=double' in b or b in ('sea_lantern',))
for m in K['moebel']: moebel(*m)

# ── Licht ──
for r, c in K['M']['laternen']:
    X, Z = bx(c), bx(r)
    if ch(lo, c, r) in '.KTAB' and not g(X, EG, Z): q(X, EG, Z, X, EG + 2, Z, 'dark_oak_fence'); s(X, EG + 3, Z, 'lantern')
for l, r in ((0, lo), (1, hi)):
    y = (OG if l else EG) + 3
    for a in range(1, N, 4):
        for b in range(1, N, 4):
            for x, z in ((a, b), (a + 1, b), (a, b + 1), (a + 1, b + 1)):
                X, Z = bx(x), bx(z)
                if ch(r, x, z) in '._ABf' and voll(g(X, y + 1, Z)) and not g(X, y, Z) and not g(X, y - 1, Z): s(X, y, Z, 'lantern[hanging=true]'); break

# ── Einsatzwagen: steht quer vor dem Nordtor ──
wr, wc = K['M']['wagen']; X, Z = bx(wc) - 3, bx(wr) - 1
q(X, EG, Z, X + 7, EG + 3, Z + 3, None); q(X, EG, Z, X + 7, EG, Z + 3, 'black_concrete'); q(X, EG + 1, Z, X + 5, EG + 2, Z + 3, 'white_concrete'); q(X, EG + 1, Z, X + 5, EG + 1, Z + 3, 'blue_concrete')
q(X + 6, EG + 1, Z, X + 7, EG + 1, Z + 3, 'white_concrete'); q(X + 6, EG + 2, Z, X + 6, EG + 2, Z + 3, 'black_stained_glass'); s(X + 5, EG + 3, Z + 1, 'sea_lantern'); s(X + 5, EG + 3, Z + 2, 'redstone_lamp[lit=true]')
for x in (X + 1, X + 6):
    for z in (Z, Z + 3): s(x, EG, z, 'coal_block')

# ── Verbindungen von Zäunen, Mauern, Scheiben, Gittern ──
for (x, y, z), b in list(V.items()):
    art = 'fence' if 'fence' in b else 'pane' if 'pane' in b or 'iron_bars' in b else 'mauer' if b.endswith('_wall') else None
    if not art: continue
    z4 = {}
    for n, (dx, dz) in {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}.items():
        o = g(x + dx, y, z + dz); z4[n] = voll(o) or o is not None and (art == 'fence' and 'fence' in o or art == 'pane' and ('pane' in o or 'iron_bars' in o) or art == 'mauer' and '_wall' in o)
    if art == 'mauer': st = ','.join('%s=%s' % (n, 'low' if v else 'none') for n, v in z4.items()) + ',up=%s' % ('false' if (z4['north'] and z4['south'] and not z4['west'] and not z4['east']) or (z4['west'] and z4['east'] and not z4['north'] and not z4['south']) else 'true')
    else: st = ','.join('%s=%s' % (n, str(bool(v)).lower()) for n, v in z4.items())
    V[x, y, z] = b + '[' + st + ']'

# ── Begehbare Plätze: Fläche von der Straße aus ablaufen ──
def hoehe(x, y, z):
    """Laufhöhe in halben Blöcken, wenn man bei Block y stehen kann, sonst None"""
    u, a, o = g(x, y - 1, z), g(x, y, z), g(x, y + 1, z)
    frei = lambda b: b is None or 'carpet' in b
    if a and 'slab[type=bottom]' in a: return 2 * y + 1 if frei(o) and frei(g(x, y + 2, z)) else None
    if frei(a) and frei(o) and voll(u): return 2 * y
def saeule(x, z): return [h for h in (hoehe(x, y, z) for y in range(EG, SY - 3)) if h is not None]
wege = {}
def nach(p):
    x, h, z = p
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        k = (x + dx, z + dz)
        if k not in wege: wege[k] = saeule(*k) if 0 <= k[0] < SX and 0 <= k[1] < SZ else []
        for h2 in wege[k]:
            if abs(h2 - h) <= 2: yield (k[0], h2, k[1])
sr, sc = K['M']['sammeln']; start = next((bx(sc) + i, 2 * EG, bx(sr) + j) for i in range(4) for j in range(4) if 2 * EG in saeule(bx(sc) + i, bx(sr) + j))
ok = {start}; schl = deque([start])
while schl:
    for n in nach(schl.popleft()):
        if n not in ok: ok.add(n); schl.append(n)

plaetze = {}
for z in K['zonen']:
    l, xa, ya, xb, yb, name = z; h = 2 * (OG if l else EG)
    name = K['M']['orte'].get(name, name)
    p = [[X, h // 2, Z] for X in range(bx(xa), bx(xb) + 2) for Z in range(bx(ya), bx(yb) + 2)
         if all((X + i, h, Z + j) in ok for i in (-1, 0, 1) for j in (-1, 0, 1)) and zone(l, X // F - RAND, Z // F - RAND) in (z[5],)]
    zufall.shuffle(p); plaetze.setdefault(name, []).extend(p[:40])
def nah(r, c, l):
    h = 2 * (EG, OG, DA)[l]; X, Z = bx(c) + 1, bx(r) + 1
    return min((p for p in ok if p[1] == h), key=lambda p: (p[0] - X) ** 2 + (p[2] - Z) ** 2)
ein = [dict(name=e['n'], info=e['d'], ort=[(p := nah(*e['at']))[0], p[1] // 2, p[2]], yaw=(180 - e['yaw'] * 180 / 3.141592653589793) % 360) for e in K['M']['eingaenge']]
p = nah(sr, sc, 0)
json.dump(dict(groesse=[SX, SY, SZ], eingaenge=ein, sammeln=[p[0], p[1] // 2, p[2]], haeuser=K['M']['haeuser'], ruhig=K['M']['ruhig'], taeter=K['M']['taeter'], plaetze=plaetze), open(ZIEL + '/altstadt.json', 'w'), ensure_ascii=False, separators=(',', ':'))

pal = [None] + sorted(set(V.values())); nr = {b: i for i, b in enumerate(pal)}
with gzip.GzipFile(ZIEL + '/altstadt.blk.gz', 'wb', 9, mtime=0) as f:
    f.write(struct.pack('>iiii', SX, SY, SZ, len(pal)))
    for b in pal: t = ('minecraft:' + (b or 'air')).encode(); f.write(struct.pack('>H', len(t)) + t)
    f.write(b''.join(struct.pack('>H', nr[V.get((x, y, z))]) for y in range(SY) for z in range(SZ) for x in range(SX)))
print('Blöcke', len(V), 'Palette', len(pal), 'begehbar', len(ok)); print({k: len(v) for k, v in plaetze.items()}); print(ein)

# ── Vorschau (schräg von oben) ──
if len(sys.argv) > 1:
    import numpy as np; from PIL import Image
    FA = dict(sandstone=(216, 203, 155), white_terracotta=(209, 178, 161), calcite=(223, 224, 220), mushroom_stem=(203, 196, 185), deepslate=(65, 65, 70), brick=(150, 97, 83), stone_brick=(122, 121, 122), dark_oak=(66, 43, 20), spruce=(114, 84, 48), oak=(162, 130, 78), birch=(192, 175, 121), glow=(255, 200, 110), lantern=(255, 200, 110), orange=(230, 140, 50), black=(20, 20, 25), wool=(180, 60, 50), water=(50, 90, 200), hay=(190, 160, 40), quartz=(235, 230, 225), barrel=(130, 95, 55), bookshelf=(110, 85, 50), andesite=(136, 136, 137), blue=(45, 47, 143), white=(207, 213, 214), carpet=(160, 40, 35))
    def farbe(b):
        for k in ('stone_brick',) + tuple(FA):
            if k in b: return FA[k]
        return (125, 125, 125)
    bild = np.zeros((SZ * 4 + SY * 4 + 8, SX * 4, 3), np.uint8) + 40
    schnitt = int(sys.argv[2]) if len(sys.argv) > 2 else SY
    for z in range(SZ):
        for y in range(schnitt):
            for x in range(SX):
                b = g(x, y, z)
                if b:
                    c = np.array(farbe(b)); Y = (SY - y) * 4 + z * 4
                    bild[Y:Y + 4, x * 4:x * 4 + 4] = np.minimum(255, c * 1.1); bild[Y + 4:Y + 8, x * 4:x * 4 + 4] = c * .65
    Image.fromarray(bild).save(sys.argv[1])
