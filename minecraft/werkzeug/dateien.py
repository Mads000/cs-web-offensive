#!/usr/bin/env python3
"""Erzeugt Waffenmodelle, Figurenhäute, Töne, Texte und Symbol der Mod. Braucht numpy, Pillow und ffmpeg."""
import json, os, subprocess, tempfile, wave
import numpy as np
from PIL import Image, ImageDraw
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/clutch')
def js(p, d): json.dump(d, open(os.path.join(A, p), 'w'), ensure_ascii=False, indent=1)

# ── Waffen: Quader entlang z, Lauf nach Norden; Farben liegen als Felder in einer Textur ──
FARB = dict(s=(38, 40, 44), g=(62, 66, 72), h=(92, 97, 104), k=(24, 25, 28), t=(128, 112, 84), o=(217, 98, 58), b=(110, 74, 44), l=(70, 190, 230))
bild = Image.new('RGBA', (16, 16)); z = ImageDraw.Draw(bild); ORT = {}
for i, (k, c) in enumerate(FARB.items()):
    x, y = i % 4 * 4, i // 4 * 4; ORT[k] = (x, y); z.rectangle((x, y, x + 3, y + 3), fill=c); z.point((x + 1, y + 1), tuple(min(255, v + 12) for v in c)); z.point((x + 2, y + 2), tuple(max(0, v - 8) for v in c))
bild.save(A + '/textures/item/waffen.png')
LACK = [dict(s=(150, 36, 34), g=(40, 42, 46), t=(196, 60, 44), b=(120, 30, 30), o=(250, 240, 225)), dict(s=(176, 150, 104), g=(128, 106, 70), t=(206, 184, 138), b=(96, 76, 50)),   # Rot, Wüste
        dict(s=(214, 224, 232), g=(120, 142, 160), t=(238, 244, 248), b=(150, 170, 186), k=(60, 72, 84)), dict(s=(28, 26, 44), g=(60, 40, 110), t=(180, 40, 220), b=(40, 220, 200), o=(60, 255, 210), h=(120, 80, 220)), dict(s=(214, 164, 50), g=(168, 118, 30), t=(240, 204, 96), b=(60, 44, 26), k=(48, 38, 26))]   # Arktis, Neon, Gold
for n, l in enumerate(LACK, 1):
    b2 = bild.copy(); d2 = ImageDraw.Draw(b2)
    for i, k in enumerate(FARB):
        if k in l: x, y = i % 4 * 4, i // 4 * 4; c = l[k]; d2.rectangle((x, y, x + 3, y + 3), fill=c); d2.line((x, y + 3, x + 3, y), fill=tuple(min(255, v + 22) for v in c)); d2.point((x + 2, y + 2), tuple(max(0, v - 14) for v in c))
    b2.save(A + f'/textures/item/waffen_{n}.png')
W = {  # Farbe, von x y z, bis x y z (Mitte x = 8, Griff um z = 9)
 'raptor': [('s', 7, 7, 4, 9, 9.5, 12), ('t', 7.1, 7.2, -2, 8.9, 9.3, 4), ('g', 7.6, 8, -7, 8.4, 8.8, -2), ('k', 7.4, 7.8, -9, 8.6, 9, -7), ('k', 7.3, 3.5, 5, 8.7, 7, 7.5), ('t', 7.3, 4.2, 10, 8.7, 7, 11.8), ('g', 7.5, 8, 12, 8.5, 9, 15), ('t', 7.2, 5.6, 15, 8.8, 9.4, 18), ('g', 7.5, 9.5, 3, 8.5, 10, 11), ('k', 7.2, 10, 5.5, 8.8, 11.8, 8.5), ('l', 7.5, 10.3, 5.4, 8.5, 11.4, 5.5), ('o', 6.95, 8.2, 8, 7, 8.8, 10)],
 'phantom': [('s', 7, 7, 4, 9, 9.3, 12), ('g', 7.2, 7.2, 0, 8.8, 9, 4), ('k', 7.1, 7.3, -7, 8.9, 9.1, 0), ('k', 7.4, 3, 4.5, 8.6, 7, 6.3), ('s', 7.3, 4, 9.6, 8.7, 7, 11.4), ('g', 7.6, 8, 12, 8.4, 8.8, 16), ('s', 7.2, 6, 16, 8.8, 9.2, 17), ('k', 7.4, 9.3, 6, 8.6, 10.6, 8), ('l', 7.6, 9.6, 5.9, 8.4, 10.4, 6), ('o', 6.95, 8, 8, 7, 8.5, 10)],
 'breacher': [('s', 7, 7, 4, 9, 9.4, 11), ('g', 7.5, 8.2, -9, 8.5, 9.2, 4), ('g', 7.6, 7, -7, 8.4, 7.9, 4), ('b', 7, 6.6, -4, 9, 8.2, 1), ('b', 7.3, 5, 10.5, 8.7, 8.4, 13), ('b', 7.2, 5, 13, 8.8, 8.6, 18), ('k', 7.6, 9.2, -8.6, 8.4, 9.7, -8), ('o', 8.95, 7.6, 5, 9.1, 8.3, 9)],
 'reaper': [('s', 7, 7, 3, 9, 9.4, 12), ('b', 7.1, 7, -2, 8.9, 8.6, 3), ('b', 7.3, 8.6, -2, 8.7, 9.6, 3), ('g', 7.6, 7.9, -8, 8.4, 8.7, -2), ('k', 7.4, 7.7, -9.5, 8.6, 8.9, -8), ('k', 7.7, 8.7, -7.5, 8.3, 10.2, -7), ('g', 7.3, 4.6, 4.2, 8.7, 7, 6.6), ('g', 7.3, 2.8, 2.8, 8.7, 5, 5.2), ('b', 7.3, 4, 10, 8.7, 7, 11.8), ('b', 7.2, 5.8, 12, 8.8, 8.8, 18), ('k', 7.4, 9.4, 4, 8.6, 10.2, 6), ('o', 6.95, 8, 8, 7, 8.6, 10)],
 'longbow': [('t', 7, 6.8, 2, 9, 8.8, 13), ('g', 7.5, 8, -13, 8.5, 9, 3), ('k', 7.3, 7.8, -15, 8.7, 9.2, -13), ('t', 7.2, 6.6, -4, 8.8, 8, 2), ('t', 7.2, 5, 13, 8.8, 8.8, 19), ('t', 7.3, 4, 10.4, 8.7, 7, 12.2), ('k', 7.4, 5, 5, 8.6, 7, 7.4), ('k', 7.1, 10, 2, 8.9, 11.9, 10), ('l', 7.4, 10.3, 1.9, 8.6, 11.6, 2), ('g', 7.6, 8.8, 3.6, 8.4, 10, 4.4), ('g', 7.6, 8.8, 7.6, 8.4, 10, 8.4), ('h', 9, 8, 8, 10.4, 8.6, 8.6)],
 'whisper': [('s', 7.2, 7.4, 3, 8.8, 9.2, 10), ('k', 7.2, 7.5, -4, 8.8, 9.1, 3), ('g', 7.3, 6.6, 4, 8.7, 7.4, 9.5), ('k', 7.3, 3, 7.6, 8.7, 6.8, 9.8), ('g', 7.7, 9.2, 9, 8.3, 9.6, 9.6), ('g', 7.7, 5.6, 5.6, 8.3, 5.9, 7.6)],
 'striker': [('g', 7.2, 7.4, 2, 8.8, 9.2, 10), ('s', 7.3, 6.6, 3, 8.7, 7.4, 9.5), ('s', 7.3, 3, 7.6, 8.7, 6.8, 9.8), ('k', 7.6, 7.9, 1.7, 8.4, 8.6, 2), ('g', 7.7, 9.2, 9, 8.3, 9.6, 9.6), ('s', 7.7, 5.6, 5.6, 8.3, 5.9, 7.6)]}
for n, teile in W.items():
    el = []
    for k, *q in teile:
        u, v = ORT[k]; uv = [u, v, u + 4, v + 4]
        el.append({'from': q[:3], 'to': q[3:], 'faces': {f: {'uv': uv, 'texture': '#w'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}})
    lang = n not in ('whisper', 'striker'); g = 0.85 if lang else 0.8
    for i in range(1, 6): js(f'models/item/{n}_{i}.json', {'parent': f'clutch:item/{n}', 'textures': {'w': f'clutch:item/waffen_{i}'}})
    js(f'models/item/{n}.json', {'overrides': [{'predicate': {'clutch:lack': i / 10}, 'model': f'clutch:item/{n}_{i}'} for i in range(1, 6)], 'gui_light': 'front', 'textures': {'w': 'clutch:item/waffen', 'particle': 'clutch:item/waffen'}, 'elements': el, 'display': {
        'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3.5, -1], 'scale': [g] * 3}, 'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 3.5, -1], 'scale': [g] * 3},
        'firstperson_righthand': {'rotation': [0, 2, 0], 'translation': [-1, 3.6, -2.5], 'scale': [0.8] * 3}, 'firstperson_lefthand': {'rotation': [0, -2, 0], 'translation': [-1, 3.6, -2.5], 'scale': [0.8] * 3},
        'gui': {'rotation': [0, 90, 0], 'translation': [(-1 if lang else 1), (0 if lang else 1), 0], 'scale': [0.62 if lang else 1] * 3}, 'ground': {'translation': [0, 3, 0], 'scale': [0.6] * 3}, 'fixed': {'rotation': [0, 90, 0], 'scale': [0.7] * 3}}})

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
js('sounds.json', {n: {'subtitle': 'subtitles.clutch.' + n, 'sounds': ['clutch:' + n]} for n in ('gewehr', 'leise', 'schrot', 'pistole', 'leer', 'laden', 'alarm')})

# ── Texte ──
T = {
 'itemGroup.clutch': ('Clutch', 'Clutch'), 'entity.clutch.taeter': ('Täter', 'Suspect'), 'entity.clutch.geisel': ('Geisel', 'Hostage'),
 'item.clutch.raptor': ('Raptor MK4',) * 2, 'item.clutch.phantom': ('Phantom 9',) * 2, 'item.clutch.breacher': ('Breacher 12',) * 2, 'item.clutch.whisper': ('Whisper .45',) * 2, 'item.clutch.striker': ('Striker 17',) * 2,
 'item.clutch.raptor.info': ('Für jede Lage, aber laut.', 'For any situation, but loud.'), 'item.clutch.phantom.info': ('Schallgedämpft und ruhig.', 'Suppressed and steady.'), 'item.clutch.breacher.info': ('Stoppt jeden im Raum, schwach auf Distanz.', 'Stops anyone in a room, weak at range.'),
 'item.clutch.whisper.info': ('Schallgedämpft, 12 Schuss.', 'Suppressed, 12 rounds.'), 'item.clutch.striker.info': ('Schnell und 17 Schuss, dafür laut.', 'Fast, 17 rounds, but loud.'),
 'key.categories.clutch': ('Clutch', 'Clutch'), 'key.clutch.laden': ('Nachladen', 'Reload'), 'key.clutch.rufen': ('„Hände hoch!“ rufen', 'Shout "Hands up!"'), 'key.clutch.menue': ('Missionen', 'Missions'),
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
 'clutch.auftrag.geiseln': ('Befreie alle Geiseln und bring sie zum Einsatzwagen', 'Free all hostages and bring them to the van'), 'clutch.auftrag.beweise': ('Sichere vier Beweise und komm zum Einsatzwagen', 'Secure four pieces of evidence, then return to the van'), 'clutch.auftrag.bombe': ('Finde die echte Bombe und entschärfe sie', 'Find the real bomb and defuse it'), 'clutch.auftrag.razzia': ('Nimm alle Täter fest oder schalte sie aus', 'Arrest all suspects or take them out'), 'clutch.auftrag.zugriff': ('Fass den Boss lebend', 'Take the boss alive'),
 'clutch.ziel.geiseln': ('Geiseln sicher: %s/%s', 'Hostages safe: %s/%s'), 'clutch.ziel.beweise': ('Beweise: %s/%s', 'Evidence: %s/%s'), 'clutch.ziel.bombe': ('Koffer geprüft: %s/%s', 'Cases checked: %s/%s'), 'clutch.ziel.razzia': ('Täter gestoppt: %s/%s', 'Suspects stopped: %s/%s'), 'clutch.ziel.zugriff': ('Boss gefasst: %s/%s', 'Boss arrested: %s/%s'), 'clutch.ziel.zurueck': ('Zurück zum Einsatzwagen', 'Return to the van'), 'clutch.ziel.folgen': ('%s folgen dir', '%s following you'), 'clutch.entschaerfen': ('Entschärfen … bleib dran', 'Defusing … stay close'),
 'clutch.gewonnen.info': ('Gute Arbeit.', 'Good work.'), 'clutch.verloren.weg': ('Du hast den Einsatzort verlassen.', 'You left the mission area.'), 'clutch.verloren.beweise': ('Die Täter haben die Beweise verbrannt.', 'The suspects burned the evidence.'), 'clutch.verloren.bombe': ('Die Bombe ist hochgegangen.', 'The bomb went off.'), 'clutch.verloren.boss': ('Der Boss ist geflohen.', 'The boss got away.'),
 'clutch.boss.fest': ('Der Boss ist festgenommen.', 'The boss is under arrest.'), 'clutch.boss.gibtauf': ('Der Boss gibt auf. Nimm ihn fest!', 'The boss gives up. Arrest him!'), 'clutch.beweis': ('Beweis gesichert.', 'Evidence secured.'), 'clutch.beweise.alle': ('Alle Beweise gesichert. Zurück zum Einsatzwagen!', 'All evidence secured. Back to the van!'), 'clutch.bombe.echt': ('Das ist sie! Bleib dran und entschärfe sie.', 'This is it! Stay close and defuse it.'), 'clutch.bombe.falsch': ('Leer. Weitersuchen.', 'Empty. Keep looking.'), 'clutch.bombe.weg': ('Du warst zu weit weg, das Entschärfen bricht ab.', 'You moved too far, defusing stopped.'), 'clutch.bombe.verrat': ('Er verrät dir einen falschen Koffer.', 'He rules out a fake case.'),
 'clutch.taste.laufen': ('Laufen', 'Move'), 'clutch.taste.rennen': ('Rennen', 'Sprint'), 'clutch.taste.springen': ('Springen', 'Jump'), 'clutch.taste.schleichen': ('Schleichen', 'Sneak'), 'clutch.taste.schiessen': ('Schießen', 'Shoot'), 'clutch.taste.zielen': ('Zielen', 'Aim'), 'clutch.taste.laden': ('Nachladen', 'Reload'), 'clutch.taste.rufen': ('Hände hoch!', 'Hands up!'), 'clutch.taste.waffe': ('Waffe', 'Weapon'), 'clutch.taste.karte': ('Karte', 'Map'), 'clutch.taste.missionen': ('Missionen', 'Missions'), 'clutch.taste.umkleide': ('Skin wählen', 'Choose skin'), 'clutch.taste.waffen': ('Waffen wählen', 'Choose weapons'),
 'clutch.taste.anziehen': ('Skin ansehen', 'View skin'), 'clutch.taste.befreien': ('Befreien', 'Free'), 'clutch.taste.festnehmen': ('Festnehmen', 'Arrest'), 'clutch.taste.sichern': ('Beweis sichern', 'Secure evidence'), 'clutch.taste.koffer': ('Koffer prüfen', 'Check case'), 'clutch.maus.links': ('Links', 'Left'), 'clutch.maus.rechts': ('Rechts', 'Right'),
 'clutch.haende': ('Freie Hände', 'Free hands')})
for i, n in enumerate((('Eigener Skin', 'Own skin'), ('Einsatzteam', 'Task force'), ('Wüste', 'Desert'), ('Nachtschicht', 'Night shift'), ('Zivil', 'Undercover'), ('Kapuze', 'Hoodie'), ('Presse', 'Press'), ('Mechanik', 'Mechanic'), ('Arktis', 'Arctic'), ('Neon', 'Neon'))): T[f'clutch.skin.{i}'] = n
for i, n in enumerate((('Standard', 'Standard'), ('Rot', 'Red'), ('Wüste', 'Desert'), ('Arktis', 'Arctic'), ('Neon', 'Neon'), ('Gold', 'Gold'))): T[f'clutch.lack.{i}'] = n
MI = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'missionen.json')))
for k, m in MI.items():
    if k == '_orte':
        for i, o in enumerate(m): T[f'clutch.ort.{i}'] = o
        continue
    T[f'clutch.m.{k}'] = m['n']; T[f'clutch.m.{k}.folge'] = m['folge']; T[f'clutch.m.{k}.ort'] = m['ort']; T[f'clutch.m.{k}.lage'] = m['lage']
    for i in range(3):
        if f'e{i}' in m: a, b, c, d = m[f'e{i}']; T[f'clutch.m.{k}.e{i}'] = (a, b); T[f'clutch.m.{k}.e{i}.info'] = (c, d)
for k in ('clutch.folge', 'clutch.ort', 'clutch.lage', 'clutch.auftrag1', 'clutch.auftrag2', 'clutch.auftrag3', 'clutch.neubau', 'clutch.wertung', 'clutch.anzeige.geiseln', 'clutch.menue.waffe'): T.pop(k, None)
js('lang/de_de.json', {k: v[0] for k, v in T.items()}); js('lang/en_us.json', {k: v[1] for k, v in T.items()})
i = Image.open(os.path.join(A, '../../../../../../public/icon-512.png')).convert('RGBA').resize((128, 128)); i.save(A + '/icon.png')
