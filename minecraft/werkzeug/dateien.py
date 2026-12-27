#!/usr/bin/env python3
"""Erzeugt Waffenmodelle, Figurenhäute, Töne, Texte und Symbol der Mod. Braucht numpy, Pillow und ffmpeg."""
import json, os, subprocess, tempfile, wave
import numpy as np
from PIL import Image, ImageDraw
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/clutch')
def js(p, d): json.dump(d, open(os.path.join(A, p), 'w'), ensure_ascii=False, indent=1)

# ── Waffen: Quader entlang z, Lauf nach Norden; Farben liegen als Felder in einer Textur ──
FARB = dict(s=(38, 40, 44), g=(62, 66, 72), h=(92, 97, 104), k=(24, 25, 28), t=(56, 60, 66), o=(217, 98, 58), b=(46, 48, 53), l=(70, 190, 230), m=(196, 150, 62))
ORT = {k: (i % 4 * 4, i // 4 * 4) for i, k in enumerate(FARB)}
def waffenbild(farben):
    """Atlas 64 x 64: je Farbe ein Feld von 16 Bildpunkten mit heller Oberkante, dunkler Unterkante und Körnung; Holz bekommt Maserung, Schwarz ein Griffmuster"""
    b = Image.new('RGBA', (64, 64)); a = np.array(b).astype(int); r = np.random.default_rng(8)
    for k, c in farben.items():
        x, y = ORT[k][0] * 4, ORT[k][1] * 4; f = np.ones((16, 16)); f += r.normal(0, .035, (16, 16))
        if k == 'b': f += .13 * np.sin(np.arange(16) * 1.9 + r.random(16) * 1.2)[:, None] + r.normal(0, .03, (16, 1))
        elif k == 'k': f[::3, 1::3] *= 1.28; f[1::3, 2::3] *= .8
        elif k in 'sgh': f += .05 * np.sin(np.arange(16)[None] * .7 + r.random((16, 1)) * 3)
        f[0] *= 1.34; f[:, 0] *= 1.16; f[-1] *= .68; f[:, -1] *= .8
        if k == 'l': f = 1.25 - np.add.outer(np.arange(16), np.arange(16)) / 34; f[2:5, 3:6] = 1.6
        a[y:y + 16, x:x + 16, :3] = np.clip(np.array(c)[None, None] * f[..., None], 0, 255); a[y:y + 16, x:x + 16, 3] = 255
    return Image.fromarray(a.astype(np.uint8))
waffenbild(FARB).save(A + '/textures/item/waffen.png')
LACK = [dict(s=(150, 36, 34), g=(40, 42, 46), t=(196, 60, 44), b=(120, 30, 30), o=(250, 240, 225)), dict(s=(176, 150, 104), g=(128, 106, 70), t=(206, 184, 138), b=(96, 76, 50)),   # Rot, Wüste
        dict(s=(214, 224, 232), g=(120, 142, 160), t=(238, 244, 248), b=(150, 170, 186), k=(60, 72, 84)), dict(s=(28, 26, 44), g=(60, 40, 110), t=(180, 40, 220), b=(40, 220, 200), o=(60, 255, 210), h=(120, 80, 220)), dict(s=(214, 164, 50), g=(168, 118, 30), t=(240, 204, 96), b=(60, 44, 26), k=(48, 38, 26)), dict(t=(128, 112, 84), b=(110, 74, 44))]   # Arktis, Neon, Gold, Klassik
for n, l in enumerate(LACK, 1): waffenbild({**FARB, **l}).save(A + f'/textures/item/waffen_{n}.png')
# Teil:Farbe, von x y z, bis x y z (Mitte x = 8, Griff um z = 9). Teile: m = Magazin, v = Verschluss oder Schlitten, p = Vorderschaft zum Pumpen; ohne Angabe = fest
def schiene(z0, z1, y, x0=7.55, x1=8.45): return [('g', x0, y, z0 + i * .9, x1, y + .28, z0 + i * .9 + .5) for i in range(int((z1 - z0) / .9))]
W = {
 'raptor': [('s', 7, 7.2, 4, 9, 9.3, 12), ('g', 7.1, 6.4, 5, 8.9, 7.3, 11.6), ('t', 7.1, 7.2, -2.6, 8.9, 9.2, 4), ('k', 7.05, 7.9, -2, 8.95, 8.1, 3.6), ('k', 7.05, 8.5, -2, 8.95, 8.7, 3.6), ('g', 7.65, 8, -7, 8.35, 8.7, -2.6), ('g', 7.4, 8.6, -5.4, 8.6, 9.5, -4.8), ('k', 7.4, 7.75, -9.4, 8.6, 8.95, -7), ('h', 7.3, 7.95, -8.8, 8.7, 8.15, -8.4), ('h', 7.3, 7.95, -8, 8.7, 8.15, -7.6),
            ('m:k', 7.35, 4.6, 5.2, 8.65, 7.2, 7.4), ('m:k', 7.35, 3, 4.7, 8.65, 4.7, 6.9), ('m:h', 7.3, 2.8, 4.6, 8.7, 3.1, 7), ('t', 7.3, 5.4, 9.9, 8.7, 7, 11.7), ('t', 7.3, 3.8, 10.5, 8.7, 5.5, 12.2), ('k', 7.6, 5.5, 8, 8.4, 5.75, 9.9), ('h', 7.8, 5.8, 8.8, 8.2, 6.5, 9.1),
            ('g', 7.5, 8, 12, 8.5, 8.9, 14.5), ('t', 7.2, 6, 14.4, 8.8, 9.3, 17.4), ('k', 7.1, 5.7, 17.4, 8.9, 9.4, 18), ('t', 7.4, 5.2, 15.5, 8.6, 6.1, 17.4), *schiene(-2, 11.6, 9.3), ('k', 7.2, 9.6, 5.2, 8.8, 10, 8.6), ('k', 7, 10, 5.4, 9, 10.3, 8.4), ('k', 7, 10.3, 5.4, 7.25, 12, 8.4), ('k', 8.75, 10.3, 5.4, 9, 12, 8.4), ('k', 7, 12, 5.4, 9, 12.25, 8.4),
            ('v:h', 7.2, 8.9, 11.6, 8.8, 9.25, 12.6), ('v:k', 8.95, 8.1, 6.6, 9.1, 8.8, 9), ('o', 6.94, 8.3, 9.2, 7, 8.7, 10.8), ('k', 7.5, 5.6, -1.4, 8.5, 7.2, -.2)],
 'phantom': [('s', 7, 7, 4, 9, 9.2, 12), ('g', 7.15, 7.2, 0, 8.85, 9, 4), ('h', 7.1, 7.6, .4, 8.9, 7.8, 3.6), ('h', 7.1, 8.2, .4, 8.9, 8.4, 3.6), ('k', 7.1, 7.3, -7.4, 8.9, 9.1, 0), ('g', 7.05, 7.25, -7.6, 8.95, 9.15, -7), ('g', 7.05, 7.25, -.4, 8.95, 9.15, 0),
             ('m:k', 7.45, 4.6, 4.6, 8.55, 7.1, 6.2), ('m:k', 7.45, 2.6, 4, 8.55, 4.7, 5.6), ('m:h', 7.4, 2.4, 3.9, 8.6, 2.7, 5.7), ('s', 7.3, 5.4, 9.6, 8.7, 7, 11.3), ('s', 7.3, 3.8, 10, 8.7, 5.5, 11.8), ('k', 7.6, 5.4, 7.6, 8.4, 5.65, 9.6), ('h', 7.8, 5.7, 8.5, 8.2, 6.4, 8.8),
             ('g', 7.65, 8.2, 12, 7.95, 8.6, 16), ('g', 8.05, 8.2, 12, 8.35, 8.6, 16), ('s', 7.2, 5.8, 16, 8.8, 9.2, 16.9), *schiene(4.2, 11.6, 9.2), ('k', 7.1, 9.5, 6, 8.9, 9.8, 8), ('k', 7.1, 9.8, 6, 7.35, 11.2, 8), ('k', 8.65, 9.8, 6, 8.9, 11.2, 8), ('k', 7.1, 11.2, 6, 8.9, 11.45, 8), ('v:h', 6.5, 8.4, 2.4, 7.2, 8.8, 3), ('o', 6.94, 8, 8.6, 7, 8.4, 10.2)],
 'breacher': [('s', 7, 7, 4, 9, 9.3, 11), ('h', 8.95, 7.6, 5, 9.06, 8.5, 8), ('g', 7.5, 8.2, -9.4, 8.5, 9.2, 4), ('g', 7.6, 7, -7.4, 8.4, 7.9, 4), ('h', 7.4, 6.9, -7.7, 8.6, 9.3, -7.1), ('p:b', 7, 6.6, -4, 9, 8.1, 1), ('p:k', 6.95, 7, -3.4, 9.05, 7.2, .4), ('p:k', 6.95, 7.5, -3.4, 9.05, 7.7, .4),
              ('b', 7.3, 5, 10.8, 8.7, 8.4, 13), ('b', 7.2, 5, 13, 8.8, 8.5, 18), ('k', 7.1, 4.8, 18, 8.9, 8.6, 18.6), ('k', 7.6, 5.3, 8.6, 8.4, 5.55, 10.8), ('h', 7.8, 5.6, 9.4, 8.2, 6.9, 9.7), ('o', 7.8, 9.2, -9.2, 8.2, 9.7, -8.8), ('g', 6.6, 7.4, 4.6, 7, 8.6, 9.8), *[('m:o', 6.3, 7.5, 5 + i * 1.2, 6.7, 8.5, 5.8 + i * 1.2) for i in range(4)]],
 'reaper': [('s', 7, 7, 3, 9, 8.9, 12), ('g', 7.15, 8.9, 5, 8.85, 9.4, 11.8), ('b', 7.05, 7, -2, 8.95, 8.5, 3), ('b', 7.3, 8.6, -2, 8.7, 9.6, 2.6), ('g', 7.65, 7.9, -8, 8.35, 8.6, -2), ('g', 7.7, 8.8, -4.4, 8.3, 9.4, -2), ('k', 7.4, 7.7, -9.6, 8.6, 8.9, -8), ('k', 7.7, 8.6, -7.4, 8.3, 10.3, -6.8),
            ('m:g', 7.35, 5.2, 4.6, 8.65, 7.1, 6.9), ('m:g', 7.35, 3.8, 3.8, 8.65, 5.4, 6), ('m:g', 7.35, 2.4, 2.6, 8.65, 4, 5), ('m:h', 7.3, 2.2, 2.4, 8.7, 2.5, 4.8), ('b', 7.3, 5.2, 9.8, 8.7, 7, 11.4), ('b', 7.3, 3.7, 10.4, 8.7, 5.3, 12), ('k', 7.6, 5.4, 7.6, 8.4, 5.65, 9.8), ('h', 7.8, 5.7, 8.5, 8.2, 6.4, 8.8),
            ('b', 7.2, 6.6, 12, 8.8, 8.8, 14.5), ('b', 7.2, 5.6, 14.5, 8.8, 8.7, 18), ('k', 7.1, 5.4, 18, 8.9, 8.8, 18.5), ('k', 7.4, 9.4, 2.8, 8.6, 10.1, 4.6), ('v:h', 8.9, 8.1, 5.4, 10, 8.5, 6), ('v:k', 8.95, 7.9, 5.4, 9.07, 8.6, 8.6), ('o', 6.94, 7.8, 8.4, 7, 8.3, 10)],
 'longbow': [('t', 7, 6.8, 2, 9, 8.5, 13), ('s', 7.2, 8.4, 2.4, 8.8, 9.3, 11.4), ('g', 7.55, 8.2, -13, 8.45, 9.1, 3), ('k', 7.3, 7.9, -15.2, 8.7, 9.3, -13), ('h', 7.2, 8.1, -14.6, 8.8, 8.3, -14.2), ('t', 7.2, 6.6, -4, 8.8, 8, 2), ('t', 7.2, 5, 14.5, 8.8, 8.8, 19), ('t', 7.3, 6.6, 13, 8.7, 8.5, 14.6), ('k', 7.1, 4.9, 19, 8.9, 8.9, 19.5), ('b', 7.3, 8.8, 14.8, 8.7, 9.7, 18), ('t', 7.3, 4, 11, 8.7, 7, 12.8),
             ('m:k', 7.4, 4.8, 5, 8.6, 7, 7.6), ('m:h', 7.35, 4.6, 4.9, 8.65, 4.9, 7.7), ('k', 7.6, 5.5, 8.6, 8.4, 5.75, 11), ('h', 7.8, 5.8, 9.6, 8.2, 6.6, 9.9), ('k', 7.2, 10, 3, 8.8, 11.7, 9.6), ('k', 7, 9.8, 1, 9, 11.9, 3), ('k', 7.1, 9.9, 9.6, 8.9, 11.8, 11), ('l', 7.3, 10.1, .9, 8.7, 11.6, 1.05), ('l', 7.4, 10.2, 10.95, 8.6, 11.5, 11.1), ('g', 7.6, 9.2, 3.6, 8.4, 10, 4.4), ('g', 7.6, 9.2, 8.2, 8.4, 10, 9), ('h', 7.7, 11.6, 5.8, 8.3, 12.1, 6.6),
             ('v:h', 7.7, 8.7, 9, 8.3, 9.2, 12.4), ('v:h', 8.6, 8.2, 11.2, 10.2, 8.6, 11.7), ('v:k', 9.9, 7.8, 11, 10.7, 8.6, 11.9), ('g', 7.1, 5.2, -3.6, 7.4, 6.7, -3.2), ('g', 8.6, 5.2, -3.6, 8.9, 6.7, -3.2), ('o', 6.94, 7.3, 6, 7, 7.8, 9)],
 'titan': [('g', 6.9, 6.8, 1, 9.1, 9, 13), ('s', 7.1, 9, 1.6, 8.9, 9.7, 12), ('k', 7.4, 8, -14, 8.6, 9.2, 1), ('h', 7.3, 8.5, -12.6, 8.7, 8.7, 0), ('k', 7, 7.6, -17, 9, 9.6, -14), ('h', 6.9, 8.2, -16.4, 9.1, 8.5, -15.9), ('h', 6.9, 8.2, -15.3, 9.1, 8.5, -14.8), ('g', 7.1, 6.6, -5, 8.9, 8.1, 1), *schiene(-4.6, .6, 9.2),
           ('m:k', 7.25, 4.2, 4.2, 8.75, 6.9, 7.6), ('m:h', 7.2, 4, 4.1, 8.8, 4.3, 7.7), ('g', 7.3, 5.4, 10.2, 8.7, 7, 12), ('k', 7.3, 3.8, 10.6, 8.7, 5.5, 12.5), ('k', 7.6, 5.4, 8, 8.4, 5.65, 10.2), ('h', 7.8, 5.7, 9, 8.2, 6.5, 9.3), ('g', 7.3, 7.4, 13, 8.7, 8.6, 15), ('g', 7.1, 5, 15, 8.9, 9.3, 19.4), ('k', 7, 4.8, 19.4, 9, 9.5, 20.2), ('k', 7.3, 9.3, 15.4, 8.7, 10.1, 18.6),
           ('k', 7.1, 10.3, 2.6, 8.9, 12.1, 9.4), ('k', 6.8, 10, -.4, 9.2, 12.5, 2.6), ('k', 7, 10.2, 9.4, 9, 12.2, 11.4), ('l', 7.1, 10.3, -.5, 8.9, 12.2, -.35), ('l', 7.3, 10.5, 11.35, 8.7, 11.9, 11.5), ('s', 7.5, 9.7, 3.2, 8.5, 10.4, 4.2), ('s', 7.5, 9.7, 8, 8.5, 10.4, 9), ('h', 8.9, 10.9, 5.4, 9.4, 11.6, 6.2),
           ('v:h', 7.6, 8.8, 9.6, 8.4, 9.4, 13), ('v:h', 8.7, 8.4, 11.8, 10.5, 8.8, 12.3), ('v:k', 10.2, 8, 11.6, 11, 8.8, 12.5), ('g', 6.8, 4.6, -4.8, 7.2, 6.8, -4.3), ('g', 8.8, 4.6, -4.8, 9.2, 6.8, -4.3), ('o', 6.84, 7.4, 3, 6.9, 8, 9)],
 'whisper': [('s', 7.25, 6.7, 2.6, 8.75, 7.6, 9.8), ('v:s', 7.2, 7.6, 2.6, 8.8, 9.2, 10), ('v:k', 7.15, 7.8, 8, 8.85, 9, 9.6), ('k', 7.2, 7.5, -4.4, 8.8, 9.1, 2.6), ('h', 7.15, 7.7, -4.6, 8.85, 7.9, -4), ('h', 7.15, 7.7, 1.6, 8.85, 7.9, 2.4), ('k', 7.3, 4.8, 7.4, 8.7, 6.8, 9.6), ('k', 7.3, 3.1, 7.9, 8.7, 4.9, 10.1), ('m:h', 7.35, 2.8, 7.9, 8.65, 3.2, 10.2), ('m:g', 7.5, 3.2, 8.1, 8.5, 6.4, 9.6), ('v:o', 7.7, 9.2, 9, 8.3, 9.6, 9.5), ('v:o', 7.85, 9.2, 3, 8.15, 9.6, 3.4), ('g', 7.65, 5.4, 5.4, 8.35, 5.65, 7.6), ('h', 7.8, 5.7, 6.4, 8.2, 6.7, 6.7), ('g', 7.6, 6, 3, 8.4, 6.7, 5)],
 'striker': [('s', 7.3, 6.6, 2.4, 8.7, 7.5, 9.6), ('v:g', 7.2, 7.5, 1.8, 8.8, 9.1, 10), ('v:k', 7.15, 7.7, 8, 8.85, 8.9, 9.6), ('v:h', 8.7, 8, 5, 8.83, 8.9, 7), ('k', 7.6, 7.8, 1.6, 8.4, 8.5, 2), ('s', 7.3, 4.8, 7.4, 8.7, 6.8, 9.6), ('s', 7.3, 3.1, 7.9, 8.7, 4.9, 10.1), ('k', 7.25, 4, 8.4, 8.75, 5.8, 9.4), ('m:k', 7.35, 2.7, 7.8, 8.65, 3.2, 10.2), ('m:g', 7.5, 3.2, 8.1, 8.5, 6.4, 9.6), ('v:o', 7.7, 9.1, 9, 8.3, 9.5, 9.5), ('v:o', 7.85, 9.1, 2.4, 8.15, 9.5, 2.8), ('s', 7.65, 5.4, 5.4, 8.35, 5.65, 7.6), ('h', 7.8, 5.7, 6.4, 8.2, 6.7, 6.7)],
 'goliath': [('g', 7.1, 6.7, .6, 8.9, 7.9, 10), ('v:g', 7, 7.9, -1, 9, 10, 10.2), ('v:h', 7.2, 10, -.6, 8.8, 10.3, 9.6), ('v:k', 6.94, 8.2, 7.8, 9.06, 9.7, 9.8), ('v:k', 6.94, 8.4, -.4, 9.06, 9.2, 2), ('k', 7.5, 8.2, -1.3, 8.5, 9.2, -.9), ('b', 7.2, 4.8, 7.4, 8.8, 6.9, 10), ('b', 7.2, 2.7, 8, 8.8, 4.9, 10.6), ('o', 7.1, 4.4, 8.6, 8.9, 5.2, 9.4), ('m:h', 7.3, 2.3, 7.9, 8.7, 2.8, 10.7), ('m:g', 7.5, 2.8, 8.2, 8.5, 6.4, 10), ('v:o', 7.7, 10.2, 9, 8.3, 10.7, 9.5), ('v:o', 7.8, 10.2, -.6, 8.2, 10.7, -.1), ('g', 7.6, 5.2, 5, 8.4, 5.5, 7.6), ('h', 7.8, 5.6, 6.2, 8.2, 6.8, 6.5)]}
for _n, _y in (('raptor', 9.6), ('phantom', 9.5)): W[_n] = [('a:k', *q[1:]) if q[0] == 'k' and q[2] >= _y else q for q in W[_n]]       # a = mitgeliefertes Visier, weicht einem Aufsatz
GRANATE = {
 'blitz': [('h', 7, 5, 7, 9, 10, 9), ('k', 6.8, 5.2, 6.8, 9.2, 5.8, 9.2), ('k', 6.8, 9.2, 6.8, 9.2, 9.8, 9.2), ('l', 6.9, 7, 6.9, 9.1, 8, 9.1), ('g', 7.4, 10, 7.4, 8.6, 11, 8.6), ('s:h', 8.6, 7.6, 7.6, 9.3, 11.2, 8.4), ('r:o', 6.2, 10.2, 7.8, 7.4, 11.4, 8.2)],
 'rauch': [('g', 6.9, 4.8, 6.9, 9.1, 10, 9.1), ('t', 6.8, 7.8, 6.8, 9.2, 9, 9.2), ('k', 6.8, 4.8, 6.8, 9.2, 5.2, 9.2), ('g', 7.4, 10, 7.4, 8.6, 11, 8.6), ('s:h', 8.6, 7.6, 7.6, 9.4, 11.2, 8.4), ('r:o', 6.2, 10.2, 7.8, 7.4, 11.4, 8.2)],
 'splitter': [('t', 6.6, 5.4, 6.6, 9.4, 8.6, 9.4), ('k', 6.5, 6.6, 6.5, 9.5, 6.9, 9.5), ('t', 7, 4.8, 7, 9, 9.4, 9), ('g', 7.4, 9.4, 7.4, 8.6, 10.6, 8.6), ('s:h', 8.6, 7, 7.6, 9.8, 10.8, 8.4), ('r:o', 6.2, 9.8, 7.8, 7.4, 11, 8.2)]}
MESSER = [('klinge:h', 7.8, 8.6, .6, 8.2, 9.9, 7.4), ('klinge:h', 7.9, 8.3, 1.4, 8.1, 8.6, 6.8), ('griff:k', 7.65, 8.3, 7.4, 8.35, 9.05, 13.6), ('griff:k', 7.65, 9.2, 7.4, 8.35, 9.95, 13.6), ('zapfen:o', 7.6, 8.8, 7, 8.4, 9.4, 7.6)]
PISTOLE = ('whisper', 'striker', 'goliath')
js('waffen.json', {n: [dict(teil=k.split(':')[0] if ':' in k else '', feld=[v / 16 for v in ORT[k.split(':')[-1]]], von=[round(v, 3) for v in q[:3]], bis=[round(v, 3) for v in q[3:]]) for k, *q in t] for n, t in {**W, **GRANATE, 'messer': MESSER}.items()})   # für die bewegte Waffe in der Hand
for n, teile in {**W, **GRANATE, 'messer': MESSER}.items():
    el = []
    for k, *q in teile:
        u, v = ORT[k.split(':')[-1]]; uv = [u, v, u + 4, v + 4]
        el.append({'from': [round(max(e, -16), 3) for e in q[:3]], 'to': [round(e, 3) for e in q[3:]], 'faces': {f: {'uv': uv, 'texture': '#w'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}})
    wurf = n in GRANATE or n == 'messer'; lang = n not in PISTOLE and not wurf; g = 0.85 if lang else 0.8; gross = .52 if n == 'titan' else 0.62 if lang else 1
    js(f'models/item/{n}.json', {**({'parent': 'builtin/entity'} if not wurf else {}), 'gui_light': 'front', 'textures': {'w': 'clutch:item/waffen', 'particle': 'clutch:item/waffen'}, **({'elements': el} if wurf else {}), 'display': {
        'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3.5, -1], 'scale': [g] * 3}, 'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 3.5, -1], 'scale': [g] * 3},
        'gui': {'rotation': [0, 90, 0] if not wurf else [20, 30, 0], 'translation': [(-1 if lang else 1), (0 if lang else 1), 0] if not wurf else [0, 0, 0], 'scale': [gross if not wurf else 1.5] * 3}, 'ground': {'translation': [0, 3, 0], 'scale': [0.6] * 3}, 'fixed': {'rotation': [0, 90, 0], 'scale': [0.7] * 3}}})

r = np.random.default_rng(3); yy, xx = np.mgrid[0:64, 0:64] / 31.5 - 1; d = sum(np.kron(r.random((64 // k, 64 // k)), np.ones((k, k))) * k for k in (16, 8, 4, 2)) / 30
wolke = np.zeros((64, 64, 4), np.uint8); wolke[..., :3] = np.clip(205 + 45 * (d - .5) * 2 - 18 * yy, 0, 255)[..., None]; wolke[..., 3] = np.clip((1.05 - np.hypot(xx, yy) - .35 * d) * 330, 0, 235); Image.fromarray(wolke).save(A + '/textures/entity/rauch.png')

# ── Häute im Spielerformat 64x64 ──
def haut(name, farben, malen):
    r = np.random.default_rng(3); b = Image.new('RGBA', (64, 64)); d = ImageDraw.Draw(b)
    def kasten(u, v, w, h, t, c):
        for x0, y0, x1, y1, f in ((u + t, v, u + t + w, v + t, 1.08), (u + t + w, v, u + t + 2 * w, v + t, .7), (u, v + t, u + t, v + t + h, .88), (u + t, v + t, u + t + w, v + t + h, 1), (u + t + w, v + t, u + 2 * t + w, v + t + h, .88), (u + 2 * t + w, v + t, u + 2 * t + 2 * w, v + t + h, .94)):
            d.rectangle((x0, y0, x1 - 1, y1 - 1), fill=tuple(int(min(255, k * f)) for k in c))
    for teil, c in farben.items(): kasten(*{'kopf': (0, 0, 8, 8, 8), 'koerper': (16, 16, 8, 12, 4), 'armr': (40, 16, 4, 12, 4), 'arml': (32, 48, 4, 12, 4), 'beinr': (0, 16, 4, 12, 4), 'beinl': (16, 48, 4, 12, 4)}[teil], c)
    malen(d); os.makedirs(os.path.dirname(A + f'/textures/entity/{name}.png'), exist_ok=True); a = np.array(b).astype(int); a[..., :3] += r.integers(-6, 7, (64, 64, 1)); Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(A + f'/textures/entity/{name}.png')
SK = (205, 160, 128)
def taeter(d):
    d.rectangle((8, 11, 15, 12), fill=SK); d.point([(9, 12), (14, 12)], (245, 245, 245)); d.point([(10, 12), (13, 12)], (40, 30, 26))        # Sturmhaube mit Sehschlitz
    d.rectangle((20, 21, 27, 28), fill=(58, 62, 50)); d.rectangle((32, 21, 39, 28), fill=(58, 62, 50))                                     # Weste
    for x in (20, 23, 26): d.rectangle((x, 25, x + 1, 27), fill=(40, 43, 34))
    d.rectangle((16, 30, 39, 31), fill=(28, 24, 20)); d.rectangle((23, 30, 24, 31), fill=(150, 140, 110))
    for x, y in ((40, 28), (32, 60)): d.rectangle((x, y, x + 15, y + 3), fill=(30, 30, 32))                                                # Handschuhe
    for x, y in ((0, 29), (16, 61)): d.rectangle((x, y, x + 15, y + 2), fill=(26, 24, 22))                                                 # Stiefel
T_ = lambda k, h, n: haut(f'taeter/{n}', dict(kopf=(34, 35, 40), koerper=k, armr=k, arml=k, beinr=h, beinl=h), taeter)
T_((74, 48, 44), (62, 66, 78), 0); T_((52, 58, 48), (58, 52, 44), 1); T_((66, 66, 72), (40, 42, 50), 2)
def beide(d, f, x, y, x1, y1, c):
    """gleiche Fläche auf rechtem und linkem Arm (f = arm) oder Bein (f = bein), Koordinaten im 16 x 16 großen Feld"""
    for u, v in (((40, 16), (32, 48)) if f == 'arm' else ((0, 16), (16, 48))): d.rectangle((u + x, v + y, u + x1, v + y1), fill=c)
def gesicht(d, haut_, haar, lang=0, bart=None, augen=(70, 100, 150)):
    if haar:
        d.rectangle((8, 0, 15, 7), fill=haar); d.rectangle((0, 8, 31, 9), fill=haar); d.rectangle((0, 8, 6, 11 + lang), fill=haar); d.rectangle((17, 8, 23, 11 + lang), fill=haar); d.rectangle((24, 8, 31, 12 + lang), fill=haar); d.point([(8, 10), (15, 10), (9, 10)], haar)
    d.point([(9, 12), (14, 12)], (245, 245, 245)); d.point([(10, 12), (13, 12)], augen); d.rectangle((11, 14, 12, 14), fill=tuple(int(v * .75) for v in haut_)); d.rectangle((11, 13, 12, 13), fill=tuple(int(v * .93) for v in haut_))
    if bart: d.rectangle((9, 14, 14, 15), fill=bart); d.rectangle((11, 14, 12, 14), fill=(150, 90, 80))
def ueber(d, teil, c, *ausschnitt):
    """zweite Schicht: Hut = Kopf + 32, Jacke = Rumpf + 16 tiefer"""
    d.rectangle(ausschnitt, fill=c)
def person(n, sk, haar, hemd, hose, schuh=(40, 34, 30), lang=0, bart=None, aermel=12, extra=None, augen=(70, 100, 150)):
    def m(d):
        gesicht(d, sk, haar, lang, bart, augen); beide(d, 'arm', 0, 4 + aermel, 15, 15, sk) if aermel < 12 else None; beide(d, 'arm', 0, 14, 15, 15, sk); beide(d, 'bein', 0, 13, 15, 15, schuh)
        d.rectangle((16, 30, 39, 30), fill=tuple(int(v * .6) for v in hose)); extra and extra(d)
    haut(f'skin/{n}', dict(kopf=sk, koerper=hemd, armr=hemd, arml=hemd, beinr=hose, beinl=hose), m)
H1, H2, H3, H4 = (214, 170, 138), (164, 116, 84), (110, 74, 54), (236, 196, 166)
def weste(c, helm, visier, patch=(240, 240, 235)):
    def m(d):
        for y in (20, 36): d.rectangle((16, y, 39, y + 9), fill=c)
        for x in (20, 23, 26): d.rectangle((x, 41, x + 1, 44), fill=tuple(int(v * .7) for v in c)); d.point((x, 41), tuple(min(255, v + 40) for v in c))
        d.rectangle((33, 38, 38, 39), fill=patch); d.rectangle((21, 37, 23, 38), fill=patch); d.rectangle((40, 0, 47, 7), fill=helm); d.rectangle((32, 8, 63, 11), fill=helm); d.rectangle((40, 11, 47, 12), fill=visier); d.rectangle((40, 8, 47, 9), fill=tuple(min(255, v + 18) for v in helm))
        beide(d, 'arm', 0, 12, 15, 15, (28, 28, 30)); beide(d, 'bein', 0, 8, 15, 9, tuple(int(v * .75) for v in c)); d.rectangle((8, 13, 15, 15), fill=tuple(int(v * .8) for v in c)); d.rectangle((0, 13, 31, 15), fill=tuple(int(v * .8) for v in c)); d.rectangle((8, 13, 15, 13), fill=H1)
    return m
person(1, H1, (50, 36, 28), (40, 46, 58), (34, 38, 48), extra=weste((30, 33, 40), (36, 40, 48), (217, 98, 58)))
person(2, H2, (30, 24, 20), (176, 150, 108), (150, 126, 88), (92, 72, 50), extra=weste((132, 108, 72), (170, 146, 104), (70, 60, 44), (60, 80, 50)))
def nacht(d): d.rectangle((0, 8, 31, 15), fill=(20, 20, 26)); d.rectangle((8, 0, 15, 7), fill=(24, 24, 30)); d.rectangle((9, 11, 14, 12), fill=(40, 255, 150)); d.rectangle((40, 10, 47, 13), outline=(50, 52, 60)); d.rectangle((23, 20, 24, 30), fill=(60, 60, 72)); beide(d, 'arm', 0, 13, 15, 13, (40, 255, 150)); beide(d, 'arm', 0, 14, 15, 15, (26, 26, 32)); d.rectangle((20, 24, 27, 24), fill=(40, 255, 150))
person(3, H1, None, (24, 25, 32), (20, 21, 27), (14, 14, 18), extra=nacht)
def jacke(c, reiss, kragen=None):
    def m(d):
        for y in (20, 36): d.rectangle((16, y, 39, y + 9), fill=c); d.rectangle((22, y, 25, y + 11), fill=reiss)
        d.rectangle((20, 20, 27, 20), fill=kragen or c); beide(d, 'arm', 0, 4, 15, 13, c)
    return m
person(4, H1, (92, 58, 34), (120, 78, 46), (56, 66, 96), extra=jacke((104, 66, 38), (230, 228, 220)), bart=(92, 58, 34))
def kapuze(d): d.rectangle((40, 0, 47, 7), fill=(196, 60, 48)); d.rectangle((32, 8, 39, 15), fill=(196, 60, 48)); d.rectangle((48, 8, 63, 15), fill=(196, 60, 48)); d.rectangle((40, 8, 47, 8), fill=(196, 60, 48)); d.rectangle((40, 9, 40, 14), fill=(176, 50, 40)); d.rectangle((47, 9, 47, 14), fill=(176, 50, 40)); d.rectangle((21, 26, 26, 29), fill=(164, 46, 38)); d.line((22, 20, 22, 23), fill=(240, 240, 240)); d.line((25, 20, 25, 23), fill=(240, 240, 240))
person(5, H2, (34, 26, 22), (196, 60, 48), (52, 54, 60), (240, 240, 240), extra=kapuze)
def presse(d): jacke((58, 74, 104), (240, 238, 230), (240, 238, 230))(d); d.rectangle((20, 22, 21, 26), fill=(255, 201, 74)); d.rectangle((26, 24, 27, 26), fill=(255, 201, 74)); d.rectangle((40, 11, 47, 12), outline=(20, 20, 24)); d.point([(43, 12), (44, 11)], (20, 20, 24))
person(6, H4, (190, 120, 52), (240, 238, 230), (46, 52, 70), lang=3, extra=presse)
def latz(d): d.rectangle((20, 24, 27, 31), fill=(44, 74, 118)); d.rectangle((16, 27, 39, 31), fill=(44, 74, 118)); d.rectangle((20, 20, 21, 24), fill=(44, 74, 118)); d.rectangle((26, 20, 27, 24), fill=(44, 74, 118)); d.rectangle((22, 26, 25, 28), fill=(34, 58, 96)); d.rectangle((40, 0, 47, 7), fill=(217, 98, 58)); d.rectangle((32, 8, 63, 9), fill=(217, 98, 58)); d.rectangle((40, 9, 47, 10), fill=(180, 78, 44))
person(7, H3, (24, 20, 18), (224, 196, 88), (44, 74, 118), (110, 74, 44), aermel=5, extra=latz)
person(8, H4, (220, 220, 214), (226, 232, 238), (196, 206, 216), (120, 130, 142), extra=weste((206, 216, 226), (236, 240, 244), (70, 160, 220), (217, 98, 58)))
def neon(d):
    for y in (20, 24, 28): d.rectangle((16, y, 39, y), fill=(40, 230, 210))
    d.rectangle((23, 20, 24, 31), fill=(230, 50, 200)); beide(d, 'arm', 0, 6, 15, 6, (230, 50, 200)); beide(d, 'arm', 0, 10, 15, 10, (40, 230, 210)); beide(d, 'bein', 0, 6, 15, 6, (40, 230, 210)); beide(d, 'bein', 0, 12, 15, 12, (230, 50, 200)); d.rectangle((40, 11, 47, 12), fill=(40, 230, 210)); d.rectangle((41, 12, 43, 12), fill=(230, 50, 200)); d.rectangle((40, 0, 47, 3), fill=(230, 50, 200))
person(9, H1, (40, 30, 70), (26, 22, 44), (22, 20, 36), (230, 50, 200), extra=neon)
person(10, H4, (226, 186, 96), (96, 150, 120), (70, 74, 90), lang=4, aermel=4); person(11, H3, (20, 16, 14), (232, 190, 70), (60, 60, 66), extra=jacke((60, 110, 96), (232, 230, 220)))
person(12, H1, (150, 150, 148), (90, 96, 110), (60, 54, 48), bart=(170, 170, 168), extra=lambda d: d.rectangle((23, 20, 24, 28), fill=(140, 40, 44))); person(13, H2, (70, 36, 26), (150, 70, 110), (40, 44, 60), lang=4)
person(14, H4, (60, 40, 30), (236, 236, 232), (80, 100, 130), aermel=4, extra=lambda d: d.rectangle((20, 23, 27, 25), fill=(217, 98, 58))); person(15, H3, (24, 20, 20), (70, 90, 150), (40, 40, 44), lang=2, extra=jacke((44, 48, 60), (200, 80, 70)))
def chef(d): jacke((236, 232, 222), (150, 30, 40), (150, 30, 40))(d); gesicht(d, H1, (60, 60, 64), bart=(70, 70, 74)); d.rectangle((9, 11, 14, 12), fill=(20, 20, 24)); beide(d, 'arm', 0, 14, 15, 15, H1); d.point([(23, 22), (24, 22), (23, 23)], (255, 201, 74))
haut('taeter/3', dict(kopf=H1, koerper=(236, 232, 222), armr=(236, 232, 222), arml=(236, 232, 222), beinr=(236, 232, 222), beinl=(236, 232, 222)), chef)

# ── Töne ──
R = 44100; rg = np.random.default_rng(5)
def rausch(n, tief): f = np.fft.rfft(rg.normal(size=n)); q = np.fft.rfftfreq(n, 1 / R); x = np.fft.irfft(f / (1 + (q / tief) ** 2), n); return x / np.abs(x).max()
def ton(name, x):
    x = x / np.abs(x).max() * .9
    with tempfile.NamedTemporaryFile(suffix='.wav') as t:
        with wave.open(t.name, 'wb') as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(R); w.writeframes((x * 32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', t.name, '-c:a', 'libvorbis', '-q:a', '4', A + f'/sounds/{name}.ogg'], check=True)
def knall(dauer, hell, ab, bass, hall):
    n = int(R * dauer); t = np.arange(n) / R
    return rausch(n, hell) * np.exp(-t * ab) + .9 * np.sin(2 * np.pi * bass * t * np.exp(-t * 5)) * np.exp(-t * 16) + hall * rausch(n, 900) * np.exp(-t * 5)
ton('gewehr', np.tanh(2.5 * knall(.7, 6000, 32, 110, .22))); ton('schrot', np.tanh(3 * knall(1.0, 3200, 17, 75, .35))); ton('pistole', np.tanh(2 * knall(.5, 7000, 40, 150, .16)))
ton('leise', knall(.22, 2200, 60, 190, .03))
def klick(n, wann, f):
    t = np.arange(n) / R - wann; return np.where(t > 0, np.exp(-np.clip(t, 0, None) * 130) * (np.sin(2 * np.pi * f * t) + .8 * rausch(n, 5000)), 0)
ton('leer', klick(R // 8, .005, 2400)); n = int(R * 1.7); ton('laden', klick(n, .15, 1500) + .8 * klick(n, .22, 900) + 1.1 * klick(n, .95, 1200) + klick(n, 1.4, 2000) + .9 * klick(n, 1.5, 1300))
t = np.arange(int(R * 1.8)) / R; ton('alarm', np.sign(np.sin(2 * np.pi * np.cumsum(np.where((t * 2.5) % 1 < .5, 620, 830)) / R)) * .3 * np.clip((1.8 - t) * 4, 0, 1) + .5 * np.sin(2 * np.pi * np.cumsum(np.where((t * 2.5) % 1 < .5, 620, 830)) / R) * np.clip((1.8 - t) * 4, 0, 1))
def stossen(n, wann, f, ab=60): t = np.arange(n) / R - wann; return np.where(t > 0, np.exp(-np.clip(t, 0, None) * ab) * (np.sin(2 * np.pi * f * t) + .7 * rausch(n, 3500)), 0)
n = R // 3; ton('magraus', stossen(n, .01, 900) + .7 * stossen(n, .07, 520, 40)); ton('magrein', stossen(n, .01, 620, 45) + 1.2 * stossen(n, .09, 1100, 90)); ton('verschluss', stossen(n, .01, 1500, 80) + 1.2 * stossen(n, .15, 1000, 60) + .4 * stossen(n, .16, 3100, 90))
ton('stift', stossen(R // 4, .01, 3600, 90) + .8 * stossen(R // 4, .06, 2700, 60)); ton('aufprall', stossen(R // 4, .005, 1750, 45) + .5 * stossen(R // 4, .005, 2630, 30))
t = np.arange(int(R * 2.6)) / R; ton('blitz', np.tanh(3.5 * knall(2.6, 9000, 22, 130, .2)) + .22 * np.sin(2 * np.pi * 3150 * t) * np.clip(t * 8, 0, 1) * np.exp(-t * 1.5)); ton('splitter', np.tanh(4 * knall(2.2, 2600, 9, 52, .6)))
n = R // 4; t = np.arange(n) / R; ton('messer', rausch(n, 7000) * np.sin(np.pi * np.clip(t / .16, 0, 1)) ** 2 * .8 + .5 * stossen(n, .1, 2100, 70)); ton('klappe', stossen(R // 6, .004, 4200, 110) + .7 * stossen(R // 6, .035, 3300, 90))
t = np.arange(int(R * 3.5)) / R; ton('rauch', rausch(len(t), 9000) * np.clip(t * 12, 0, 1) * np.exp(-t * .9))
_n = R; _t = np.arange(_n) / R; ton('motor', sum(np.sin(2 * np.pi * f * _t + p) * a for f, a, p in ((55, 1, 0), (110, .7, 1), (165, .45, 2), (220, .3, .5), (83, .25, 1.5))) * (1 + .35 * np.sin(2 * np.pi * 27 * _t)) + .12 * np.tile(rausch(_n // 10, 900), 10)[:_n])
ton('blech', knall(.5, 3500, 14, 90, .15) + sum(np.sin(2 * np.pi * f * np.arange(int(R * .5)) / R) * np.exp(-np.arange(int(R * .5)) / R * 12) * .3 for f in (620, 910, 1430)))
_t = np.arange(int(R * .55)) / R; ton('hupe', (np.sign(np.sin(2 * np.pi * 392 * _t)) + np.sign(np.sin(2 * np.pi * 494 * _t))) * np.minimum(1, np.minimum(_t * 40, (.55 - _t) * 40)))
_t = np.arange(int(R * 1.6)) / R; ton('sirene', np.sin(2 * np.pi * np.where((_t % .8) < .4, 440, 585) * _t) * np.minimum(1, (1.6 - _t) * 20) + .3 * np.sign(np.sin(2 * np.pi * np.where((_t % .8) < .4, 440, 585) * _t)))
js('sounds.json', {n: {'subtitle': 'subtitles.clutch.' + n, 'sounds': ['clutch:' + n]} for n in ('gewehr', 'leise', 'schrot', 'pistole', 'leer', 'laden', 'alarm', 'magraus', 'magrein', 'verschluss', 'stift', 'aufprall', 'blitz', 'rauch', 'splitter', 'messer', 'klappe', 'motor', 'blech', 'hupe', 'sirene')})

# ── Texte ──
T = {
 'itemGroup.clutch': ('Clutch', 'Clutch'), 'entity.clutch.taeter': ('Täter', 'Suspect'), 'entity.clutch.geisel': ('Geisel', 'Hostage'),
 'item.clutch.raptor': ('Raptor MK4',) * 2, 'item.clutch.phantom': ('Phantom 9',) * 2, 'item.clutch.breacher': ('Breacher 12',) * 2, 'item.clutch.whisper': ('Whisper .45',) * 2, 'item.clutch.striker': ('Striker 17',) * 2,
 'item.clutch.raptor.info': ('Für jede Lage, aber laut.', 'For any situation, but loud.'), 'item.clutch.phantom.info': ('Schallgedämpft und ruhig.', 'Suppressed and steady.'), 'item.clutch.breacher.info': ('Stoppt jeden im Raum, schwach auf Distanz.', 'Stops anyone in a room, weak at range.'),
 'item.clutch.whisper.info': ('Schallgedämpft, 12 Schuss.', 'Suppressed, 12 rounds.'), 'item.clutch.striker.info': ('Schnell und 17 Schuss, dafür laut.', 'Fast, 17 rounds, but loud.'),
 'key.categories.clutch': ('Clutch', 'Clutch'), 'key.clutch.laden': ('Nachladen', 'Reload'), 'key.clutch.rufen': ('„Hände hoch!“ rufen', 'Shout "Hands up!"'), 'entity.clutch.fahrzeug': ('Fahrzeug', 'Vehicle'), 'entity.clutch.scheibe': ('Zielscheibe', 'Target'), 'subtitles.clutch.motor': ('Motor', 'Engine'), 'subtitles.clutch.blech': ('Zusammenstoß', 'Crash'), 'subtitles.clutch.hupe': ('Hupe', 'Horn'), 'subtitles.clutch.sirene': ('Sirene', 'Siren'), 'key.clutch.garage': ('Garage / Hupe', 'Garage / horn'), 'key.clutch.menue': ('Missionen', 'Missions'),
 'clutch.willkommen': ('Clutch ist geladen. Mit K öffnest du die Missionen.', 'Clutch is loaded. Press K to open the missions.'), 'clutch.neubau': ('Altstadt neu gebaut.', 'Old town rebuilt.'),
 'clutch.folge': ('Folge 1: Geiselnahme', 'Episode 1: Hostage Crisis'), 'clutch.ort': ('Altstadt bei Nacht', 'Old town at night'),
 'clutch.lage': ('Acht Täter halten in der Altstadt drei Geiseln fest. Niemand weiß, in welchen Häusern. Lösen sie Alarm aus, bleiben dir zweieinhalb Minuten.', 'Eight suspects are holding three hostages in the old town. Nobody knows in which houses. Once they raise the alarm, you have two and a half minutes.'),
 'clutch.auftrag1': ('Finde die Geiseln, befreie sie mit Rechtsklick und bring sie zum Einsatzwagen im Norden.', 'Find the hostages, free them with right-click and bring them to the van in the north.'),
 'clutch.auftrag2': ('G ruft „Hände hoch!“. Wer sich ergibt, wird mit Rechtsklick festgenommen, das gibt mehr Punkte.', 'G shouts "Hands up!". Arrest anyone who surrenders with right-click for more points.'),
 'clutch.auftrag3': ('Linksklick schießt, Rechtsklick zielt, R lädt nach. Schleichen macht dich schwerer zu sehen.', 'Left-click shoots, right-click aims, R reloads. Sneaking makes you harder to spot.'),
 'clutch.laeuft': ('Es läuft schon ein Einsatz.', 'A mission is already running.'), 'clutch.keinewelt': ('Die Altstadt fehlt in dieser Welt. Lade die Welt einmal neu.', 'The old town is missing in this world. Reload the world once.'),
 'clutch.gewonnen': ('Einsatz geschafft', 'Mission complete'), 'clutch.gewonnen.info': ('Alle Geiseln sind in Sicherheit.', 'All hostages are safe.'), 'clutch.verloren': ('Einsatz gescheitert', 'Mission failed'),
 'clutch.verloren.zeit': ('Die Täter haben eine Geisel verschleppt.', 'The suspects took a hostage away.'), 'clutch.verloren.spieler': ('Du wurdest ausgeschaltet.', 'You were taken out.'), 'clutch.verloren.geisel': ('Eine Geisel wurde getroffen.', 'A hostage was hit.'),
 'clutch.wertung': ('%s Punkte, Note %s. Festnahmen: %s, ausgeschaltet: %s, Zeit: %s', '%s points, grade %s. Arrests: %s, taken out: %s, time: %s'),
 'clutch.unbewaffnet': ('Der hatte sich ergeben: 300 Punkte Abzug.', 'He had surrendered: minus 300 points.'), 'clutch.festgenommen': ('Täter festgenommen.', 'Suspect arrested.'), 'clutch.befreit': ('Geisel befreit, sie folgt dir.', 'Hostage freed and following you.'), 'clutch.gerettet': ('Geisel in Sicherheit.', 'Hostage is safe.'),
 'clutch.ruf': ('Du: „Polizei! Hände hoch!“', 'You: "Police! Hands up!"'), 'clutch.ergibt': ('Ein Täter ergibt sich.', 'A suspect surrenders.'), 'clutch.alarm': ('Alarm! Die Täter wissen, dass du da bist.', 'Alarm! The suspects know you are here.'),
 'clutch.laedt': ('Lädt nach …', 'Reloading …'), 'clutch.anzeige.geiseln': ('Geiseln %s/%s sicher, %s folgen', 'Hostages %s/%s safe, %s following'), 'clutch.anzeige.taeter': ('Täter übrig: %s', 'Suspects left: %s'), 'clutch.anzeige.frist': ('Noch %s Sekunden', '%s seconds left'),
 'clutch.menue.eingang': ('Einstieg', 'Entry'), 'clutch.menue.waffe': ('Waffe', 'Weapon'), 'clutch.menue.start': ('Einsatz starten', 'Start mission'), 'clutch.menue.abbruch': ('Einsatz abbrechen', 'Abort mission'),
 'subtitles.clutch.gewehr': ('Gewehrschuss', 'Rifle shot'), 'subtitles.clutch.leise': ('Gedämpfter Schuss', 'Suppressed shot'), 'subtitles.clutch.schrot': ('Schrotschuss', 'Shotgun blast'), 'subtitles.clutch.pistole': ('Pistolenschuss', 'Pistol shot'), 'subtitles.clutch.leer': ('Magazin leer', 'Empty click'), 'subtitles.clutch.laden': ('Nachladen', 'Reloading'), 'subtitles.clutch.alarm': ('Alarm', 'Alarm')}
T.update({
 'item.clutch.titan': ('Titan .338',) * 2, 'item.clutch.goliath': ('Goliath .50',) * 2, 'item.clutch.titan.info': ('Schweres Scharfschützengewehr. Durchschlägt alles, weithin zu hören.', 'Heavy sniper rifle. Stops anything, heard for miles.'), 'item.clutch.goliath.info': ('Sieben Schuss mit der Wucht eines Gewehrs.', 'Seven rounds that hit like a rifle.'),
 'item.clutch.blitz': ('Blendgranate', 'Flashbang'), 'item.clutch.rauch': ('Rauchgranate', 'Smoke grenade'), 'item.clutch.splitter': ('Splittergranate', 'Frag grenade'), 'item.clutch.blitz.info': ('Blendet alle, die hinsehen.', 'Blinds everyone who looks.'), 'item.clutch.rauch.info': ('Nimmt Gegnern die Sicht.', 'Blocks enemy sight.'), 'item.clutch.splitter.info': ('Trifft alle im Umkreis, auch Geiseln.', 'Hits everyone nearby, hostages too.'),
 'item.clutch.messer': ('Butterfly',) * 2, 'key.clutch.messer': ('Messer', 'Knife'), 'clutch.taste.messer': ('Von hinten ausschalten', 'Take down from behind'), 'clutch.taste.messer.kurz': ('Messer', 'Knife'), 'clutch.messer.leise': ('Lautlos ausgeschaltet.', 'Silent takedown.'), 'subtitles.clutch.messer': ('Messerstich', 'Knife'), 'subtitles.clutch.klappe': ('Butterfly klappt', 'Butterfly flips'),
 'entity.clutch.wurf': ('Granate', 'Grenade'), 'clutch.taste.werfen': ('Werfen', 'Throw'), 'clutch.taste.granate': ('Granaten', 'Grenades'),
 'subtitles.clutch.magraus': ('Magazin fällt', 'Magazine drops'), 'subtitles.clutch.magrein': ('Magazin rastet ein', 'Magazine clicks in'), 'subtitles.clutch.verschluss': ('Waffe wird durchgeladen', 'Weapon is racked'), 'subtitles.clutch.stift': ('Sicherungsstift gezogen', 'Pin pulled'), 'subtitles.clutch.aufprall': ('Granate prallt auf', 'Grenade bounces'), 'subtitles.clutch.blitz': ('Blendgranate', 'Flashbang'), 'subtitles.clutch.rauch': ('Rauch zischt', 'Smoke hisses'), 'subtitles.clutch.splitter': ('Explosion', 'Explosion'),
 'entity.clutch.passant': ('Passant', 'Pedestrian'), 'entity.clutch.puppe': ('Skin', 'Skin'), 'entity.clutch.ding': ('Fund', 'Item'), 'item.clutch.reaper': ('Reaper 47',) * 2, 'item.clutch.longbow': ('Longbow SR-7',) * 2,
 'item.clutch.reaper.info': ('Viel Wucht, tritt aber kräftig nach oben.', 'Hits hard, but kicks upwards.'), 'item.clutch.longbow.info': ('Ein Treffer genügt. Für Dächer und lange Gassen.', 'One hit is enough. For rooftops and long alleys.'),
 'key.clutch.menue': ('Missionen', 'Missions'), 'key.clutch.karte': ('Stadtkarte', 'City map'),
 'clutch.willkommen': ('Clutch spielt in seiner eigenen Stadt: Geh ins Hauptmenü und drück auf „Spielen“.', 'Clutch takes place in its own city: go to the main menu and press "Play".'), 'clutch.keinewelt': ('Missionen gibt es nur in der Clutch-Stadt. Im Hauptmenü auf „Spielen“ drücken.', 'Missions are only available in the Clutch city. Press "Play" in the main menu.'),
 'clutch.titel.spielen': ('Spielen', 'Play'), 'clutch.titel.unter': ('Die ganze Stadt in Blöcken', 'The whole city in blocks'), 'clutch.titel.einstellungen': ('Einstellungen', 'Settings'), 'clutch.titel.minecraft': ('Minecraft-Menü', 'Minecraft menu'), 'clutch.titel.ende': ('Beenden', 'Quit'),
 'clutch.menue.missionen': ('Missionen', 'Missions'), 'clutch.menue.eingang': ('Einstieg', 'Entry'), 'clutch.menue.start': ('Einsatz starten', 'Start mission'), 'clutch.menue.zurueck': ('Zurück', 'Back'), 'clutch.menue.best': ('Bestwert: %s', 'Best: %s'), 'clutch.menue.offen': ('Noch nicht geschafft', 'Not completed yet'), 'clutch.menue.nacht': ('Nacht', 'Night'), 'clutch.menue.tag': ('Tag', 'Day'),
 'clutch.menue.taeter': ('%s Täter', '%s suspects'), 'clutch.menue.ausruesten': ('Ausrüstung', 'Loadout'), 'clutch.menue.skins': ('Skins', 'Skins'), 'clutch.menue.waffen': ('Waffen', 'Weapons'), 'clutch.menue.haupt': ('Hauptwaffe', 'Primary'), 'clutch.menue.zweit': ('Zweitwaffe', 'Sidearm'), 'clutch.menue.lack': ('Lackierung', 'Finish'), 'clutch.menue.getragen': ('Ausgewählt', 'Selected'),
 'clutch.menue.uhr': ('Tageszeit', 'Time of day'), 'clutch.uhr.0': ('Nachmittag', 'Afternoon'), 'clutch.uhr.1': ('Abendrot', 'Sunset'), 'clutch.uhr.2': ('Nacht', 'Night'), 'clutch.menue.licht': ('Lichteffekte', 'Lighting effects'), 'clutch.licht.0': ('Aus', 'Off'), 'clutch.licht.1': ('Mittel', 'Medium'), 'clutch.licht.2': ('Hoch', 'High'), 'clutch.menue.hilfe': ('Tastenhinweise', 'Key hints'), 'clutch.an': ('An', 'On'), 'clutch.aus': ('Aus', 'Off'),
 'clutch.menue.mcoptionen': ('Minecraft-Optionen', 'Minecraft options'), 'clutch.menue.heim': ('Zur Zentrale', 'To headquarters'), 'clutch.menue.karte': ('Stadtkarte', 'City map'), 'clutch.karte.hilfe': ('Klick setzt einen Wegpunkt, Rechtsklick löscht ihn', 'Click sets a waypoint, right-click removes it'), 'clutch.zentrale': ('Zentrale', 'Headquarters'), 'clutch.wegpunkt': ('Wegpunkt', 'Waypoint'), 'clutch.wagen': ('Einsatzwagen', 'Van'),
 'clutch.menue.weiter': ('Weiter', 'Continue'), 'clutch.menue.nochmal': ('Nochmal', 'Retry'), 'clutch.ende.punkte': ('Punkte', 'Points'), 'clutch.ende.note': ('Note', 'Grade'), 'clutch.ende.fest': ('Festnahmen', 'Arrests'), 'clutch.ende.aus': ('Ausgeschaltet', 'Taken out'), 'clutch.ende.zeit': ('Zeit', 'Time'), 'clutch.ende.leise': ('Ohne Alarm: +500', 'No alarm: +500'), 'clutch.ende.rekord': ('Neuer Bestwert!', 'New best!'),
 'clutch.auftrag.geiseln': ('Befreie alle Geiseln und bring sie zum Einsatzwagen', 'Free all hostages and bring them to the van'), 'clutch.auftrag.beweise': ('Sichere vier Beweise, dann zum Wagen', 'Secure four pieces of evidence'), 'clutch.auftrag.bombe': ('Finde die echte Bombe und entschärfe sie', 'Find the real bomb and defuse it'), 'clutch.auftrag.razzia': ('Nimm alle Täter fest oder schalte sie aus', 'Arrest all suspects or take them out'), 'clutch.auftrag.zugriff': ('Fass den Boss lebend', 'Take the boss alive'),
 'clutch.ziel.geiseln': ('Geiseln sicher: %s/%s', 'Hostages safe: %s/%s'), 'clutch.ziel.beweise': ('Beweise: %s/%s', 'Evidence: %s/%s'), 'clutch.ziel.bombe': ('Koffer geprüft: %s/%s', 'Cases checked: %s/%s'), 'clutch.ziel.razzia': ('Täter gestoppt: %s/%s', 'Suspects stopped: %s/%s'), 'clutch.ziel.zugriff': ('Boss gefasst: %s/%s', 'Boss arrested: %s/%s'), 'clutch.ziel.zurueck': ('Zurück zum Einsatzwagen', 'Return to the van'), 'clutch.ziel.folgen': ('%s folgen dir', '%s following you'), 'clutch.entschaerfen': ('Entschärfen … bleib dran', 'Defusing … stay close'),
 'clutch.gewonnen.info': ('Gute Arbeit.', 'Good work.'), 'clutch.verloren.weg': ('Du hast den Einsatzort verlassen.', 'You left the mission area.'), 'clutch.verloren.beweise': ('Die Täter haben die Beweise verbrannt.', 'The suspects burned the evidence.'), 'clutch.verloren.bombe': ('Die Bombe ist hochgegangen.', 'The bomb went off.'), 'clutch.verloren.boss': ('Der Boss ist geflohen.', 'The boss got away.'),
 'clutch.boss.fest': ('Der Boss ist festgenommen.', 'The boss is under arrest.'), 'clutch.boss.gibtauf': ('Der Boss gibt auf. Nimm ihn fest!', 'The boss gives up. Arrest him!'), 'clutch.beweis': ('Beweis gesichert.', 'Evidence secured.'), 'clutch.beweise.alle': ('Alle Beweise gesichert. Zurück zum Einsatzwagen!', 'All evidence secured. Back to the van!'), 'clutch.bombe.echt': ('Das ist sie! Bleib dran und entschärfe sie.', 'This is it! Stay close and defuse it.'), 'clutch.bombe.falsch': ('Leer. Weitersuchen.', 'Empty. Keep looking.'), 'clutch.bombe.weg': ('Du warst zu weit weg, das Entschärfen bricht ab.', 'You moved too far, defusing stopped.'), 'clutch.bombe.verrat': ('Er verrät dir einen falschen Koffer.', 'He rules out a fake case.'),
 'clutch.taste.laufen': ('Laufen', 'Move'), 'clutch.taste.rennen': ('Rennen', 'Sprint'), 'clutch.taste.springen': ('Springen', 'Jump'), 'clutch.taste.schleichen': ('Schleichen', 'Sneak'), 'clutch.taste.schiessen': ('Schießen', 'Shoot'), 'clutch.taste.zielen': ('Zielen', 'Aim'), 'clutch.taste.laden': ('Nachladen', 'Reload'), 'clutch.taste.rufen': ('Hände hoch!', 'Hands up!'), 'clutch.taste.waffe': ('Waffe', 'Weapon'), 'clutch.taste.karte': ('Karte', 'Map'), 'clutch.taste.missionen': ('Missionen', 'Missions'), 'clutch.taste.umkleide': ('Skin wählen', 'Choose skin'), 'clutch.taste.waffen': ('Waffen wählen', 'Choose weapons'),
 'clutch.taste.anziehen': ('Skin ansehen', 'View skin'), 'clutch.taste.befreien': ('Befreien', 'Free'), 'clutch.taste.festnehmen': ('Festnehmen', 'Arrest'), 'clutch.taste.sichern': ('Beweis sichern', 'Secure evidence'), 'clutch.taste.koffer': ('Koffer prüfen', 'Check case'), 'clutch.maus.links': ('Links', 'Left'), 'clutch.maus.rechts': ('Rechts', 'Right'),
 'clutch.haende': ('Freie Hände', 'Free hands')})
for i, n in enumerate((('Eigener Skin', 'Own skin'), ('Einsatzteam', 'Task force'), ('Wüste', 'Desert'), ('Nachtschicht', 'Night shift'), ('Zivil', 'Undercover'), ('Kapuze', 'Hoodie'), ('Presse', 'Press'), ('Mechanik', 'Mechanic'), ('Arktis', 'Arctic'), ('Neon', 'Neon'))): T[f'clutch.skin.{i}'] = n
for i, n in enumerate((('Standard', 'Standard'), ('Rot', 'Red'), ('Wüste', 'Desert'), ('Arktis', 'Arctic'), ('Neon', 'Neon'), ('Gold', 'Gold'), ('Klassik', 'Classic'))): T[f'clutch.lack.{i}'] = n
MI = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'missionen.json')))
for k, m in MI.items():
    if k == '_orte':
        for i, o in enumerate(m): T[f'clutch.ort.{i}'] = o
        continue
    T[f'clutch.m.{k}'] = m['n']; T[f'clutch.m.{k}.folge'] = m['folge']; T[f'clutch.m.{k}.ort'] = m['ort']; T[f'clutch.m.{k}.lage'] = m['lage']
    for i in range(3):
        if f'e{i}' in m: a, b, c, d = m[f'e{i}']; T[f'clutch.m.{k}.e{i}'] = (a, b); T[f'clutch.m.{k}.e{i}.info'] = (c, d)
_g = np.full((16, 16, 4), 255, np.uint8); _g[..., :3] = (238 + np.linspace(17, 0, 16)[:, None] * np.ones(16))[..., None]; _g[0, :, :3] = _g[-1, :, :3] = _g[:, 0, :3] = _g[:, -1, :3] = 222; Image.fromarray(_g).save(os.path.join(A, 'textures/entity/lack.png'))   # Autolack, wird eingefärbt
_s = Image.new('RGBA', (32, 64)); _d = ImageDraw.Draw(_s); _d.rectangle((14, 52, 17, 63), fill=(92, 66, 42)); _d.rounded_rectangle((3, 18, 28, 56), 5, fill=(238, 232, 214), outline=(40, 40, 44)); _d.ellipse((9, 2, 22, 18), fill=(238, 232, 214), outline=(40, 40, 44))
for _r, _f in ((9, (200, 60, 44)), (6, (238, 232, 214)), (3, (200, 60, 44))): _d.ellipse((15.5 - _r, 34 - _r, 15.5 + _r, 34 + _r), fill=_f)
_d.ellipse((13, 8, 18, 13), fill=(200, 60, 44)); _s.save(os.path.join(A, 'textures/entity/scheibe.png'))
T.update({                                                                    # Aufsätze
 'key.clutch.lampe': ('Lampe oder Laser', 'Light or laser'), 'clutch.taste.lampe': ('Lampe', 'Light'), 'clutch.taste.laser': ('Laser', 'Laser'), 'clutch.teil.lack': ('Lackierung', 'Finish'), 'clutch.teil.teile': ('Aufsätze', 'Attachments'), 'clutch.teil.arm': ('Dafür reicht dein Geld nicht.', 'You cannot afford this.'),
 'clutch.teil.0': ('Visier', 'Sight'), 'clutch.teil.1': ('Vorn', 'Front'), 'clutch.teil.2': ('Mündung', 'Muzzle'), 'clutch.teil.0.0': ('Normal', 'Stock'), 'clutch.teil.1.0': ('Ohne', 'None'), 'clutch.teil.2.0': ('Ohne', 'None'), 'clutch.teil.preis': ('%s Kostet %s €.', '%s Costs €%s.'), 'clutch.teil.nein': ('Passt nicht', 'Does not fit'),
 **{f'clutch.teil.{k}': v for k, v in {'0.1': ('Punkt', 'Dot'), '0.2': ('Holo', 'Holo'), '0.3': ('4x', '4x'), '1.1': ('Lampe', 'Light'), '1.2': ('Laser', 'Laser'), '2.1': ('Dämpfer', 'Silencer'), '2.2': ('Bremse', 'Brake')}.items()},
 **{f'clutch.teil.{k}.info': v for k, v in {'0.1': ('Leuchtpunkt, frei zur Seite.', 'Red dot with a clear view.'), '0.2': ('Großes Fenster für nahe Räume.', 'Wide window for close rooms.'), '0.3': ('Vierfach vergrößert.', 'Four times zoom.'), '1.1': ('Leuchtet dunkle Räume aus.', 'Lights up dark rooms.'), '1.2': ('Genauer aus der Hüfte.', 'More accurate from the hip.'), '2.1': ('Viel leiser, etwas schwächer.', 'Much quieter, slightly weaker.'), '2.2': ('Weniger Rückstoß.', 'Less recoil.')}.items()},
})
T.update({                                                                    # Testmodus
 'key.clutch.test': ('Testmenü', 'Test menu'), 'clutch.titel.test': ('Testmodus', 'Test mode'), 'clutch.test': ('Testmenü', 'Test menu'), 'clutch.test.marke': ('TEST: %s öffnet das Testmenü', 'TEST: %s opens the test menu'),
 'clutch.test.info': ('Eigener Spielstand. Dein normales Spiel bleibt, wie es ist.', 'Separate save. Your normal game stays as it is.'),
 'clutch.test.reiter.ich': ('Spieler', 'Player'), 'clutch.test.reiter.einsatz': ('Missionen', 'Missions'), 'clutch.test.reiter.orte': ('Orte', 'Places'), 'clutch.test.reiter.welt': ('Welt und Gegner', 'World and enemies'),
 'clutch.test.unverwundbar': ('Unverwundbar', 'Invincible'), 'clutch.test.munition': ('Endlos Munition', 'Endless ammo'), 'clutch.test.fliegen': ('Fliegen', 'Fly'), 'clutch.test.schnell': ('Doppelt schnell', 'Double speed'), 'clutch.test.stark': ('Ein Treffer reicht', 'One hit kills'), 'clutch.test.unsichtbar': ('Gegner blind', 'Enemies blind'), 'clutch.test.starr': ('Gegner einfrieren', 'Freeze enemies'), 'clutch.test.ohnezeit': ('Keine Zeitgrenze', 'No time limit'), 'clutch.test.ohneleute': ('Keine Leute', 'No people'), 'clutch.test.ohneautos': ('Kein Verkehr', 'No traffic'),
 'clutch.test.geld': ('+ %s €', '+ €%s'), 'clutch.test.arm': ('Geld auf 0', 'Money to 0'), 'clutch.test.waffen': ('Waffen', 'Weapons'), 'clutch.test.skins': ('Skins', 'Skins'), 'clutch.test.heilen': ('Heilen und laden', 'Heal and refill'), 'clutch.test.autos': ('Alle Autos', 'All vehicles'), 'clutch.test.neu': ('Alles auf Anfang', 'Reset progress'),
 'clutch.test.weiter': ('Schritt skippen', 'Skip step'), 'clutch.test.geschafft': ('Mission skippen', 'Skip mission'), 'clutch.test.abbruch': ('Abbrechen', 'Cancel'), 'clutch.test.wegpunkt': ('Zum Wegpunkt', 'To waypoint'), 'clutch.test.karte': ('Karte', 'Map'),
 'clutch.test.gegner': ('%s Gegner setzen', 'Place %s enemies'), 'clutch.test.raeumen': ('Alle ausschalten', 'Clear enemies'), 'clutch.test.keine': ('Gerade läuft keine Mission.', 'No mission is running.'), 'clutch.test.platz': ('Hier ist kein Platz für Gegner.', 'No room for enemies here.'), 'clutch.test.uebung': ('Übungsgegner', 'Practice enemies'),
})
import auftraege; T.update(auftraege.TEXTE)                                    # Gespräche und Nebenaufträge
for k in ('clutch.folge', 'clutch.ort', 'clutch.lage', 'clutch.auftrag1', 'clutch.auftrag2', 'clutch.auftrag3', 'clutch.neubau', 'clutch.wertung', 'clutch.anzeige.geiseln', 'clutch.menue.waffe'): T.pop(k, None)
js('lang/de_de.json', {k: v[0] for k, v in T.items()}); js('lang/en_us.json', {k: v[1] for k, v in T.items()})
i = Image.open(os.path.join(A, '../../../../../../public/icon-512.png')).convert('RGBA').resize((128, 128)); i.save(A + '/icon.png')
