#!/usr/bin/env python3
"""Eigene Oberflächen der Stadt (32 x 32, kachelbar): ersetzt die Minecraft-Texturen von Straßen, Wänden, Böden, Glas. Aufruf: python3 texturen.py [vorschau.png]"""
import os, sys, math
import numpy as np
from PIL import Image
HIER = os.path.dirname(os.path.abspath(__file__)); ZIEL = os.path.join(HIER, '../src/main/resources/assets/minecraft/textures/block'); os.makedirs(ZIEL, exist_ok=True)
N = 32; Y, X = np.mgrid[0:N, 0:N]; T = {}
hexe = lambda h: np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)
def rausch(r, k):
    """kachelbares weiches Rauschen mit k Feldern je Kante, -1 bis 1"""
    g = r.random((k, k)); u = np.arange(N) * k / N; i = u.astype(int); f = u - i; f = f * f * (3 - 2 * f); a = lambda di, dj: g[np.ix_((i + di) % k, (i + dj) % k)]
    return ((a(0, 0) * (1 - f)[None] + a(0, 1) * f[None]) * (1 - f)[:, None] + (a(1, 0) * (1 - f)[None] + a(1, 1) * f[None]) * f[:, None]) * 2 - 1
def mal(name, f, farbe, alpha=None):
    b = np.clip(np.asarray(farbe, float) * f[..., None] if np.asarray(farbe).ndim == 1 else farbe * f[..., None], 0, 255); a = np.full((N, N), 255) if alpha is None else alpha
    T[name] = np.dstack([b, a]).astype(np.uint8)
S = lambda name: np.random.default_rng(sum(ord(c) * (i + 3) for i, c in enumerate(name)))
def putz(name, c, fleck=.05, korn=.025, grob=4):
    r = S(name); f = 1 + fleck * rausch(r, grob) + .5 * fleck * rausch(r, 8) + r.normal(0, korn, (N, N)); f[r.random((N, N)) < .012] *= .9
    mal(name, f, hexe(c))
def ziegel(name, c, h=8, b=16, fuge='8c857b', tiefe=.1, versatz=True, dick=1, zweit=None):
    r = S(name); C = np.zeros((N, N, 3)); f = np.ones((N, N)); R = N // h
    for z in range(R):
        v = b // 2 if versatz and z % 2 else 0
        for s in range(N // b):
            k = 1 + r.normal(0, tiefe); fa = hexe(zweit) if zweit and r.random() < .22 else hexe(c); ys, xs = slice(z * h, z * h + h), (np.arange(b) + s * b + v) % N; q = np.ones((h, b)) * k
            q[0] *= 1.13; q[:, 0] *= 1.06; q[-1 - dick] *= .84; q[:, -1 - dick] *= .9; C[ys][:, xs] = 0; bl = np.tile(fa, (h, b, 1)); bl[-dick:] = hexe(fuge); bl[:, -dick:] = hexe(fuge); q[-dick:] = 1; q[:, -dick:] = 1
            for i, xx in enumerate(xs): C[ys, xx] = bl[:, i]; f[ys, xx] = q[:, i]
    mal(name, f * (1 + r.normal(0, .035, (N, N)) + .04 * rausch(r, 4)), C)
def dielen(name, c, breit=8, stoss=True, quer=False):
    r = S(name); f = np.ones((N, N)); m = np.zeros((N, N))
    for i in range(N // breit):
        k = 1 + r.normal(0, .06); y = slice(i * breit, i * breit + breit); mas = np.cumsum(r.normal(0, 1, N)); mas -= np.linspace(mas[0], mas[-1], N); g_ = np.array([np.roll(np.sin(np.arange(N) * .2 * r.integers(1, 3) + mas * .1 + j), 0) for j in r.normal(0, 1.5, breit).cumsum()])
        f[y] = k * (1 + .045 * g_ + r.normal(0, .018, (breit, N))); f[i * breit] *= 1.09; f[i * breit + breit - 1] *= .66
        if stoss: x = (r.integers(0, 4) * 8 + 3) % N; f[y, x] *= .72; f[y, (x + 1) % N] *= 1.08
    mal(name, f.T if quer else f, hexe(c))
def platte(name, c, fugen=1, glanz=.05, korn=.018, fase=1.12, kante=.7, muster=None):
    r = S(name); k = N // fugen; f = 1 + glanz * rausch(r, 4) + r.normal(0, korn, (N, N)); a, b = X % k, Y % k
    f[(b == 0) | (a == 0)] *= fase; f[(b == k - 1) | (a == k - 1)] *= kante
    if fugen > 1: f *= 1 + (((X // k * 7 + Y // k * 3) % 4) - 1.5) * .03
    if muster is not None: f = f * muster
    mal(name, f, hexe(c))
def marmor(name, c, ader='b8b4ae', fugen=1):
    r = S(name); a = rausch(r, 4) + .5 * rausch(r, 8); w = np.exp(-(np.abs(np.sin((X + Y) * math.pi / 16 + a * 2.2)) * 7) ** 2) * .55; C = hexe(c) * (1 - w[..., None]) + hexe(ader) * w[..., None]; f = 1 + .02 * a + r.normal(0, .008, (N, N)); k = N // fugen
    f[(Y % k == k - 1) | (X % k == k - 1)] *= .86; f[(Y % k == 0) | (X % k == 0)] *= 1.03; mal(name, f, C)
def pflaster(name, c, n=14, fuge='5a5853', moos=0):
    r = S(name); p = np.stack([r.random(n) * N, r.random(n) * N], 1)
    for _ in range(6):                                                         # Steine gleichmäßig verteilen
        d = np.stack([np.minimum(np.abs(X - a), N - np.abs(X - a)) ** 2 + np.minimum(np.abs(Y - b), N - np.abs(Y - b)) ** 2 for a, b in p]); w = d.argmin(0)
        for i in range(n):
            m = w == i
            if m.any(): dx = (X[m] - p[i, 0] + N / 2) % N - N / 2; dy = (Y[m] - p[i, 1] + N / 2) % N - N / 2; p[i] = (p[i] + [dx.mean(), dy.mean()]) % N
    d = np.sqrt(np.sort(np.stack([np.minimum(np.abs(X - a), N - np.abs(X - a)) ** 2 + np.minimum(np.abs(Y - b), N - np.abs(Y - b)) ** 2 for a, b in p]), 0)); w = np.stack([np.minimum(np.abs(X - a), N - np.abs(X - a)) ** 2 + np.minimum(np.abs(Y - b), N - np.abs(Y - b)) ** 2 for a, b in p]).argmin(0); rand = d[1] - d[0]
    k = 1 + r.normal(0, .08, n); f = k[w] * (1.1 - .05 * d[0]) + r.normal(0, .035, (N, N)); C = np.tile(hexe(c), (N, N, 1)); C[rand < 1.1] = hexe(fuge if not moos else '5f7a3c'); f[rand < 1.1] = .9; f[(rand >= 1.1) & (rand < 2)] *= .88
    if moos: m = rausch(r, 4) + .6 * rausch(r, 8) > .25; C[m & (rand < 4)] = hexe('6b8a42')
    mal(name, f, C)
def welle(name, c, k=8, rost=0):
    r = S(name); f = 1 + .17 * np.sin(X * 2 * math.pi / k) + .04 * rausch(r, 4) + r.normal(0, .015, (N, N)); C = np.tile(hexe(c), (N, N, 1))
    if rost: m = np.clip((rausch(r, 4) + .7 * rausch(r, 8) - .2) * 2.2, 0, 1)[..., None] * rost; C = C * (1 - m) + hexe('9a5a34') * m
    mal(name, f, C)
def glas(name, c, a=70, rahmen=None):
    r = S(name); al = np.full((N, N), a); d = (X + Y) % N; al[(d > 5) & (d < 9)] += 14; f = np.ones((N, N)); f[(d > 5) & (d < 9)] *= 1.06; ra = (X == 0) | (Y == 0) | (X == N - 1) | (Y == N - 1); C = np.tile(hexe(c), (N, N, 1)); C[ra] = hexe(rahmen) if rahmen else hexe(c) * .7; al[ra] = 215; mal(name, f, C, np.clip(al, 0, 255))
def stoff(name, c):
    r = S(name); f = 1 + .06 * (((X + Y) % 4 < 2) * 2 - 1) * ((Y % 2) * 2 - 1) + .05 * rausch(r, 4) + r.normal(0, .03, (N, N)); mal(name, f, hexe(c))

# ── Straßen und Plätze ──
r = S('asphalt'); f = 1 + .05 * rausch(r, 4) + .03 * rausch(r, 8) + r.normal(0, .07, (N, N)); f[r.random((N, N)) < .06] *= 1.28; f[r.random((N, N)) < .05] *= .74; mal('gray_concrete', f, hexe('4a4d52'))
r = S('flick'); f = 1 + .05 * rausch(r, 4) + r.normal(0, .1, (N, N)); f[r.random((N, N)) < .1] *= 1.35; mal('gray_concrete_powder', f, hexe('43464b'))
platte('smooth_stone', 'a9a69e', 1); platte('smooth_stone_slab_side', 'a9a69e', 1); platte('light_gray_concrete', 'a3a29c', 1, kante=.9, fase=1.04, glanz=.07); platte('polished_andesite', '8d9092', 2); putz('andesite', '86898a', .08, .05)
ziegel('stone_bricks', '96938b', 16, 16, '6c6a64', .05); ziegel('cracked_stone_bricks', '8c8981', 16, 16, '5f5d58', .1); ziegel('mossy_stone_bricks', '87896f', 16, 16, '66793f', .08); platte('chiseled_stone_bricks', '9a978f', 1, muster=np.where((np.abs(X - 15.5) > 9) | (np.abs(Y - 15.5) > 9), 1, np.where((np.abs(X - 15.5) > 7) | (np.abs(Y - 15.5) > 7), .72, 1.06)))
pflaster('cobblestone', '8f8b84'); pflaster('mossy_cobblestone', '87857a', moos=1); pflaster('gravel', '8d877f', 60, '625d57'); ziegel('tuff_bricks', '74776f', 8, 16, '53554f', .07); platte('polished_tuff', '7a7d75', 1)
# ── Putz und Wände ──
for n, c in dict(white_concrete='e9e6df', white_terracotta='dccbb2', calcite='ded9ce', light_gray_terracotta='a39b90', yellow_terracotta='d7a452', pink_terracotta='c98a78', terracotta='b8694a', cyan_terracotta='5f7f83', light_blue_terracotta='8fb0b8', green_terracotta='6f8462', orange_terracotta='c97a44', lime_terracotta='9aa95a', brown_terracotta='7a5a44', red_terracotta='a34c3a', gray_terracotta='5a5450', purple_terracotta='7d5a68', black_concrete='24262a', mushroom_stem='e2dccb').items(): putz(n, c, .05, .022)
for n, c in dict(red='b8352c', blue='2f57a8', green='3f7d3c', orange='d9702a', yellow='e2b12f', cyan='1f8a92', light_blue='4aa3d6', magenta='b0408f', lime='7bbf2e', purple='6a3f9a', brown='6b4a33', pink='d9839c').items(): platte(n + '_concrete', c, 1, glanz=.05, korn=.012, fase=1.05, kante=.9)
ziegel('bricks', 'a4513a', 8, 16, 'b3a595', .1, zweit='8a3f30'); ziegel('mud_bricks', 'b08a63', 8, 16, '8d7153', .08); ziegel('deepslate_bricks', '4c5057', 8, 16, '34373c', .08); ziegel('deepslate_tiles', '3f434c', 8, 8, '2a2d33', .1); ziegel('red_nether_bricks', '8c3a30', 8, 16, '4e211d', .08)
putz('sandstone_top', 'dccba0', .04, .02); ziegel('cut_sandstone', 'd8c69a', 16, 32, 'b3a178', .03); ziegel('sandstone', 'd8c69a', 16, 32, 'b3a178', .03); putz('red_sandstone_top', 'c4754a', .04, .02); platte('polished_granite', 'a5745f', 1); platte('polished_diorite', 'd8d8d6', 1, kante=.86); platte('polished_blackstone', '34343c', 1); platte('polished_deepslate', '4a4d55', 1)
marmor('quartz_block_bottom', 'efece5'); marmor('quartz_block_top', 'efece5'); marmor('quartz_block_side', 'efece5'); platte('chiseled_quartz_block', 'ebe7de', 1, muster=np.where(np.hypot(X - 15.5, Y - 15.5) < 10, np.where(np.hypot(X - 15.5, Y - 15.5) < 8, 1.03, .8), 1)); platte('prismarine_bricks', '6fa9a3', 4, glanz=.04); platte('dark_prismarine', '3c6e69', 4, glanz=.04)
r = S('saeule'); mal('quartz_pillar', 1 + .09 * np.sin(X * math.pi / 4) + r.normal(0, .01, (N, N)), hexe('ece8df')); platte('quartz_pillar_top', 'ece8df', 1)
# ── Holz ──
for n, c in dict(spruce='8a623c', dark_oak='573a25', birch='cdb583', oak='b08a55', mangrove='8a4438', cherry='e0a99f', warped='3a7f7c', crimson='7d3a52', acacia='b5653a').items():
    dielen(n + '_planks', c); r = S(n); z = np.cumsum(r.normal(0, 1, (N, N)), 0) * .02; f = 1 + .07 * np.sin(X * 2 * math.pi / 8 + rausch(r, 2) * 1.6) + r.normal(0, .025, (N, N)); f[:, 0] *= .92
    if n in ('spruce', 'dark_oak', 'birch', 'oak', 'mangrove', 'cherry'): mal(f'stripped_{n}_log', f, hexe(c) * 1.06); d = np.hypot(X - 15.5, Y - 15.5); mal(f'stripped_{n}_log_top', 1 + .09 * np.sin(d * 1.5) + r.normal(0, .02, (N, N)), hexe(c) * 1.08)
# ── Metall ──
platte('iron_block', 'c3c7cb', 1, glanz=.03, korn=.012); 
for n, c, k in (('cut_copper', 'a4573f', 0), ('exposed_cut_copper', '9c6a52', .3), ('weathered_cut_copper', '5f8f84', .45), ('oxidized_cut_copper', '4f9d8c', .15)): welle(n, c, 8, k)
platte('copper_block', 'c06a4a', 1); platte('oxidized_copper', '55a894', 1)
# ── Glas und Stoff ──
glas('glass', 'dff0f5', 34, 'c9d3d8')
for n, c in dict(light_blue='7cc0ea', gray='4a525c', light_gray='b5c0c8', cyan='4aa7b8', white='eef2f4', orange='f0a24a', yellow='f0d05a', red='d8483c', lime='9ade5a', green='4a9a5a', blue='4a6ad0', black='1c2026').items(): glas(n + '_stained_glass', c, 105 if n not in ('gray', 'black') else 150)
for n, c in dict(white='ece9e4', red='ad2f2a', blue='345aa8', green='4c7a3e', orange='d9722e', yellow='e3b73a', cyan='2a8c94', light_blue='5aa9d8', magenta='b0489a', lime='84bf3a', black='26272c', gray='50545a', light_gray='a2a29e', brown='775238').items(): stoff(n + '_wool', c)
# ── Boden ──
r = S('moos'); mal('moss_block', 1 + .12 * rausch(r, 8) + r.normal(0, .08, (N, N)), hexe('6a8a3a')); r = S('erde'); mal('coarse_dirt', 1 + .1 * rausch(r, 8) + r.normal(0, .08, (N, N)), hexe('7a5c40')); mal('packed_mud', 1 + .06 * rausch(r, 4) + r.normal(0, .04, (N, N)), hexe('93735a')); r = S('pfad'); mal('dirt_path_top', 1 + .08 * rausch(r, 8) + r.normal(0, .06, (N, N)), hexe('ab8c5c')); r = S('sand'); mal('sand', 1 + .03 * rausch(r, 4) + r.normal(0, .03, (N, N)), hexe('e0d09c'))
# ── Lampen: warmes Milchglas mit dunklem Rahmen ──
def lampe(name, c, rand='3a3a40'): d = np.maximum(np.abs(X - 15.5), np.abs(Y - 15.5)); f = np.where(d > 14, 1, 1.12 - d * .014); C = np.where((d > 14)[..., None], hexe(rand), hexe(c)); mal(name, f, C)
for n, c in dict(sea_lantern='e6f2ff', shroomlight='ffc27a', glowstone='ffd08a', ochre_froglight_side='ffd98a', ochre_froglight_top='ffd98a', verdant_froglight_side='b9f5c0', verdant_froglight_top='b9f5c0', pearlescent_froglight_side='fbe4f2', pearlescent_froglight_top='fbe4f2').items(): lampe(n, c)

if __name__ == '__main__':
    for n, b in T.items():
        Image.fromarray(b).save(f'{ZIEL}/{n}.png')
    if len(sys.argv) > 1:
        L = list(T.items()); B = Image.new('RGB', (16 * 100, (len(L) + 15) // 16 * 100), (90, 120, 150))
        for i, (n, b) in enumerate(L): t = Image.fromarray(b); k = Image.new('RGBA', (96, 96)); [k.paste(t, (a * 32, c * 32)) for a in range(3) for c in range(3)]; B.paste(k, (i % 16 * 100 + 2, i // 16 * 100 + 2), k)
        B.save(sys.argv[1])
    print(len(T), 'Texturen')
