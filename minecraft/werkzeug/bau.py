"""Baukasten für die Clutch-Stadt: Blockraster, Fassaden, Dächer, Häuserarten, Bäume, Straßenmöbel."""
import random, zlib
import numpy as np
Y0 = 60                              # Welthöhe der untersten Schicht
SX = SZ = 856; SY = 100; M = 48      # Größe in Blöcken, M = Hügelrand
B0, EG, OG, DA = 4, 5, 10, 15        # Boden, Lauffläche EG, OG, Dach
V = np.zeros((SY, SZ, SX), np.uint16)
PAL = ['air']; NR = {'air': 0, None: 0}
def nr(b):
    i = NR.get(b)
    if i is None: i = NR[b] = len(PAL); PAL.append(b)
    return i
def s(x, y, z, b):
    if 0 <= x < SX and 0 <= y < SY and 0 <= z < SZ: V[y, z, x] = nr(b)
def g(x, y, z): return PAL[V[y, z, x]] if 0 <= x < SX and 0 <= y < SY and 0 <= z < SZ else 'air'
def leer(x, y, z): return 0 <= x < SX and 0 <= y < SY and 0 <= z < SZ and V[y, z, x] == 0
def a(x, y, z, b):
    if leer(x, y, z): V[y, z, x] = nr(b)
def q(x0, y0, z0, x1, y1, z1, b):
    x0, x1, y0, y1, z0, z1 = max(0, x0), min(SX - 1, x1), max(0, y0), min(SY - 1, y1), max(0, z0), min(SZ - 1, z1)
    if x0 > x1 or y0 > y1 or z0 > z1: return
    if callable(b):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                for x in range(x0, x1 + 1): V[y, z, x] = nr(b())
    else: V[y0:y1 + 1, z0:z1 + 1, x0:x1 + 1] = nr(b)
R = random.Random(11)
def mix(*l): return lambda: R.choice(l)
def ruf(b): return b() if callable(b) else b

GEG = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}
RI = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}
class Seite:
    """Eine Hausseite: t läuft an der Wand entlang, d = Tiefe nach innen (negativ = davor)."""
    def __init__(self, f, x0, z0, x1, z1):
        self.f, self.i = f, GEG[f]; self.quer = f in ('north', 'south'); self.n = (x1 - x0 if self.quer else z1 - z0) + 1
        self.e = (x0, z0, x1, z1); self.ax = 'x' if self.quer else 'z'
        self.li, self.re = ('west', 'east') if self.quer else ('north', 'south')      # Richtung t kleiner / größer
    def p(self, t, d):
        x0, z0, x1, z1 = self.e
        return {'north': (x0 + t, z0 + d), 'south': (x0 + t, z1 - d), 'west': (x0 + d, z0 + t), 'east': (x1 - d, z0 + t)}[self.f]
    def s(self, t, d, y, b): x, z = self.p(t, d); s(x, y, z, b)
    def a(self, t, d, y, b): x, z = self.p(t, d); a(x, y, z, b)
    def g(self, t, d, y): x, z = self.p(t, d); return g(x, y, z)
    def leer(self, t, d, y): x, z = self.p(t, d); return leer(x, y, z)
def seiten(x0, z0, x1, z1): return [Seite(f, x0, z0, x1, z1) for f in ('north', 'south', 'west', 'east')]
def huelle(x0, y0, z0, x1, y1, z1, b, dick=1):
    q(x0, y0, z0, x1, y1, z0 + dick - 1, b); q(x0, y0, z1 - dick + 1, x1, y1, z1, b); q(x0, y0, z0, x0 + dick - 1, y1, z1, b); q(x1 - dick + 1, y0, z0, x1, y1, z1, b)

# ── Gesims, Dächer ──
def gesims(x0, z0, x1, z1, y, tr, oben=None):
    """umlaufendes Gesims: Stufen kopfüber vor der Wand, darauf wahlweise Platten"""
    for S in seiten(x0, z0, x1, z1):
        for t in range(S.n): S.a(t, -1, y, f'{tr}_stairs[facing={S.i},half=top]'); oben and S.a(t, -1, y + 1, oben)
    for x, z in ((x0 - 1, z0 - 1), (x1 + 1, z0 - 1), (x0 - 1, z1 + 1), (x1 + 1, z1 + 1)): a(x, y, z, f'{tr}_slab[type=top]'); oben and a(x, y + 1, z, oben)
def walmdach(x0, z0, x1, z1, y, d, ueber=2, schwung=True, laterne=True, steil=1, first=None):
    """Walmdach mit Überstand; schwung = Traufe flach und Ecken hochgezogen"""
    x0 -= ueber; z0 -= ueber; x1 += ueber; z1 += ueber; ex, ez, fx, fz = x0, z0, x1, z1; h = y; lagen = min(x1 - x0, z1 - z0) // 2 + 1
    for i in range(lagen):
        if x0 > x1 or z0 > z1: break
        flach = schwung and i < 2 or steil == .5
        if flach:
            typ = 'bottom' if i % 2 == 0 else 'top'
            huelle(x0, h, z0, x1, h, z1, f'{d}_slab[type={typ}]'); h += i % 2
        else:
            for S in seiten(x0, z0, x1, z1):
                for t in range(S.n): S.s(t, 0, h, f'{d}_stairs[facing={S.i}]')
            for x, z, f, sh in ((x0, z0, 'east', 'outer_right'), (x1, z0, 'south', 'outer_right'), (x1, z1, 'west', 'outer_right'), (x0, z1, 'north', 'outer_right')): s(x, h, z, f'{d}_stairs[facing={f},shape={sh}]')
            h += 1
        x0 += 1; z0 += 1; x1 -= 1; z1 -= 1
    x0 -= 1; z0 -= 1; x1 += 1; z1 += 1
    if first and (x1 >= x0 and z1 >= z0): q(x0, h, z0, x1, h, z1, first)
    if schwung:
        for x, z, dx, dz in ((ex, ez, -1, -1), (fx, ez, 1, -1), (ex, fz, -1, 1), (fx, fz, 1, 1)):
            s(x, y, z, f'{d}_slab[type=top]'); s(x + dx, y + 1, z + dz, f'{d}_slab[type=bottom]'); s(x, y + 1, z, f'{d}_slab[type=bottom]')
            if laterne: a(x, y - 1, z, 'lantern[hanging=true]')
    return h
def satteldach(x0, z0, x1, z1, y, achse, d, wand, flach=False, ueber=1, balken='dark_oak', gaube=False, rand=None):
    """Satteldach. achse 1 = First ost-west, 2 = nord-süd. rand = abgesetzte Dachkante"""
    b = (z1 - z0 if achse == 1 else x1 - x0) + 1; rand = rand or d
    for k in range(-ueber, b + ueber):
        i = min(k, b - 1 - k) + 1; li = k < b / 2; h = y - 1 + ((i + 1) // 2 if flach else i)
        for t in range((x0 if achse == 1 else z0) - ueber, (x1 if achse == 1 else z1) + ueber + 1):
            px, pz = (t, z0 + k) if achse == 1 else (x0 + k, t); e0, e1 = (x0, x1) if achse == 1 else (z0, z1); m = rand if t in (e0 - ueber, e1 + ueber) else d
            if t in (e0, e1) and 0 <= k < b: q(px, y, pz, px, h - 1, pz, wand)
            if flach: s(px, h, pz, f"{m}_slab[type={'bottom' if i % 2 else 'top'}]")
            else:
                f = ('south' if li else 'north') if achse == 1 else ('east' if li else 'west')
                s(px, h, pz, f'{m}_stairs[facing={f}]'); i > 0 and t in (e0 - ueber, e1 + ueber) and a(px, h - 1, pz, f'{balken}_stairs[facing={GEG[f]},half=top]')
    top = y - 1 + ((b // 2 + 1) // 2 if flach else (b + 1) // 2)
    for t in range((x0 if achse == 1 else z0) - ueber, (x1 if achse == 1 else z1) + ueber + 1):          # First
        for k in ({(b - 1) // 2, b // 2}): px, pz = (t, z0 + k) if achse == 1 else (x0 + k, t); s(px, top + (0 if flach else 0 if b % 2 else 1), pz, f'{rand}_slab[type=bottom]') if not flach else None
    if not flach and b >= 7:                                                                            # Giebelfenster
        for e, f in ((0, -1), (1, 1)):
            m = (b - 1) // 2; yy = y + max(1, b // 6)
            for kk in ({m, b // 2}):
                px, pz = ((x0, x1)[e], z0 + kk) if achse == 1 else (x0 + kk, (z0, z1)[e]); s(px, yy, pz, 'orange_stained_glass_pane' if R.random() < .5 else 'glass_pane'); s(px, yy + 1, pz, 'glass_pane')
    if gaube and b >= 9:
        L = (x1 - x0 if achse == 1 else z1 - z0) + 1
        for t in range(3, L - 4, 6):
            for sd in (0, 1):
                f = (('north', 'south') if achse == 1 else ('west', 'east'))[sd]; S = Seite(f, x0, z0, x1, z1)
                for u in (0, 1, 2):
                    for dd in range(1, 5):
                        for yy in range(3): S.a(t + u, dd, y + 1 + yy, wand if u != 1 or yy != 1 or dd > 1 else 'orange_stained_glass_pane')
                    for dd in range(0, 6): S.a(t + u, dd, y + 4 + (u == 1), f'{d}_slab[type=bottom]' if u == 1 else f"{d}_stairs[facing={S.re if u == 0 else S.li}]")
    return top + 1
def kamin(x, y0, y1, z, b='bricks'):
    q(x, y0, z, x, y1, z, b); s(x, y1 + 1, z, 'campfire[lit=true,signal_fire=false]'); 
    for dx, dz, f in ((1, 0, 'west'), (-1, 0, 'east'), (0, 1, 'north'), (0, -1, 'south')): a(x + dx, y1 + 1, z + dz, f'spruce_trapdoor[facing={GEG[f]},open=true]')
def efeu(S, t, y0, y1, d=-1):
    for k in range(R.randint(2, 5)):
        for y in range(y1 - R.randint(0, 2), y0 - 1, -1):
            if R.random() < .15: break
            if 0 <= t + k < S.n and voll(S.g(t + k, d + 1, y)): S.a(t + k, d, y, f'vine[{S.i}=true]')

NICHTVOLL = ('clutch:', 'slab', 'stairs', 'fence', 'pane', 'lantern', 'carpet', '_bed', 'potted', 'azalea', 'campfire', 'end_rod', 'bars', '_wall', 'water', 'daylight', 'cauldron', 'composter', 'trapdoor', 'vine', 'leaves', 'door', 'chain', 'rail', 'button', 'ladder', 'scaffolding', 'banner', 'torch', 'fern', 'grass[', 'short_grass', 'poppy', 'dandelion', 'tulip', 'cornflower', 'oxeye', 'bluet', 'allium', 'lilac', 'rose_bush', 'peony', 'bush', 'sapling', 'mushroom_', 'rod', 'anvil', 'bell', 'skull', 'grindstone', 'stonecutter', 'lectern', 'hopper', 'cobweb', 'dead', 'candle', 'pot', 'lily', 'sugar', 'layers', 'pink_petals', 'big_drip', 'brewing', 'amethyst_cl', 'pickle', 'head', 'air', 'pressure', 'lever', 'wire', 'path', 'conduit', 'cake')
_voll = {}
def voll(b):
    v = _voll.get(b)
    if v is None: v = _voll[b] = b in ('sea_lantern', 'mushroom_stem', 'grass_block', 'grass_block[snowy=false]', 'jack_o_lantern[facing=north]') or 'type=double' in b or not any(n in b for n in NICHTVOLL)
    return v

# ── Dachaufbauten ──
def wassertank(x, y, z):
    for i, j in ((0, 0), (3, 0), (0, 3), (3, 3)): q(x + i, y, z + j, x + i, y + 1, z + j, 'spruce_fence')
    q(x, y + 2, z, x + 3, y + 2, z + 3, 'spruce_slab[type=top]'); q(x, y + 3, z, x + 3, y + 5, z + 3, mix('stripped_spruce_log', 'stripped_spruce_log', 'spruce_planks'))
    for S in seiten(x, z, x + 3, z + 3):
        for t in range(S.n): S.s(t, 0, y + 6, f'dark_oak_stairs[facing={S.i}]')
    q(x + 1, y + 7, z + 1, x + 2, y + 7, z + 2, 'dark_oak_slab[type=bottom]'); s(x + 1, y + 1, z, 'chain')
def klimageraet(x, y, z):
    q(x, y, z, x + 2, y, z + 1, 'light_gray_concrete'); s(x, y + 1, z, 'iron_trapdoor[open=false,half=bottom]'); s(x + 2, y + 1, z + 1, 'iron_trapdoor[open=false,half=bottom]'); s(x + 1, y, z, 'smooth_stone'); s(x + 1, y + 1, z, 'stone_slab[type=bottom]')
def antenne(x, y, z, h):
    s(x, y, z, 'polished_andesite'); q(x, y + 1, z, x, y + h, z, 'iron_bars'); s(x, y + h + 1, z, 'lightning_rod[facing=up]')
    for k in range(3, h, 3): a(x + 1, y + k, z, 'iron_bars'); a(x - 1, y + k, z, 'iron_bars')
def dachleben(x0, z0, x1, z1, y, r):
    b, t = x1 - x0, z1 - z0; frei = lambda X, Z, w, d: all(leer(i, y, j) for i in range(X, X + w) for j in range(Z, Z + d))
    for _ in range(max(2, b * t // 45)):
        X, Z = r.randint(x0 + 2, max(x0 + 2, x1 - 5)), r.randint(z0 + 2, max(z0 + 2, z1 - 5)); k = r.random()
        if not frei(X - 1, Z - 1, 6, 6): continue
        if k < .22: wassertank(X, y, Z)
        elif k < .5: klimageraet(X, y, Z)
        elif k < .6: antenne(X + 1, y, Z + 1, r.randint(4, 8))
        elif k < .75: q(X, y, Z, X + 2, y, Z + 1, 'daylight_detector')
        elif k < .9:
            q(X, y, Z, X + 3, y, Z, 'spruce_planks'); [s(X + i, y + 1, Z, r.choice(['azalea', 'flowering_azalea', 'fern', 'potted_red_tulip'])) if i % 2 == 0 or 1 else 0 for i in range(4)]; q(X, y, Z + 2, X + 1, y, Z + 2, 'spruce_stairs[facing=south]')
        else: q(X, y, Z, X + 2, y + 2, Z + 2, 'bricks'); s(X + 1, y, Z, 'iron_door[half=lower,facing=south]'); s(X + 1, y + 1, Z, 'iron_door[half=upper,facing=south]'); q(X, y + 3, Z, X + 2, y + 3, Z + 2, 'smooth_stone_slab[type=bottom]')

# ── Häuserarten ──
WOLLE = ['red', 'blue', 'green', 'orange', 'yellow', 'cyan', 'light_blue', 'magenta', 'lime', 'black']
def markise(S, t0, t1, y, farbe):
    for t in range(t0, t1 + 1): c = farbe if (t - t0) % 2 == 0 else 'white'; S.a(t, -1, y, f'{c}_wool'); S.a(t, -2, y - 1, f'{c}_carpet') if False else S.a(t, -2, y, f'spruce_trapdoor[facing={S.f},open=false,half=top]')
def tuer(S, t, y, holz='dark_oak', breit=1):
    for k in range(breit):
        hg = 'left' if k == 0 else 'right'
        for d in (0, 1): S.s(t + k, d, y, None); S.s(t + k, d, y + 1, None)
        S.s(t + k, 1, y, f'{holz}_door[half=lower,facing={S.i},hinge={hg}]'); S.s(t + k, 1, y + 1, f'{holz}_door[half=upper,facing={S.i},hinge={hg}]')
def zimmer(S, t, y, d, licht, r):
    """Was man durch ein Fenster sieht: Licht, Vorhang, Regal"""
    S.s(t, d, y, licht if licht else r.choice(['black_concrete', 'gray_wool', 'black_concrete']))
def laden(S, y, h, r, pal, eng=False):
    """Erdgeschoss mit Schaufenstern, Tür, Markise und Lampen"""
    n = S.n; m = n // 2; farbe = r.choice(WOLLE)
    for t in range(1, n - 1):
        if t in (m - 2, m + 1) or t % 6 == 0: S.s(t, 0, y, pal['sockel']); [S.s(t, 0, y + k, pal['pfeiler']) for k in range(1, h)]; continue
        if t in (m - 1, m): continue
        S.s(t, 0, y, pal['sockel'])
        for k in range(1, h - 1): S.s(t, 0, y + k, None); S.s(t, 1, y + k, 'glass_pane')
        S.s(t, 0, y + 1, r.choice(['potted_fern', 'potted_red_tulip', 'air', 'air', 'candle[candles=3,lit=true]', 'potted_azure_bluet'])); S.s(t, 1, y, pal['sockel'])
        u_, o_ = r.choice([('vitrine', None), ('regal_ware', 'regal_ware'), ('kleiderstange', None), ('tisch_hell', 'obstschale'), ('pflanze_gross', None), ('sessel_senf', None), ('kommode', 'fernseher'), ('regal_buecher', 'regal_buecher')]); S.s(t, 2, y, f'clutch:{u_}[facing={S.f}]'); o_ and S.s(t, 2, y + 1, f'clutch:{o_}[facing={S.f}]'); S.s(t, 3, y + 2, r.choice(['shroomlight', 'white_concrete', 'ochre_froglight'])); S.s(t, 3, y + 1, 'clutch:regal_ware[facing=%s]' % S.f); S.s(t, 3, y, 'clutch:regal_ware[facing=%s]' % S.f)
    tuer(S, m - 1, y, r.choice(['dark_oak', 'spruce', 'mangrove', 'birch']), 2)
    for t in (m - 1, m): S.s(t, 0, y + h - 2, None); S.s(t, 1, y + 2, 'glass_pane')
    if not eng: markise(S, 1, m - 3, y + h - 1, farbe); markise(S, m + 2, n - 2, y + h - 1, farbe)
    for t in (m - 2, m + 1): S.a(t, -1, y + h - 2, f'{farbe}_wall_banner[facing={S.f}]') if r.random() < .4 else S.a(t, -1, y + 2, 'lantern[hanging=true]') if S.leer(t, -1, y + 3) is False else S.a(t, -1, y + 2, f'wall_torch[facing={S.f}]')
    for t in (1, n - 2):
        if r.random() < .5 and S.leer(t, -1, y): S.a(t, -1, y, 'clutch:%s[facing=%s]' % (r.choice(['blumenkasten', 'pflanze_busch', 'muelleimer', 'getraenke_unten']), S.f)); 'getraenke' in S.g(t, -1, y) and S.a(t, -1, y + 1, f'clutch:getraenke_oben[facing={S.f}]')

HP = [dict(wand='bricks', pfeiler='polished_granite', sockel='stone_bricks', trim='stone_brick', glas='glass_pane', kante='smooth_stone'),
      dict(wand='mud_bricks', pfeiler='smooth_sandstone', sockel='cut_sandstone', trim='smooth_sandstone', glas='glass_pane', kante='smooth_sandstone'),
      dict(wand='light_gray_terracotta', pfeiler='polished_deepslate', sockel='polished_deepslate', trim='polished_deepslate', glas='light_blue_stained_glass_pane', kante='polished_deepslate'),
      dict(wand='white_concrete', pfeiler='smooth_quartz', sockel='polished_andesite', trim='smooth_quartz', glas='cyan_stained_glass_pane', kante='smooth_quartz'),
      dict(wand='deepslate_bricks', pfeiler='polished_blackstone', sockel='polished_blackstone', trim='polished_blackstone', glas='gray_stained_glass_pane', kante='polished_blackstone'),
      dict(wand='terracotta', pfeiler='smooth_red_sandstone', sockel='polished_granite', trim='smooth_red_sandstone', glas='glass_pane', kante='smooth_red_sandstone'),
      dict(wand='tuff_bricks', pfeiler='polished_tuff', sockel='polished_tuff', trim='polished_tuff', glas='light_gray_stained_glass_pane', kante='polished_tuff'),
      dict(wand='pink_terracotta', pfeiler='white_concrete', sockel='polished_diorite', trim='quartz', glas='glass_pane', kante='smooth_quartz')]
TREPPEN = {'polished_granite', 'stone_brick', 'smooth_sandstone', 'polished_deepslate', 'smooth_quartz', 'polished_blackstone', 'smooth_red_sandstone', 'polished_tuff', 'quartz', 'dark_oak', 'spruce'}
def hochhaus(x0, z0, x1, z1, h, vorne, r):
    p = r.choice(HP); st = max(3, round(h / 3)); fh = 4; eg = 5; H = eg + st * fh; art = r.randrange(3)
    huelle(x0, EG, z0, x1, EG + H, z1, p['wand'], 2); q(x0 + 2, EG - 1, z0 + 2, x1 - 2, EG - 1, z1 - 2, 'spruce_planks'); q(x0 + 2, EG + eg - 1, z0 + 2, x1 - 2, EG + eg - 1, z1 - 2, 'smooth_stone')
    for S in seiten(x0, z0, x1, z1):
        n = S.n; feld = 4 if n % 4 <= 1 else 5 if n % 5 <= 1 else 4
        for t in range(n): S.s(t, 0, EG, p['sockel'])
        for i in range(st):
            y = EG + eg + i * fh; hell = r.random()
            for t in range(n):
                k = t % feld
                if t in (0, n - 1) or k == 0: [S.s(t, 0, y + j, p['pfeiler']) for j in range(fh)]; continue
                if t > n - 1 - (n - 1) % feld and (n - 1) % feld < 3: continue
                if art == 0 and k == 1 and feld == 5: continue
                licht = r.choice(['ochre_froglight', 'shroomlight', 'glowstone']) if r.random() < .33 else None
                for j in (1, 2): S.s(t, 0, y + j, None); S.s(t, 1, y + j, p['glas']); zimmer(S, t, y + j, 2, licht, r)
                if art != 2: S.s(t, 0, y + 1, f"{p['trim']}_slab[type=bottom]"); S.s(t, 0, y + 2, None)
                else: S.s(t, 0, y + 0, p['kante']); S.s(t, 0, y + 1, None)
                S.s(t, 0, y + 3, p['wand']); 
                if art == 1: S.a(t, -1, y, f"{p['trim']}_stairs[facing={S.i},half=top]") if i % 2 == 0 else 0
            if art == 0:                                                       # Balkone in einem Feld
                bt = 1 + feld * (i % 2)
                if bt + 2 < n - 1:
                    for t in range(bt, bt + feld - 1): S.a(t, -1, y, f"{p['trim']}_slab[type=top]"); S.a(t, -1, y + 1, f'iron_trapdoor[facing={S.i},open=true]'); S.s(t, 0, y + 1, None)
            if r.random() < .5:
                t = r.randrange(1, n - 1)
                if t % feld and S.leer(t, -1, y) and S.leer(t, -1, y + 1): S.a(t, -1, y, f'clutch:klimageraet[facing={S.f}]')
        if S.f == vorne: laden(S, EG, eg, r, p)
        elif S.f == GEG[vorne] and n > 9:                                      # Feuertreppe an der Rückseite
            for i in range(st):
                y = EG + eg + i * fh; o = 2 if i % 2 else 5
                for t in range(2, 8): S.s(t, -1, y, 'iron_trapdoor[half=top,open=false]'); S.s(t, -2, y, 'iron_trapdoor[half=top,open=false]'); S.s(t, -2, y + 1, 'iron_bars')
                for j in range(fh): S.s(o + 1, -1, y + 1 + j - fh + 0, f'ladder[facing={S.f}]') if voll(S.g(o + 1, 0, y + 1 + j - fh)) else 0
        else:
            for t in range(3, n - 3, feld): 
                for j in (1, 2): S.s(t, 0, EG + j, p['glas']); S.s(t, 1, EG + j, 'black_concrete')
            efeu(S, r.randrange(1, max(2, n - 5)), EG, EG + r.randint(5, 14)) if r.random() < .4 else 0
    gesims(x0, z0, x1, z1, EG + eg - 1, p['trim']); D = EG + H
    q(x0 + 1, D, z0 + 1, x1 - 1, D, z1 - 1, mix('smooth_stone', 'light_gray_concrete', 'smooth_stone')); gesims(x0, z0, x1, z1, D, p['trim'], f"{p['trim']}_slab[type=bottom]"); huelle(x0, D + 1, z0, x1, D + 1, z1, p['kante'])
    if art == 1 and x1 - x0 > 11 and z1 - z0 > 11:                             # zurückgesetztes Dachgeschoss
        X0, Z0, X1, Z1 = x0 + 3, z0 + 3, x1 - 3, z1 - 3; huelle(X0, D + 1, Z0, X1, D + 4, Z1, p['wand'])
        for S in seiten(X0, Z0, X1, Z1):
            for t in range(1, S.n - 1): 
                if t % 3: S.s(t, 0, D + 2, 'orange_stained_glass_pane'); S.s(t, 0, D + 3, 'orange_stained_glass_pane'); S.s(t, 1, D + 3, 'glowstone')
        q(X0, D + 5, Z0, X1, D + 5, Z1, p['kante']); gesims(X0, Z0, X1, Z1, D + 5, p['trim']); dachleben(X0, Z0, X1, Z1, D + 6, r)
    else: dachleben(x0 + 1, z0 + 1, x1 - 1, z1 - 1, D + 1, r)

def fachwerk(x0, z0, x1, z1, h, vorne, r, dach=None, farbe=None, achse=0, innen=False):
    """Altstadthaus: Steinsockel, vorkragende Obergeschosse, Balken, Läden, Blumenkästen, steiles Dach"""
    w = farbe or r.choice(['white_terracotta', 'calcite', 'smooth_sandstone', 'yellow_terracotta', 'mushroom_stem', 'white_concrete', 'pink_terracotta']); d = dach or r.choice(['deepslate_tile', 'brick', 'dark_oak', 'mud_brick', 'deepslate_tile', 'brick'])
    b = r.choice(['dark_oak', 'spruce', 'dark_oak']); lad = r.choice(['spruce', 'mangrove', 'warped', 'dark_oak', 'oak', 'birch']); st = max(1, min(3, round(h / 3.6)))
    stein = mix('stone_bricks', 'stone_bricks', 'cobblestone', 'andesite', 'mossy_stone_bricks', 'cracked_stone_bricks')
    huelle(x0, EG, z0, x1, EG + 3, z1, stein, 2); q(x0, EG + 4, z0, x1, EG + 4, z1, f'{b}_planks')
    for S in seiten(x0, z0, x1, z1):
        n = S.n
        if S.f == vorne: laden(S, EG, 4, r, dict(sockel='stone_bricks', pfeiler=f'stripped_{b}_log')) if r.random() < .6 else (tuer(S, n // 2 - 1, EG, b, 2), S.a(n // 2 - 2, -1, EG + 2, f'wall_torch[facing={S.f}]'), S.a(n // 2 + 1, -1, EG + 2, f'wall_torch[facing={S.f}]'), [S.a(n // 2 - 1 + k, -1, EG + 3, f'{b}_stairs[facing={S.i}]') for k in (0, 1)])
        for t in range(2, n - 2, 4):
            if S.f != vorne: 
                for k in (1, 2): S.s(t, 0, EG + k, None); S.s(t, 1, EG + k, 'orange_stained_glass_pane' if r.random() < .4 else 'glass_pane'); S.s(t, 2, EG + k, 'spruce_planks')
                S.s(t, 0, EG + 1, 'stone_brick_slab[type=bottom]'); S.s(t, 0, EG + 3, 'chiseled_stone_bricks')
    X0, Z0, X1, Z1 = x0 - 1, z0 - 1, x1 + 1, z1 + 1                            # Obergeschosse ragen einen Block vor
    for S in seiten(X0, Z0, X1, Z1):
        for t in range(S.n):
            S.a(t, 0, EG + 4, f'stripped_{b}_log[axis={S.ax}]')
            if t % 4 == 1: S.a(t, 0, EG + 3, f'{b}_stairs[facing={S.i},half=top]')
    y = EG + 5
    for i in range(st):
        huelle(X0, y, Z0, X1, y + 3, Z1, w, 1); huelle(X0 + 1, y, Z0 + 1, X1 - 1, y + 3, Z1 - 1, w, 1)
        for S in seiten(X0, Z0, X1, Z1):
            n = S.n; fe = [t for t in range(2, n - 3) if (t - 2) % 5 in (0, 1)]
            for t in range(n):
                if t in (0, n - 1) or (t - 2) % 5 == 3: [S.s(t, 0, y + k, f'{b}_log[axis=y]') for k in range(4)]
                S.s(t, 0, y + 4, f'{b}_log[axis={S.ax}]')
            for t in fe:
                li = r.random() < .4; erst = (t - 2) % 5 == 0
                for k in (1, 2): S.s(t, 0, y + k, 'glass_pane'); zimmer(S, t, y + k, 1, 'shroomlight' if li else None, r)
                if erst and t + 1 in fe:
                    for tt, _ in ((t - 1, 0), (t + 2, 0)): S.a(tt, -1, y + 1, f'{lad}_trapdoor[facing={S.f},open=true]'); S.a(tt, -1, y + 2, f'{lad}_trapdoor[facing={S.f},open=true]')
                    if r.random() < .55:
                        for tt in (t, t + 1): S.a(tt, -1, y, f'{lad}_trapdoor[facing={S.f},open=false,half=top]'); S.a(tt, -1, y + 1, r.choice(['potted_red_tulip', 'potted_azure_bluet', 'potted_fern', 'potted_poppy', 'potted_dandelion']))
                    else: 
                        for tt in (t, t + 1): S.a(tt, -1, y, f'{b}_stairs[facing={S.i},half=top]')
        y += 5; q(X0 + 1, y - 1, Z0 + 1, X1 - 1, y - 1, Z1 - 1, f'{b}_planks')
    achse = achse or (1 if x1 - x0 > z1 - z0 else 2); br = min(x1 - x0, z1 - z0); b2 = (Z1 - Z0 if achse == 1 else X1 - X0) + 1
    t = satteldach(X0, Z0, X1, Z1, y, achse, d, w, b2 > 21, 1, b, b2 <= 21, rand='dark_oak' if d != 'dark_oak' else 'spruce')
    kx, kz = (x0 + 3, z0 + (z1 - z0) // 3) if achse == 1 else (x0 + (x1 - x0) // 3, z0 + 3); kamin(kx, y, t + 1, kz, r.choice(['bricks', 'cobblestone', 'stone_bricks']))
    S = Seite(r.choice([f for f in RI if f != vorne]), X0, Z0, X1, Z1); r.random() < .5 and efeu(S, r.randrange(0, max(1, S.n - 5)), EG + 1, y - 1)

def pagode(x0, z0, x1, z1, h, vorne, r):
    holz = r.choice(['mangrove', 'dark_oak', 'cherry', 'spruce', 'mangrove']); w = r.choice(['white_concrete', 'calcite', 'white_terracotta', 'smooth_quartz']); d = r.choice(['deepslate_tile', 'deepslate_tile', 'warped', 'dark_prismarine', 'dark_oak', 'polished_blackstone']); first = {'deepslate_tile': 'polished_deepslate_slab[type=bottom]'}.get(d, 'dark_oak_slab[type=bottom]')
    st = 2 if h > 5 else 1 + (r.random() < .4); y = EG; q(x0, EG - 1, z0, x1, EG - 1, z1, 'polished_andesite')
    for i in range(st + (r.random() < .25 and x1 - x0 > 13 and z1 - z0 > 13)):
        fh = 5 if i == 0 else 4; e = i * 2; X0, Z0, X1, Z1 = x0 + e, z0 + e, x1 - e, z1 - e
        if X1 - X0 < 6 or Z1 - Z0 < 6: break
        huelle(X0, y, Z0, X1, y + fh - 1, Z1, w, 1); q(X0 + 1, y - 1, Z0 + 1, X1 - 1, y - 1, Z1 - 1, 'spruce_planks')
        for S in seiten(X0, Z0, X1, Z1):
            n = S.n; m = n // 2
            for t in range(n):
                if t in (0, n - 1) or t % 4 == 0: [S.s(t, 0, y + k, f'stripped_{holz}_log[axis=y]') for k in range(fh)]
                else:
                    li = r.random() < .5
                    for k in range(1, fh - 1): S.s(t, 0, y + k, 'orange_stained_glass_pane' if li else 'white_stained_glass_pane'); S.s(t, 1, y + k, ('shroomlight' if li else 'light_gray_wool') if k == 2 else f'{holz}_planks')
                    S.s(t, 0, y, 'polished_andesite' if i == 0 else f'{holz}_planks')
                S.s(t, 0, y + fh - 1, f'stripped_{holz}_log[axis={S.ax}]')
                if t % 4 == 0: S.a(t, -1, y + fh - 1, f'{holz}_stairs[facing={S.i},half=top]')
            if i == 0 and S.f == vorne:
                tuer(S, m - 1, y, holz if holz != 'dark_oak' else 'spruce', 2)
                for t in (m - 1, m): S.s(t, 0, y + 2, f'{holz}_slab[type=top]'); S.s(t, 0, y + 3, w)
                for t in (m - 3, m + 2): S.a(t, -1, y, 'polished_andesite'); S.a(t, -1, y + 1, r.choice(['bamboo[leaves=small]', 'flowering_azalea', 'lantern'])) if S.g(t, -1, y) == 'polished_andesite' else 0
        y += fh
        letzte = not (i + 1 < st) or X1 - X0 < 11 or Z1 - Z0 < 11
        if letzte: q(X0 + 1, y - 1, Z0 + 1, X1 - 1, y - 1, Z1 - 1, 'spruce_planks'); t = walmdach(X0, Z0, X1, Z1, y, d, 2, True, True, 1, first); break
        x, z, X, Z = X0 - 2, Z0 - 2, X1 + 2, Z1 + 2                            # Vordachkranz
        for k in range(4): huelle(x + k, y + k // 2, z + k, X - k, y + k // 2, Z - k, f"{d}_slab[type={'top' if k % 2 else 'bottom'}]")
        for cx, cz, dx, dz in ((x, z, -1, -1), (X, z, 1, -1), (x, Z, -1, 1), (X, Z, 1, 1)): s(cx, y, cz, f'{d}_slab[type=top]'); s(cx + dx, y + 1, cz + dz, f'{d}_slab[type=bottom]'); a(cx, y - 1, cz, 'lantern[hanging=true]')
        y += 2

LAEDEN, BAENKE = [], []                                                         # feste Plätze für die Leute der Stadt
YAW = dict(south=0, west=90, north=180, east=270)
def markt(x0, z0, x1, z1, vorne, r):
    """offener Laden zum Reingehen mit Blechdach"""
    w = r.choice(['orange_terracotta', 'white_terracotta', 'yellow_terracotta', 'cyan_terracotta', 'mud_bricks', 'light_blue_terracotta', 'bricks', 'green_terracotta']); farbe = r.choice(WOLLE); cu = r.choice(['waxed_cut_copper', 'waxed_exposed_cut_copper', 'waxed_weathered_cut_copper', 'waxed_oxidized_cut_copper'])
    huelle(x0, EG, z0, x1, EG + 3, z1, w); q(x0 + 1, EG - 1, z0 + 1, x1 - 1, EG - 1, z1 - 1, mix('smooth_stone', 'polished_andesite')); huelle(x0, EG, z0, x1, EG, z1, 'stone_bricks')
    for x, z in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)): q(x, EG, z, x, EG + 3, z, 'stripped_spruce_log')
    for S in seiten(x0, z0, x1, z1):
        n = S.n
        if S.f == vorne:
            px, pz = S.p(n // 2 + 3 if n > 9 else n // 2 + 2, 3); LAEDEN.append((px, pz, YAW[S.f]))
            for t in range(1, n - 1):
                if t % 5 == 0: [S.s(t, 0, EG + k, 'stripped_spruce_log') for k in range(4)]; continue
                for k in range(3): S.s(t, 0, EG + k, None)
                S.s(t, 0, EG + 3, 'stripped_spruce_log[axis=%s]' % S.ax)
            markise(S, 1, n - 2, EG + 3, farbe); m = n // 2
            for t in range(2, n - 2):
                if abs(t - m) > 1: S.s(t, 2, EG, f'clutch:theke[facing={S.f}]'); S.a(t, 2, EG + 1, 'clutch:%s[facing=%s]' % (r.choice(['obstschale', 'obstschale', 'pflanze_klein', 'kaffeemaschine', 'tasse', 'kasse']), S.f))
                if t % 4 == 2 and r.random() < .7: S.a(t, -1, EG, 'clutch:%s[facing=%s]' % (r.choice(['kiste_holz', 'karton', 'hocker', 'blumenkasten', 'kiste_holz']), S.f)); 
        else:
            for t in range(2, n - 2):
                if t % 4 < 2: S.s(t, 0, EG + 2, 'glass_pane')
                k = r.random(); S.s(t, 1, EG, f"clutch:{'regal_ware' if k < .7 else 'kiste_holz'}[facing={S.i}]"); S.s(t, 1, EG + 1, f"clutch:{'regal_ware' if k < .7 else 'karton'}[facing={S.i}]")
            r.random() < .4 and efeu(S, r.randrange(0, max(1, n - 4)), EG, EG + 3)
    quer = vorne in ('north', 'south'); L = (z1 - z0 if quer else x1 - x0)                                                   # Pultdach, steigt nach hinten
    for k in range(-2, L + 2):
        kk = k if vorne in ('north', 'west') else L - k; hh = EG + 4 + max(0, kk + 2) // 4; typ = 'top' if max(0, kk + 2) % 4 > 1 else 'bottom'
        for t in range(-1, (x1 - x0 if quer else z1 - z0) + 2):
            px, pz = (x0 + t, z0 + k) if quer else (x0 + k, z0 + t)
            if x0 <= px <= x1 and z0 <= pz <= z1 and (px in (x0, x1) or pz in (z0, z1)): q(px, EG + 4, pz, px, hh - 1, pz, w)
            s(px, hh, pz, (cu if (t // 3 + k // 5) % 4 else r.choice(['waxed_cut_copper', 'waxed_weathered_cut_copper'])) + f'_slab[type={typ}]')
    for x in range(x0 + 3, x1 - 1, 5):
        for z in range(z0 + 3, z1 - 1, 5): a(x, EG + 3, z, 'lantern[hanging=true]') if not leer(x, EG + 4, z) else (a(x, EG + 4, z, 'chain'), a(x, EG + 3, z, 'lantern[hanging=true]'))
    y = EG + 6 + L // 4; r.random() < .5 and klimageraet(x0 + 2, y, z0 + 2) if False else None

def modern(x0, z0, x1, z1, h, vorne, r):
    w = r.choice(['white_concrete', 'smooth_quartz', 'light_gray_concrete', 'white_concrete']); holz = r.choice(['stripped_oak_wood', 'stripped_spruce_wood', 'stripped_birch_wood', 'stripped_dark_oak_wood']); glas = r.choice(['light_blue_stained_glass', 'gray_stained_glass', 'glass', 'cyan_stained_glass']); st = max(2, round(h / 3.3)); fh = 5
    for i in range(st):
        y = EG + i * fh; e = [0, 1, 0, 2][(i + r.randrange(2)) % 4] if i else 1; X0, Z0, X1, Z1 = x0 + e, z0 + e, x1 - e, z1 - e
        q(x0, y + 4, z0, x1, y + 4, z1, w); q(x0 + 1, y - 1, z0 + 1, x1 - 1, y - 1, z1 - 1, 'birch_planks' if i else 'polished_diorite')
        for S in seiten(X0, Z0, X1, Z1):
            n = S.n; teil = r.randrange(3)
            for t in range(n):
                ho = t in (0, n - 1) or (teil == 0 and t < n // 3) or (teil == 1 and t > 2 * n // 3)
                for k in range(4): S.s(t, 0, y + k, (holz if teil < 2 and t not in (0, n - 1) else w) if ho else glas)
                if not ho and t % 4 == 2: [S.s(t, 0, y + k, 'polished_blackstone') for k in range(4)]
                if not ho: S.s(t, 2, y, r.choice(['air', 'air', 'white_wool', 'flowering_azalea', 'bookshelf', 'dark_oak_stairs[facing=%s]' % S.i])); t % 5 == 1 and S.s(t, 2, y + 3, 'sea_lantern')
            if i == 0 and S.f == vorne:
                m = n // 2; tuer(S, m - 1, y, 'birch', 2); S.s(m - 1, 0, y + 2, None); S.s(m, 0, y + 2, None); S.s(m - 1, 1, y + 2, glas); S.s(m, 1, y + 2, glas)
                for t in (m - 3, m + 2): S.a(t, -1, y, 'white_concrete'); S.a(t, -1, y + 1, 'flowering_azalea')
            if e >= 1 and i:                                                   # Terrasse mit Glasbrüstung
                A = Seite(S.f, x0, z0, x1, z1)
                for t in range(A.n): A.a(t, 0, y, 'glass_pane')
        for S in seiten(x0, z0, x1, z1):                                       # Lichtband unter der Deckenkante
            for t in range(0, S.n): S.a(t, -1, y + 4, f'smooth_quartz_slab[type=top]')
    D = EG + st * fh; huelle(x0, D, z0, x1, D, z1, 'glass_pane'); mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
    for x, z in ((x0 + 2, z0 + 2), (x1 - 4, z0 + 2), (x0 + 2, z1 - 3)): q(x, D, z, x + 2, D, z + 1, 'moss_block'); [a(x + k, D + 1, z + k % 2, r.choice(['flowering_azalea', 'azalea', 'fern', 'oxeye_daisy'])) for k in range(3)]
    for x, z in ((mx - 2, mz - 2), (mx + 2, mz - 2), (mx - 2, mz + 2), (mx + 2, mz + 2)): q(x, D, z, x, D + 2, z, 'stripped_oak_log')
    for x in range(mx - 3, mx + 4):
        if (x - mx) % 2 == 0 or 1: q(x, D + 3, mz - 3, x, D + 3, mz + 3, f'oak_slab[type=bottom]') if (x - mx) % 2 == 0 else None
    q(mx - 1, D, mz, mx + 1, D, mz, 'oak_slab[type=top]'); a(mx, D + 1, mz, 'lantern'); klimageraet(x1 - 5, D, z1 - 4)

def rohbau(x0, z0, x1, z1, h, vorne, r):
    st = 2 + r.randrange(3); q(x0, EG - 1, z0, x1, EG - 1, z1, mix('coarse_dirt', 'gravel', 'gray_concrete_powder'))
    for i in range(st):
        y = EG + i * 5; 
        for x in list(range(x0 + 1, x1, 6)) + [x1 - 1]:
            for z in list(range(z0 + 1, z1, 6)) + [z1 - 1]: q(x, y, z, x, y + 3, z, 'light_gray_concrete' if i < st - 1 or r.random() < .7 else 'iron_bars')
        if i < st - 1: q(x0 + 1, y + 4, z0 + 1, x1 - 1, y + 4, z1 - 1, mix('light_gray_concrete', 'light_gray_concrete', 'smooth_stone'))
        for S in seiten(x0 + 1, z0 + 1, x1 - 1, z1 - 1):
            for t in range(1, S.n - 1):
                if r.random() < .25 and i < st - 1: [S.a(t, 0, y + k, 'bricks') for k in range(r.randint(1, 4))]
            if S.f == vorne or S.f == S.li:
                for t in range(S.n):
                    if i < st - 1 or 1: S.a(t, -1, y + 3, 'scaffolding[distance=0]'); t % 4 == 0 and [S.a(t, -1, y + k, 'scaffolding[distance=0]') for k in range(3)]
        a(x0 + 4, y, z0 + 4, 'lantern')
    for x, z in ((x0 + 3, z1 - 3), (x1 - 4, z0 + 4)): q(x, EG, z, x + 2, EG + 1, z + 1, 'bricks'); s(x, EG + 2, z, 'brick_slab[type=bottom]')
    if x1 - x0 > 12 and z1 - z0 > 12:                                          # Kran
        kx, kz = x1 - 2, z1 - 2; H = min(SY - 6, EG + st * 5 + 12)
        q(kx, EG, kz, kx, H, kz, 'yellow_concrete'); [s(kx, y, kz, 'black_concrete') for y in range(EG, H, 6)]; q(kx - 14, H, kz, kx + 5, H, kz, 'yellow_concrete'); q(kx - 14, H + 1, kz, kx, H + 1, kz, 'iron_bars'); q(kx + 3, H - 1, kz, kx + 5, H - 1, kz, 'gray_concrete')
        q(kx - 11, H - 8, kz, kx - 11, H - 1, kz, 'chain'); q(kx - 12, H - 9, kz, kx - 10, H - 9, kz, 'iron_block'); s(kx, H + 1, kz, 'redstone_lamp[lit=true]')

# ── Bäume, Grün ──
def laub(x, y, z, r, b, zf, dy=1.0):
    k = int(r + 1)
    for j in range(-k, k + 1):
        for i in range(-k, k + 1):
            for l in range(-k, k + 1):
                if i * i + l * l + (j * dy) ** 2 <= r * r + zf.uniform(-1.2, .8): a(x + i, y + j, z + l, b)
def baum(x, z, art, r, y=EG):
    blatt = lambda n: f'{n}_leaves[persistent=true]'
    if art == 'fichte':
        h = r.randint(9, 16); q(x, y, z, x, y + h - 1, z, 'spruce_log')
        for i in range(3, h + 2):
            k = (h + 2 - i) * .36 * (1.15 if i % 2 else .75); k = min(k, 3.6)
            for dx in range(-4, 5):
                for dz in range(-4, 5):
                    if dx * dx + dz * dz <= k * k + .3: a(x + dx, y + i, z + dz, blatt('spruce'))
    elif art == 'birke': h = r.randint(6, 10); q(x, y, z, x, y + h - 1, z, 'birch_log'); laub(x, y + h - 1, z, 2.4, blatt('birch'), r, .75)
    elif art == 'kirsche':
        h = r.randint(4, 6); q(x, y, z, x, y + h, z, 'cherry_log'); dx, dz = r.choice([(1, 0), (-1, 0), (0, 1), (0, -1)])
        for k in (1, 2): s(x + dx * k, y + h - 1 + k // 2, z + dz * k, 'cherry_log[axis=%s]' % ('x' if dx else 'z')); s(x - dx * k, y + h - 2 + k // 2, z - dz * k, 'cherry_log[axis=%s]' % ('x' if dx else 'z'))
        laub(x + dx * 2, y + h + 1, z + dz * 2, 2.6, blatt('cherry'), r, 1.3); laub(x - dx * 2, y + h, z - dz * 2, 2.4, blatt('cherry'), r, 1.3); laub(x, y + h + 2, z, 2.6, blatt('cherry'), r, 1.3)
        for _ in range(14): X, Z = x + r.randint(-4, 4), z + r.randint(-4, 4); voll(g(X, y - 1, Z)) and a(X, y, Z, 'pink_petals[flower_amount=%d]' % r.randint(1, 4))
    elif art == 'gross':
        h = r.randint(8, 11); q(x, y, z, x + 1, y + h, z + 1, 'oak_log')
        for dx, dz in ((-1, 0), (2, 1), (0, 2), (1, -1)): a(x + dx, y, z + dz, 'oak_wood')
        for dx, dz in ((3, 0), (-2, 1), (0, 3), (1, -2)): laub(x + dx, y + h - r.randint(0, 2), z + dz, 3, blatt('oak'), r, 1.2)
        laub(x, y + h + 2, z, 3.3, blatt('oak'), r, 1.1)
    elif art == 'tot': h = r.randint(4, 7); q(x, y, z, x, y + h, z, 'stripped_spruce_log'); a(x + 1, y + h - 1, z, 'spruce_fence'); a(x - 1, y + h - 3, z, 'spruce_fence')
    else: h = r.randint(5, 7); q(x, y, z, x, y + h - 1, z, 'oak_log'); laub(x, y + h, z, 2.7, blatt('oak'), r, 1.15)
def gruen(x, z, r, wald=False):
    """kleiner Bewuchs auf einem Wiesenblock"""
    k = r.random(); y = EG
    if k < .16: a(x, y, z, 'short_grass')
    elif k < .19: a(x, y, z, 'fern')
    elif k < .2 and leer(x, y + 1, z): a(x, y, z, 'large_fern[half=lower]' if wald else 'tall_grass[half=lower]'); s(x, y + 1, z, 'large_fern[half=upper]' if wald else 'tall_grass[half=upper]')
    elif k < .212: a(x, y, z, r.choice(['poppy', 'dandelion', 'oxeye_daisy', 'cornflower', 'azure_bluet', 'allium']) if not wald else r.choice(['brown_mushroom', 'lily_of_the_valley', 'red_mushroom']))
    elif k < .216: a(x, y, z, 'sweet_berry_bush[age=2]' if wald else 'azalea')

# ── Straßenmöbel ──
def laterne(x, z, dx=0, dz=0):
    f = {(0, -1): 'north', (0, 1): 'south', (-1, 0): 'west', (1, 0): 'east'}.get((dx, dz), 'north'); s(x, EG, z, f'clutch:laterne_fuss[facing={f}]'); [s(x, y, z, f'clutch:laterne_mast[facing={f}]') for y in range(EG + 1, EG + 5)]; s(x, EG + 5, z, f'clutch:laterne_kopf[facing={f}]')
AUTO = ['red', 'blue', 'white', 'black', 'light_gray', 'yellow', 'green', 'cyan', 'orange']
def auto(x, z, quer, r, farbe=None):
    """geparktes Auto, 6 lang, 3 breit"""
    c = (farbe or r.choice(AUTO)) + '_concrete'; P = (lambda l, b: (x + l, z + b)) if quer else (lambda l, b: (x + b, z + l)); vor, hin = ('east', 'west') if quer else ('south', 'north'); re, li = ('south', 'north') if quer else ('east', 'west')
    if any(not leer(*[P(l, b)[0], EG + y, P(l, b)[1]]) for l in range(6) for b in range(3) for y in (0, 1)): return False
    for l in range(6):
        for b in range(3): X, Z = P(l, b); s(X, EG, Z, c)
    for l in (1, 4):
        for b, f in ((0, li), (2, re)): X, Z = P(l, b); s(X, EG, Z, 'black_concrete')
    for l in (1, 2, 3):
        for b in range(3): X, Z = P(l, b); s(X, EG + 1, Z, 'gray_stained_glass'); s(X, EG + 2, Z, 'smooth_stone_slab[type=bottom]' if 0 else 'polished_blackstone_slab[type=bottom]' if c.startswith('black') else 'smooth_quartz_slab[type=bottom]')
    for b in range(3): X, Z = P(4, b); s(X, EG + 1, Z, f'dark_oak_trapdoor[half=bottom,open=false]' if 0 else 'air')
    for b in (0, 2): X, Z = P(5, b); s(X, EG, Z, 'ochre_froglight'); X, Z = P(0, b); s(X, EG, Z, 'red_nether_bricks')
    return True
def bank(x, z, f):
    dx, dz = (1, 0) if f in ('north', 'south') else (0, 1); BAENKE.append((x + dx, z + dz, YAW[f]))
    for k in range(3): a(x + dx * k, EG, z + dz * k, f'clutch:bank_holz[facing={GEG[f]}]')

def verbinden():
    """Zäune, Mauern, Scheiben und Gitter an ihre Nachbarn anschließen"""
    art = np.zeros(len(PAL), np.uint8); vo = np.array([voll(b) for b in PAL])
    for i, b in enumerate(PAL): art[i] = 1 if b.endswith('_fence') else 2 if b.endswith('glass_pane') or b == 'iron_bars' else 3 if b.endswith('_wall') else 0
    ys, zs, xs = np.nonzero(art[V])
    for y, z, x in zip(ys.tolist(), zs.tolist(), xs.tolist()):
        i = V[y, z, x]; k = art[i] if i < len(art) else 0
        if not k: continue
        v = {}
        for n, (dx, dz) in RI.items():
            X, Z = x + dx, z + dz; o = V[y, Z, X] if 0 <= X < SX and 0 <= Z < SZ else 0; b = PAL[o]
            v[n] = voll(b) or ('_fence[' in b or b.endswith('_fence')) and k == 1 or k in (2, 3) and ('pane' in b or 'iron_bars' in b or '_wall[' in b or b.endswith('_wall'))
        if k == 3:
            grad = v['north'] and v['south'] and not v['west'] and not v['east'] or v['west'] and v['east'] and not v['north'] and not v['south']
            st = ','.join(f"{n}={'low' if w else 'none'}" for n, w in v.items()) + f",up={'false' if grad else 'true'}"
        else: st = ','.join(f'{n}={str(bool(w)).lower()}' for n, w in v.items())
        V[y, z, x] = nr(PAL[i] + '[' + st + ']')

# ── Schriftzüge aus Blöcken ──
BUCHSTABEN = dict(A='.#.#.#####.##.#', Ä='#.#.#.#.#####.#', B='##.#.###.#.###.', C='####..#..#..###', E='####..##.#..###', G='####..#.##.####', H='#.##.#####.##.#', I='#####', K='#.##.###.#.##.#', L='#..#..#..#..###', N='#..###.##.###..##..#', O='####.##.##.####', R='##.#.###.#.##.#', S='####..###..####', T='###.#..#..#..#.', U='#.##.##.##.####', W='#...##...##.#.###.###...#', D='##.#.##.##.###.', F='####..##.#..#..')
def textbreite(w): return sum(len(BUCHSTABEN[c]) // 5 + 1 for c in w) - 1
def schriftzug(S, mitte, y, wort, farbe='ochre_froglight', grund='black_concrete', d=-1, rand=1):
    """Leuchtschrift, fünf Blöcke hoch, auf einer Tafel; mitte = Mitte entlang der Seite, y = Unterkante der Schrift"""
    b = textbreite(wort); vor = S.f in ('south', 'west'); t = int(round(mitte - (b - 1) / 2)); re = t + b - 1
    for tt in range(t - 1 - rand, re + 2 + rand):
        for yy in range(y - 1, y + 6): S.s(tt, d + 1, yy, grund)
    u = 0
    for c in wort:
        m = BUCHSTABEN[c]; n = len(m) // 5
        for i, z in enumerate(m):
            if z == '#': S.s(t + u + i % n if vor else re - u - i % n, d, y + 4 - i // n, farbe)
        u += n + 1
