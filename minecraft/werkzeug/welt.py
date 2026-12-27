#!/usr/bin/env python3
"""Baut die ganze Clutch-Stadt aus den Kartendaten des Browserspiels (stadt.json.gz) in Blöcken.
Aufruf: python3 welt.py [vorschau-ordner]   Danach Karte.FASSUNG in Karte.java erhöhen."""
import json, gzip, sys, os, math, struct, zlib, time
from collections import deque
from PIL import Image, ImageDraw
import numpy as np
import bau
from bau import *
from moebel import moebel
import neubau, film, bahn as untergrund
T0 = time.time(); HIER = os.path.dirname(os.path.abspath(__file__)); ZIEL = os.path.join(HIER, '../src/main/resources/karten')
D = json.load(gzip.open(os.path.join(HIER, 'stadt.json.gz'))); C = D['C']; bx = lambda c: M + int(round(c * 2)); W2 = lambda p: (M + p[0] * 2, M + p[1] * 2)
rn = np.random.default_rng(4); O = D['orte']; K_ = D['karten']
sagen = lambda t: print(f'{time.time() - T0:6.1f}s {t}', flush=True)

# ── Boden: Flächen als Masken malen ──
class Maske:
    def __init__(self): self.b = Image.new('1', (SX, SZ)); self.d = ImageDraw.Draw(self.b)
    def zug(self, p, r):
        P = [W2(q) for q in p]; self.d.line(P, fill=1, width=max(1, int(round(r * 4))), joint='curve')
        for x, y in P[::4] + P[-1:]: self.d.ellipse((x - r * 2, y - r * 2, x + r * 2, y + r * 2), fill=1)
    def kreis(self, x, y, r): x, y = W2((x, y)); self.d.ellipse((x - r * 2, y - r * 2, x + r * 2, y + r * 2), fill=1)
    def feld(self, a, b, c, d): self.d.rectangle((M + a * 2, M + b * 2, M + c * 2 - 1, M + d * 2 - 1), fill=1)
    def np(self): return np.array(self.b)
stra, geh, gas, pfa, plz = Maske(), Maske(), Maske(), Maske(), Maske(); BR = D['breit']
for w in D['wege']:
    if w['art'] == 'str': stra.zug(w['p'], BR['str']); geh.zug(w['p'], BR['str'] + 1.6)
    elif w['art'] == 'gasse': gas.zug(w['p'], BR['gasse'])
    else: pfa.zug(w['p'], 1.1)
MITTE = [sum(v) / 1 for v in ((192.07,), (0,))]; pk = [w for w in D['wege'] if w.get('a') == '2,2']; MITTE = pk[0]['p'][0] if pk else [192, 192]
geh.kreis(*MITTE, 11); stra.kreis(*MITTE, 8.6); insel = Maske(); insel.kreis(*MITTE, 4.6)
for h in D['haeuser']: plz.feld(h[0] - 1, h[1] - 1, h[2] + 2, h[3] + 2)
wald = Maske(); wo = O['de_wald']; wald.kreis(wo['x0'] + wo['b'] / 2 - 5, wo['y0'] + wo['b'] / 2 - 5, wo['b'] / 2 + 22)
for k in ('de_klinik', 'de_bad'): wald.kreis(O[k]['x0'] + O[k]['b'] / 2, O[k]['y0'] + O[k]['b'] / 2, 42)
for k, o in O.items():
    if o['N'] and k not in ('de_wald', 'de_wohn', 'de_klinik', 'de_bad', 'de_villa'): plz.feld(o['c'] - .5, o['r'] - .5, o['c'] + o['N'] + .5, o['r'] + o['N'] + .5)
stra, geh, gas, pfa, plz, wald, insel = [m.np() for m in (stra, geh, gas, pfa, plz, wald, insel)]
def wahl(m, bl): V[B0][m] = np.array([nr(b) for b in bl], np.uint16)[rn.integers(0, len(bl), int(m.sum()))]
V[:B0] = nr('stone'); V[B0 - 1] = nr('dirt'); alles = np.ones((SZ, SX), bool); wahl(alles, ['grass_block'] * 14 + ['moss_block'])
rauh = np.kron(rn.random((SZ // 8 + 1, SX // 8 + 1)), np.ones((8, 8)))[:SZ, :SX] + rn.random((SZ, SX)) * .5
wahl(wald & (rauh > .8), ['podzol', 'podzol', 'coarse_dirt', 'grass_block', 'rooted_dirt']); wahl(plz, ['stone_bricks', 'andesite', 'stone_bricks', 'polished_andesite', 'stone_bricks', 'cobblestone', 'gravel'])
wahl(pfa & ~geh, ['dirt_path', 'dirt_path', 'packed_mud', 'gravel', 'coarse_dirt']); wahl(gas & ~stra, ['cobblestone', 'stone_bricks', 'andesite', 'stone_bricks', 'cracked_stone_bricks', 'mossy_stone_bricks', 'tuff_bricks'])
gz, gx = np.mgrid[0:SZ, 0:SX]; fuge = (gx % 4 == 0) | (gz % 4 == 0)
wahl(geh & ~fuge, ['smooth_stone', 'smooth_stone', 'light_gray_concrete']); wahl(geh & fuge, ['polished_andesite', 'andesite'])
wahl(stra, ['gray_concrete'] * 16 + ['gray_concrete_powder']); 
nb = stra.copy(); nb[1:-1, 1:-1] = stra[1:-1, 1:-1] & stra[:-2, 1:-1] & stra[2:, 1:-1] & stra[1:-1, :-2] & stra[1:-1, 2:]; wahl(stra & ~nb, ['polished_blackstone', 'polished_deepslate'])
for w in D['wege']:                                                             # Mittelstreifen
    if w['art'] != 'str': continue
    l = 0; p = [W2(q) for q in w['p']]
    for (a0, b0), (a1, b1) in zip(p, p[1:]):
        n = max(1, int(math.hypot(a1 - a0, b1 - b0) * 2))
        for i in range(n):
            x, z = int(a0 + (a1 - a0) * i / n), int(b0 + (b1 - b0) * i / n); l += .5
            if l % 9 < 5 and math.hypot(x - W2(MITTE)[0], z - W2(MITTE)[1]) > 24 and PAL[V[B0, z, x]] not in ('white_concrete',) and stra[z, x]: s(x, B0, z, 'white_concrete')
wahl(insel, ['grass_block'])
sagen('Boden')

# ── Orte mit begehbaren Häusern ──
ch = lambda L, x, y: L[y][x] if L and 0 <= y < len(L) and 0 <= x < len(L[y]) else '#'
STIL = {  # Wand außen, Sockel, Balken/Pfeiler, Trimm, Dach, Kante, Boden EG, OG, Tapete unten/oben
 'de_altstadt': [dict(w='smooth_sandstone', t='stone_brick', d='deepslate_tile'), dict(w='white_terracotta', t='stone_brick', d='brick'), dict(w='calcite', t='stone_brick', d='deepslate_tile'), dict(w='mushroom_stem', t='stone_brick', d='dark_oak')],
 'de_bank': [dict(w='smooth_quartz', t='smooth_quartz', d='polished_deepslate', p='quartz_pillar[axis=y]', s='polished_andesite')], 'de_labor': [dict(w='bricks', t='stone_brick', d='polished_blackstone', p='polished_granite', s='stone_bricks')],
 'de_bahnhof': [dict(w='cut_sandstone', t='smooth_sandstone', d='waxed_oxidized_cut_copper', p='smooth_sandstone', s='bricks')], 'de_villa': [dict(w='white_concrete', t='dark_oak', d='deepslate_tile', p='stripped_dark_oak_log[axis=y]', s='polished_deepslate')],
 'de_bad': [dict(w='light_blue_terracotta', t='prismarine_brick', d='polished_tuff', p='white_terracotta', s='tuff_bricks', alt=1)], 'de_klinik': [dict(w='white_terracotta', t='polished_tuff', d='polished_tuff', p='light_gray_terracotta', s='tuff_bricks', alt=1)],
 'de_lager': [dict(w='light_gray_concrete', t='polished_deepslate', d='waxed_weathered_cut_copper', p='iron_block', s='deepslate_bricks', alt=1)], 'de_wald': [dict(w='spruce_planks', t='spruce', d='dark_oak', p='stripped_spruce_log[axis=y]', s='mossy_cobblestone', alt=1), dict(w='white_terracotta', t='polished_andesite', d='red_nether_brick', p='polished_andesite', s='cobblestone', alt=1), dict(w='oak_planks', t='dark_oak', d='spruce', p='dark_oak_log[axis=y]', s='mossy_cobblestone', alt=1)],
 'de_wohn': [dict(w='bricks', t='stone_brick', d='deepslate_tile', p='bricks', s='stone_bricks'), dict(w='white_concrete', t='spruce', d='polished_blackstone', p='stripped_spruce_log[axis=y]', s='polished_andesite'), dict(w='yellow_terracotta', t='smooth_sandstone', d='brick', p='smooth_sandstone', s='stone_bricks'), dict(w='light_blue_terracotta', t='quartz', d='deepslate_tile', p='white_concrete', s='stone_bricks')]}
def boden_fuer(n, l):
    n = n.lower()
    for w, b in (('bad', ['white_concrete', 'light_blue_concrete']), ('dusch', ['white_concrete', 'light_blue_concrete']), ('umkleid', ['white_concrete', 'light_gray_concrete']), ('küche', ['white_concrete', 'black_concrete']), ('schalter', ['polished_diorite', 'polished_andesite']), ('halle', ['polished_andesite', 'polished_diorite']), ('labor', ['white_concrete', 'light_gray_concrete']), ('station', ['white_terracotta', 'light_gray_terracotta']), ('flur', ['white_terracotta', 'light_gray_terracotta']), ('saal', ['white_terracotta', 'lime_terracotta']), ('foyer', ['polished_diorite', 'polished_blackstone']), ('garage', ['smooth_stone', 'gray_concrete']), ('keller', ['stone_bricks', 'cracked_stone_bricks']), ('tresor', ['iron_block', 'smooth_stone']), ('salon', ['dark_oak_planks', 'spruce_planks']), ('biblio', ['dark_oak_planks', 'mangrove_planks']), ('wäsch', ['white_concrete', 'cyan_concrete']), ('lager', ['smooth_stone', 'andesite']), ('hochregal', ['smooth_stone', 'andesite']), ('versand', ['smooth_stone', 'andesite']), ('sortier', ['smooth_stone', 'andesite']), ('wareneingang', ['smooth_stone', 'andesite'])):
        if w in n: return b, True
    return ([['spruce_planks'], ['oak_planks'], ['dark_oak_planks'], ['birch_planks']][zlib.crc32(n.encode()) % 4] if not l else [['dark_oak_planks'], ['spruce_planks'], ['oak_planks']][zlib.crc32(n.encode()) % 3]), False
TAPETE = [('spruce_planks', 'white_terracotta'), ('dark_oak_planks', 'light_gray_terracotta'), ('birch_planks', 'calcite'), ('mangrove_planks', 'white_terracotta'), ('oak_planks', 'smooth_sandstone'), ('stripped_dark_oak_wood', 'cyan_terracotta'), ('spruce_planks', 'green_terracotta')]
KALT = ('white_concrete', 'light_blue_terracotta'); PLAETZE = {}; ORTE = {}

# Was an freien Wänden steht, je nach Raumname: (Möbel unten, Möbel darüber), Bilder und Kleinkram
WANDSTUECKE = [(('küche', 'pausen', 'café', 'cafe', 'personal', 'wohnküche'), [('regal_ware', 'regal_ware'), ('pflanze_busch', None), (None, 'bild_2'), ('snack_unten', 'snack_oben'), ('getraenke_unten', 'getraenke_oben'), (None, 'pinnwand')]),
 (('büro', 'direktion', 'chef', 'sekretariat', 'archiv', 'beratung', 'stellwerk', 'leitstand', 'kundenb', 'schwestern'), [('aktenschrank', 'pflanze_klein'), ('regal_akten', 'regal_akten'), ('aktenschrank', 'drucker'), (None, 'pinnwand'), (None, 'bild_1'), ('pflanze_gross', None), ('regal_buecher', 'regal_buecher'), ('heizung', None)]),
 (('schlaf', 'kinder', 'gäste', 'dach'), [('kommode', 'tischlampe'), ('schrank_unten_holz', 'schrank_oben_holz'), ('schrank_unten_weiss', 'schrank_oben_weiss'), (None, 'bild_0'), (None, 'bild_3'), ('regal_buecher', 'regal_buecher'), ('pflanze_gross', None), ('kleiderstange', None), ('heizung', None)]),
 (('bad', 'dusch', 'sauna'), [('waschbecken', 'spiegel'), ('waschbecken', 'spiegel'), ('toilette', None), (None, 'handtuch'), ('waeschekorb', None), ('waschmaschine', 'waeschestapel')]),
 (('station', 'aufnahme', 'röntgen', 'operation', 'pathologie'), [('medizinschrank', 'medizinschrank'), (None, 'roentgenbild'), ('labortisch', 'glaeser'), ('rollstuhl', None), ('heizung', None)]),
 (('labor', 'pflanz', 'trocken', 'wäsch', 'pack'), [('labortisch', 'mikroskop'), ('labortisch', 'glaeser'), ('regal_lager', 'regal_lager'), ('fass_blau', None), ('waeschekorb', None), (None, 'schaltkasten'), ('karton', None)]),
 (('garage', 'technik', 'keller', 'lager', 'vorrat', 'tresor'), [('regal_lager', 'regal_lager'), ('werkbank', None), ('kiste_holz', 'karton'), ('reifenstapel', None), (None, 'schaltkasten'), ('kiste_metall', None), ('fass_rot', None)]),
 (('halle', 'galerie', 'flur', 'diele', 'foyer', 'empore', 'eingang'), [('pflanze_gross', None), (None, 'bild_0'), (None, 'bild_1'), (None, 'bild_3'), ('wartebank', None), (None, 'garderobe'), ('heizung', None), (None, 'pinnwand')]),
 (('',), [('regal_buecher', 'regal_buecher'), ('kommode', 'fernseher'), ('kommode', 'pflanze_klein'), (None, 'bild_0'), (None, 'bild_2'), (None, 'bild_1'), ('pflanze_gross', None), ('stehlampe_unten', 'stehlampe_oben'), ('heizung', None), ('sessel_senf', None), ('sessel_petrol', None)])]
def einrichten(k, K, N, lo, hi, X, Z, zn, HN, r):
    """stellt an freie Wandstücke noch passende Möbel, Bilder und Pflanzen; vor Türen und Treppen bleibt alles frei"""
    alt = K.get('alt') or K.get('verfallen')
    for l, L, y in ((0, lo, EG), (1, hi, OG)):
        for (ll, cx, cy), n in list(zn.items()):
            if ll != l or (cx, cy) not in HN or ch(L, cx, cy) not in '._ABf': continue
            if any(ch(L, cx + i, cy + j) in 'D123456789' for i in (-1, 0, 1) for j in (-1, 0, 1)): continue
            for dx, dy, f in ((0, -1, 'south'), (0, 1, 'north'), (-1, 0, 'east'), (1, 0, 'west')):
                c = ch(L, cx + dx, cy + dy)
                if c not in '#W' or r.random() < (.72 if alt else .3): continue
                for i in ((0, 1) if r.random() < .3 else (r.randint(0, 1),)):
                    px, pz = (X(cx) + i, Z(cy) + (0 if dy < 0 else 1)) if dy else (X(cx) + (0 if dx < 0 else 1), Z(cy) + i); vx, vz = px - dx, pz - dy
                    if not (leer(px, y, pz) and leer(px, y + 1, pz) and voll(g(px, y - 1, pz)) and leer(vx, y, vz) and leer(vx, y + 1, vz) and leer(vx - dx, y, vz - dy) and leer(vx - dx * 2, y, vz - dy * 2)): continue
                    if not voll(g(px + dx, y, pz + dy)): continue
                    unten, oben = r.choice(next(v for w, v in WANDSTUECKE if any(t in n.lower() for t in w)))
                    if k == 'de_altstadt' and unten and ('snack' in unten or 'getraenke' in unten): unten, oben = 'kiste_holz', 'karton'
                    if oben and not voll(g(px + dx, y + 1, pz + dy)) and (not unten or oben[-4:] == 'oben' or 'regal' in oben): continue
                    unten and s(px, y, pz, f'clutch:{unten}[facing={f}]'); oben and s(px, y + 1, pz, f'clutch:{oben}[facing={f}]')
def ort(k):
    K, o = K_[k], O[k]; N = len(K['lo']); lo, hi, top = K['lo'], K['hi'], K['top']; X = lambda c: bx(o['c'] + c); Z = lambda c: bx(o['r'] + c); r = random.Random(k); halle = K.get('halle'); st0 = STIL[k]; HH = 12 if halle else 5
    H = [h for h in K['haus'] if not h[4]]; innenH = lambda x, y: next((h for h in H if h[0] <= x <= h[2] and h[1] <= y <= h[3]), None); HN = {(x, y): h for h in H for x in range(h[0], h[2] + 1) for y in range(h[1], h[3] + 1)}
    stil = lambda h: st0[(H.index(h) if k == 'de_wohn' else h[5]) % len(st0)] if h else dict(w='stone_bricks', t='stone_brick', d='deepslate_tile')
    zn = {}
    for l, a0, b0, a1, b1, n, *_ in K['zonen']:
        for y in range(b0, b1 + 1):
            for x in range(a0, a1 + 1): zn.setdefault((l, x, y), n)
    f4 = lambda x, y, y0, h, b: q(X(x), y0, Z(y), X(x) + 1, y0 + h - 1, Z(y) + 1, b)
    hof = {'de_altstadt': mix('cobblestone', 'stone_bricks', 'andesite', 'stone_bricks', 'cracked_stone_bricks', 'mud_bricks'), 'de_bank': mix('polished_andesite', 'polished_andesite', 'smooth_stone'), 'de_bahnhof': mix('stone_bricks', 'polished_andesite', 'andesite'), 'de_labor': mix('gray_concrete', 'cyan_terracotta', 'andesite'), 'de_lager': mix('gray_concrete', 'gray_concrete', 'gravel', 'cyan_terracotta', 'mossy_cobblestone'),
           'de_villa': mix('grass_block', 'grass_block', 'moss_block'), 'de_klinik': mix('grass_block', 'coarse_dirt', 'mossy_cobblestone', 'gravel', 'grass_block'), 'de_bad': mix('grass_block', 'cracked_stone_bricks', 'mossy_stone_bricks', 'gravel', 'grass_block')}.get(k)
    # Boden
    for y in range(N):
        for x in range(N):
            h = HN.get((x, y)); n = zn.get((0, x, y))
            if h:
                bl, sch = boden_fuer(n or 'x', 0)
                for i in (0, 1):
                    for j in (0, 1): s(X(x) + i, B0, Z(y) + j, bl[((X(x) + i) // 2 + (Z(y) + j) // 2) % len(bl)] if sch else bl[0])
            elif n in ('Marktplatz', 'CT-Spawn', 'Vorplatz', 'Einfahrt', 'Zufahrt', 'Bahnsteig 1', 'Bahnsteig 2'):
                for i in (0, 1):
                    for j in (0, 1): a_, b_ = X(x) + i, Z(y) + j; s(a_, B0, b_, 'polished_andesite' if (a_ + b_) % 6 in (0, 1) and (a_ - b_) % 6 in (0, 1) else R.choice(['stone_bricks', 'andesite', 'stone_bricks']))
            elif hof: f4(x, y, B0, 1, hof)
    if K.get('pfade'):
        for a0, b0, a1, b1, br in K['pfade']: q(X(min(a0, a1)) - 5 * br, B0, Z(min(b0, b1)) - 5 * br, X(max(a0, a1)) + 1 + 5 * br, B0, Z(max(b0, b1)) + 1 + 5 * br, mix(*['gray_concrete'] * 14, 'gray_concrete_powder') if br else mix('stone_bricks', 'andesite', 'cobblestone'))
    if K.get('kurven'):
        m = Maske(); 
        for L, wg in zip(K['kurven'], K['wege']): m.zug([[o['c'] + e[0] / 1.5, o['r'] + e[1] / 1.5] for e in L], wg[0] / 1.5 / 2 + .5)
        wahl(m.np(), ['dirt_path', 'dirt_path', 'coarse_dirt', 'gravel', 'packed_mud'])
    # Kulissenhäuser rundherum zuerst, begehbare darüber
    for h in K['haus']:
        if h[4]:
            m = (h[0] + h[2]) / 2, (h[1] + h[3]) / 2; f = ('east' if m[0] < N * .2 else 'west' if m[0] > N * .8 else 'south' if m[1] < N / 2 else 'north'); fachwerk(X(h[0]), Z(h[1]), X(h[2]) + 1, Z(h[3]) + 1, h[4] * 1.05, f, r, achse=h[6] if h[6] in (1, 2) else 0)
    # Wände, Treppen, Türen, Fenster
    def treppe(L, x, y, y0, holz):
        n = int(ch(L, x, y))
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if ch(L, x + dx, y + dy) == str(n + 1) or ch(L, x - dx, y - dy) == str(n - 1): break
        for i in (0, 1):
            for j in (0, 1):
                kk = i if dx + dy > 0 else 1 - i; h2 = (n - 1) * 2 + kk + 1; px, pz = (X(x) + i, Z(y) + j) if dx else (X(x) + j, Z(y) + i); q(px, y0, pz, px, y0 + h2 // 2 - 1, pz, f'{holz}_planks')
                if h2 % 2: s(px, y0 + h2 // 2, pz, f'{holz}_slab[type=bottom]')
    WAND = {}
    for l, L in ((0, lo), (1, hi)):
        y0 = OG if l else EG
        for y in range(N):
            for x in range(N):
                c = ch(L, x, y); h = HN.get((x, y)); S_ = stil(h); w = S_['w']; hoehe = HH if halle and not l and h else 5
                if l:
                    if c in ' :' : continue
                    if halle and c == '#':
                        if h and ch(lo, x, y) != '#': f4(x, y, OG - 1, 1, 'smooth_stone')
                        continue
                    if c in '#W': b = w
                    elif h: bl, sch = boden_fuer(zn.get((1, x, y), 'og'), 1); b = bl[(x + y) % len(bl)] if sch else bl[0]
                    else: b = mix('stone_bricks', 'stone_bricks', 'cracked_stone_bricks', 'andesite')
                    f4(x, y, y0 - 1, 1, 'iron_bars' if 0 else 'smooth_stone' if halle else b)
                if c == '#' and (h or l or ch(hi, x, y) != ' ' or k == 'de_altstadt'): f4(x, y, y0, hoehe, w); WAND[l, x, y] = 1
                elif c == 'W': f4(x, y, y0, hoehe, w); WAND[l, x, y] = 2
                elif c == 'D': f4(x, y, y0 + 3, hoehe - 3, w); WAND[l, x, y] = 3
                elif c.isdigit() and not (K.get('becken') and K['becken'][0] <= x <= K['becken'][2] and K['becken'][1] <= y <= K['becken'][3] and not l): treppe(L, x, y, y0, 'spruce' if not S_.get('alt') else 'oak')
    # Dächer
    for h in H:
        S_ = stil(h); x0, z0, x1, z1 = X(h[0]), Z(h[1]), X(h[2]) + 1, Z(h[3]) + 1
        if halle:
            y1 = EG + HH
            for z in range(z0, z1 + 1):
                kk = (z - z0) % 16; q(x0, y1 + kk // 4, z, x1, y1 + kk // 4, z, f"{S_['d']}_slab[type={'top' if kk % 4 > 1 else 'bottom'}]"); (kk == 15) and (q(x0, y1, z, x1, y1 + 3, z, 'light_gray_stained_glass'), q(x0, y1 + 4, z, x1, y1 + 4, z, 'polished_deepslate'))
                for x in (x0, x1): q(x, y1, z, x, y1 + kk // 4 - 1, z, S_['w'])
            q(x0, y1, z1, x1, y1 + (z1 - z0) % 16 // 4 - 1, z1, S_['w'])
            for x in range(x0 + 8, x1 - 4, 14): q(x, y1 - 1, z0 + 2, x, y1 - 1, z1 - 2, 'iron_block'); [s(x, y1 - 2, z, 'redstone_lamp[lit=true]') for z in range(z0 + 6, z1 - 4, 9)]
            continue
        for y in range(h[1], h[3] + 1):
            for x in range(h[0], h[2] + 1):
                t = ch(top, x, y) if top else ('=' if ch(hi, x, y) != ' ' else ' ')
                if h[6] == 0:
                    if t in '=#XT': f4(x, y, DA - 1, 1, 'smooth_stone' if t != '=' else mix('smooth_stone', 'smooth_stone', 'light_gray_concrete'))
                    if t == '#': f4(x, y, DA, 2, 'bricks')
                elif ch(hi, x, y) != ' ' or 1: f4(x, y, DA - 1, 1, 'spruce_planks')
        if h[6] == 0:
            huelle(x0, DA, z0, x1, DA, z1, {'smooth_quartz': 'smooth_quartz'}.get(S_['w'], S_.get('s', 'stone_bricks')))
            for c0, r0, c1, r1 in (K.get('dachhaus') or []):                    # Dachaufbau
                if not (h[0] <= c0 <= h[2] and h[1] <= r0 <= h[3]): continue
                a0, b0, a1, b1 = X(c0), Z(r0), X(c1) - 1, Z(r1) - 1; huelle(a0, DA, b0, a1, DA + 4, b1, S_['w']); q(a0, DA + 5, b0, a1, DA + 5, b1, 'smooth_stone'); gesims(a0, b0, a1, b1, DA + 5, S_['t'])
                for S in seiten(a0, b0, a1, b1):
                    for t in range(1, S.n - 1):
                        if t % 4: S.s(t, 0, DA + 2, 'light_blue_stained_glass_pane'); S.s(t, 0, DA + 3, 'light_blue_stained_glass_pane'); S.s(t, 1, DA + 2, 'ochre_froglight' if r.random() < .3 else 'gray_concrete'); S.s(t, 1, DA + 3, 'gray_concrete')
                dachleben(a0 + 1, b0 + 1, a1 - 1, b1 - 1, DA + 6, r)
            for y in range(h[1], h[3] + 1):                                      # Geländer ums Treppenloch
                for x in range(h[0], h[2] + 1):
                    if top and ch(hi, x, y).isdigit():
                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                            if ch(top, x + dx, y + dy) != '=' or (ch(hi, x, y) == '5' and ch(hi, x - dx, y - dy) == '4'): continue
                            for j in (0, 1): s(X(x + dx) + (j if dy else (0 if dx > 0 else 1)), DA, Z(y + dy) + (j if dx else (0 if dy > 0 else 1)), 'dark_oak_fence')
        else: b = min(x1 - x0, z1 - z0) + 1; yy = satteldach(x0, z0, x1, z1, DA, h[6], S_['d'], S_['w'], (z1 - z0 if h[6] == 1 else x1 - x0) > 21, 2 if b > 21 else 1, 'dark_oak', False); not S_.get('alt') and kamin(*((x0 + 4, DA, yy + 1, z0 + (z1 - z0) // 3) if h[6] == 1 else (x0 + (x1 - x0) // 3, DA, yy + 1, z0 + 4)))
    # Fassaden
    for h in H:
        S_ = stil(h); x0, z0, x1, z1 = X(h[0]), Z(h[1]), X(h[2]) + 1, Z(h[3]) + 1; fw = k == 'de_altstadt'; tr = S_['t']; pf = S_.get('p', 'dark_oak_log[axis=y]'); alt = S_.get('alt'); lad = r.choice(['spruce', 'mangrove', 'warped', 'dark_oak'])
        for S in seiten(x0, z0, x1, z1):
            zelle = lambda t: ((h[0] + t // 2, (h[1] if S.f == 'north' else h[3])) if S.quer else ((h[0] if S.f == 'west' else h[2]), h[1] + t // 2)); n = S.n
            typ = lambda l, t: ch(hi if l else lo, *zelle(t)); offen = lambda l, t: 0 <= t < n and typ(l, t) == 'D'
            for t in range(n):
                if S.g(t, 0, EG) == S_['w']: S.s(t, 0, EG, S_.get('s', mix('stone_bricks', 'cobblestone', 'mossy_stone_bricks', 'stone_bricks')()))
                for l, y0 in ((0, EG), (1, OG)) if not halle else ((0, EG),):
                    c = typ(l, t); pfeiler = t in (0, n - 1) or t % 8 == 0
                    if c == 'W':
                        for j in (1, 2): S.s(t, 0, y0 + j, None); S.s(t, 1, y0 + j, 'glass_pane' if not alt or r.random() < .55 else r.choice(['air', 'iron_bars', 'spruce_trapdoor[facing=%s,open=true]' % S.f]))
                        S.s(t, 0, y0 + 1, f'{tr}_slab[type=bottom]'); S.s(t, 0, y0 + 3, f'{tr}_stairs[facing={S.i},half=top]')
                        S.leer(t, -1, y0) and not alt and r.random() < .8 and (S.a(t, -1, y0, f'{lad}_trapdoor[facing={S.f},open=false,half=top]'), S.a(t, -1, y0 + 1, r.choice(['potted_red_tulip', 'potted_fern', 'potted_azure_bluet', 'potted_poppy'])))
                        for tt in (t - 1, t + 1):
                            if 0 <= tt < n and typ(l, tt) == '#' and not alt:
                                for j in (1, 2): S.a(tt, -1, y0 + j, f'{lad}_trapdoor[facing={S.f},open=true]')
                    elif c == '#':
                        if pfeiler and not (halle and t % 16):
                            for j in range(1, HH - 1 if halle else 4): S.s(t, 0, y0 + j, pf)
                        elif not halle and t % 8 in (3, 4) and not any(offen(l, t + e) for e in (-2, -1, 0, 1, 2)) and typ(l, t - 1) == '#' and typ(l, t + 1) == '#':  # Blindfenster
                            li = r.random() < .35 and not alt
                            for j in (1, 2): S.s(t, 0, y0 + j, ('orange_stained_glass_pane' if li else 'gray_stained_glass_pane') if not alt or r.random() < .7 else 'spruce_planks'); S.s(t, 1, y0 + j, S.g(t, 1, y0 + j) if not li else S.g(t, 1, y0 + j))
                            S.s(t, 0, y0 + 3, f'{tr}_stairs[facing={S.i},half=top]'); S.a(t, -1, y0, f'{tr}_stairs[facing={S.i},half=top]' if l else f'{tr}_slab[type=top]')
                        elif halle and t % 8 in (3, 4, 5): 
                            for j in (7, 8): S.s(t, 0, y0 + j, 'light_gray_stained_glass'); S.s(t, 1, y0 + j, 'light_gray_stained_glass')
                    elif c == 'D':
                        S.s(t, 0, y0 + 3, pf if '[' not in pf else pf.replace('axis=y', f'axis={S.ax}'))
                        for tt, q_ in ((t - 1, t), (t + 1, t)):
                            if 0 <= tt < n and typ(l, tt) != 'D':
                                for j in range(3): S.s(tt, 0, y0 + j, pf)
                                S.a(tt, -1, y0 + 2, f'wall_torch[facing={S.f}]' if alt and r.random() < .5 else 'lantern[hanging=true]') if S.a(tt, -1, y0 + 3, f'{tr}_slab[type=top]') is None and not alt else None
                        S.a(t, -1, y0 + 4, f'{tr}_stairs[facing={S.i}]' if l == 0 else f'{tr}_slab[type=bottom]')
            r.random() < (.95 if alt else .5) and [efeu(S, r.randrange(0, max(1, n - 5)), EG, DA - 2) for _ in range(3 if alt else 1)]
        if fw:                                                                  # Ringbalken
            for S in seiten(x0, z0, x1, z1):
                for t in range(S.n):
                    for yb in (OG - 1, DA - 1):
                        if voll(S.g(t, 0, yb)): S.s(t, 0, yb, f'dark_oak_log[axis={S.ax}]')
                    if h[7] and t % 4 == 0 and S.g(t, 0, OG + 1) == S_['w']: [S.s(t, 0, OG + j, 'dark_oak_log[axis=y]') for j in range(4)]
        if not halle: gesims(x0, z0, x1, z1, OG - 1, tr if not fw else 'dark_oak'); gesims(x0, z0, x1, z1, DA - 1, tr if not fw else 'dark_oak', f'{tr}_slab[type=bottom]' if h[6] == 0 else None)
    # Tapeten: innere Wandschicht je Raum
    if not halle:
        for l, L, y0 in ((0, lo, EG), (1, hi, OG)):
            for (ll, x, y), t in list(WAND.items()):
                if ll != l or not HN.get((x, y)): continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    n = zn.get((l, x + dx, y + dy)); 
                    if not n or (x + dx, y + dy) not in HN or (l, x + dx, y + dy) in WAND: continue
                    u, o_ = KALT if any(w in n.lower() for w in ('bad', 'dusch', 'küche', 'station', 'labor', 'saal', 'röntgen', 'wäsch')) else TAPETE[zlib.crc32(n.encode()) % len(TAPETE)]
                    for i in (0, 1):
                        px, pz = (X(x) + (1 if dx > 0 else 0), Z(y) + i) if dx else (X(x) + i, Z(y) + (1 if dy > 0 else 0))
                        for j in range(4 if (l, x, y) in WAND else 4):
                            b = g(px, y0 + j, pz)
                            if b in (stil(HN[x, y])['w'],): s(px, y0 + j, pz, u if j == 0 else o_ if j < 3 else ('stripped_dark_oak_log[axis=%s]' % ('z' if dx else 'x')))
    # Geländer, Deckung
    for l, L, y0 in ((0, lo, EG), (1, hi, OG)):
        for y in range(N):
            for x in range(N):
                c = ch(L, x, y); xx, zz = X(x), Z(y)
                if l and c in 'ri':
                    of = lambda dx, dy: ch(hi, x + dx, y + dy) in ' :'
                    for i in (0, 1):
                        for j in (0, 1):
                            if of(-1, 0) and i == 0 or of(1, 0) and i or of(0, -1) and j == 0 or of(0, 1) and j or of(1 if i else -1, 1 if j else -1): s(xx + i, y0, zz + j, 'iron_bars' if halle else 'dark_oak_fence')
                elif c == 'c': q(xx, y0, zz, xx + 1, y0, zz + 1, mix('barrel[facing=up]', 'spruce_planks', 'stripped_spruce_wood')); s(xx + r.randint(0, 1), y0 + 1, zz + r.randint(0, 1), 'barrel[facing=up]')
                elif c == 'C': q(xx, y0, zz, xx + 1, y0 + 1, zz + 1, mix('spruce_planks', 'stripped_spruce_wood', 'barrel[facing=up]'))
                elif c == 'b': q(xx, y0, zz, xx + 1, y0, zz + 1, 'barrel[facing=up]'); s(xx, y0 + 1, zz, 'lantern')
                elif c == 'h' and not l:
                    if k == 'de_wohn': q(xx, y0, zz, xx + 1, y0, zz + 1, 'flowering_azalea_leaves[persistent=true]')
                    else: q(xx, y0, zz, xx + 1, y0, zz + 1, 'stone_bricks'); s(xx, y0 + 1, zz, 'potted_fern')
                elif c == 'p': q(xx, y0, zz, xx + 1, y0 + (HH - 1 if halle else 4), zz + 1, 'polished_deepslate' if halle else 'stone_bricks' if k == 'de_altstadt' else 'smooth_sandstone' if k == 'de_bahnhof' else 'stripped_spruce_wood'); not halle and [a(xx + i, y0 + 3, zz + j, 'stone_brick_stairs[facing=%s,half=top]' % f) for i, j, f in ((-1, 0, 'east'), (2, 0, 'west'), (0, -1, 'south'), (0, 2, 'north'))]
                elif c == 'v' and not l:
                    q(xx, y0, zz, xx + 1, y0, zz + 1, mix('hay_block', 'barrel[facing=up]', 'melon', 'pumpkin')); q(xx, y0 + 3, zz, xx + 1, y0 + 3, zz + 1, 'red_wool' if (x + y) % 2 else 'white_wool'); [a(xx + i, y0 + 3, zz + j, 'spruce_trapdoor[facing=south,half=top,open=false]') for i in range(-1, 3) for j in (-1, 2)]
                    if ch(L, x - 1, y) != 'v': q(xx, y0 + 1, zz, xx, y0 + 2, zz, 'spruce_fence')
                    if ch(L, x + 1, y) != 'v': q(xx + 1, y0 + 1, zz, xx + 1, y0 + 2, zz, 'spruce_fence')
    bru = [(x, y) for y in range(N) for x in range(N) if ch(lo, x, y) == 'o']
    if bru:
        a0, b0, a1, b1 = X(min(b[0] for b in bru)), Z(min(b[1] for b in bru)), X(max(b[0] for b in bru)) + 1, Z(max(b[1] for b in bru)) + 1; brunnen(a0, b0, a1, b1)
    if K.get('becken'):                                                         # leeres Schwimmbecken, 2 tief, flacher Rand im Westen
        c0, r0, c1, r1 = K['becken']; a0, b0, a1, b1 = X(c0), Z(r0), X(c1) + 1, Z(r1) + 1
        for x in range(a0, a1 + 1):
            t = min(4, x - a0 + 1); y = EG - t // 2 - t % 2
            for z in range(b0, b1 + 1):
                kachel = 'light_blue_concrete' if (x + z) % 2 else 'cyan_terracotta'; q(x, y, z, x, EG + 3, z, None); s(x, y - 1, z, kachel if (z - b0) % 5 else 'blue_concrete'); t % 2 and s(x, y, z, 'prismarine_brick_slab[type=bottom]'); 
                if (x * 7 + z * 3) % 41 == 0 and t == 4: s(x, y, z, 'moss_carpet')
        huelle(a0 - 1, EG - 1, b0 - 1, a1 + 1, EG - 1, b1 + 1, 'white_concrete'); q(a0 + 5, EG - 2, b0 - 1, a1, EG - 2, b0 - 1, 'light_blue_concrete'); q(a0 + 5, EG - 2, b1 + 1, a1, EG - 2, b1 + 1, 'light_blue_concrete')
    for m in K['moebel']: moebel(K, k, X, Z, lo, hi, m, r)
    if not halle: einrichten(k, K, N, lo, hi, X, Z, zn, HN, r)
    # Bäume und Felsen auf der Karte
    for y in range(N):
        for x in range(N):
            c = ch(lo, x, y)
            if c == 'e': q(X(x) - 1, EG, Z(y), X(x) + 1, EG, Z(y) + 1, mix('mossy_cobblestone', 'andesite', 'stone')); q(X(x), EG + 1, Z(y), X(x) + 1, EG + 1, Z(y), 'mossy_cobblestone'); a(X(x), EG + 2, Z(y), 'moss_carpet')
    for bx_, by_, gr in (K.get('baeume') or []):
        x, z = bx(o['c'] + bx_), bx(o['r'] + by_); leer(x, EG, z) and not stra[z, x] and baum(x, z, r.choice(['fichte', 'fichte', 'fichte', 'birke', 'gross' if gr > 1.15 else 'fichte', 'tot' if r.random() < .3 else 'birke']), r)
    # Licht: Hängelampen in Räumen, Laternen draußen
    for l, L in ((0, lo), (1, hi)):
        y = (OG if l else EG) + 3
        for a0 in range(1, N, 4):
            for b0 in range(1, N, 4):
                for x, z in ((a0, b0), (a0 + 1, b0), (a0, b0 + 1), (a0 + 1, b0 + 1)):
                    if ch(L, x, z) in '._ABf' and voll(g(X(x), y + 1, Z(z))) and leer(X(x), y, Z(z)) and leer(X(x), y - 1, Z(z)):
                        alt = K.get('alt') or K.get('verfallen')
                        if alt and r.random() < .55: break
                        s(X(x), y, Z(z), 'lantern[hanging=true]' if k in ('de_altstadt', 'de_wald') or alt else 'clutch:haengelampe[facing=north]' if k in ('de_wohn', 'de_villa') else 'sea_lantern' if halle or y > EG + 5 and k == 'de_bahnhof' else 'clutch:deckenlampe_kalt[facing=north]' if k == 'de_labor' else 'clutch:deckenlampe[facing=north]'); break
    mi = [m for m in D['miss'].values() if m['map'] == k]
    for m in mi:
        for q_ in (m.get('laternen') or []):
            if ch(lo, q_[1], q_[0]) in '.KTAB' and leer(X(q_[1]), EG, Z(q_[0])) and leer(X(q_[1]), EG + 6, Z(q_[0])): laterne(X(q_[1]), Z(q_[0]))
    if k in ('de_bad', 'de_klinik', 'de_wald', 'de_lager'): verfall(k, H, X, Z, K, r)
    ORTE[k] = dict(H=H, HN=HN, zn=zn, lo=lo, hi=hi, X=X, Z=Z, N=N, K=K)
def wahrzeichen(k):
    """Eigene Gesichter für die großen Einsatzorte: Säulen und Kuppel, Uhrenturm, Schornsteine, Glasgewölbe, Leuchtschrift"""
    K, o = K_[k], O[k]; h = next(h for h in K['haus'] if not h[4]); X = lambda c: bx(o['c'] + c); Z = lambda c: bx(o['r'] + c); x0, z0, x1, z1 = X(h[0]), Z(h[1]), X(h[2]) + 1, Z(h[3]) + 1; S_ = STIL[k][0]
    N_, S__ = Seite('north', x0, z0, x1, z1), Seite('south', x0, z0, x1, z1); first = lambda x, z: max(y for y in range(SY) if V[y, z, x]); t_ = lambda c: (c - h[0]) * 2 - .5; mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
    def block(S, t0, t1, d0, d1, y0, y1, b):
        for t in range(int(t0), int(t1) + 1):
            for d in range(d0, d1 + 1):
                for y in range(y0, y1 + 1): S.s(t, d, y, ruf(b))
    if k == 'de_bank':
        S, m = N_, t_(20); a0, a1 = int(m - 13.5), int(m + 13.5) + 1
        block(S, a0 - 1, a1 + 1, -8, -1, B0, B0, 'smooth_quartz'); block(S, a0, a1, -7, -1, DA - 1, DA - 1, 'smooth_quartz')
        for e in (4, 8, 12):
            for vz in (-1, 1):
                t0 = int(m + .5 + vz * e - (vz > 0)) - (vz < 0); t0 = int(round(m + vz * e - .5)); block(S, t0, t0 + 1, -7, -6, EG, DA - 2, 'quartz_pillar[axis=y]')
                for yy, hf in ((EG, 'bottom'), (DA - 2, 'top')): [S.a(t, d, yy, 'quartz_slab[type=%s]' % hf) for t in range(t0 - 1, t0 + 3) for d in (-8, -5)]; [S.a(t, d, yy, 'quartz_slab[type=%s]' % hf) for t in (t0 - 1, t0 + 2) for d in (-7, -6)]
        block(S, a0, a1, -7, -1, DA, DA + 6, 'smooth_quartz'); schriftzug(S, m, DA + 1, 'BANK', 'ochre_froglight', 'polished_deepslate', -8)
        for t in range(a0 - 1, a1 + 2): S.s(t, -8, DA + 7, 'quartz_stairs[facing=%s,half=top]' % S.i); S.s(t, -8, DA - 1, 'quartz_stairs[facing=%s,half=top]' % S.i); block(S, t, t, -7, 0, DA + 7, DA + 7, 'smooth_quartz')
        for i in range(8):                                                       # Giebelfeld
            l_, r_ = a0 - 1 + 2 * i, a1 + 1 - 2 * i
            if l_ > r_: break
            block(S, l_, r_, -7, 0, DA + 8 + i, DA + 8 + i, 'smooth_quartz' if i % 7 else 'chiseled_quartz_block'); block(S, l_ + 2, r_ - 2, -7, -7, DA + 8 + i, DA + 8 + i, 'waxed_oxidized_cut_copper')
            for t, f in ((l_, 'east'), (r_, 'west')): [S.s(t, d, DA + 8 + i, 'quartz_slab[type=bottom]') for d in range(-8, 1)]; S.s(t + (1 if f == 'east' else -1), -8, DA + 8 + i, 'quartz_slab[type=bottom]')
        y = DA; ry = 10
        for a_ in range(mx - ry, mx + ry + 1):                                   # Trommel und Kuppel
            for b_ in range(mz - ry, mz + ry + 1):
                e = math.hypot(a_ - mx, b_ - mz)
                if 8.6 < e <= 9.6: q(a_, y, b_, a_, y + 10, b_, 'quartz_pillar[axis=y]' if round(math.degrees(math.atan2(b_ - mz, a_ - mx))) % 30 < 9 else 'smooth_quartz'); round(math.degrees(math.atan2(b_ - mz, a_ - mx))) % 30 >= 12 and q(a_, y + 7, b_, a_, y + 9, b_, 'light_blue_stained_glass')
                if e <= 10.4: s(a_, y + 11, b_, 'smooth_quartz')
                for j in range(10):
                    if e <= math.sqrt(max(0, 9.4 ** 2 - (j * 1.0) ** 2)): s(a_, y + 12 + j, b_, 'waxed_oxidized_copper' if (round(math.degrees(math.atan2(b_ - mz, a_ - mx))) % 45) > 6 else 'waxed_oxidized_cut_copper')
        q(mx - 1, y + 22, mz - 1, mx + 1, y + 24, mz + 1, 'smooth_quartz'); q(mx - 1, y + 23, mz, mx + 1, y + 23, mz, 'ochre_froglight'); q(mx, y + 23, mz - 1, mx, y + 23, mz + 1, 'ochre_froglight'); q(mx, y + 25, mz, mx, y + 26, mz, 'gold_block'); s(mx, y + 27, mz, 'lightning_rod')
    if k == 'de_bahnhof':
        S, m = N_, t_(20); c = int(m + .5); yt = DA + 26; w = S_['w']
        for vz in (-1, 1):                                                       # Pfeiler neben dem Eingang, Eckhäuschen
            t0 = c - 7 if vz < 0 else c + 5; block(S, t0, t0 + 1, -2, -1, EG, DA - 1, 'smooth_sandstone'); block(S, t0, t0 + 1, -2, -1, EG, EG, 'stone_bricks')
            x_ = x0 if vz < 0 else x1 - 8; q(x_, DA, z0, x_ + 8, DA + 5, z0 + 8, w); q(x_, DA + 6, z0, x_ + 8, DA + 6, z0 + 8, 'smooth_sandstone'); gesims(x_, z0, x_ + 8, z0 + 8, DA + 5, 'smooth_sandstone'); walmdach(x_, z0, x_ + 8, z0 + 8, DA + 7, 'waxed_oxidized_cut_copper', 1, False, False)
            for S2 in seiten(x_, z0, x_ + 8, z0 + 8): [S2.s(t, 0, y, 'light_blue_stained_glass' if y < DA + 4 else 'smooth_sandstone_stairs[facing=%s,half=top]' % S2.i) for t in (2, 3, 5, 6) for y in (DA + 2, DA + 3, DA + 4)]
        xa, xb = x0 + c - 4, x0 + c + 4; za, zb = z0, z0 + 8; q(xa, DA, za, xb, yt, zb, w)
        for S2 in seiten(xa, za, xb, zb):
            for t in (0, 8): [S2.s(t, 0, y, 'smooth_sandstone' if (y // 2) % 2 else 'chiseled_sandstone') for y in range(DA, yt + 1)]
            for t in (2, 3, 5, 6): [S2.s(t, 0, y, 'light_blue_stained_glass' if y % 5 else 'smooth_sandstone') for y in range(DA + 8, DA + 15)]
            for t in range(1, 8):                                                # Zifferblatt 7 x 7
                for y in range(yt - 8, yt - 1):
                    e = math.hypot(t - 4, y - (yt - 5))
                    if e < 3.7: S2.s(t, 0, y, 'polished_blackstone' if e > 2.9 else 'white_concrete'); S2.s(t, -1, y, 'smooth_sandstone_slab[type=bottom]') if e > 9 else None
            S2.s(4, 0, yt - 5, 'black_concrete'); S2.s(4, 0, yt - 4, 'black_concrete'); S2.s(4, 0, yt - 3, 'black_concrete'); S2.s(5 if S2.f in ('south', 'west') else 3, 0, yt - 5, 'black_concrete')
            for t in (3, 4, 5): S2.a(t, -1, yt - 1, 'sea_lantern' if t == 4 else 'smooth_sandstone_slab[type=top]')
        gesims(xa, za, xb, zb, DA + 16, 'smooth_sandstone', 'smooth_sandstone_slab[type=bottom]'); gesims(xa, za, xb, zb, yt, 'smooth_sandstone'); walmdach(xa, za, xb, zb, yt + 1, 'waxed_oxidized_cut_copper', 1, False, False, 2); y = first(xa + 4, za + 4); q(xa + 4, y + 1, za + 4, xa + 4, y + 3, za + 4, 'waxed_oxidized_copper'); s(xa + 4, y + 4, za + 4, 'lightning_rod')
        schriftzug(S, m, DA + 1, 'BAHNHOF', 'ochre_froglight', 'blue_concrete', -2); block(S, c - 16, c + 16, -1, 0, DA + 7, DA + 7, 'smooth_sandstone'); block(S, c - 16, c + 16, -4, -1, OG + 4, OG + 4, 'smooth_sandstone_slab[type=top]')
    if k == 'de_labor':
        for x_, z_, ho in ((x0 + 8, z0 + 9, 30), (x0 + 15, z0 + 9, 24)):
            for y in range(DA, DA + ho): e = 2 if y < DA + ho * .45 else 1; huelle(x_ - e, y, z_ - e, x_ + e, y, z_ + e, 'white_concrete' if DA + ho - 8 < y < DA + ho - 4 else 'bricks' if (y * 7) % 5 else 'granite')
            huelle(x_ - 2, DA + ho, z_ - 2, x_ + 2, DA + ho, z_ + 2, 'polished_granite'); s(x_, DA + ho - 2, z_, 'campfire[lit=true,signal_fire=true]'); s(x_, DA + ho - 3, z_, 'hay_block')
        wassertank(x1 - 9, first(x1 - 7, z0 + 8) - 1, z0 + 7); schriftzug(N_, t_(12), DA + 1, 'WÄSCHEREI', 'sea_lantern', 'cyan_terracotta', -2); schriftzug(S__, t_(21), DA + 1, 'WÄSCHEREI', 'sea_lantern', 'cyan_terracotta', -2)
    if k == 'de_klinik':
        for S, c in ((N_, 20), (S__, 20)):
            m = t_(c); a0 = int(m - 6.5); a1 = int(m + 7.5)
            block(S, a0, a1, -8, -1, DA - 6, DA - 6, 'smooth_stone'); [S.s(t, -9, DA - 6, 'red_concrete' if (t // 2) % 2 else 'white_concrete') for t in range(a0, a1 + 1)]; [block(S, t, t + 1, -8, -7, EG, DA - 7, 'light_gray_concrete') for t in (a0, a1 - 1)]; [S.s(int(m + e), d, DA - 7, 'lantern[hanging=true]') for e in (-3, 4) for d in (-3,)]
            schriftzug(S, m, DA + 1, 'KLINIK', 'ochre_froglight' if S.f == 'north' else 'redstone_lamp[lit=false]', 'light_gray_concrete', -2)
            x_ = int(m) + 1
            for i in range(-2, 3):
                for j in range(-2, 3):
                    if abs(i) < 1 or abs(j) < 1: S.s(x_ + i, -1, DA + 10 + j, 'red_concrete')
            block(S, x_ - 3, x_ + 3, 0, 0, DA + 7, DA + 13, 'white_concrete')
    if k == 'de_bad':
        c0, r0, c1, r1 = K['becken']; a0, a1 = X(c0) - 3, X(c1) + 4; mz_ = (Z(r0) + Z(r1) + 1) / 2; ra = min(12, (Z(r1) - Z(r0)) / 2 + 4); rr = random.Random(3)
        for x in range(a0, a1 + 1):
            rippe = (x - a0) % 5 == 0 or x in (a0, a1)
            for i in range(-int(ra) - 1, int(ra) + 2):
                for j in range(0, int(ra) + 2):
                    e = math.hypot(i, j)
                    if x in (a0, a1) and e <= ra + .3 or ra - .7 < e <= ra + .3: rr.random() > (.12 if not rippe else 0) and s(x, DA + 1 + j, int(mz_ + i), 'white_concrete' if rippe and (x not in (a0, a1) or e > ra - .7 or i % 4 == 0) else 'light_blue_stained_glass')
        q(a0, DA, int(mz_ - ra) - 1, a1, DA, int(mz_ + ra) + 1, 'white_concrete'); schriftzug(N_, t_(20), DA + 1, 'HALLENBAD', 'sea_lantern', 'blue_concrete', -2); schriftzug(S__, t_(23), DA + 1, 'HALLENBAD', 'sea_lantern', 'blue_concrete', -2)
    if k == 'de_lager':
        for S in (N_, S__): schriftzug(S, S.n / 2, EG + 6, 'LAGER', 'ochre_froglight', 'polished_deepslate')
        for i in range(3):                                                       # Silos vor der Westwand
            xm, zm = x0 - 6, z0 + 12 + i * 10
            if fest(xm - 4, zm - 4, xm + 4, zm + 4): continue
            for a_ in range(-4, 5):
                for b_ in range(-4, 5):
                    e = math.hypot(a_, b_)
                    if 3.3 < e <= 4.3: [s(xm + a_, y, zm + b_, 'iron_block' if y % 6 == 0 else 'light_gray_concrete') for y in range(EG, EG + 19)]
                    for j in range(4): e <= 4.3 - j * 1.2 and s(xm + a_, EG + 19 + j, zm + b_, 'waxed_weathered_cut_copper')
def brunnen(a0, b0, a1, b1):
    for S in seiten(a0 - 1, b0 - 1, a1 + 1, b1 + 1):
        for t in range(1, S.n - 1): S.s(t, 0, EG, f'polished_andesite_stairs[facing={S.i}]')
    q(a0, EG, b0, a1, EG, b1, 'polished_andesite'); q(a0 + 1, EG, b0 + 1, a1 - 1, EG, b1 - 1, 'water[level=0]'); q(a0, B0, b0, a1, B0, b1, 'prismarine_bricks'); mx, mz = (a0 + a1) // 2, (b0 + b1) // 2
    q(mx, EG, mz, mx + 1, EG + 1, mz + 1, 'chiseled_stone_bricks'); huelle(mx - 1, EG + 2, mz - 1, mx + 2, EG + 2, mz + 2, 'polished_andesite_slab[type=top]'); q(mx, EG + 2, mz, mx + 1, EG + 2, mz + 1, 'sea_lantern'); q(mx, EG + 3, mz, mx + 1, EG + 4, mz + 1, 'andesite_wall'); q(mx, EG + 5, mz, mx + 1, EG + 5, mz + 1, 'polished_andesite_slab[type=bottom]')
    for x, z in ((a0, b0), (a1, b0), (a0, b1), (a1, b1)): s(x, EG + 1, z, 'lantern')
ALT = {'smooth_quartz': 'quartz_bricks', 'white_terracotta': 'light_gray_terracotta', 'light_blue_terracotta': 'cyan_terracotta', 'stone_bricks': 'mossy_stone_bricks', 'light_gray_concrete': 'light_gray_concrete_powder', 'spruce_planks': 'stripped_spruce_wood', 'oak_planks': 'stripped_oak_wood', 'white_concrete': 'white_concrete_powder', 'polished_andesite': 'andesite', 'polished_diorite': 'diorite', 'tuff_bricks': 'tuff', 'calcite': 'diorite'}
def verfall(k, H, X, Z, K, r):
    for h in H:
        x0, z0, x1, z1 = X(h[0]), Z(h[1]), X(h[2]) + 1, Z(h[3]) + 1
        for n in range((x1 - x0) * (z1 - z0) // 2):
            x, z, y = r.randint(x0, x1), r.randint(z0, z1), r.randint(B0, DA + 3); b = g(x, y, z); n_ = ALT.get(b)
            if n_: s(x, y, z, n_)
        for n in range((x1 - x0) * (z1 - z0) // 30):
            x, z = r.randint(x0 + 2, x1 - 2), r.randint(z0 + 2, z1 - 2)
            for y0 in (EG, OG):
                if leer(x, y0, z) and voll(g(x, y0 - 1, z)): s(x, y0, z, r.choice(['moss_carpet', 'moss_carpet', 'fern', 'short_grass', 'brown_mushroom']) if g(x, y0 - 1, z) in ('grass_block', 'moss_block') or 1 and r.random() < 0 else 'moss_carpet')
                if voll(g(x, y0 + 4, z)) and leer(x, y0 + 3, z) and r.random() < .3: s(x, y0 + 3, z, 'cobweb')
        for c0, r0, c1, r1 in (K.get('loch') or []):                           # Löcher im Dach
            for x in range(X(c0), X(c1) + 2):
                for z in range(Z(r0), Z(r1) + 2):
                    m = min(x - X(c0), X(c1) + 1 - x, z - Z(r0), Z(r1) + 1 - z)
                    if m > 0 or r.random() < .5: s(x, DA - 1, z, None); r.random() < .12 and m < 2 and leer(x, DA - 2, z) and s(x, DA - 1, z, 'iron_bars')

def fest(x0, z0, x1, z1): return (V[EG, max(0, z0):z1 + 1, max(0, x0):x1 + 1] != 0).any()
# ── Straßenhäuser ──
WP = [(W2(q), w['art']) for w in D['wege'] if w['art'] != 'pfad' for q in w['p']]; WN = np.array([p for p, _ in WP])
am = np.array([W2((O['de_altstadt']['c'] + 25, O['de_altstadt']['r'] + 25))])[0]
EIGEN = {82: 'wohnung', 133: 'loft', 126: 'juwelier'}; NEU = {}                    # Grundstücke, auf denen neubau.py baut
def haeuser():
    for i, h in enumerate(D['haeuser']):
        r = random.Random(i * 31 + 5); x0, z0, x1, z1 = bx(h[0]), bx(h[1]), bx(h[2]) + 1, bx(h[3]) + 1; m = np.array([(x0 + x1) / 2, (z0 + z1) / 2]); d = WN - m; hb, ht = (x1 - x0) / 2, (z1 - z0) / 2; e = np.maximum(abs(d[:, 0]) - hb, 0) + np.maximum(abs(d[:, 1]) - ht, 0); j = int(e.argmin()); dx, dz = d[j]
        f = ('east' if dx > 0 else 'west') if abs(dx) - hb > abs(dz) - ht else ('south' if dz > 0 else 'north'); typ = h[9]
        x0 += 1; z0 += 1; x1 -= 1; z1 -= 1                                      # Platz für Gesims und Vordach
        if i in EIGEN: NEU[EIGEN[i]] = (f, x0, z0, x1, z1); continue
        if np.hypot(*(m - am)) < 125 and typ in (1, 3, 5): fachwerk(x0, z0, x1, z1, h[4] if typ == 1 else 4 + r.random() * 4, f, r)
        elif typ == 1: pagode(x0, z0, x1, z1, h[4], f, r)
        elif typ == 2: hochhaus(x0, z0, x1, z1, h[4], f, r)
        elif typ == 3: markt(x0, z0, x1, z1, f, r)
        elif typ == 4: modern(x0, z0, x1, z1, h[4], f, r)
        else: rohbau(x0, z0, x1, z1, h[4], f, r)
# ── Zentrale im Sendezentrum: Eingangshalle, Missionstisch, Umkleide, Waffenkammer, Schießstand, darüber der Glasturm ──
ZEN = {}
def zentrale():
    o = O['sender']; X, Z = (lambda c: bx(o['c'] + c)), (lambda c: bx(o['r'] + c)); r = random.Random(1); x0, z0, x1, z1 = X(9), Z(14), X(46) + 1, Z(38) + 1; HH = 7; mx = (x0 + x1) // 2
    q(X(0), B0, Z(0), X(55) + 1, B0, Z(55) + 1, lambda: R.choice(['smooth_stone', 'smooth_stone', 'light_gray_concrete', 'polished_andesite']))
    for x in range(X(0), X(56)):
        for z in range(Z(0), Z(56)):
            if x % 8 == 0 or z % 8 == 0: s(x, B0, z, 'polished_deepslate')
    q(x0, B0, z0, x1, B0, z1, 'polished_blackstone'); huelle(x0, EG, z0, x1, EG + HH, z1, 'white_concrete', 1); q(x0, EG + HH, z0, x1, EG + HH, z1, 'white_concrete')
    for S in seiten(x0, z0, x1, z1):                                           # Fassade: Glas zwischen Pfeilern, rotes Lichtband
        n = S.n; hinten = S.f == 'north'
        for t in range(n):
            pf = t % 6 == 0 or t == n - 1
            if pf: [S.a(t, -1, EG + j, 'polished_blackstone' if j < HH else 'red_concrete') for j in range(HH + 1)]; S.a(t, -2, EG, f'polished_blackstone_stairs[facing={S.i}]')
            elif not hinten: [S.s(t, 0, EG + j, 'black_concrete' if j in (0, HH - 1) else 'gray_stained_glass' if j % 3 else 'light_gray_stained_glass') for j in range(HH)]
            else: [S.s(t, 0, EG + j, 'light_gray_concrete') for j in range(1, HH - 1)]
            S.a(t, -1, EG + HH, 'red_concrete'); S.a(t, -1, EG + HH - 1, 'smooth_quartz_slab[type=top]'); S.a(t, -1, EG + HH + 1, 'polished_blackstone_slab[type=bottom]')
    y1 = EG + HH + 1; q(x0, y1 - 1, z0, x1, y1 - 1, z1, lambda: R.choice(['smooth_stone', 'light_gray_concrete'])); huelle(x0, y1, z0, x1, y1, z1, 'polished_blackstone')
    # Raumaufteilung: links Umkleide, Mitte Halle mit Missionstisch, rechts Waffenkammer, hinten Schießstand
    w1, w2, zh = x0 + 24, x1 - 24, z0 + 17
    for w in (w1, w2):
        q(w, EG, z0 + 1, w, EG + HH - 1, z1 - 1, 'white_concrete'); q(w, EG, z0 + 1, w, EG, z1 - 1, 'black_concrete'); q(w, EG + HH - 2, z0 + 1, w, EG + HH - 2, z1 - 1, 'red_concrete')
        q(w, EG, z1 - 18, w, EG + 3, z1 - 11, None); q(w, EG + 4, z1 - 18, w, EG + 4, z1 - 11, 'sea_lantern')
    q(w1 + 1, EG, zh, w2 - 1, EG + HH - 1, zh, 'white_concrete'); q(w1 + 1, EG, zh, w2 - 1, EG, zh, 'black_concrete')
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            links, rechts = x < w1, x > w2; s(x, B0, z, ('spruce_planks' if (x + z // 6) % 2 else 'dark_oak_planks') if links else ('gray_concrete' if (x // 2 + z // 2) % 2 else 'polished_deepslate') if rechts else ('polished_blackstone' if (x - mx) % 8 in (0, 7) or z % 8 == 0 else 'polished_diorite') if z > zh else 'gray_concrete')
            if (x - x0) % 6 == 3 and (z - z0) % 6 == 3 and x not in (w1, w2) and z != zh: s(x, EG + HH, z, 'sea_lantern' if rechts else 'sea_lantern')
            elif (x - x0) % 6 == 0: s(x, EG + HH, z, 'polished_blackstone')
            elif not links and not rechts: s(x, EG + HH, z, 'gray_concrete')
    # Eingang Süden mit rotem Teppich und Vordach
    q(mx - 3, EG, z1, mx + 4, EG + 3, z1, None); q(mx - 3, EG, z1 + 1, mx + 4, EG + 3, z1 + 2, None); q(mx - 4, EG + 4, z1 + 1, mx + 5, EG + 4, z1 + 5, 'black_concrete'); huelle(mx - 5, EG + 4, z1, mx + 6, EG + 4, z1 + 6, 'red_concrete')
    for x in (mx - 4, mx + 5): q(x, EG, z1 + 5, x, EG + 3, z1 + 5, 'polished_blackstone_wall'); q(x, EG, z1, x, EG + 3, z1, 'red_concrete')
    for x in range(mx - 2, mx + 4, 2): s(x, EG + 4, z1 + 3, 'sea_lantern')
    q(mx - 1, EG, zh + 10, mx + 2, EG, z1 + 14, 'red_carpet')
    for z in range(z1 + 3, z1 + 14, 4):
        for x in (mx - 3, mx + 4): a(x, EG, z, 'polished_blackstone_wall'); a(x, EG + 1, z, 'lantern')
    # Missionstisch: großer leuchtender Lagetisch, dahinter die Bildwand
    tz = zh + 7; q(mx - 3, EG, tz - 1, mx + 4, EG, tz, 'clutch:lagetisch[facing=south]')
    for x, z in ((mx - 2, tz - 1), (mx + 1, tz), (mx + 3, tz - 1), (mx, tz - 1), (mx - 1, tz)): s(x, EG + 1, z, 'clutch:%s[facing=south]' % r.choice(['papiere', 'laptop', 'tasse', 'telefon']))
    for x in range(w1 + 3, w2 - 2):
        for y in range(1, 6):
            rand = x in (w1 + 3, w2 - 3) or y in (1, 5); k_ = (x - w1) // 5; s(x, EG + y, zh, 'black_concrete'); rand or (x - w1) % 9 == 3 or s(x, EG + y, zh + 1, 'clutch:%s[facing=south]' % ('lagekarte' if abs(x - mx) < 5 else 'kamerawand' if k_ % 2 else 'lagekarte'))
    ZEN['mission'] = [mx + .5, EG, tz + 0.0]; ZEN['start'] = [mx + .5, EG, z1 - 6 + .5]
    for sx_ in (w1 + 3, w2 - 7):                                               # Sitzecken und Pflanzen in der Halle
        [s(sx_ + i, EG, z1 - 4, f"clutch:sofa_{'rechts' if i == 0 else 'links' if i == 4 else 'mitte'}_rot[facing=north]") for i in range(5)]; q(sx_, EG, z1 - 7, sx_ + 4, EG, z1 - 5, 'clutch:teppich_grau[facing=north]'); q(sx_ + 1, EG, z1 - 6, sx_ + 3, EG, z1 - 6, 'clutch:couchtisch_dunkel[facing=north]')
        for zz in (z1 - 3, z1 - 20): s(sx_ - 1, EG, zz, 'clutch:pflanze_gross[facing=south]')
    # Umkleide: Podeste für die Figuren (im Spiel stehen dort die Skins)
    ZEN['skins'] = []
    for i in range(5):
        for zz, yaw, wand in ((z0 + 4, 0, -2), (z1 - 5, 180, 2)):
            px = x0 + 3 + i * 4 + (1 if i > 2 else 0); huelle(px - 1, EG, zz - 1, px + 1, EG, zz + 1, 'smooth_quartz_slab[type=bottom]'); s(px, EG, zz, 'smooth_quartz_slab[type=bottom]'); q(px - 1, EG, zz + wand, px + 1, EG + 4, zz + wand, 'black_concrete'); q(px, EG + 1, zz + wand, px, EG + 3, zz + wand, 'red_concrete' if i % 2 else 'cyan_concrete'); s(px, EG + 4, zz + (1 if wand < 0 else -1) * -1, 'sea_lantern')
            vz = 1 if wand < 0 else -1; q(px - 2, EG + 4, zz + 3 * vz, px + 2, EG + 4, zz + 3 * vz, 'black_concrete'); q(px - 1, EG + 4, zz + 3 * vz, px + 1, EG + 4, zz + 3 * vz, 'sea_lantern'); s(px, B0, zz + 2 * vz, 'sea_lantern')   # Lichttraverse und Bodenstrahler vor jeder Figur
            ZEN['skins'].append([px + .5, EG + .5, zz + .5, yaw])
    zm = (z0 + z1) // 2 - 3; [s(x, EG, zm + i_, 'clutch:kleiderstange[facing=south]') for x in range(x0 + 8, x0 + 15) for i_ in (0, 1)]; [s(x, EG, zm - 2, 'clutch:hocker[facing=south]') for x in range(x0 + 8, x0 + 15, 2)]; [s(x, EG, zm + 3, 'clutch:hocker[facing=north]') for x in range(x0 + 8, x0 + 15, 2)]
    for z in range(z0 + 10, z1 - 10): s(x0 + 1, EG, z, 'clutch:spind_unten[facing=east]'); s(x0 + 1, EG + 1, z, 'clutch:spind_oben[facing=east]')
    # Waffenkammer: Regalwand mit Rahmenplätzen, Werkbank
    ZEN['waffen'] = []
    for z in range(z0 + 3, z1 - 3):
        s(x1 - 1, EG, z, 'polished_blackstone'); [s(x1 - 1, EG + j, z, 'stripped_dark_oak_wood') for j in (1, 2, 3)]; s(x1 - 1, EG + 4, z, 'sea_lantern' if z % 3 == 0 else 'polished_blackstone')
    for i in range(9): ZEN['waffen'].append([x1 - 2, EG + 2, z0 + 6 + i * 4])
    for z in range(z1 - 18, z1 - 7): s(w2 + 9, EG, z, 'clutch:tisch_holz[facing=west]')
    s(w2 + 9, EG + 1, z1 - 12, 'clutch:kiste_metall[facing=west]'); s(w2 + 9, EG + 1, z1 - 9, 'clutch:tischlampe[facing=west]'); s(w2 + 9, EG + 1, z1 - 16, 'clutch:papiere[facing=west]'); [s(x1 - 2 if 0 else w2 + 1, EG, z_, 'clutch:werkbank[facing=east]') for z_ in range(z0 + 16, z0 + 22)]
    for x in range(w2 + 4, x1 - 5, 3): q(x, EG, z0 + 2, x + 1, EG + 1, z0 + 2, 'clutch:regal_lager[facing=south]'); s(x, EG, z1 - 2, 'clutch:kiste_metall[facing=north]')
    ZEN['kammer'] = [w2 + 8, EG, z1 - 14]
    # Schießstand hinter der Bildwand
    q(w1, EG, z0 + 9, w1, EG + 2, z0 + 11, None); q(w2, EG, z0 + 9, w2, EG + 2, z0 + 11, None)
    for x in range(w1 + 2, w2 - 1): s(x, EG, z0 + 12, 'spruce_slab[type=top]') if (x - w1) % 6 else q(x, EG, z0 + 12, x, EG + 3, z0 + 12, 'polished_blackstone')
    for x in range(w1 + 4, w2 - 2, 6): q(x - 1, EG, z0 + 2, x + 1, EG + 2, z0 + 2, 'hay_block'); s(x, EG + 1, z0 + 3, 'target')
    q(w1 + 1, EG, z0 + 1, w2 - 1, EG + 5, z0 + 1, 'black_wool')
    # Turm über der Halle
    a0, b0, a1, b1 = X(17), Z(18), X(33) + 1, Z(34) + 1; TH = 36
    q(a0, y1, b0, a1, y1 + TH, b1, None); 
    for i in range(TH // 4):
        y = y1 + i * 4; huelle(a0, y, b0, a1, y + 3, b1, 'light_blue_stained_glass'); q(a0, y + 3, b0, a1, y + 3, b1, 'smooth_quartz'); huelle(a0 + 2, y, b0 + 2, a1 - 2, y + 2, b1 - 2, 'light_gray_concrete')
        for S in seiten(a0, b0, a1, b1):
            for t in range(S.n):
                if t % 5 == 0 or t == S.n - 1: [S.s(t, 0, y + j, 'polished_blackstone') for j in range(4)]; S.a(t, -1, y + 3, 'polished_blackstone_slab[type=top]')
                elif r.random() < .4: S.s(t, 1, y + 1, 'sea_lantern')
                S.s(t, 0, y + 3, 'red_concrete' if i == TH // 4 - 1 else 'smooth_quartz')
    yt = y1 + TH; huelle(a0, yt, b0, a1, yt, b1, 'red_concrete')
    for S in seiten(a0, b0, a1, b1):                                           # Schriftzug aus Blöcken
        if S.f in ('south', 'north', 'east', 'west'):
            BU = dict(C=['###', '#..', '#..', '#..', '###'], L=['#..', '#..', '#..', '#..', '###'], U=['#.#', '#.#', '#.#', '#.#', '###'], T=['###', '.#.', '.#.', '.#.', '.#.'], H=['#.#', '#.#', '###', '#.#', '#.#']); t0 = (S.n - 23) // 2
            for i, c in enumerate('CLUTCH'):
                for rr in range(5):
                    for cc in range(3):
                        if BU[c][rr][cc] == '#': tt = t0 + i * 4 + cc; tt = tt if S.f in ('south', 'west') else S.n - 1 - tt; S.s(tt, 0, yt + 6 - rr, 'ochre_froglight'); S.s(tt, 1, yt + 6 - rr, 'black_concrete')
            [S.s(t, 0, yt + 1, 'polished_blackstone') for t in range(t0 - 1, t0 + 24)]
    antenne((a0 + a1) // 2, yt, (b0 + b1) // 2, min(20, SY - yt - 4)); klimageraet(a0 + 6, yt, b0 + 6); klimageraet(a1 - 9, yt, b1 - 8)
    for x_, z_ in ((X(3), Z(43)), (X(27), Z(46)), (X(52), Z(41))): laterne(x_, z_)
    for c0, r0, c1, r1, *_ in D['karten']['sender']['haus'][2:]: modern(X(c0) + 1, Z(r0) + 1, X(c1), Z(r1), 7, 'north', r)
    for x_ in (X(12), X(20), X(35), X(43)): baum(x_, Z(41), 'kirsche', r); q(x_ - 1, EG, Z(41) - 1, x_ + 1, EG, Z(41) + 1, None); huelle(x_ - 1, EG, Z(41) - 1, x_ + 1, EG, Z(41) + 1, 'polished_andesite_slab[type=bottom]'); s(x_, EG, Z(41), 'cherry_log'); s(x_, B0, Z(41), 'rooted_dirt')
    auto(X(23), Z(44), True, r, 'white'); q(X(0) + 2, EG, Z(2), X(0) + 2, EG, Z(10), 'flowering_azalea_leaves[persistent=true]')
    ZEN['tuer'] = [mx, EG, z1 + 8]

# ── Park, Straßen, Hochbahn, Natur ──
def park():
    o = O['park']; x0, z0 = W2((o['x0'], o['y0'])); n = o['b'] * 2; r = random.Random(9); cx, cz = x0 + n // 2, z0 + n // 2
    for x in range(cx - 20, cx + 21):                                           # Teich mit Kiesufer und Brücke
        for z in range(cz - 14, cz + 15):
            d_ = ((x - cx) / 17) ** 2 + ((z - cz) / 11) ** 2 + math.sin(x * .45) * .09 + math.cos(z * .6) * .09
            if d_ < 1.25 and not stra[z, x] and leer(x, EG, z): s(x, B0, z, 'water[level=0]' if d_ < 1 else r.choice(['sand', 'gravel', 'sand', 'moss_block'])); d_ < 1 and s(x, B0 - 1, z, 'sand'); d_ < .9 and r.random() < .05 and s(x, EG, z, 'lily_pad'); 1.02 < d_ and r.random() < .12 and [s(x, EG + j, z, 'sugar_cane') for j in range(2)] and s(x, B0, z, 'sand')
    for z in range(cz - 14, cz + 15):
        h = max(0, 3 - abs(z - cz) // 4)
        for x in (cx - 1, cx, cx + 1): q(x, EG, z, x, EG + 2, z, None); s(x, B0 + (h + 1) // 2 + (0 if h % 2 == 0 else 0), z, 'spruce_slab[type=top]' if h % 2 == 0 and h else 'spruce_slab[type=bottom]' if h else 'spruce_planks')
        for x in (cx - 2, cx + 2): y_ = B0 + (h + 1) // 2; s(x, y_, z, 'dark_oak_planks'); s(x, y_ + 1, z, 'dark_oak_fence'); z % 7 == 0 and s(x, y_ + 2, z, 'lantern')
    for _ in range(110):
        x, z = r.randint(x0 - 6, x0 + n + 6), r.randint(z0 - 6, z0 + n + 6)
        if frei_gruen(x, z, 3): baum(x, z, r.choice(['kirsche', 'kirsche', 'kirsche', 'birke', 'eiche', 'gross']), r)
    pag = (cx + 30, cz - 26)
    if frei_gruen(*pag, 1): pagode(pag[0] - 6, pag[1] - 6, pag[0] + 6, pag[1] + 6, 4, 'south', r)
    for i in range(16):
        w = i / 16 * 6.283; x, z = int(cx + math.cos(w) * 27), int(cz + math.sin(w) * 20)
        if leer(x, EG, z) and V[B0, z, x] != nr('water[level=0]'): laterne(x, z) if i % 2 else bank(x, z, 'south' if math.sin(w) > 0 else 'north')
GRUEN = {nr(b) for b in ('grass_block', 'moss_block', 'podzol', 'coarse_dirt', 'rooted_dirt')}
def frei_gruen(x, z, k): return k <= x < SX - k and k <= z < SZ - k and not (V[EG:EG + 3, z - k:z + k + 1, x - k:x + k + 1] != 0).any() and all(V[B0, z + i, x + j] in GRUEN for i in (-1, 0, 1) for j in (-1, 0, 1))
STRASSE = ['blumenkasten', 'blumenkasten', 'muelleimer', 'muelleimer', 'hydrant', 'briefkasten', 'parkuhr', 'zeitungen', 'container', 'poller', 'schaltkasten' if 0 else 'blumenkasten']
def strassen():
    r = random.Random(77)
    for w in D['wege']:
        if w['art'] == 'pfad' or len(w['p']) < 3: continue
        P_ = [W2(q_) for q_ in w['p']]; l = 0; nl, nb_, na = 4, 9, 14; sd = 1; br = 2 * (BR['str'] + .9) if w['art'] == 'str' else 2 * BR['gasse'] - .4
        for (a0, b0), (a1, b1) in zip(P_, P_[1:]):
            d_ = math.hypot(a1 - a0, b1 - b0) or 1; tx, tz = (a1 - a0) / d_, (b1 - b0) / d_; l += d_; x, z = a0, b0
            quer = abs(tx) > abs(tz); eb = lambda k: (int(round(x - tz * k)), int(round(z + tx * k)))
            if l > nl:
                nl = l + (17 if w['art'] == 'str' else 24); sd = -sd; X_, Z_ = eb(sd * br)
                if 0 < X_ < SX - 1 and 0 < Z_ < SZ - 1 and leer(X_, EG, Z_) and leer(X_, EG + 6, Z_) and not stra[Z_, X_]: laterne(X_, Z_, *((0, -1 if tx * sd > 0 else 1) if quer else (1 if tz * sd > 0 else -1, 0))) if w['art'] == 'str' else laterne(X_, Z_)
            elif l > nb_ and w['art'] == 'str':
                nb_ = l + 17; X_, Z_ = eb(-sd * br); 
                if r.random() < .7 and all(leer(X_ + i, EG + j, Z_ + k) for i in (-1, 0, 1) for k in (-1, 0, 1) for j in range(9)) and not stra[Z_, X_]: baum(X_, Z_, r.choice(['kirsche', 'eiche', 'birke', 'eiche']), r); s(X_, B0, Z_, 'rooted_dirt'); [a(X_ + i, EG, Z_ + k, 'moss_carpet') for i, k in ((1, 0), (-1, 0), (0, 1), (0, -1))]
                elif leer(X_, EG, Z_): bank(X_, Z_, ('south' if tx * sd < 0 else 'north') if quer else ('west' if tz * sd < 0 else 'east')) if r.random() < .5 else (lambda f_: s(X_, EG, Z_, f'clutch:{r.choice(STRASSE)}[facing={f_}]'))(('south' if tx * sd < 0 else 'north') if quer else ('west' if tz * sd < 0 else 'east'))
            elif l > na and w['art'] == 'str' and max(abs(tx), abs(tz)) > .97:
                na = l + r.randint(13, 40); X_, Z_ = eb((1 if r.random() < .5 else -1) * 4.2)
                if math.hypot(X_ - W2(MITTE)[0], Z_ - W2(MITTE)[1]) > 28: auto(X_ - (3 if quer else 1), Z_ - (1 if quer else 3), quer, r)
    x, z = [int(v) for v in W2(MITTE)]                                          # Kreisel mit Brunnen
    brunnen(x - 4, z - 4, x + 4, z + 4)
    for i in range(10): w = i / 10 * 6.283; a(int(x + math.cos(w) * 8), EG, int(z + math.sin(w) * 8), 'flowering_azalea' if i % 2 else 'azalea')
def bahn():
    y = EG + 9; P_ = [W2(q_) for q_ in D['bahn']]; l = 0; m = Maske(); m.zug(D['bahn'], 1.35); g_ = Maske(); g_.zug(D['bahn'], .95); mm, gg = m.np(), g_.np(); frei = lambda x, z: all(V[y + j, z, x] == 0 for j in range(0, 4))
    for z, x in zip(*np.nonzero(mm)): 
        if V[y:y + 4, z, x].any(): continue
        s(x, y, z, 'light_gray_concrete'); s(x, y + 1, z, 'gravel' if gg[z, x] else 'polished_deepslate_wall' if (x + z) % 3 else 'polished_deepslate')
    for i, (x, z) in enumerate(P_):
        a1 = P_[min(i + 1, len(P_) - 1)]; tx, tz = a1[0] - x, a1[1] - z; d_ = math.hypot(tx, tz) or 1; l += d_
        for k in np.arange(0, d_, .5):
            for sd in (-1.2, 1.2): X_, Z_ = int(x + tx / d_ * k - tz / d_ * sd), int(z + tz / d_ * k + tx / d_ * sd); g(X_, y + 1, Z_) == 'gravel' and s(X_, y + 1, Z_, 'iron_block')
        if l > 18:
            l = 0; X_, Z_ = int(x), int(z)
            if all(leer(X_ + i_, EG + j, Z_ + k) for i_ in (0, 1) for k in (0, 1) for j in range(8)) and not stra[Z_, X_]: q(X_, EG, Z_, X_ + 1, y - 1, Z_ + 1, 'light_gray_concrete'); huelle(X_ - 1, y - 1, Z_ - 1, X_ + 2, y - 1, Z_ + 2, 'polished_deepslate_slab[type=top]'); huelle(X_ - 1, EG, Z_ - 1, X_ + 2, EG, Z_ + 2, 'polished_deepslate_slab[type=bottom]')
def platz():
    o = O['frei']; x, z = W2((o['x0'] + 30, o['y0'] + 30)); r = random.Random(3)
    for i in range(26):
        X_, Z_ = r.randint(x - 55, x + 55), r.randint(z - 55, z + 55)
        if frei_gruen(X_, Z_, 4): baum(X_, Z_, r.choice(['gross', 'eiche', 'birke']), r)
STAND = [0, 0]
def schiessstand():
    """Schießstand auf dem freien Grundstück: offene Bahn mit Kugelfang"""
    o = O['frei']; x, z = [int(v) for v in W2((o['x0'] + 24, o['y0'] + 22))]; STAND[:] = [x, z]; q(x - 1, EG, z - 1, x + 24, EG + 12, z + 26, None); q(x - 1, B0, z - 1, x + 24, B0, z + 14, mix('sand', 'sand', 'smooth_sandstone')); q(x - 1, B0, z + 15, x + 24, B0, z + 26, mix('smooth_stone', 'smooth_stone', 'polished_andesite'))
    q(x - 1, EG, z - 1, x + 24, EG + 3, z, mix('stripped_spruce_log[axis=x]', 'spruce_planks')); [q(X_, EG, z - 1, X_, EG + 2, z + 14, mix('stripped_spruce_log[axis=z]', 'spruce_planks')) for X_ in (x - 1, x + 24)]
    for X_ in range(x, x + 24): s(X_, EG, z + 15, 'spruce_slab[type=top]') if X_ % 6 else q(X_, EG, z + 15, X_, EG + 3, z + 15, 'stripped_spruce_log')
    q(x - 1, EG + 4, z + 14, x + 24, EG + 4, z + 20, mix('waxed_exposed_cut_copper_slab[type=bottom]', 'waxed_cut_copper_slab[type=bottom]')); [q(X_, EG, z + 20, X_, EG + 3, z + 20, 'stripped_spruce_log') for X_ in (x - 1, x + 7, x + 16, x + 24)]; [s(X_, EG + 3, z + 17, 'lantern[hanging=true]') for X_ in (x + 3, x + 11, x + 19)]
def bahn_platz(x0, z0, x1, z1):
    """Ist oben Platz für einen U-Bahn-Eingang? Kleinkram wird weggeräumt."""
    if stra[z0:z1 + 1, x0:x1 + 1].any() or (V[EG + 9, z0:z1 + 1, x0:x1 + 1] != 0).any() or (V[EG, z0:z1 + 1, x0:x1 + 1] != 0).mean() > .25: return False
    V[EG:EG + 9, z0:z1 + 1, x0:x1 + 1] = 0; return True
def natur():
    r = random.Random(21)
    for _ in range(5200):
        x, z = r.randint(4, SX - 5), r.randint(4, SZ - 5); w = wald[z, x]
        if w and r.random() < .55 and frei_gruen(x, z, 2): baum(x, z, r.choice(['fichte', 'fichte', 'fichte', 'birke', 'gross', 'tot']), r)
        elif not w and r.random() < .16 and frei_gruen(x, z, 3): baum(x, z, r.choice(['eiche', 'eiche', 'birke', 'gross', 'kirsche']), r)
    gm = np.isin(V[B0], list(GRUEN)) & (V[EG] == 0)
    for z, x in zip(*np.nonzero(gm)): gruen(int(x), int(z), r, bool(wald[z, x]))
def huegel():
    """bewaldete Hügel rund um die Stadt als natürliche Grenze"""
    r = random.Random(31); d_ = np.minimum(np.minimum(gx, SX - 1 - gx), np.minimum(gz, SZ - 1 - gz)); n = np.zeros((SZ, SX))
    for k, amp in ((40, 9), (17, 4), (7, 1.6)):
        f_ = Image.fromarray(np.random.default_rng(k).random((SZ // k + 2, SX // k + 2)).astype(np.float32)).resize((SX, SZ), Image.BICUBIC); n += (np.array(f_) - .5) * amp * 2
    t = np.clip((M - 6 - d_) / 34, 0, 1); hoch = np.round((t * t * (3 - 2 * t)) * (19 + n)).astype(int); hoch[d_ > M - 6] = 0; hoch = np.clip(hoch, 0, 40)
    for y in range(1, 41):
        m = (hoch >= y) & (V[B0 + y] == 0); V[B0 + y][m] = nr('grass_block'); u = m & (hoch > y); V[B0 + y][u] = nr('dirt'); V[B0 + y][m & (hoch > y + 2)] = nr('stone')
        steil = m & (hoch == y) & (np.random.default_rng(y).random((SZ, SX)) < .1); V[B0 + y][steil] = nr('coarse_dirt')
    V[B0][hoch > 0] = nr('dirt')
    for _ in range(5200):
        x, z = r.randint(3, SX - 4), r.randint(3, SZ - 4); h = hoch[z, x]
        if h > 1 and leer(x, B0 + h + 1, z) and leer(x + 1, B0 + h + 2, z) and leer(x, B0 + h + 2, z + 1): baum(x, z, r.choice(['fichte', 'fichte', 'fichte', 'birke', 'eiche']), r, B0 + h + 1)
    V[:, 0, :][1:] = np.where(V[:, 0, :][1:] == 0, nr('barrier'), V[:, 0, :][1:]); V[1:, -1, :] = np.where(V[1:, -1, :] == 0, nr('barrier'), V[1:, -1, :]); V[1:, :, 0] = np.where(V[1:, :, 0] == 0, nr('barrier'), V[1:, :, 0]); V[1:, :, -1] = np.where(V[1:, :, -1] == 0, nr('barrier'), V[1:, :, -1])

NAMEN = dict(de_altstadt='Altstadt', de_wald='Eulengrund', de_klinik='Alte Klinik', de_bad='Hallenbad', de_villa='Villa', park='Stadtpark', de_lager='Lagerhalle', de_labor='Wäscherei', sender='CLUTCH TV', de_bahnhof='Hauptbahnhof', de_bank='Stadtbank', de_wohn='Wohnviertel')
for k in K_:
    if k != 'sender': ort(k); k in ('de_bank', 'de_bahnhof', 'de_labor', 'de_klinik', 'de_bad', 'de_lager') and wahrzeichen(k); sagen(k)
PLAENE = neubau.plaene(); haeuser(); sagen('Straßenhäuser')
WOHNUNGEN = [neubau.wohnung(0, *NEU['wohnung'], 600, 'altstadt'), neubau.wohnung(1, *NEU['loft'], 3500, 'loft'), neubau.wohnung(2, 'north', 690, 613, 716, 635, 9000, 'villa')]
CASINO = neubau.casino(612, 612, 649, 637); CLUB = neubau.club(612, 694, 645, 725, 672); JUWEL = neubau.juwelier(*NEU['juwelier']); sagen('Neubauten')
zentrale(); sagen('Zentrale'); park(); bahn(); strassen(); schiessstand(); platz(); BAHN = untergrund.bauen(D, bahn_platz); sagen('Straßen und Park')
STATION = film.station(stra); HOCH = film.hochbahn([W2(p) for p in D['bahn']], stra, [('Hauptbahnhof', 200, 764), ('Wohnviertel', 500, 768), ('SWAT-Station', 772, 665), ('CLUTCH TV', 774, 510), ('Stadtpark', 779, 345), ('Hallenbad', 780, 205)]); sagen('Station und Hochbahn')
VIERTEL = neubau.grundstuecke([(k, n, *(int(v) for v in W2((O[k]['x0'] + O[k]['b'] / 2, O[k]['y0'] + O[k]['b'] / 2)))) for k, n in NAMEN.items() if k != 'sender'], insel | (np.hypot(gx - 674, gz - 672) < 30), stra, geh)
for v in VIERTEL:                                                               # Bauplätze freihalten, bis die Bäume stehen
    for g_, l_ in ((11, v['klein']), (15, v['gross'])):
        for x, z in l_: q(x - 1, EG, z - 1, x + g_, EG, z + g_, 'barrier')
film.drehorte([(n, *(int(v) for v in W2((O[k]['x0'] + O[k]['b'] / 2, O[k]['y0'] + O[k]['b'] / 2)))) for k, n in NAMEN.items() if k not in ('sender', 'de_wald')], stra, ((bx(O['sender']['c'] + 9) + bx(O['sender']['c'] + 46) + 1) // 2, bx(O['sender']['r'] + 38) + 1)); film.werbung([[W2(p) for p in w['p']] for w in D['wege'] if w['art'] == 'str'], stra, geh, [(bx(h[0]) + 1, bx(h[1]) + 1, bx(h[2]), bx(h[3])) for h in D['haeuser']]); film.turm(bx(O['sender']['c'] + 17), bx(O['sender']['r'] + 18), bx(O['sender']['c'] + 33) + 1, bx(O['sender']['r'] + 34) + 1); sagen('Filmstadt')
natur(); huegel()
for v in VIERTEL:
    for g_, l_ in ((11, v['klein']), (15, v['gross'])):
        for x, z in l_: q(x - 1, EG, z - 1, x + g_, EG, z + g_, None); [s(x + i * (g_ - 1), EG, z + j * (g_ - 1), 'clutch:pylon[facing=north]') for i in (0, 1) for j in (0, 1)]
sagen('Natur'); verbinden(); sagen('Verbinden')

# ── Begehbare Plätze ──
FREI = np.array([b == 'air' or any(n in b for n in ('carpet', 'short_grass', 'fern', 'poppy', 'dandelion', 'daisy', 'cornflower', 'bluet', 'allium', 'petals', 'vine', 'tulip', 'lily', 'mushroom[', 'cobweb', 'clutch:teppich', 'clutch:kabel', 'clutch:gully', 'clutch:oelfleck', 'clutch:bild_', 'clutch:deckenlampe', 'clutch:haengelampe', 'clutch:wandlampe')) and 'potted' not in b and 'mushroom_' not in b for b in PAL]); VOLL = np.array([voll(b) or b.startswith('dirt_path') for b in PAL]); PLATTE = np.array(['slab[type=bottom]' in b for b in PAL]); GEFAHR = np.array(['campfire' in b or 'water' in b for b in PAL])
def hoehen(x, z, y0=EG - 3, y1=DA + 3):
    r = []
    for y in range(y0, y1):
        v = V[y, z, x]
        if PLATTE[v]:
            if FREI[V[y + 1, z, x]] and FREI[V[y + 2, z, x]]: r.append(2 * y + 1)
        elif FREI[v] and FREI[V[y + 1, z, x]] and VOLL[V[y - 1, z, x]]: r.append(2 * y)
    return r
def laufen(start, x0, z0, x1, z1):
    ok = {start}; L = deque([start]); sp = {}
    while L:
        x, h, z = L.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            k = (x + dx, z + dz)
            if not (x0 <= k[0] <= x1 and z0 <= k[1] <= z1): continue
            if k not in sp: sp[k] = hoehen(*k)
            for h2 in sp[k]:
                p = (k[0], h2, k[1])
                if abs(h2 - h) <= 2 and p not in ok: ok.add(p); L.append(p)
    return ok
MIS = []; AUSWAHL = ['geisel', 'labor', 'bombe', 'bank', 'bad', 'lager', 'klinik', 'villa', 'wohn']; ART = dict(geisel='geiseln', labor='beweise', bombe='bombe', bank='geiseln', bad='razzia', lager='razzia', klinik='geiseln', villa='zugriff', wohn='beweise')
wege_ok = {}; WALD = {}                                                        # Eulengrund: nur Plätze, der Ablauf steht in auftraege.py
for mk in AUSWAHL + ['jagd']:
    m = D['miss'][mk]; k = m['map']; o = ORTE[k]; X, Z, N = o['X'], o['Z'], o['N']; box = (X(0) - 10, Z(0) - 10, X(N) + 10, Z(N) + 10)
    ok = wege_ok.get(k)
    if ok is None:
        sr, sc = m['sammeln']; st = [(X(sc) + i, 2 * EG, Z(sr) + j) for i in range(-3, 6) for j in range(-3, 6) if 2 * EG in hoehen(X(sc) + i, Z(sr) + j)]; ok = wege_ok[k] = laufen(st[0], *box)
    nah = lambda r, c, l: (lambda h: min((p for p in ok if p[1] == h), key=lambda p: (p[0] - X(c) - 1) ** 2 + (p[2] - Z(r) - 1) ** 2, default=None))(2 * (EG, OG, DA)[min(l, 2)])
    zs = {}; zf = random.Random(mk)
    for (l, x, y), n in o['zn'].items():
        n = (m.get('orte') or {}).get(n, n); h = 2 * (OG if l else EG)
        for i in (0, 1):
            for j in (0, 1):
                p = (X(x) + i, h, Z(y) + j)
                if p in ok and all((p[0] + a_, h, p[2] + b_) in ok for a_ in (-1, 0, 1) for b_ in (-1, 0, 1)): zs.setdefault(n, []).append([p[0], h // 2, p[2]])
    if k == 'de_bad': zs['Becken'] = [[p[0], p[1] // 2, p[2]] for p in ok if p[1] < 2 * EG and p[1] % 2 == 0]
    for n in zs: zf.shuffle(zs[n]); zs[n] = zs[n][:36]
    ein = []
    for e in m['eingaenge']:
        p = nah(*e['at'])
        if p: ein.append(dict(name=e['n'], info=e['d'], ort=[p[0], p[1] // 2, p[2]], yaw=round((180 - e['yaw'] * 180 / math.pi) % 360, 1)))
    p = nah(*m['sammeln'], 0); hs = [n for n in (m['haeuser'] or [z for z in zs if z not in ('Ladehof',)]) if len(zs.get(n, [])) > 3]
    st = D['story'].get(mk) or {}
    if mk == 'jagd': WALD = zs; print('Eulengrund', {n: len(l) for n, l in zs.items()}); continue
    MIS.append(dict(id=mk, art=ART[mk], nacht=bool(m.get('nacht')), eingaenge=ein, sammeln=[p[0], p[1] // 2, p[2]], raeume=hs, ruhig=m.get('ruhig') or ['Ladehof'], taeter=m['taeter'] or 11, geduld=max(m.get('geduld') or 90, 60) * 2, sollzeit=300, plaetze=zs, mitte=[X(N / 2), Z(N / 2)]))
    print(mk, len(ok), 'Eingänge', len(ein), 'Räume', len(hs), 'von', len(m['haeuser']), 'fehlt', [n for n in m['haeuser'] if n not in hs])
VERSTECKE = []                                                                  # Häuser mit Türen, in denen sich Gesuchte verkriechen
for k, ok in wege_ok.items():
    if k == 'de_wald': continue
    o = ORTE[k]; X, Z = o['X'], o['Z']
    for nr_, h in enumerate(o['H']):
        x0, z0, x1, z1 = X(h[0]), Z(h[1]), X(h[2]) + 1, Z(h[3]) + 1; t_ = []
        for y in range(h[1], h[3] + 1):
            for x in range(h[0], h[2] + 1):
                if ch(o['lo'], x, y) != 'D' or not (x in (h[0], h[2]) or y in (h[1], h[3])): continue
                quer = y in (h[1], h[3]) and ch(o['lo'], x, y - 1) in '._ABf,:;' or ch(o['lo'], x, y + 1) not in '#WD' and ch(o['lo'], x, y - 1) not in '#WD'
                f_ = ('south' if y == h[1] else 'north') if quer else ('east' if x == h[0] else 'west'); t_.append([X(x), Z(y), int(quer), f_])
        in_ = [p for p in ok if x0 + 3 <= p[0] <= x1 - 3 and z0 + 3 <= p[2] <= z1 - 3 and p[1] in (2 * EG, 2 * OG) and all((p[0] + a_, p[1], p[2] + b_) in ok for a_ in (-1, 0, 1) for b_ in (-1, 0, 1))]; zf = random.Random(nr_); zf.shuffle(in_)
        if len(in_) > 25 and 0 < len(t_) < 9: VERSTECKE.append(dict(karte=k[3:], kasten=[x0, z0, x1, z1], tueren=[dict(x=a_, z=b_, quer=bool(c_), f=d_) for a_, b_, c_, d_ in t_], plaetze=[[p[0], p[1] // 2, p[2]] for p in in_[:40]]))
print(len(VERSTECKE), 'Verstecke', [(v['karte'], len(v['tueren'])) for v in VERSTECKE])
geh_frei = [(int(x), int(z)) for z, x in zip(*np.nonzero(geh & ~stra)) if FREI[V[EG, z, x]] and FREI[V[EG + 1, z, x]] and (x + z * 3) % 13 == 0]
LADEN = [dict(x=x + .5, z=z + .5, yaw=w, art=i % 4) for i, (x, z, w) in enumerate(LAEDEN) if FREI[V[EG, z, x]] and FREI[V[EG + 1, z, x]]]
BANK = [[x + .5, EG + .3, z + .5, (w + 180) % 360] for x, z, w in BAENKE if 'bank_holz' in PAL[V[EG, z, x]] and FREI[V[EG + 1, z, x]]]
_l = [(x, EG, z) for x, z in geh_frei]; KLAPPEN = [list(m['plaetze'][m['raeume'][-1]][5]) for m in MIS]                  # Filmklappen: eine je großem Haus, der Rest weit verteilt
while len(KLAPPEN) < 24: KLAPPEN.append(list(max(_l, key=lambda p: min(math.hypot(p[0] - k[0], p[2] - k[2]) for k in KLAPPEN))))
STRASSEN = [dict(a=w['a'], b=w['b'], p=[[round(v * 10) for v in W2(p)] for i, p in enumerate(w['p']) if i % 2 == 0 or i == len(w['p']) - 1]) for w in D['wege'] if w['art'] == 'str' and len(w['p']) > 3]
print(len(STRASSEN), 'Straßen', len(AUTOS), 'Parkplätze', len(LADEN), 'Läden', len(BANK), 'Bänke')
json.dump(PLAENE, open(ZIEL + '/plaene.json', 'w'), separators=(',', ':'))
json.dump(dict(groesse=[SX, SY + untergrund.TIEF, SZ], y0=Y0, missionen=MIS, wald=WALD, zentrale=ZEN, gehweg=[[x, EG, z] for x, z in geh_frei], laeden=LADEN, baenke=BANK, klappen=KLAPPEN, tief=untergrund.TIEF, bahn=BAHN, strassen=STRASSEN, autos=AUTOS, schiessstand=STAND, verstecke=VERSTECKE, wohnungen=WOHNUNGEN, casino=CASINO, club=CLUB, juwelier=JUWEL, viertel=VIERTEL, station=STATION, hochbahn=HOCH, schirme=film.SCHIRME, drehorte=film.DREH, orte=[dict(name=n, x=int(M + 2 * (O[k]['x0'] + O[k]['b'] / 2)), z=int(M + 2 * (O[k]['y0'] + O[k]['b'] / 2))) for k, n in NAMEN.items()] + [dict(name='Casino', x=630, z=607), dict(name='Nachtclub', x=608, z=710), dict(name='Juwelier', x=int(JUWEL['vor'][0]), z=int(JUWEL['vor'][2])), dict(name='SWAT-Station', x=738, z=681)]), open(ZIEL + '/stadt.json', 'w'), ensure_ascii=False, separators=(',', ':'))
# ── Speichern: je Chunk ein gepacktes Stück ──
OBEN = V; V = np.concatenate([untergrund.U, V]); SYG = SY + untergrund.TIEF      # der Untergrund liegt darunter
benutzt = np.unique(V); neu = np.zeros(len(PAL), np.uint16); neu[benutzt] = np.arange(len(benutzt)); pal = [PAL[i] for i in benutzt]; Q = neu[V]; assert benutzt[0] == 0
teile = []; 
for cz in range((SZ + 15) // 16):
    for cx in range((SX + 15) // 16):
        q_ = np.zeros((SYG, 16, 16), '>u2'); t = Q[:, cz * 16:cz * 16 + 16, cx * 16:cx * 16 + 16]; q_[:, :t.shape[1], :t.shape[2]] = t; teile.append(zlib.compress(q_.tobytes(), 9))
with open(ZIEL + '/stadt.blk', 'wb') as f:
    f.write(struct.pack('>iiiii', (SX + 15) // 16, (SZ + 15) // 16, SYG, Y0 - untergrund.TIEF, len(pal)))
    for b in pal: t = (b if ':' in b else 'minecraft:' + b).encode(); f.write(struct.pack('>H', len(t)) + t)
    for t in teile: f.write(struct.pack('>i', len(t)))
    for t in teile: f.write(t)
sagen(f'{os.path.getsize(ZIEL + "/stadt.blk") / 1e6:.1f} MB, {len(pal)} Blockarten, {(V > 0).sum() / 1e6:.1f} Mio Blöcke')

# ── Lichtraum für den Shader: Himmelslicht und farbiges Lampenlicht, halbe Auflösung ──
MOEBEL = {b['name']: b for b in json.load(open(ZIEL + '/bloecke.json'))}; LAMPEN = [('clutch:tanzboden[', (255, 90, 190)), ('clutch:discokugel[', (150, 170, 255)), ('clutch:mischpult[', (90, 220, 255)), *[(f'clutch:{n}[', tuple(int(c * (.35 + .65 * b['licht'] / 15)) for c in ((215, 235, 255) if n in ('monitor', 'laptop', 'kamerawand', 'server_rack', 'fernseher', 'lagekarte', 'lagetisch', 'roentgenbild', 'oplampe', 'deckenlampe_kalt', 'kuehlschrank', 'spiegel', 'getraenke_oben', 'snack_oben') else (255, 195, 110)))) for n, b in MOEBEL.items() if b['licht']], ('ochre_froglight', (255, 190, 90)), ('verdant_froglight', (120, 255, 140)), ('pearlescent_froglight', (255, 215, 235)), ('shroomlight', (255, 160, 80)), ('glowstone', (255, 190, 100)), ('sea_lantern', (215, 235, 255)), ('redstone_lamp[lit=true]', (255, 180, 100)), ('lantern', (255, 175, 85)), ('campfire[', (255, 130, 45)), ('torch', (255, 165, 75)), ('candle', (210, 140, 70)), ('smoker[', (120, 70, 30)), ('furnace[', (120, 70, 30)), ('end_rod', (240, 230, 255))]
def lichtraum():
    dicht = np.array([voll(b) or 'stairs' in b or 'slab' in b for b in PAL]); dicht &= np.array([not any(n in b for n in ('glass', 'lantern', 'light', 'leaves', 'lamp')) for b in PAL]); offen = ~dicht[V]; aus = []
    def fluten(F, n):
        for _ in range(n):
            G = (F >> 1) + (F >> 2) + (F >> 4)
            np.maximum(F[1:], G[:-1], out=F[1:]); np.maximum(F[:-1], G[1:], out=F[:-1]); np.maximum(F[:, 1:], G[:, :-1], out=F[:, 1:]); np.maximum(F[:, :-1], G[:, 1:], out=F[:, :-1]); np.maximum(F[:, :, 1:], G[:, :, :-1], out=F[:, :, 1:]); np.maximum(F[:, :, :-1], G[:, :, 1:], out=F[:, :, :-1]); F *= offen
        return F
    voll_ = lambda b, w: next((c for n, c in LAMPEN if n in b and 'lit=false' not in b and 'daylight' not in b), (0, 0, 0))[w]
    O_ = (lambda A: A[::2, ::2, ::2] + A[1::2, ::2, ::2] + A[::2, 1::2, ::2] + A[::2, ::2, 1::2] + A[1::2, 1::2, ::2] + A[1::2, ::2, 1::2] + A[::2, 1::2, 1::2] + A[1::2, 1::2, 1::2]); zahl = np.maximum(1, O_(offen.astype(np.uint16)))
    for w in range(4):
        F = np.array([voll_(b, w) for b in PAL], np.uint8)[V] if w < 3 else (np.logical_and.accumulate(offen[::-1])[::-1] * np.uint8(255))
        quelle = F > 0
        if w < 3: F = np.where(offen | quelle, F, 0).astype(np.uint8); offen_alt = offen; offen = offen | quelle
        F = fluten(F, 11); 
        if w < 3: offen = offen_alt
        K_2 = (O_((F * offen).astype(np.uint16)) // zahl).astype(np.uint8); aus.append((K_2 >> 3).astype(np.uint8))
    return np.stack(aus)
if '--ohne-licht' not in sys.argv:
    with gzip.open(ZIEL + '/licht.bin.gz', 'wb', 9) as f: f.write(lichtraum().tobytes())
    sagen(f'Lichtraum {os.path.getsize(ZIEL + "/licht.bin.gz") / 1e6:.1f} MB')

# ── Stadtkarte von oben (auch fürs Menü und die Minimap) ──
V = OBEN
FA = json.load(open(os.path.join(HIER, 'farben.json')))
MOEBELFARBE = {}
def farbe(b):
    n = b.split('[')[0]
    if n.startswith('clutch:'):                                                # Mittelwert der ersten Modelltextur
        if n not in MOEBELFARBE: t_ = json.load(open(f'{ZIEL}/../assets/clutch/models/block/{n[7:]}.json'))['textures']['particle'].split('/')[-1]; b_ = np.array(Image.open(f'{ZIEL}/../assets/clutch/textures/block/{t_}.png').convert('RGBA')).reshape(-1, 4); MOEBELFARBE[n] = tuple(b_[b_[:, 3] > 99][:, :3].mean(0))
        return MOEBELFARBE[n]
    return FA.get(n) or FA.get(n.replace('_slab', '').replace('_stairs', '')) or FA.get(n.replace('_slab', 's').replace('_stairs', 's')) or FA.get(n.replace('_slab', '_planks').replace('_stairs', '_planks').replace('waxed_', '')) or FA.get(n.replace('waxed_', '').replace('_slab', '').replace('_stairs', '')) or next((FA[k] for k in FA if n.startswith(k)), (128, 128, 128))
CF = np.array([farbe(b) for b in PAL], np.float32); ob = np.zeros((SZ, SX), int); 
for y in range(SY): ob[V[y] != 0] = y
bild = CF[V[ob, gz, gx]]; hd = np.zeros((SZ, SX)); hd[1:, 1:] = np.clip(ob[1:, 1:] - ob[:-1, :-1], -4, 4); bild = np.clip(bild * (1 + hd[..., None] * .07) * (0.82 + ob[..., None] / SY * .5), 0, 255).astype(np.uint8)
Image.fromarray(bild).save(os.path.join(HIER, '../src/main/resources/assets/clutch/textures/gui/stadt.png'))
if len(sys.argv) > 1 and os.path.isdir(sys.argv[1]): Image.fromarray(bild).resize((SX * 2, SZ * 2), 0).save(sys.argv[1] + '/stadt.png'); np.save(sys.argv[1] + '/V.npy', V); json.dump(PAL, open(sys.argv[1] + '/pal.json', 'w'))
sagen('fertig')
