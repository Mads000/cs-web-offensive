"""U-Bahn unter der Stadt: Linie U1 mit fünf Stationen, Tunnel, Zugängen von der Straße und Betriebsräumen.
Höhen unter 0 liegen in einem eigenen Raster U, welt.py setzt es beim Speichern unter die Stadt."""
import random
import numpy as np
import bau
from bau import SX, SZ, M, EG, B0, GEG, nr
TIEF = 12                                                                       # so viele Schichten liegen unter der Stadt
U = np.full((TIEF, SZ, SX), nr('stone'), np.uint16); U[0] = nr('bedrock')
GLEIS, STEIG, DECKE = -10, -8, -3                                               # Lauffläche im Gleis, auf dem Bahnsteig, Deckenblock
GZ0, GZ1, WAND = 656, 660, 680                                                  # Gleistrog von bis, Südwand der Stationen
def q(x0, y0, z0, x1, y1, z1, b):
    x0, x1 = sorted((x0, x1)); z0, z1 = sorted((z0, z1))
    for y in range(y0, y1 + 1):
        if y >= 0: bau.q(x0, y, z0, x1, y, z1, b)
        elif callable(b): [U.__setitem__((y + TIEF, z, x), nr(b())) for z in range(z0, z1 + 1) for x in range(x0, x1 + 1)]
        else: U[y + TIEF, z0:z1 + 1, x0:x1 + 1] = nr(b)
def s(x, y, z, b): q(x, y, z, x, y, z, b)

FARBE = dict(hbf='orange', bank='cyan', wohn='lime', geist='gray', ost='blue')
def tunnel(x0, x1, r):
    mauer = bau.mix(*['stone_bricks'] * 6, 'cracked_stone_bricks', 'deepslate_bricks', 'andesite', 'tuff_bricks')
    q(x0, GLEIS - 1, GZ0 - 1, x1, DECKE, GZ1 + 1, mauer); q(x0, GLEIS, GZ0, x1, DECKE - 1, GZ1, None); q(x0, GLEIS - 1, GZ0, x1, GLEIS - 1, GZ1, bau.mix('gravel', 'tuff', 'gravel', 'cobbled_deepslate')); gleis(x0, x1)
    for x in range(x0, x1 + 1):
        if x % 16 == 0: q(x, GLEIS, GZ0, x, DECKE - 1, GZ0, 'polished_deepslate'); s(x, GLEIS + 3, GZ0 + 1, 'clutch:wandlampe[facing=south]')
        if x % 16 == 8: s(x, DECKE - 1, GZ1, 'chain[axis=x]')
        if x % 40 == 20: s(x, GLEIS, GZ1, 'clutch:kiste_metall[facing=north]')
def gleis(x0, x1): q(x0, GLEIS, 658, x1, GLEIS, 658, 'rail[shape=east_west]')

def station(k, x0, lang, r):
    f = FARBE[k]; alt = k == 'geist'; x1 = x0 + lang - 1; m = (x0 + x1) // 2; fliese = bau.mix('stone_bricks', 'cracked_stone_bricks', 'mossy_stone_bricks', 'light_gray_terracotta', 'andesite') if alt else 'white_concrete' if k in ('hbf', 'ost') else 'calcite'
    q(x0 - 1, GLEIS - 1, GZ0 - 1, x1 + 1, DECKE, WAND, fliese); q(x0, GLEIS, GZ0, x1, DECKE - 1, WAND - 1, None); q(x0, DECKE, GZ0, x1, DECKE, WAND - 1, 'polished_andesite' if not alt else 'cobbled_deepslate')
    q(x0, GLEIS - 1, GZ0, x1, GLEIS - 1, GZ1, bau.mix('gravel', 'tuff', 'gravel', 'cobbled_deepslate')); gleis(x0, x1); q(x0, GLEIS, GZ1 + 1, x1, STEIG - 1, WAND - 1, 'smooth_stone' if not alt else bau.mix('smooth_stone', 'andesite', 'cobblestone'))
    q(x0, STEIG - 1, GZ1 + 1, x1, STEIG - 1, GZ1 + 1, 'polished_blackstone'); q(x0, STEIG - 1, GZ1 + 2, x1, STEIG - 1, GZ1 + 2, 'yellow_concrete' if not alt else 'yellow_terracotta')
    if not alt: q(x0, STEIG - 1, 667, x1, STEIG - 1, 671, lambda: bau.R.choice(['polished_andesite', 'polished_diorite', 'polished_andesite']))
    for z in (GZ0 - 1, WAND): q(x0, STEIG + 1, z, x1, STEIG + 1, z, f'{f}_concrete' if not alt else f'{f}_terracotta'); q(x0, STEIG + 3, z, x1, STEIG + 3, z, f'{f}_concrete' if not alt else 'mossy_cobblestone')
    for x in range(x0 + 4, x1 - 2, 8):                                          # Säulen, Licht, Bänke, Werbung
        q(x, STEIG, 669, x + 1, DECKE - 1, 670, 'polished_deepslate' if alt else 'smooth_quartz'); q(x, STEIG + 1, 669, x + 1, STEIG + 1, 670, f'{f}_concrete')
        if not alt or r.random() < .3:
            for z in (664, 674): q(x + 3, DECKE, z, x + 5, DECKE, z, 'sea_lantern')
            s(x + 4, DECKE, 658, 'sea_lantern')
        if not alt:
            s(x + 3, STEIG, 669, 'clutch:bank_holz[facing=north]'); s(x + 4, STEIG, 669, 'clutch:bank_holz[facing=north]'); s(x + 3, STEIG, 670, 'clutch:bank_holz[facing=south]'); s(x + 4, STEIG, 670, 'clutch:bank_holz[facing=south]')
            s(x + 3, STEIG + 2, WAND - 1, f'clutch:bild_{r.randrange(4)}[facing=north]'); s(x + 6, STEIG, WAND - 1, r.choice(['clutch:pflanze_gross[facing=north]', 'clutch:muelleimer[facing=north]', 'clutch:pflanze_busch[facing=north]']) if r.random() < .6 else 'air')
        else:
            for _ in range(5): s(r.randrange(x0, x1), DECKE - 1, r.randrange(662, WAND), 'cobweb')
            r.random() < .7 and s(x + 3, STEIG, r.randrange(672, 678), r.choice(['cobblestone_slab[type=bottom]', 'clutch:kiste_metall[facing=west]', 'cobblestone', 'clutch:hocker[facing=east]']))
    for x in (x0 + 1, m, x1 - 1): [s(x, y, GZ1, 'ladder[facing=north]') for y in (GLEIS, GLEIS + 1)]
    # Betriebsraum hinter der Südwand
    a, b = m + 6, m + 18; q(a - 1, STEIG - 1, WAND, b + 1, DECKE, WAND + 9, 'light_gray_concrete'); q(a, STEIG, WAND + 1, b, DECKE - 1, WAND + 8, None); q(a, STEIG - 1, WAND + 1, b, STEIG - 1, WAND + 8, 'polished_andesite'); q(a + 2, STEIG, WAND, a + 3, STEIG + 2, WAND, None)
    for x in range(a + 1, b, 4): s(x, DECKE - 1, WAND + 4, 'clutch:deckenlampe_kalt[facing=north]' if not alt else 'air'); s(x + 1, STEIG, WAND + 8, 'clutch:server_rack[facing=north]')
    s(b, STEIG, WAND + 3, 'clutch:schreibtisch[facing=west]'); s(b, STEIG + 1, WAND + 3, 'clutch:monitor[facing=west]'); s(b - 1, STEIG, WAND + 3, 'clutch:buerostuhl[facing=east]'); s(a, STEIG, WAND + 6, 'clutch:tresor[facing=east]'); s(b, STEIG, WAND + 6, 'clutch:kiste_metall[facing=west]')
    return dict(k=k, x0=x0, x1=x1, mitte=m, raum=[a, b, WAND + 1, WAND + 8])

def ausgang(f, x0, z0, start, farbe):
    """Treppe nach oben in Richtung f; (x0, z0) = kleinste Ecke des Lochs (12 lang, 6 breit), start = Wand der Station"""
    quer = f in ('west', 'east'); vor = f in ('east', 'south'); lo = x0 if quer else z0; n0 = lo if vor else lo + 11; d = 1 if vor else -1; w = z0 if quer else x0
    def Q(a, y0, b, y1, blk, r0=0, r1=5):                                       # a, b entlang der Treppe ab Lochanfang
        a, b = n0 + a * d, n0 + b * d; q(a, y0, w + r0, b, y1, w + r1, blk) if quer else q(w + r0, y0, a, w + r1, y1, b, blk)
    l = abs(n0 - start); Q(-l, STEIG - 1, -2, DECKE, 'white_concrete', -1, 6); Q(-l, STEIG, -2, DECKE - 1, None); Q(-l, STEIG - 1, -2, STEIG - 1, 'polished_andesite'); Q(-l, STEIG + 1, -2, STEIG + 1, f'{farbe}_concrete', -1, -1); Q(-l, STEIG + 1, -2, STEIG + 1, f'{farbe}_concrete', 6, 6)
    for i in range(3, l, 6): Q(-i, DECKE, -i, DECKE, 'sea_lantern', 2, 3)
    for i in range(-1, 12):
        y = STEIG + 1 + i; Q(i, STEIG - 1, i, B0, 'white_concrete', -1, 6); Q(i, y + 1, i, B0 + 5 if i >= 3 else min(B0 - 1, y + 5), None); Q(i, y, i, y, f'polished_andesite_stairs[facing={f}]')
        if i % 4 == 1: Q(i, y + 3, i, y + 3, 'sea_lantern', -1, -1); Q(i, y + 3, i, y + 3, 'sea_lantern', 6, 6)
    Q(2, B0, 2, B0, 'polished_andesite', -1, 6); Q(3, EG, 12, EG + 4, None, -1, 6)
    for i in range(3, 12): Q(i, B0, i, EG, 'smooth_stone', -1, -1); Q(i, B0, i, EG, 'smooth_stone', 6, 6); Q(i, EG + 1, i, EG + 1, 'iron_bars', -1, -1); Q(i, EG + 1, i, EG + 1, 'iron_bars', 6, 6)
    Q(2, EG, 2, EG, 'smooth_stone', -1, 6); Q(2, EG + 1, 2, EG + 1, 'iron_bars', -1, 6)
    for r_ in (-1, 6): Q(12, EG, 12, EG + 3, 'polished_blackstone', r_, r_); Q(12, EG + 4, 12, EG + 4, 'sea_lantern', r_, r_); Q(5, EG + 1, 5, EG + 3, 'polished_blackstone', r_, r_)
    Q(4, EG + 4, 11, EG + 4, 'light_blue_stained_glass', -1, 6)
    e = n0 + 14 * d; return [e, w + 2] if quer else [w + 2, e]

def bauen(D, platz):
    """alles graben; platz(x0, z0, x1, z1) sagt, ob dort oben frei ist"""
    r = random.Random(36); ST = []; ub = D['ub']; tunnel(M + 2 * ub['xa'], M + 2 * ub['xb'], r); X0 = M + 2 * ub['xa']; X1 = M + 2 * ub['xb']
    q(X0 - 1, GLEIS, GZ0, X0 - 1, DECKE - 1, GZ1, 'red_concrete'); q(X1 + 1, GLEIS, GZ0, X1 + 1, DECKE - 1, GZ1, 'red_concrete')
    for a in ub['st']: e = station(a['k'], M + 2 * a['x0'], 2 * a['L'], r); e.update(name=a['n'], farbe=int(a['farbe'][1:], 16), aus=[]); ST.append(e)
    S = {e['k']: e for e in ST}
    for k, f, l in (('hbf', 'west', (38, 313)), ('hbf', 'south', (55, 334)), ('bank', 'west', (115, 312)), ('wohn', 'west', (190, 312)), ('wohn', 'south', (220, 341))):
        x, z = M + 2 * l[0], M + 2 * l[1]; frei = platz(x - 3, z - 2, x + 14, z + 7) if f == 'west' else platz(x - 2, z - 3, x + 7, z + 14); print('U-Bahn', k, f, x, z, 'frei' if frei else 'BELEGT')
        if frei: S[k]['aus'].append(ausgang(f, x, z, S[k]['x0'] - 1 if f == 'west' else WAND, FARBE[k]))
    o = S['ost']; da = False                                                     # der Osten hat oben neue Häuser, dort einen freien Platz suchen
    for x in range(o['x0'] - 14, o['x0'] - 60, -1):
        for z in (674, 672, 670, 668, 666, 664, 662):
            if not da and platz(x - 3, z - 2, x + 14, z + 7): o['aus'].append(ausgang('west', x, z, o['x0'] - 1, FARBE['ost'])); da = True; print('U-Bahn ost west', x, z)
    if not da:
        for z in range(WAND + 2, WAND + 60):
            for x in range(o['x0'] + 2, o['x1'] - 8, 3):
                if not da and platz(x - 2, z - 3, x + 7, z + 14): o['aus'].append(ausgang('south', x, z, WAND, FARBE['ost'])); da = True; print('U-Bahn ost south', x, z)
    print('U-Bahn Zugänge', {e['k']: e['aus'] for e in ST}); return dict(stationen=ST, von=X0, bis=X1, gleis=GLEIS, steig=STEIG, mitte=658.5, kante=GZ1 + 1)
