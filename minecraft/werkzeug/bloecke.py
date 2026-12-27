#!/usr/bin/env python3
"""Eigene Möbel und Straßenmöbel als Blöcke: Texturen, Modelle, Blockzustände und die Liste karten/bloecke.json, die Bloecke.java anmeldet. Aufruf: python3 bloecke.py
Ein Möbel ist eine Liste von Kästen (Textur, x0, y0, z0, x1, y1, z1); die Vorderseite zeigt nach Norden (z = 0), hinten ist die Wand (z = 16)."""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw
import texturen as t
HIER = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HIER, '../src/main/resources'); AS = RES + '/assets/clutch'
for d in ('textures/block', 'models/block', 'blockstates'): os.makedirs(f'{AS}/{d}', exist_ok=True)

# ── Stoffe und Oberflächen ──
MAT = dict(holz='9a6f45', dunkel='4f3625', hell='d2b98c', eiche='b58f5c', weiss='ecebe7', creme='e0d6c2', schwarz='24262b', grau='8b8f94', dgrau='4b4f56', stahl='b9bec4', chrom='dfe4e8', rot='b5322b', blau='2f5a9e', gruen='4d7d46', petrol='23737a', senf='d8a02e', beige='cbb594', leder='6b3f28', orange='d9702a', gelb='e6c033', rosa='d98f9b', keramik='f4f4f2', stein='9b9a95', gummi='1c1d20', karton='b98d59', gold='d6a53a', topf='b8623f', erde='4a3527', lila='6c4a9c', tuerkis='57b3b0')
def flach(n, c, korn=.02, rand=False):
    r = t.S('m' + n); f = 1 + .03 * t.rausch(r, 4) + r.normal(0, korn, (32, 32))
    if rand: f[0] *= 1.12; f[-1] *= .84
    t.mal(n, f, t.hexe(c))
t.T.clear()
for n, c in MAT.items():
    if n in ('holz', 'dunkel', 'hell', 'eiche'): t.dielen(n, c, 8, stoss=False)
    elif n in ('stahl', 'chrom'): r = t.S(n); t.mal(n, 1 + .05 * np.tile(r.normal(0, 1, (32, 1)), 32) + r.normal(0, .01, (32, 32)), t.hexe(c))
    else: flach(n, c, .012 if n in ('weiss', 'keramik', 'schwarz') else .025)
for n in ('rot', 'blau', 'gruen', 'petrol', 'senf', 'grau', 'beige', 'leder', 'dgrau', 'rosa', 'weiss'): t.stoff('stoff_' + n, MAT[n])
def bild(n, malen, w=32, h=32, bilder=1, zeit=8):
    """gezeichnete Textur; bilder > 1 ergibt eine Animation"""
    b = Image.new('RGBA', (w, h * bilder))
    for i in range(bilder): k = Image.new('RGBA', (w, h)); malen(ImageDraw.Draw(k), i); b.paste(k, (0, i * h))
    b.save(f'{AS}/textures/block/{n}.png')
    if bilder > 1: json.dump({'animation': {'frametime': zeit, 'interpolate': False}}, open(f'{AS}/textures/block/{n}.png.mcmeta', 'w'))
Z = np.random.default_rng(12); zi = lambda a, b: int(Z.integers(a, b))
def schirm(d, i):                                                              # Programmfenster
    d.rectangle((0, 0, 31, 31), '#101822'); d.rectangle((0, 0, 31, 3), '#d9623a'); [d.line((3, 7 + k * 3, 3 + (k * 7 + 5) % 14 + 4, 7 + k * 3), '#7fd6ff' if k % 3 else '#9ae88a') for k in range(8)]; d.rectangle((20, 7, 29, 16), '#24506e'); d.line((20, 14, 23, 11, 26, 13, 29, 8), '#ffd45a')
def nachrichten(d, i): d.rectangle((0, 0, 31, 31), ['#27518c', '#2a5a99', '#24487c'][i]); d.ellipse((11, 6, 20, 15), '#e8b48c'); d.rectangle((8, 15, 23, 25), '#28303c'); d.rectangle((0, 24, 31, 28), '#d43a2e'); [d.line((2 + k * 5 - i, 26, 4 + k * 5 - i, 26), '#ffffff') for k in range(7)]
def server(d, i):
    d.rectangle((0, 0, 31, 31), '#17191d')
    for k in range(8): d.rectangle((1, k * 4, 30, k * 4 + 2), '#2a2e35'); [d.point((3 + j * 2, k * 4 + 1), ['#38e070', '#38e070', '#ffb02e', '#20452c'][(k * 5 + j * 3 + i * (j + k)) % 4]) for j in range(5)]; d.line((16, k * 4 + 1, 28, k * 4 + 1), '#3a4048')
def ueberwachung(d, i):
    for k in range(4): x, y = k % 2 * 16, k // 2 * 16; d.rectangle((x, y, x + 15, y + 15), '#0a0c0e'); d.rectangle((x + 1, y + 1, x + 14, y + 13), ['#2f4a3a', '#33404a', '#4a4433', '#3a3346'][k]); d.line((x + 1, y + 10, x + 14, y + 7), '#8aa89a'); q = (i * (k + 1) * 3) % 10; d.rectangle((x + 3 + q, y + 6, x + 4 + q, y + 10), '#d9e8df')
def karte(d, i): d.rectangle((0, 0, 31, 31), '#13304a'); [d.line((0, k * 7 + 2, 31, k * 5 + 5), '#4aa3d6') for k in range(5)]; [d.line((k * 8 + 3, 0, k * 6 + 6, 31), '#4aa3d6') for k in range(5)]; d.rectangle((12, 11, 17, 16), '#1f6a94'); d.ellipse((20, 18, 25, 23), '#ff5a3a' if i else '#8a2a1a')
def automat(d, i): d.rectangle((0, 0, 31, 31), '#c22f28'); d.rectangle((2, 2, 21, 29), '#e8f6ff'); [d.rectangle((3 + a * 5, 4 + b * 7, 6 + a * 5, 9 + b * 7), ['#d9402e', '#2f66c0', '#e8b52e', '#3f9a4a', '#e8702e'][(a * 2 + b * 3) % 5]) for a in range(4) for b in range(4)]; d.rectangle((24, 5, 29, 12), '#17191d'); [d.point((25 + k % 3 * 2, 15 + k // 3 * 2), '#ffffff') for k in range(9)]; d.rectangle((24, 24, 29, 28), '#17191d')
def snacks(d, i): d.rectangle((0, 0, 31, 31), '#2f5a9e'); d.rectangle((2, 2, 21, 29), '#f4ecd6'); [d.rectangle((3 + a * 5, 4 + b * 5, 6 + a * 5, 7 + b * 5), ['#8a4a2a', '#e8c03a', '#c23a5a', '#4a9a5a'][(a + b * 3) % 4]) for a in range(4) for b in range(5)]; d.rectangle((24, 5, 29, 12), '#17191d'); d.rectangle((24, 24, 29, 28), '#17191d')
def geld(d, i): d.rectangle((0, 0, 31, 31), '#33506e'); d.rectangle((6, 4, 25, 15), '#0e2436'); d.rectangle((8, 6, 23, 8), '#8fd6ff'); d.line((8, 11, 18, 11), '#4aa3d6'); [d.rectangle((9 + k % 3 * 5, 18 + k // 3 * 4, 12 + k % 3 * 5, 20 + k // 3 * 4), '#c9d2da') for k in range(9)]; d.rectangle((2, 2, 4, 29), '#e8c03a')
def fahrkarten(d, i): d.rectangle((0, 0, 31, 31), '#b5322b'); d.rectangle((3, 4, 28, 17), '#eef6ff'); d.rectangle((3, 4, 28, 7), '#2f5a9e'); [d.line((5, 10 + k * 2, 18 + k * 2, 10 + k * 2), '#5a6a7a') for k in range(3)]; d.rectangle((5, 21, 14, 27), '#17191d'); d.rectangle((18, 21, 27, 24), '#e8c03a')
def buecher(d, i):
    d.rectangle((0, 0, 31, 31), '#3a281b')
    for reihe in range(2):
        x = 1
        while x < 30: w = zi(2, 5); hh = zi(9, 14); c = ['#a03a2e', '#2f5a86', '#3f7a4a', '#c9973a', '#6a4a86', '#d6cbb4', '#28404a', '#8a4a32'][zi(0, 8)]; d.rectangle((x, 15 + reihe * 16 - hh, min(30, x + w - 1), 14 + reihe * 16), c); d.line((x, 18 + reihe * 16 - hh, min(30, x + w - 1), 18 + reihe * 16 - hh), '#e8d8a8'); x += w
        d.line((0, 15 + reihe * 16, 31, 15 + reihe * 16), '#7a5636')
def akten(d, i): d.rectangle((0, 0, 31, 31), '#6e7378'); [(d.rectangle((1 + k * 4, 2 + r * 16, 3 + k * 4, 14 + r * 16), ['#e8e4da', '#2f5a86', '#a03a2e', '#28404a'][(k * 3 + r) % 4]), d.rectangle((1 + k * 4, 5 + r * 16, 3 + k * 4, 8 + r * 16), '#ffffff')) for k in range(8) for r in range(2)]; d.line((0, 15, 31, 15), '#c3c7cb'); d.line((0, 31, 31, 31), '#c3c7cb')
def ware(d, i): d.rectangle((0, 0, 31, 31), '#e9e6df'); [d.rectangle((1 + a * 5, 3 + b * 16 + (a * 3 + b) % 4, 4 + a * 5, 13 + b * 16), ['#d9402e', '#e8b52e', '#2f8a5a', '#2f66c0', '#e8702e', '#b0408f'][(a * 5 + b * 2) % 6]) for a in range(6) for b in range(2)]; d.line((0, 14, 31, 14), '#8b8f94'); d.line((0, 30, 31, 30), '#8b8f94')
def lager(d, i): d.rectangle((0, 0, 31, 31), '#2b2f35'); [d.rectangle(k, c, '#7a5a38') for k, c in (((1, 4, 14, 14), '#b98d59'), ((16, 6, 30, 14), '#c79c66'), ((2, 19, 11, 30), '#4a7ab0'), ((13, 21, 22, 30), '#b98d59'), ((24, 18, 30, 30), '#b5322b'))]; d.line((0, 15, 31, 15), '#d9702a', 2); d.line((0, 31, 31, 31), '#d9702a')
def kuehl(d, i): d.rectangle((0, 0, 31, 31), '#d9dee2'); d.line((0, 0, 31, 0), '#f4f8fa'); d.line((3, 6, 3, 25), '#6a7076', 2); [d.rectangle(k, c) for k, c in (((14, 8, 19, 13), '#e8c03a'), ((22, 14, 26, 18), '#d9402e'))]
def spind(d, i): d.rectangle((0, 0, 31, 31), '#5d7f97'); d.line((0, 0, 0, 31), '#3d566a'); d.line((31, 0, 31, 31), '#7ca0b8'); [d.line((9, 4 + k * 2, 22, 4 + k * 2), '#33495a') for k in range(4)]; d.rectangle((25, 15, 27, 20), '#d9dee2')
def tresor(d, i): d.rectangle((0, 0, 31, 31), '#5a6068'); d.rectangle((2, 2, 29, 29), '#79808a', '#3a3f46'); d.ellipse((9, 9, 22, 22), '#aeb6be', '#3a3f46'); d.line((15, 6, 15, 25), '#d6dce2', 2); d.line((6, 15, 25, 15), '#d6dce2', 2); d.ellipse((13, 13, 18, 18), '#3a3f46')
def fach(d, i): d.rectangle((0, 0, 31, 31), '#a88a4a'); [(d.rectangle((a * 8, b * 8, a * 8 + 7, b * 8 + 7), '#c9a85a', '#7a6230'), d.point((a * 8 + 5, b * 8 + 4), '#2a2418')) for a in range(4) for b in range(4)]
def wasch(d, i): d.rectangle((0, 0, 31, 31), '#eef0f1'); d.rectangle((0, 0, 31, 5), '#c9d0d6'); d.rectangle((3, 1, 11, 3), '#28303c'); d.ellipse((24, 1, 28, 4), '#d9623a'); d.ellipse((5, 8, 26, 29), '#9aa4ac'); d.ellipse((8, 11, 23, 26), '#2a4a66'); a = i * math.pi / 2; d.line((15 + 5 * math.cos(a), 18 + 5 * math.sin(a), 15 - 5 * math.cos(a), 18 - 5 * math.sin(a)), '#d8e6f0', 3)
def ofen(d, i): d.rectangle((0, 0, 31, 31), '#c9ced2'); d.rectangle((0, 0, 31, 6), '#30343a'); [d.ellipse((3 + k * 6, 1, 6 + k * 6, 4), '#d9dee2') for k in range(5)]; d.rectangle((4, 11, 27, 27), '#17191d'); d.rectangle((6, 13, 25, 25), '#4a2a18'); d.line((5, 9, 26, 9), '#8b9299', 2)
def platten(d, i): d.rectangle((0, 0, 31, 31), '#17191d'); [d.ellipse(k, None, '#c2402a') for k in ((3, 3, 13, 13), (18, 3, 28, 13), (3, 18, 13, 28), (18, 18, 28, 28))]
def tuerchen(n, c, griff='#d9dee2'):
    def m(d, i): d.rectangle((0, 0, 31, 31), '#' + c); h = '#%02x%02x%02x' % tuple(int(int(c[k:k + 2], 16) * .74) for k in (0, 2, 4)); d.rectangle((1, 1, 14, 30), None, h); d.rectangle((17, 1, 30, 30), None, h); d.line((12, 12, 12, 19), griff); d.line((19, 12, 19, 19), griff)
    bild(n, m)
def laden(n, c):
    def m(d, i): d.rectangle((0, 0, 31, 31), '#' + c); h = '#%02x%02x%02x' % tuple(int(int(c[k:k + 2], 16) * .7) for k in (0, 2, 4)); [(d.rectangle((1, 1 + k * 10, 30, 9 + k * 10), None, h), d.line((12, 5 + k * 10, 19, 5 + k * 10), '#e8e4da')) for k in range(3)]
    bild(n, m)
def poster(n, malen): bild(n, malen)
def kunst(k):
    F = [('#e8dcc4', '#d9623a', '#23737a', '#1c2530'), ('#1f3a52', '#e6b02e', '#e8e4da', '#c23a2e'), ('#d8c8a8', '#4d7d46', '#c9793a', '#3a2a20'), ('#28203a', '#c04a86', '#5ac0d6', '#f0d05a')][k]
    def m(d, i):
        d.rectangle((0, 0, 31, 31), F[0])
        if k == 0: d.ellipse((5, 5, 20, 20), F[1]); d.polygon((0, 31, 13, 14, 31, 31), F[2]); d.line((0, 26, 31, 26), F[3])
        elif k == 1: d.ellipse((18, 4, 26, 12), F[1]); [d.rectangle((a, 31 - h, a + 4, 31), F[2] if a % 2 else F[3]) for a, h in ((1, 12), (6, 18), (11, 9), (17, 15), (23, 11), (27, 7))]
        elif k == 2: d.polygon((0, 24, 9, 10, 17, 22, 24, 13, 31, 24, 31, 31, 0, 31), F[1]); d.ellipse((20, 3, 27, 10), F[2]); d.line((0, 28, 31, 25), F[3])
        else: [d.polygon((a, b, a + 12, b + 4, a + 4, b + 13), F[1 + (a + b) % 3]) for a, b in ((2, 2), (14, 8), (5, 16), (17, 18), (20, 1))]
    return m
for n, f, b, z in (('b_schirm', schirm, 1, 1), ('b_news', nachrichten, 3, 12), ('b_server', server, 4, 7), ('b_kameras', ueberwachung, 6, 10), ('b_karte', karte, 2, 14), ('b_automat', automat, 1, 1), ('b_snacks', snacks, 1, 1), ('b_geld', geld, 1, 1), ('b_fahrkarten', fahrkarten, 1, 1), ('b_buecher', buecher, 1, 1), ('b_akten', akten, 1, 1), ('b_ware', ware, 1, 1), ('b_lager', lager, 1, 1), ('b_kuehl', kuehl, 1, 1), ('b_spind', spind, 1, 1), ('b_tresor', tresor, 1, 1), ('b_fach', fach, 1, 1), ('b_wasch', wasch, 4, 4), ('b_ofen', ofen, 1, 1), ('b_platten', platten, 1, 1)): bild(n, f, bilder=b, zeit=z)
for k in range(4): bild(f'b_kunst{k}', kunst(k))
tuerchen('b_kueche', 'e4e1d8', '#5a5f66'); tuerchen('b_kuechedunkel', '3f5a5e', '#d6a53a'); tuerchen('b_schrankholz', '8a623c'); tuerchen('b_schrankweiss', 'e8e6e0', '#8b8f94'); tuerchen('b_schaltkasten', '9aa0a6', '#d9402e'); laden('b_kommode', '9a6f45'); laden('b_kommodeweiss', 'e8e6e0'); laden('b_aktenschrank', '7d858c')
bild('b_papier', lambda d, i: (d.rectangle((0, 0, 31, 31), '#f6f4ee'), [d.line((4, 5 + k * 3, 26 - k % 3 * 5, 5 + k * 3), '#7a828a') for k in range(8)]))
bild('b_tasten', lambda d, i: (d.rectangle((0, 0, 31, 31), '#2a2d32'), [d.rectangle((1 + a * 4, 2 + b * 6, 3 + a * 4, 5 + b * 6), '#5a6068') for a in range(8) for b in range(5)]))
bild('b_kabel', lambda d, i: (d.line((0, 9, 12, 13, 20, 7, 31, 10), '#1c1d20', 2), d.line((0, 20, 10, 17, 22, 23, 31, 20), '#b5322b', 1), d.line((0, 25, 16, 27, 31, 24), '#1c1d20', 2)))
bild('b_gully', lambda d, i: (d.ellipse((2, 2, 29, 29), '#3f434a', '#24272c'), [d.line((8, 8 + k * 4, 23, 8 + k * 4), '#1c1e22', 2) for k in range(5)]))
bild('b_teppichrot', lambda d, i: (d.rectangle((0, 0, 31, 31), '#8f2f2a'), [d.polygon((x + 4, y, x + 8, y + 4, x + 4, y + 8, x, y + 4), '#c9973a' if (x + y) % 16 else '#28404a') for x in range(0, 32, 8) for y in range(0, 32, 8)]))
bild('b_teppichblau', lambda d, i: (d.rectangle((0, 0, 31, 31), '#2a4a66'), [d.line((0, y, 31, y), '#d6cbb4') for y in range(3, 32, 8)], [d.line((x, 0, x, 31), '#4a7a96') for x in range(5, 32, 8)]))
bild('b_teppichgrau', lambda d, i: (d.rectangle((0, 0, 31, 31), '#8d9096'), [d.point((x, y), '#a8abb0') for x in range(32) for y in range(32) if (x * 3 + y * 5) % 7 == 0]))
def blatt(n, c, c2):
    def m(d, i):
        for k in range(26): x, y = zi(1, 30), zi(1, 28); a = zi(3, 7); d.ellipse((x - a // 2, y - a, x + a // 2, y), c if k % 3 else c2); d.line((x, y, x, y - a), c2)
    bild(n, m)
blatt('b_laub', '#3f8a46', '#2a6a36'); blatt('b_farn', '#6aa83a', '#4a8230')
bild('b_palme', lambda d, i: [d.line((16, 31, 16 + int(15 * math.cos(w / 9)), 18 - int(16 * math.sin(w / 9))), ['#2f7a3c', '#4a9a4a', '#226030'][w % 3], 3) for w in range(1, 28, 3)])
bild('b_warn', lambda d, i: [d.polygon((x, 0, x + 8, 0, x + 24, 31, x + 16, 31), '#e8c03a' if (x // 8) % 2 else '#1c1d20') for x in range(-32, 40, 8)])
bild('b_rotweiss', lambda d, i: [d.polygon((x, 0, x + 8, 0, x + 24, 31, x + 16, 31), '#d43a2e' if (x // 8) % 2 else '#f4f4f2') for x in range(-32, 40, 8)])
bild('b_licht', lambda d, i: (d.rectangle((0, 0, 31, 31), '#fff4d8'), d.rectangle((0, 0, 31, 31), None, '#ffe6ae')))
bild('b_lichtkalt', lambda d, i: (d.rectangle((0, 0, 31, 31), '#eef7ff'), d.rectangle((0, 0, 31, 31), None, '#d2e8f8')))
bild('b_schirmlampe', lambda d, i: (d.rectangle((0, 0, 31, 31), '#f2d9a2'), d.line((0, 0, 31, 0), '#b58a4a'), d.line((0, 31, 31, 31), '#b58a4a'), [d.line((x, 1, x, 30), '#e8c988') for x in range(2, 32, 4)]))
bild('b_container', lambda d, i: (d.rectangle((0, 0, 31, 31), '#3f6a4a'), [d.line((x, 0, x, 31), '#2f523a', 2) for x in range(2, 32, 6)]))
bild('b_werkzeug', lambda d, i: (d.rectangle((0, 0, 31, 31), '#c9b48a'), [d.point((x, y), '#8a7850') for x in range(2, 32, 4) for y in range(2, 32, 4)], d.line((5, 6, 5, 22), '#8a4a2a', 2), d.rectangle((2, 4, 9, 8), '#6a7076'), d.line((14, 5, 14, 24), '#b5322b', 2), d.line((20, 5, 26, 20), '#6a7076', 2), d.ellipse((18, 21, 28, 30), None, '#4b4f56')))
bild('b_medizin', lambda d, i: (d.rectangle((0, 0, 31, 31), '#eef6f8'), d.rectangle((1, 1, 30, 30), None, '#a8b8c0'), d.rectangle((13, 6, 18, 25), '#d43a2e'), d.rectangle((6, 13, 25, 18), '#d43a2e')))
bild('b_roentgen', lambda d, i: (d.rectangle((0, 0, 31, 31), '#0d2236'), [d.arc((6, 4 + k * 5, 25, 12 + k * 5), 200, 340, '#a8d8f0', 1) for k in range(5)], d.line((15, 2, 15, 30), '#d6eefa', 2)))
bild('b_ampelrot', lambda d, i: (d.rectangle((0, 0, 31, 31), '#1c1d20'), d.ellipse((10, 1, 21, 10), '#ff4a36'), d.ellipse((10, 11, 21, 20), '#4a3a10'), d.ellipse((10, 21, 21, 30), '#10381a')))
bild('b_ampelgruen', lambda d, i: (d.rectangle((0, 0, 31, 31), '#1c1d20'), d.ellipse((10, 1, 21, 10), '#40120e'), d.ellipse((10, 11, 21, 20), '#4a3a10'), d.ellipse((10, 21, 21, 30), '#46f07a')))
bild('b_brett', lambda d, i: (d.rectangle((0, 0, 31, 31), '#b58a54'), d.rectangle((0, 0, 31, 31), None, '#6a4a2a'), [d.rectangle((x, y, x + 6, y + 8), c) for x, y, c in ((3, 3, '#f4f0e4'), (12, 4, '#f0d05a'), (21, 3, '#d6e8f4'), (4, 16, '#f0b8a8'), (13, 17, '#f4f0e4'), (22, 15, '#cfe8c4'))], [d.point((x, y), '#d43a2e') for x, y in ((6, 4), (15, 5), (24, 4), (7, 17), (16, 18), (25, 16))]))
bild('b_wasser', lambda d, i: (d.rectangle((0, 0, 31, 31), '#7cc4dc'), [d.line((0, 4 + k * 8 + i % 2, 31, 6 + k * 8 - i % 2), '#a8dcec') for k in range(4)]), bilder=2, zeit=16)
for n, b in t.T.items(): Image.fromarray(b).save(f'{AS}/textures/block/{n}.png')

# ── Möbel ──
B = {}; LICHT = {}; WEICH = set(); TEXT = {}
def neu(n, *k, licht=0, weich=False): B[n] = list(k); licht and LICHT.__setitem__(n, licht); weich and WEICH.add(n)
beine = lambda m, h, d=2, i=1: [(m, i, 0, i, i + d, h, i + d), (m, 16 - i - d, 0, i, 16 - i, h, i + d), (m, i, 0, 16 - i - d, i + d, h, 16 - i), (m, 16 - i - d, 0, 16 - i - d, 16 - i, h, 16 - i)]
for f in ('rot', 'blau', 'petrol', 'senf', 'grau', 'leder'):
    s = 'stoff_' + f; sitz = lambda a, b: [(s, a, 3, 2, b, 8, 11.5), (s, a + .3, 8, 1.6, b - .3, 9.6, 11), (s, a, 3, 11, b, 16, 16), (s, a + .5, 9, 9.6, b - .5, 15, 11.4), ('dunkel', a, 1, 3, b, 3, 15)]
    neu('sofa_mitte_' + f, *sitz(0, 16)); neu('sofa_links_' + f, *sitz(3, 16), (s, 0, 2, 1, 3, 12, 16), ('dunkel', 1, 0, 2, 3, 2, 4), ('dunkel', 1, 0, 13, 3, 2, 15)); neu('sofa_rechts_' + f, *sitz(0, 13), (s, 13, 2, 1, 16, 12, 16), ('dunkel', 13, 0, 2, 15, 2, 4), ('dunkel', 13, 0, 13, 15, 2, 15))
    neu('sessel_' + f, *sitz(3, 13), (s, 0.5, 2, 1, 3, 11.5, 16), (s, 13, 2, 1, 15.5, 11.5, 16), *beine('dunkel', 2))
for f, m in (('holz', 'holz'), ('dunkel', 'dunkel'), ('hell', 'hell')):
    neu('stuhl_' + f, *beine(m, 8, 1.6, 2), (m, 2, 8, 2, 14, 9.4, 14), (m, 2, 9.4, 12.4, 3.6, 19, 14), (m, 12.4, 9.4, 12.4, 14, 19, 14), (m, 3.6, 15, 12.8, 12.4, 18.4, 13.6), (m, 3.6, 11, 12.8, 12.4, 12.6, 13.6))
    neu('tisch_' + f, (m, 0, 13.4, 0, 16, 15, 16), ('schwarz', 7, 1, 7, 9, 13.4, 9), ('schwarz', 3.5, 0, 3.5, 12.5, 1, 12.5)); neu('tischmitte_' + f, (m, 0, 13.4, 0, 16, 15, 16)); neu('couchtisch_' + f, (m, 0, 6, 0, 16, 7.4, 16), (m, 1, 2, 1, 15, 2.8, 15), *beine('schwarz', 6, 1.4, .8))
neu('buerostuhl', ('schwarz', 7, 2, 7, 9, 8, 9), ('schwarz', 2, 1, 7, 14, 2, 9), ('schwarz', 7, 1, 2, 9, 2, 14), *[('gummi', x, 0, z, x + 2, 1.4, z + 2) for x, z in ((2, 7), (12, 7), (7, 2), (7, 12))], ('stoff_dgrau', 2.5, 8, 2, 13.5, 10, 13), ('stoff_dgrau', 3, 11, 12, 13, 21, 13.8), ('schwarz', 7, 9, 13, 9, 13, 14.6), ('schwarz', 1.4, 12, 4, 2.6, 13, 11), ('schwarz', 13.4, 12, 4, 14.6, 13, 11), ('schwarz', 1.4, 9, 7, 2.6, 12, 8.4), ('schwarz', 13.4, 9, 7, 14.6, 12, 8.4))
neu('hocker', ('stahl', 7.2, 1, 7.2, 8.8, 11, 8.8), ('stahl', 4, 0, 4, 12, 1, 12), ('leder', 3.6, 11, 3.6, 12.4, 13, 12.4), ('stahl', 5, 4, 5, 11, 4.6, 11))
neu('bank_holz', *[('holz', 0, 7.4, z, 16, 8.8, z + 2.6) for z in (2, 5.4, 8.8)], ('holz', 0, 11, 12.6, 16, 13.4, 13.8), ('holz', 0, 14.4, 13.2, 16, 16.8, 14.4), ('schwarz', 1, 0, 2, 2.4, 7.4, 13), ('schwarz', 13.6, 0, 2, 15, 7.4, 13), ('schwarz', 1, 7.4, 12, 2.4, 16, 13.2), ('schwarz', 13.6, 7.4, 12, 15, 16, 13.2))
neu('wartebank', ('stahl', 0, 5.6, 7, 16, 6.6, 9), *[('stoff_blau', x, 7, 2.6, x + 7, 8.2, 12) for x in (.5, 8.5)], *[('stoff_blau', x, 9, 12, x + 7, 16.6, 13.2) for x in (.5, 8.5)], ('stahl', 3, 0, 7.2, 4.4, 6, 8.8), ('stahl', 11.6, 0, 7.2, 13, 6, 8.8))
# Arbeitsplatz
neu('schreibtisch', ('hell', 0, 13.6, 0, 16, 15, 16), ('schwarz', 14.4, 0, 1, 15.6, 13.6, 15), ('schwarz', 0, 7, 14.6, 16, 13.6, 15.4)); neu('schreibtisch_fach', ('hell', 0, 13.6, 0, 16, 15, 16), ('b_kommodeweiss*n', 1, 1, 1.4, 11, 13.6, 15), ('schwarz', 0, 7, 14.6, 16, 13.6, 15.4))
neu('monitor', ('schwarz', 5, 0, 8, 11, .8, 13), ('schwarz', 7.2, .8, 10.6, 8.8, 6, 11.6), ('schwarz', .5, 3, 9.6, 15.5, 13, 10.8), ('b_schirm*n!', 1, 3.6, 9.4, 15, 12.5, 9.6), ('b_tasten*u', 2, 0, 2, 12, .7, 6), ('schwarz', 13, 0, 3, 14.6, .8, 5.6), licht=5)
neu('laptop', ('stahl', 3, 0, 3, 13, .7, 10), ('b_tasten*u', 3.6, .7, 5.4, 12.4, .8, 9.6), ('stahl', 3, .6, 10, 13, 8, 10.7), ('b_schirm*n!', 3.5, 1, 9.8, 12.5, 7.6, 10), licht=3)
neu('papiere', ('b_papier*u', 2, 0, 3, 8, .4, 11), ('b_papier*u', 7, 0, 5, 13, .8, 13), ('blau', 11, .8, 6, 11.7, 1.3, 11)); neu('tasse', ('rot', 5, 0, 5, 8.4, 3.6, 8.4), ('dunkel', 5.6, 3.6, 5.6, 7.8, 3.7, 7.8), ('rot', 8.4, .8, 6.2, 9.4, 2.8, 7.2), ('b_papier*u', 9.6, 0, 7, 14, .4, 13)); neu('buchstapel', ('rot', 4, 0, 4, 12, 1.6, 10), ('petrol', 4.6, 1.6, 4.4, 11.6, 3, 10.4), ('senf', 4.2, 3, 3.8, 11, 4.4, 9.6)); neu('telefon', ('schwarz', 4, 0, 5, 12, 1.6, 12), ('schwarz', 3.4, 1.6, 9, 12.6, 3, 11.4), ('grau', 5.4, 1.6, 5.6, 10.6, 1.9, 8.4))
neu('tischlampe', ('schwarz', 5.6, 0, 5.6, 10.4, .8, 10.4), ('gold', 7.5, .8, 7.5, 8.5, 6, 8.5), ('b_schirmlampe', 4.4, 6, 4.4, 11.6, 11.4, 11.6), licht=11)
neu('aktenschrank', ('grau', 1, 0, 1.6, 15, 16, 16), ('b_aktenschrank*n!', 1, 0, 1, 15, 16, 1.6)); neu('drucker', ('weiss', 1.6, 0, 3, 14.4, 7, 14), ('schwarz', 2.6, 7, 4, 13.4, 8, 13), ('b_papier*u', 4, 3, 0, 12, 3.4, 3), ('dgrau', 3, 4, 2.8, 13, 5, 3))
neu('server_rack', ('schwarz', .4, 0, .8, 15.6, 16, 16), ('b_server*n!', 1, 0, .4, 15, 16, .8), licht=3); neu('kamerawand', ('schwarz', 0, 0, 13.6, 16, 16, 16), ('b_kameras*n!', .4, .4, 13.2, 15.6, 15.6, 13.6), licht=7); neu('lagekarte', ('schwarz', 0, 0, 14, 16, 16, 16), ('b_karte*n!', 0, 0, 13.6, 16, 16, 14), licht=8)
neu('pinnwand', ('b_brett*n!', 0, 1, 15, 16, 15, 16)); neu('lagetisch', ('schwarz', 0, 0, 0, 16, 11, 16), ('stahl', 0, 11, 0, 16, 12, 16), ('b_karte*u!', 0, 12, 0, 16, 12.4, 16), licht=9)
# Fernseher
tv = lambda a, b: [('schwarz', a, 4, 9, b, 16, 10.4), ('b_news*n!', a and a + .6, 4.7, 8.7, b if b == 16 else b - .6, 15.4, 9)]
neu('fernseher', ('schwarz', 0, 3, 8, 16, 14, 9.4), ('b_news*n!', .6, 3.6, 7.7, 15.4, 13.4, 8), ('schwarz', 3, 0, 7, 13, .8, 11), ('schwarz', 7, .8, 8.4, 9, 3, 9.4), licht=8); neu('tvbank', ('holz', 0, 1.4, 1, 16, 7.4, 15.6), ('b_kommode*n', .6, 2, .7, 15.4, 7, 1), ('schwarz', 1, 0, 2, 2.4, 1.4, 14), ('schwarz', 13.6, 0, 2, 15, 1.4, 14))
# Schlafen
for f in ('rot', 'blau', 'gruen', 'grau', 'rosa', 'senf'):
    s = 'stoff_' + f; neu('bett_kopf_' + f, ('holz', 0, 2, 0, 16, 5, 15), ('stoff_weiss', .4, 5, 0, 15.6, 8.4, 14.4), ('stoff_weiss', 1.6, 8.4, 7, 14.4, 11, 14), (s, .2, 5.4, 0, 15.8, 9, 5), ('holz', 0, 0, 14.4, 16, 17, 16)); neu('bett_fuss_' + f, ('holz', 0, 2, 1, 16, 5, 16), (s, .2, 5, 1.6, 15.8, 9, 16), (s, .1, 7, 3, 15.9, 9.8, 8), ('holz', 0, 0, 0, 16, 10, 1.6))
neu('matratze', ('stoff_beige', 1, 0, 0, 15, 3.4, 16), ('stoff_weiss', 2.4, 3.4, 10, 13.6, 5.2, 15), ('stoff_dgrau', .8, 3.4, 0, 15.2, 4, 8)); neu('nachttisch', ('holz', 1.4, 0, 3, 14.6, 10, 16), ('b_kommode*n', 2, .6, 2.6, 14, 9.6, 3), ('gold', 7.4, 10, 8, 8.6, 12, 9.2), ('b_schirmlampe', 4.8, 12, 5.4, 11.2, 17, 11.8), licht=10)
neu('kommode', ('holz', 0, 1, 2.6, 16, 14, 16), ('b_kommode*n!', .4, 1.6, 2.2, 15.6, 13.4, 2.6), ('dunkel', 0, 14, 2, 16, 15, 16), ('dunkel', 1, 0, 4, 2.6, 1, 15), ('dunkel', 13.4, 0, 4, 15, 1, 15))
for f, m in (('holz', 'holz'), ('weiss', 'weiss')): neu('schrank_unten_' + f, (m, 0, 0, 2.6, 16, 16, 16), (f'b_schrank{f}*n!', 0, 1, 2.2, 16, 16, 2.6)); neu('schrank_oben_' + f, (m, 0, 0, 2.6, 16, 14, 16), (f'b_schrank{f}*n!', 0, 0, 2.2, 16, 13.4, 2.6), (m, 0, 14, 1.8, 16, 15.4, 16))
neu('kleiderstange', ('stahl', .4, 0, 7.4, 1.4, 16, 8.6), ('stahl', 14.6, 0, 7.4, 15.6, 16, 8.6), ('stahl', 1.4, 14.8, 7.5, 14.6, 15.6, 8.5), *[(f'stoff_{f}', 2 + i * 2.5, 4 + i % 2, 4, 3.6 + i * 2.5, 14.4, 12) for i, f in enumerate(('rot', 'blau', 'weiss', 'senf', 'petrol'))])
neu('kaminsims', ('dunkel', 0, 12, 4, 16, 15, 16))
# Küche und Bad
ku = lambda f: [('b_' + f + '*n!', 0, 1.6, 2, 16, 13.6, 2.4), ('weiss' if f == 'kueche' else 'petrol', 0, 1.6, 2.4, 16, 13.6, 16), ('schwarz', 0, 0, 3.6, 16, 1.6, 16), ('stein' if f == 'kueche' else 'eiche', 0, 13.6, 1.2, 16, 15, 16)]
for f in ('kueche', 'kuechedunkel'): neu(f + '_schrank', *ku(f)); neu(f + '_haenge', ('b_' + f + '*n!', 0, 2, 7, 16, 16, 7.4), ('weiss' if f == 'kueche' else 'petrol', 0, 2, 7.4, 16, 16, 16), ('b_licht*d', 1, 1.7, 8, 15, 2, 9), licht=6)
neu('kueche_spuele', *ku('kueche')[:3], ('stein', 0, 13.6, 1.2, 16, 15, 3.4), ('stein', 0, 13.6, 13, 16, 15, 16), ('stein', 0, 13.6, 3.4, 2, 15, 13), ('stein', 14, 13.6, 3.4, 16, 15, 13), ('stahl', 2, 13.6, 3.4, 14, 13.9, 13), ('chrom', 7.4, 15, 13.4, 8.6, 20, 14.6), ('chrom', 7.4, 19, 8.6, 8.6, 20, 13.4), ('chrom', 7.4, 17.6, 8.6, 8.6, 19, 9.6))
neu('kueche_herd', ('stahl', 0, 0, 2.4, 16, 14, 16), ('b_ofen*n!', 0, 0, 2, 16, 14, 2.4), ('b_platten*u!', 0, 14, 2, 16, 14.8, 16), ('schwarz', 0, 13.4, 2.2, 16, 14, 16), ('chrom', 9, 14.8, 9, 14.4, 17.6, 14.4), licht=4); neu('dunstabzug', ('stahl', 1, 0, 4, 15, 2.6, 16), ('stahl', 5, 2.6, 9, 11, 16, 16), ('b_licht*d', 5, -.2, 7, 11, 0, 12), licht=7)
neu('kuehlschrank_unten', ('stahl', .4, .6, 2, 15.6, 16, 16), ('b_kuehl*n!', .4, .6, 1.4, 15.6, 16, 2)); neu('kuehlschrank_oben', ('stahl', .4, 0, 2, 15.6, 15, 16), ('b_kuehl*n!', .4, 0, 1.4, 15.6, 15, 2)); neu('mikrowelle', ('weiss', 1, 0, 5, 15, 8, 15), ('schwarz', 1.6, 1, 4.7, 10.6, 7, 5), ('grau', 11.4, 1, 4.7, 14.4, 7, 5)); neu('kaffeemaschine', ('schwarz', 3, 0, 5, 13, 1.6, 14), ('schwarz', 3, 1.6, 10.6, 13, 9, 14), ('rot', 3, 9, 5, 13, 13, 14), ('chrom', 6.4, 7.4, 6.4, 9.6, 9, 9.6), ('weiss', 6.6, 1.6, 6.4, 9.4, 4, 9.2))
neu('obstschale', ('hell', 3.4, 0, 3.4, 12.6, 2, 12.6), ('rot', 4.6, 2, 5, 7.8, 5, 8.2), ('gruen', 8, 2, 4.6, 11.2, 5, 7.8), ('gelb', 6.4, 2, 8.4, 11, 4.4, 11)); neu('theke', ('b_schrankholz*n', 0, 1, 3, 16, 14.6, 3.4), ('dunkel', 0, 0, 3.4, 16, 14.6, 14), ('eiche', 0, 14.6, 1, 16, 16, 16), ('gold', 0, 3, 1.4, 16, 3.8, 2.2)); neu('kasse', ('schwarz', 3, 0, 4, 13, 3.4, 13), ('b_schirm*n!', 4, 5, 6.8, 12, 11, 7), ('schwarz', 3.6, 4.4, 7, 12.4, 11.4, 8), ('schwarz', 7, 3.4, 7, 9, 4.4, 9), licht=3)
neu('toilette', ('keramik', 4.6, 0, 5, 11.4, 5, 13), ('keramik', 3.4, 5, 2, 12.6, 7.6, 13), ('weiss', 3.2, 7.6, 1.8, 12.8, 8.6, 12), ('keramik', 2.6, 7, 12.4, 13.4, 16, 16), ('chrom', 7, 16, 13.4, 9, 16.5, 15)); neu('waschbecken', ('keramik', 6, 0, 9, 10, 11, 14), ('keramik', 1.6, 11, 3, 14.4, 12.4, 16), ('keramik', 1.6, 12.4, 3, 14.4, 14.6, 4.4), ('keramik', 1.6, 12.4, 4.4, 3, 14.6, 16), ('keramik', 13, 12.4, 4.4, 14.4, 14.6, 16), ('keramik', 3, 12.4, 13.6, 13, 14.6, 16), ('chrom', 7.3, 14.6, 13.8, 8.7, 18, 15), ('chrom', 7.3, 17, 9.6, 8.7, 18, 13.8)); neu('spiegel', ('stahl', 1, 1, 15.4, 15, 15, 16), ('b_lichtkalt*n', 1, 15, 14.6, 15, 16.4, 16), ('b_wasser*n', 1.8, 1.8, 15.1, 14.2, 14.2, 15.4), licht=8)
wa = [('keramik', 0, 1, 0, 16, 3, 16), ('keramik', 0, 3, 0, 16, 10.6, 1.8), ('keramik', 0, 3, 14.2, 16, 10.6, 16), ('b_wasser*u', 0, 3, 1.8, 16, 8, 14.2)]; neu('wanne_links', *wa, ('keramik', 0, 3, 1.8, 1.8, 10.6, 14.2), ('chrom', .4, 10.6, 7, 1.4, 14, 9), ('chrom', 1.4, 13, 7, 4, 14, 9)); neu('wanne_rechts', *wa, ('keramik', 14.2, 3, 1.8, 16, 10.6, 14.2)); neu('dusche', ('stein', 0, 0, 0, 16, .8, 16), ('chrom', 7.4, .8, 14.8, 8.6, 31, 15.6), ('chrom', 7.4, 30, 8, 8.6, 31, 14.8), ('chrom', 5, 29, 5.6, 11, 30, 11.6)); neu('handtuch', ('chrom', 1, 12, 14.4, 15, 13, 15.4), ('stoff_weiss', 2, 3, 14, 7.6, 13.4, 15.8), ('stoff_petrol', 8.4, 4, 14, 14, 13.4, 15.8))
# Regale
for n, b, m in (('buecher', 'b_buecher', 'dunkel'), ('akten', 'b_akten', 'grau'), ('ware', 'b_ware', 'weiss'), ('lager', 'b_lager', 'dgrau')): neu('regal_' + n, (m, 0, 0, 5, 1, 16, 16), (m, 15, 0, 5, 16, 16, 16), (b + '*n!', 1, 0, 6, 15, 16, 7), (b + '*s!', 1, 0, 7, 15, 16, 15.6), (m, 0, 15, 5, 16, 16, 16), (m, 1, 7.4, 5.4, 15, 8.2, 7))
neu('vitrine', ('dunkel', 0, 0, 0, 16, 10, 16), ('eiche', .4, 10, .4, 15.6, 10.8, 15.6), ('gold', 5, 10.8, 5, 11, 12, 11), ('senf', 6.6, 12, 6.6, 9.4, 15, 9.4), ('b_licht*u', 1, 10.8, 13, 15, 11, 14), licht=6)
# Pflanzen und Licht
kreuz = lambda tx, y0, y1, r=8: [(tx + '+', 8 - r, y0, 8 - r, 8 + r, y1, 8 + r)]
neu('pflanze_gross', ('topf', 4, 0, 4, 12, 7, 12), ('erde', 4.8, 7, 4.8, 11.2, 7.3, 11.2), *kreuz('b_palme', 6.6, 24, 9)); neu('pflanze_busch', ('weiss', 3.4, 0, 3.4, 12.6, 6, 12.6), ('erde', 4.2, 6, 4.2, 11.8, 6.3, 11.8), *kreuz('b_laub', 5, 19, 8)); neu('pflanze_klein', ('topf', 5.4, 0, 5.4, 10.6, 4, 10.6), *kreuz('b_farn', 3.4, 12, 5), weich=True); neu('blumenkasten', ('dunkel', 0, 0, 3, 16, 7, 13), ('erde', .8, 7, 3.8, 15.2, 7.3, 12.2), *kreuz('b_laub', 6, 17, 7))
neu('stehlampe_unten', ('schwarz', 4.6, 0, 4.6, 11.4, 1, 11.4), ('gold', 7.4, 1, 7.4, 8.6, 16, 8.6)); neu('stehlampe_oben', ('gold', 7.4, 0, 7.4, 8.6, 6, 8.6), ('b_schirmlampe', 3, 6, 3, 13, 15, 13), licht=14); neu('deckenlampe', ('weiss', 1, 15, 1, 15, 16, 15), ('b_licht*d', 1.8, 14.4, 1.8, 14.2, 15, 14.2), licht=15, weich=True); neu('deckenlampe_kalt', ('stahl', 0, 15, 4, 16, 16, 12), ('b_lichtkalt*d', .4, 14.4, 5, 15.6, 15, 11), licht=15, weich=True); neu('haengelampe', ('schwarz', 7.7, 9, 7.7, 8.3, 16, 8.3), ('petrol', 4, 4, 4, 12, 9, 12), ('b_licht*d', 5, 3.8, 5, 11, 4, 11), licht=14, weich=True); neu('wandlampe', ('schwarz', 6, 4, 14.6, 10, 12, 16), ('b_schirmlampe', 5, 5, 11, 11, 12, 14.6), licht=12, weich=True)
# Automaten, Bank, Spinde
for n, b, m in (('getraenke', 'b_automat', 'rot'), ('snack', 'b_snacks', 'blau')): neu(n + '_unten', (m, 0, 0, 1, 16, 16, 16), (m, .6, 1, .6, 15.4, 16, 1), ('schwarz', 3, 3, .4, 11, 8, .6)); neu(n + '_oben', (m, 0, 0, 1, 16, 15, 16), (b + '*n!', .4, 0, .4, 15.6, 14.4, 1), licht=9)
neu('geldautomat_unten', ('blau', 0, 0, 1, 16, 16, 16), ('stahl', 1, 12, 0, 15, 14, 1)); neu('geldautomat_oben', ('blau', 0, 0, 3, 16, 15, 16), ('b_geld*n!', 1, 0, 2.4, 15, 14, 3), licht=7); neu('fahrkarten_unten', ('rot', 1, 0, 3, 15, 16, 15)); neu('fahrkarten_oben', ('rot', 1, 0, 3, 15, 13, 15), ('b_fahrkarten*n!', 1.6, 0, 2.6, 14.4, 12.4, 3), licht=6)
neu('spind_unten', ('blau', 0, 0, 2.6, 16, 16, 16), ('b_spind*n!', 0, .6, 2, 16, 16, 2.6)); neu('spind_oben', ('blau', 0, 0, 2.6, 16, 15.4, 16), ('b_spind*n!', 0, 0, 2, 16, 15, 2.6)); neu('tresor', ('dgrau', 0, 0, 2, 16, 16, 16), ('b_tresor*n!', 0, 0, 1.4, 16, 16, 2)); neu('schliessfach', ('gold', 0, 0, 2, 16, 16, 16), ('b_fach*n!', 0, 0, 1.6, 16, 16, 2)); neu('schaltkasten', ('stahl', 1, 1, 10, 15, 15, 16), ('b_schaltkasten*n!', 1.6, 1.6, 9.6, 14.4, 14.4, 10)); neu('geldbuendel', *[('gruen', 1 + x * 5, y * 2.4, 2 + z * 6, 5.4 + x * 5, y * 2.4 + 2.2, 7.4 + z * 6) for x in range(3) for z in range(2) for y in range(1 + (x + z) % 2)], *[('weiss', 2.8 + x * 5, 0, 1.9 + z * 6, 3.6 + x * 5, 2.3 + (x + z) % 2 * 2.4, 7.5 + z * 6) for x in range(3) for z in range(2)])
# Lager und Werkstatt
neu('kiste_holz', ('holz', .8, 0, .8, 15.2, 14, 15.2), *[('dunkel', a, 0, b, a + 1.8, 14.4, b + 1.8) for a in (.4, 13.8) for b in (.4, 13.8)], ('dunkel', .4, 12.6, .4, 15.6, 14.4, 15.6)); neu('kiste_metall', ('gruen', .6, 0, 2, 15.4, 11, 14), ('dgrau', .4, 8, 1.8, 15.6, 9.2, 14.2), ('gelb', 3, 7.4, 1.5, 5, 9.8, 2), ('gelb', 11, 7.4, 1.5, 13, 9.8, 2)); neu('karton', ('karton', 1, 0, 2, 14.6, 10, 14), ('beige', 6.6, 10, 2, 9, 10.2, 14), ('b_papier*n', 10, 5, 1.8, 13.4, 8, 2)); neu('kartonstapel', ('karton', 0, 0, 1, 15, 9, 15), ('beige', 6.6, 9, 1, 8.6, 9.2, 15), ('karton', 3, 9.2, 3, 13.6, 16, 13), ('beige', 7.4, 16, 3, 9.2, 16.2, 13))
neu('palette', *[('hell', 0, 3.6, z, 16, 5, z + 2.6) for z in (0, 3.4, 6.8, 10.2, 13.4)], *[('holz', x, 0, 0, x + 2.4, 3.6, 16) for x in (0, 6.8, 13.6)]); neu('palette_voll', *[('hell', 0, 3.6, z, 16, 5, z + 2.6) for z in (0, 3.4, 6.8, 10.2, 13.4)], *[('holz', x, 0, 0, x + 2.4, 3.6, 16) for x in (0, 6.8, 13.6)], ('karton', .6, 5, .6, 7.8, 13, 7.8), ('karton', 8.2, 5, .8, 15.4, 15, 8), ('weiss', .8, 5, 8.4, 15.2, 12, 15.4))
for f in ('blau', 'rot'): neu('fass_' + f, (f, 2, 0, 2, 14, 16, 14), (f, 1.4, 1, 3.4, 14.6, 15.4, 12.6), (f, 3.4, 1, 1.4, 12.6, 15.4, 14.6), ('dgrau', 1.2, 5, 3.2, 14.8, 6, 12.8), ('dgrau', 3.2, 5, 1.2, 12.8, 6, 14.8), ('dgrau', 1.2, 10.4, 3.2, 14.8, 11.4, 12.8), ('dgrau', 3.2, 10.4, 1.2, 12.8, 11.4, 14.8))
neu('reifenstapel', *[('gummi', a, y, b, 16 - a, y + 3.8, 16 - b) for y in (0, 4, 8) for a, b in ((1, 3), (3, 1))], ('stahl', 5, 12, 5, 11, 12.2, 11)); neu('werkbank', ('hell', 0, 12.6, 1, 16, 15, 16), ('rot', .6, 0, 3, 7, 12.6, 15), ('b_aktenschrank*n', 1, 1, 2.6, 6.6, 12, 3), ('dgrau', 13.6, 0, 3, 15, 12.6, 15), ('stahl', 9, 15, 4, 13, 18, 8), ('b_werkzeug*n!', 0, 15, 15.4, 16, 31, 16)); neu('oelfleck', ('gummi', 3, 0, 4, 13, .3, 12), weich=True)
neu('waschmaschine', ('weiss', .4, 0, 1.6, 15.6, 15.4, 16), ('b_wasch*n!', .4, 0, 1, 15.6, 15.4, 1.6)); neu('waeschekorb', ('hell', 2, 0, 2, 14, 9, 14), ('stoff_weiss', 3, 9, 3, 10, 11, 11), ('stoff_blau', 7, 9, 6, 13, 12, 13)); neu('waeschestapel', ('stoff_weiss', 2, 0, 3, 14, 2.4, 13), ('stoff_petrol', 2.4, 2.4, 3.4, 13.8, 4.8, 13), ('stoff_rosa', 2.2, 4.8, 3.2, 13.6, 7.2, 12.8))
# Klinik und Labor
neu('liege_kopf', ('stahl', 1, 4, 0, 15, 6, 15), ('stoff_weiss', 1.4, 6, 0, 14.6, 9, 14.6), ('stoff_weiss', 3, 9, 8, 13, 11, 14), ('stahl', 1, 0, 14.4, 15, 17, 15.6), ('gummi', 2, 0, 11, 3.4, 4, 13), ('gummi', 12.6, 0, 11, 14, 4, 13)); neu('liege_fuss', ('stahl', 1, 4, 1, 15, 6, 16), ('stoff_petrol', 1.2, 6, 1.6, 14.8, 9.6, 16), ('stahl', 1, 0, .4, 15, 12, 1.6), ('gummi', 2, 0, 3, 3.4, 4, 5), ('gummi', 12.6, 0, 3, 14, 4, 5))
neu('infusion_unten', ('stahl', 7.4, 1, 7.4, 8.6, 16, 8.6), ('gummi', 3, 0, 7, 13, 1, 9), ('gummi', 7, 0, 3, 9, 1, 13)); neu('infusion_oben', ('stahl', 7.4, 0, 7.4, 8.6, 13, 8.6), ('stahl', 4, 12, 7.5, 12, 13, 8.5), ('b_wasser', 3.4, 5, 6.6, 6.6, 12, 9.4)); neu('medizinschrank', ('weiss', 1, 1, 8, 15, 15, 16), ('b_medizin*n!', 1, 1, 7.6, 15, 15, 8)); neu('roentgenbild', ('schwarz', 0, 0, 14.6, 16, 16, 16), ('b_roentgen*n!', 1, 1, 14.2, 15, 15, 14.6), licht=9); neu('oplampe', ('stahl', 7.2, 8, 7.2, 8.8, 16, 8.8), ('weiss', 1.6, 5.4, 1.6, 14.4, 8, 14.4), ('b_lichtkalt*d', 2.6, 5, 2.6, 13.4, 5.4, 13.4), licht=15); neu('rollstuhl', ('gummi', 1, 0, 5, 2.4, 9.6, 15), ('gummi', 13.6, 0, 5, 15, 9.6, 15), ('stoff_blau', 2.6, 7, 3, 13.4, 8.4, 13), ('stoff_blau', 2.6, 8.4, 12, 13.4, 18, 13.2), ('stahl', 2.6, 11, 3, 3.6, 12, 12), ('stahl', 12.4, 11, 3, 13.4, 12, 12), ('stahl', 4, 1, 0, 12, 2, 3))
neu('labortisch', ('weiss', 0, 13, 0, 16, 15, 16), ('b_schrankweiss*n!', 0, 0, 1.6, 16, 13, 2), ('weiss', 0, 0, 2, 16, 13, 16)); neu('mikroskop', ('schwarz', 4, 0, 4, 12, 1.4, 13), ('weiss', 7, 1.4, 10, 9, 10, 12), ('weiss', 6.6, 6, 5, 9.4, 12, 9), ('schwarz', 7.2, 12, 6, 8.8, 14.4, 8), ('chrom', 7.4, 3.4, 6, 8.6, 6, 8), ('schwarz', 5, 2.8, 5, 11, 3.4, 10)); neu('glaeser', ('tuerkis', 2, 0, 3, 5, 6, 6), ('lila', 7, 0, 6, 10, 8, 9), ('gelb', 11.4, 0, 3.4, 14, 4.6, 6), ('stahl', 2, 0, 11, 14, 1, 14), *[('rosa' if i % 2 else 'tuerkis', 3 + i * 2.6, 1, 11.8, 4.4 + i * 2.6, 6, 13.2) for i in range(4)])
# Straße
neu('laterne_mast', ('dgrau', 6.6, 0, 6.6, 9.4, 16, 9.4)); neu('laterne_fuss', ('dgrau', 6.6, 0, 6.6, 9.4, 16, 9.4), ('schwarz', 4.6, 0, 4.6, 11.4, 4, 11.4), ('schwarz', 5.6, 4, 5.6, 10.4, 6, 10.4)); neu('laterne_kopf', ('dgrau', 6.6, 0, 6.6, 9.4, 9, 9.4), ('dgrau', 6.8, 7, -14, 9.2, 9, 8), ('schwarz', 5, 6, -14, 11, 8.6, -4), ('b_licht*d', 5.6, 5.6, -13.4, 10.4, 6, -4.6), licht=15)
neu('ampel', ('dgrau', 7, 0, 9, 9, 16, 11), ('b_ampelrot*n!', 4, 0, 5, 12, 16, 9), ('b_ampelgruen*w!', 3.8, 1, 5.6, 4, 15, 8.8), ('b_ampelgruen*e!', 12, 1, 5.6, 12.2, 15, 8.8), licht=5); neu('muelleimer', ('gruen', 3, 1, 3, 13, 13, 13), ('dgrau', 2.4, 13, 2.4, 13.6, 14.6, 13.6), ('schwarz', 5, 9, 2.8, 11, 12, 3), ('dgrau', 4, 0, 4, 12, 1, 12)); neu('container', ('b_container', 0, 2, 1, 16, 14, 15), ('schwarz', -.2, 14, .4, 16.2, 16, 15.6), ('gummi', 1, 0, 2, 4, 2, 5), ('gummi', 12, 0, 11, 15, 2, 14)); neu('hydrant', ('rot', 5, 0, 5, 11, 11, 11), ('rot', 4, 0, 4, 12, 1.6, 12), ('rot', 4.4, 11, 4.4, 11.6, 12.4, 11.6), ('stahl', 7, 12.4, 7, 9, 13.8, 9), ('stahl', 3, 6.6, 6.6, 13, 9.4, 9.4)); neu('briefkasten', ('gelb', 3, 5, 4, 13, 16, 13), ('schwarz', 4.4, 12, 3.8, 11.6, 13, 4), ('b_papier*n!', 5.4, 7, 3.8, 10.6, 10.6, 4), ('dgrau', 7, 0, 7.4, 9, 5, 9.4)); neu('poller', ('dgrau', 6, 0, 6, 10, 13, 10), ('weiss', 5.9, 9, 5.9, 10.1, 11, 10.1), ('dgrau', 5.6, 13, 5.6, 10.4, 14, 10.4)); neu('parkuhr', ('stahl', 7.3, 0, 7.3, 8.7, 13, 8.7), ('dgrau', 5, 13, 6, 11, 20, 10), ('b_schirm*n!', 6, 16, 5.8, 10, 19, 6)); neu('pylon', ('orange', 2.6, 0, 2.6, 13.4, 1, 13.4), ('orange', 5, 1, 5, 11, 5, 11), ('weiss', 5.6, 5, 5.6, 10.4, 8, 10.4), ('orange', 6.4, 8, 6.4, 9.6, 12.4, 9.6)); neu('absperrung', ('b_rotweiss*ns', 0, 9, 7, 16, 14, 8.6), ('b_rotweiss*ns', 0, 3, 7.2, 16, 6, 8.4), ('dgrau', 1.6, 0, 3, 3, 14, 4.4), ('dgrau', 13, 0, 3, 14.4, 14, 4.4), ('dgrau', 1.6, 0, 11, 3, 14, 12.4), ('dgrau', 13, 0, 11, 14.4, 14, 12.4)); neu('gully', ('b_gully*u!', 0, 0, 0, 16, .2, 16), weich=True); neu('schild_halt', ('stahl', 7.4, 0, 7.4, 8.6, 16, 8.6)); neu('zeitungen', ('rot', 1, 0, 4, 15, 14, 14), ('b_papier*n!', 2, 6, 3.7, 14, 13, 4), ('schwarz', 2, 1, 3.8, 14, 5, 4)); neu('strandkorb', ('hell', 0, 0, 2, 16, 8, 16)) if False else None
neu('klimageraet', ('weiss', 0, 2, 7, 16, 14, 16), ('dgrau', 1.4, 3, 6.7, 11, 13, 7), ('schwarz', 5, 6.6, 6.4, 7.4, 9.4, 6.7), ('dgrau', 12, 4, 6.7, 15, 12, 7)); neu('kabel', ('b_kabel*u!', 0, 0, 0, 16, .2, 16), weich=True)
for f in ('rot', 'blau', 'grau'): neu('teppich_' + f, ('b_teppich' + f, 0, 0, 0, 16, .8, 16), weich=True)
for k in range(4): neu(f'bild_{k}', ('dunkel', 0, 1, 15.2, 16, 15, 16), (f'b_kunst{k}*n!', 1, 2, 14.9, 15, 14, 15.2), weich=True)
neu('klavier', ('schwarz', 0, 0, 5, 16, 13, 16), ('schwarz', 0, 10, 0, 16, 12, 5), ('keramik', .4, 12, .6, 15.6, 12.6, 4.4), *[('schwarz', 1.4 + i * 2.2, 12.6, 2.2, 2.4 + i * 2.2, 13, 4.4) for i in range(6)], ('schwarz', 0, 13, 6, 16, 18, 16), ('b_papier*n', 5, 14, 5.4, 11, 18, 5.8)); neu('billard', ('dunkel', 0, 9, 0, 16, 14, 16), ('gruen', .6, 14, .6, 15.4, 14.4, 15.4), ('dunkel', 2, 0, 2, 5, 9, 5), ('rot', 5, 14.4, 6, 6.4, 15.8, 7.4), ('weiss', 9, 14.4, 9, 10.4, 15.8, 10.4)); neu('spielautomat_unten', ('lila', 1, 0, 2, 15, 16, 16), ('schwarz', 1, 12, 0, 15, 14, 2), ('rot', 4, 14, .6, 5.4, 16, 2)); neu('spielautomat_oben', ('lila', 1, 0, 4, 15, 15, 16), ('b_kunst3*n!', 2, 0, 3.4, 14, 9.6, 4), ('b_licht*n!', 1.4, 11, 2.4, 14.6, 15, 4), licht=9)
neu('heizung', *[('weiss', 1 + i * 2.4, 2, 13, 2.8 + i * 2.4, 12, 15.4) for i in range(6)], ('weiss', 1, 10.6, 13.6, 15, 11.4, 14.8)); neu('feuerloescher', ('rot', 6, 2, 10, 10, 11, 14), ('schwarz', 7, 11, 11, 9, 13, 13), ('schwarz', 5, 10, 11.4, 6, 12.6, 12.6)); neu('garderobe', ('eiche', 0, 12, 15, 16, 15, 16), *[('stahl', 2 + i * 4, 12, 13, 3 + i * 4, 13.4, 15) for i in range(4)], ('stoff_petrol', 1, 1, 12.4, 5, 12.4, 15), ('stoff_rot', 9, 2, 12.4, 13, 12.4, 15))

def json_(p, d): json.dump(d, open(f'{AS}/{p}', 'w'), separators=(',', ':'))
SEITEN = dict(n='north', s='south', e='east', w='west', u='up', d='down')
def modell(n, kaesten):
    tx = {}; el = []
    for m, *q in kaesten:
        kreuz_ = m.endswith('+'); voll = m.endswith('!'); m = m.rstrip('+!'); name, _, nur = m.partition('*'); tx[name] = f'clutch:block/{name}'
        if kreuz_:                                                             # zwei gekreuzte Flächen für Blätter
            x0, y0, z0, x1, y1, z1 = q; uv = [0, 0, 16, 16]
            for w in (45, -45): el.append({'from': [x0, y0, 8], 'to': [x1, y1, 8], 'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': w, 'rescale': False}, 'shade': False, 'faces': {f: {'uv': uv, 'texture': '#' + name} for f in ('north', 'south')}})
            continue
        # Bilder nur auf der genannten Seite, sonst rundherum; "!" zieht das Bild über die ganze Fläche
        fl = {SEITEN[k]: {'texture': '#' + name, **({'uv': [0, 0, 16, 16]} if voll else {})} for k in (nur or 'nsewud')}
        for f, d in fl.items():
            if 'uv' not in d:                                                 # Maße außerhalb des Blocks: Ausschnitt selbst angeben
                a, b = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}[f]; u, v = q[a] % 16 if q[a] < 16 else 0, (16 - q[b + 3]) % 16; d['uv'] = [round(u, 2), round(v, 2), round(min(16, u + q[a + 3] - q[a]), 2), round(min(16, v + q[b + 3] - q[b]), 2)]
        el.append({'from': q[:3], 'to': q[3:], 'faces': fl})
    json_(f'models/block/{n}.json', {'textures': {**tx, 'particle': 'clutch:block/' + kaesten[0][0].split('*')[0].rstrip('!+')}, 'elements': el})
    json_(f'blockstates/{n}.json', {'variants': {f'facing={f}': {'model': f'clutch:block/{n}', **({'y': y} if y else {})} for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
    grob = [[q[0], q[1], q[2], q[3], q[4], q[5]] for m, *q in kaesten if not m.endswith('+') and (q[3] - q[0]) * (q[4] - q[1]) * (q[5] - q[2]) > 60][:6] or [kaesten[0][1:]]
    return grob
if __name__ == '__main__':
    aus = [dict(name=n, licht=LICHT.get(n, 0), weich=n in WEICH, kasten=modell(n, k)) for n, k in B.items()]
    json.dump(aus, open(RES + '/karten/bloecke.json', 'w'), separators=(',', ':')); print(len(aus), 'Möbelblöcke')
