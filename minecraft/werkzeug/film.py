"""Filmstadt: SWAT-Station, Haltestellen der Hochbahn, Bildschirme und Plakate von CLUTCH TV, Drehorte und Fans."""
import math, random
from bau import *
SCHIRME, DREH = [], []
AB = {'north': (0, 0), 'south': (0, 1), 'west': (0, 0), 'east': (1, 0)}
def schirm(x0, z0, y0, b, h, f, art):
    """Bildfläche vor einer Wand; x0, z0 = kleinste Blöcke der Wand, auf der sie liegt, y0 = Unterkante"""
    quer = f in ('north', 'south'); dx, dz = AB[f]; r = RI[f]; SCHIRME.append(dict(x=round((x0 + b / 2 if quer else x0 + dx) + r[0] * .04, 2), y=round(y0 + h / 2, 2), z=round((z0 + dz if quer else z0 + b / 2) + r[1] * .04, 2), f=f, b=round(b, 2), h=round(h, 2), art=art))
def kasten(x0, z0, y0, b, h, f, art):
    """Bildschirm mit schwarzem Rahmen, einen Block vor der Wand; b und h in Blöcken ohne Rahmen"""
    quer = f in ('north', 'south'); r = RI[f]; X, Z = x0 + r[0], z0 + r[1]
    q(X - quer, y0 - 1, Z - (not quer), X + (b if quer else 0), y0 + h, Z + (0 if quer else b), 'black_concrete'); schirm(X, Z, y0, b, h, f, art)

# ── SWAT-Station ──
def station(stra):
    x0, z0, x1, z1 = 688, 641, 734, 692; H = 6; w, zq = 711, 671; F = lambda n, f: f'clutch:{n}[facing={f}]'
    assert not stra[z0 - 2:z1 + 3, x0 - 2:x1 + 3].any(); q(x0 - 3, EG, z0 - 3, x1 + 9, EG + 22, z1 + 3, None); q(x0 - 2, B0, z0 - 2, x1 + 2, B0, z1 + 2, mix('polished_andesite', 'smooth_stone', 'smooth_stone'))
    for z in range(z0, z1 + 1):
        for x in range(x1 + 1, x1 + 14):
            if not stra[z, x]: s(x, B0, z, 'gray_concrete' if z < zq else 'smooth_stone'); q(x, EG, z, x, EG + 6, z, None)
    huelle(x0, EG, z0, x1, EG + H, z1, 'light_gray_concrete'); huelle(x0, EG, z0, x1, EG, z1, 'polished_deepslate'); huelle(x0, EG + 5, z0, x1, EG + 5, z1, 'blue_concrete'); q(x0, EG + H + 1, z0, x1, EG + H + 1, z1, 'smooth_stone'); huelle(x0 - 1, EG + H + 1, z0 - 1, x1 + 1, EG + H + 1, z1 + 1, 'polished_deepslate'); huelle(x0, EG + H + 2, z0, x1, EG + H + 2, z1, 'polished_blackstone_wall')
    for z in range(z0 + 3, z1 - 2, 6): q(x0, EG + 2, z, x0, EG + 3, z + 2, 'light_blue_stained_glass')
    for x in range(x0 + 3, x1 - 2, 6): [q(x, EG + 2, z, x + 2, EG + 3, z, 'light_blue_stained_glass') for z in (z0, z1)]
    # Böden und Zwischenwände
    q(x0 + 1, B0, z0 + 1, w - 1, B0, z1 - 1, mix('light_gray_concrete', 'smooth_stone', 'light_gray_concrete')); q(w + 1, B0, z0 + 1, x1 - 1, B0, zq - 1, mix('gray_concrete', 'gray_concrete', 'polished_deepslate')); q(w + 1, B0, zq + 1, x1 - 1, B0, z1 - 1, lambda: 'polished_diorite'); q(x0 + 1, B0, 656, w - 1, B0, zq - 1, 'gray_wool')
    q(w, EG, z0 + 1, w, EG + H, z1 - 1, 'white_concrete'); q(x0 + 1, EG, zq, x1 - 1, EG + H, zq, 'white_concrete'); q(x0 + 1, EG, 655, w - 1, EG + H, 655, 'white_concrete'); q(699, EG, z0 + 1, 699, EG + H, 654, 'white_concrete')
    for a_ in ((w, EG, z0 + 1, w, EG, z1 - 1), (x0 + 1, EG, zq, x1 - 1, EG, zq), (x0 + 1, EG, 655, w - 1, EG, 655)): q(*a_, 'blue_concrete')
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1): V[EG + H, z, x] or s(x, EG + H, z, 'sea_lantern' if x % 4 == 0 and z % 4 < 2 else 'smooth_quartz' if x > w and z > zq else 'light_gray_concrete')
    q(w, EG, 679, w, EG + 2, 682, None); q(707, EG, zq, 708, EG + 2, zq, None); q(w, EG, 660, w, EG + 2, 662, None); q(w, EG, 646, w, EG + 2, 648, None); q(699, EG, 647, 699, EG + 2, 649, None); q(703, EG, 655, 704, EG + 2, 655, None); q(716, EG, zq, 717, EG + 2, zq, None)
    # Fahrzeughalle: drei Tore nach Osten, Stellplätze, Werkbank
    for z in (643, 652, 661):
        q(x1, EG, z, x1, EG + 4, z + 6, None); q(x1, EG + 4, z, x1, EG + 4, z + 6, 'yellow_concrete'); [q(x1, EG, z_, x1, EG + 5, z_, 'black_concrete') for z_ in (z - 1, z + 7)]
        for x in range(715, x1): [s(x, B0, z_, 'yellow_concrete') for z_ in (z, z + 6)]
    [s(713, EG, z, F('werkbank', 'east')) for z in range(652, 657)]; [s(713, EG, z, F('regal_lager', 'east')) for z in (664, 665, 666, 667)]; [s(713, EG + 1, z, F('regal_lager', 'east')) for z in (664, 665, 666, 667)]; s(713, EG, 642, F('reifenstapel', 'east')); s(714, EG, 642, F('fass_blau', 'east')); s(713, EG, 669, F('feuerloescher', 'east')); s(719, EG, 669, F('kiste_metall', 'north')); s(720, EG, 669, F('kiste_metall', 'north')); s(720, EG + 1, 669, F('kiste_metall', 'north'))
    for z in (655, 664): AUTOS.append([723, z, 270, 7])
    # Eingangshalle mit Empfang
    q(x1, EG, 680, x1, EG + 3, 683, None); q(x1 + 1, EG + 4, 678, x1 + 4, EG + 4, 685, 'blue_concrete'); [q(x1 + 4, EG, z, x1 + 4, EG + 3, z, 'polished_blackstone_wall') for z in (678, 685)]; q(x1 - 8, EG, 680, x1 + 3, EG, 683, 'blue_carpet')
    [s(719, EG, z, F('theke', 'east')) for z in range(677, 687)]; s(719, EG + 1, 679, F('monitor', 'west')); s(719, EG + 1, 684, F('monitor', 'west')); s(719, EG + 1, 682, F('telefon', 'west')); [s(x, EG, z1 - 1, F('wartebank', 'north')) for x in range(724, 732)]; [s(x, EG, zq + 1, F('wartebank', 'south')) for x in range(724, 731)]
    for x, z in ((x1 - 1, zq + 1), (x1 - 1, z1 - 1), (w + 1, z1 - 1)): s(x, EG, z, F('pflanze_gross', 'south'))
    q(w + 1, EG + 1, 673, w + 1, EG + 1, 677, 'oak_planks'); [s(w + 2, EG + 1, z, F('pokal', 'east')) or s(w + 2, EG, z, F('kommode', 'east')) for z in (673, 674, 675, 676)]; schirm(w, 684, EG + 1, 5.3, 3, 'east', 1)
    # Leitstelle: zwei Reihen Pulte vor der Bildwand
    q(x0 + 1, EG, 674, x0 + 1, EG + 4, 689, 'black_concrete'); schirm(x0 + 1, 674.4, EG + 1.1, 6.6, 3.7, 'east', 0); schirm(x0 + 1, 682.9, EG + 1.1, 6.6, 3.7, 'east', 1)
    leute = []
    for x in (694, 700):
        for z in range(675, 689):
            if z in (681, 682): continue
            s(x, EG, z, F('schreibtisch', 'east')); (z % 3 != 2) and s(x, EG + 1, z, F('monitor' if z % 3 else 'telefon', 'east'))
            if z % 3 == 1: s(x + 1, EG, z, F('buerostuhl', 'west')); z % 2 and leute.append([x + 1.4, EG + .1, z + .5, 90, 2])
    [s(x, EG, z1 - 1, F('server_rack', 'north')) or s(x, EG + 1, z1 - 1, F('server_rack', 'north')) for x in range(703, 709)]; s(706, EG, 681, F('lagetisch', 'east')); s(706, EG, 682, F('lagetisch', 'east')); leute.append([704.5, EG, 681.8, 270, 1])
    # Einsatzraum: Tafel, Rednerpult, Stuhlreihen
    q(x0 + 1, EG, 657, x0 + 1, EG + 4, 669, 'black_concrete'); schirm(x0 + 1, 658.2, EG + 1.1, 6.6, 3.7, 'east', 1); [s(x0 + 2, EG + y, z, F('lagekarte', 'east')) for z in (666, 667, 668) for y in (1, 2)]
    q(x0 + 2, B0, 657, x0 + 5, B0, 669, 'polished_blackstone'); s(692, EG, 667, F('schreibtisch', 'east')); s(692, EG + 1, 667, F('laptop', 'east')); leute.append([691.5, EG, 665.5, 270, 4])
    for x in (697, 699, 701): [s(x, EG, z, F('stuhl_dunkel', 'west')) for z in range(658, 669, 2)]
    for x, z in ((697, 660), (699, 666), (701, 658), (697, 664)): leute.append([x + .5, EG + .1, z + .5, 90, 2])
    q(705, EG, 659, 707, EG, 660, F('lagetisch', 'east')); s(705, EG + 1, 659, F('papiere', 'east')); s(707, EG + 1, 660, F('laptop', 'east')); s(706, EG + 1, 659, F('tasse', 'east'))
    # Spinde und Waffenkammer
    for z in range(643, 654): s(x0 + 1, EG, z, F('spind_unten', 'east')); s(x0 + 1, EG + 1, z, F('spind_oben', 'east'))
    for x in range(691, 697): s(x, EG, z0 + 1, F('spind_unten', 'south')); s(x, EG + 1, z0 + 1, F('spind_oben', 'south'))
    [s(693, EG, z, F('bank_holz', 'east')) for z in range(645, 652)]; [s(x, EG, 654, F('kleiderstange', 'north')) for x in range(690, 698)]
    for x in range(701, 710): s(x, EG, z0 + 1, 'polished_blackstone'); [s(x, EG + j, z0 + 1, 'stripped_dark_oak_wood') for j in (1, 2, 3)]; s(x, EG + 4, z0 + 1, 'sea_lantern' if x % 3 == 0 else 'polished_blackstone')
    kammer = [[x, EG + 2, z0 + 2] for x in range(701, 710)]; q(703, EG, 647, 706, EG, 648, F('tisch_holz', 'south')); s(703, EG + 1, 647, F('kiste_metall', 'south')); s(705, EG + 1, 648, F('papiere', 'south')); s(706, EG + 1, 647, F('tischlampe', 'south')); [s(x, EG, 654, F('regal_lager', 'north')) for x in (706, 707, 708, 709)]; [s(710, EG, z, F('werkbank', 'west')) for z in (650, 651, 652)]
    # Dach: Hubschrauberplatz mit Hubschrauber, Antennen
    y = EG + H + 1; cx, cz = 723, 656
    for x in range(cx - 9, cx + 10):
        for z in range(cz - 9, cz + 10):
            r = math.hypot(x - cx, z - cz)
            if r < 9.6: s(x, y, z, 'white_concrete' if 8 < r else 'white_concrete' if abs(x - cx) in (3, 4) and abs(z - cz) < 5 or abs(z - cz) < 1 and abs(x - cx) < 4 else 'gray_concrete')
    y += 1; K = 'blue_concrete'; q(cx - 1, y + 1, cz - 3, cx + 1, y + 3, cz + 3, K); q(cx - 1, y + 2, cz + 3, cx + 1, y + 3, cz + 4, 'light_blue_stained_glass'); s(cx, y + 1, cz + 4, K); [q(cx + i, y + 2, cz - 1, cx + i, y + 2, cz + 1, 'light_blue_stained_glass') for i in (-1, 1)]; q(cx, y + 2, cz - 9, cx, y + 2, cz - 4, K); q(cx, y + 3, cz - 9, cx, y + 4, cz - 9, 'white_concrete'); s(cx + 1, y + 4, cz - 9, 'iron_bars'); s(cx, y + 4, cz, 'polished_blackstone')
    for i in range(1, 8): [s(cx + a_ * i, y + 5, cz + b_ * i, 'smooth_stone_slab[type=bottom]') for a_, b_ in ((1, 0), (-1, 0), (0, 1), (0, -1))]
    s(cx, y + 5, cz, 'polished_blackstone'); [q(cx + i, y, cz - 2, cx + i, y, cz + 3, 'polished_blackstone_slab[type=bottom]') for i in (-2, 2)]; antenne(x0 + 6, y, z1 - 6, 12); klimageraet(x0 + 12, y, z1 - 9); klimageraet(x0 + 6, y, z0 + 5)
    S = Seite('east', x0, z0, x1, z1); schriftzug(S, 681.5 - z0, EG + H + 3, 'SWAT', 'pearlescent_froglight', 'blue_concrete', d=-1); leute += [[731.5, EG, 678.5, 270, 5], [731.5, EG, 685.5, 270, 5], [717.5, EG, 681.5, 270, 0], [716, EG, 650.5, 300, 4], [717.4, EG, 651.6, 130, 4], [704.5, EG, 645.5, 0, 0], [695.5, EG, 648.5, 90, 4]]
    for z in (640, 672, 693): laterne(x1 + 5, z, 1, 0) if not stra[z, x1 + 5] else None
    return dict(start=[708.5, EG, 664.5], tisch=[706, EG, 660], kammer=[704, EG, 646], spinde=[692, EG, 648], wagen=[[723, 646.5, 270], [723, 655, 270], [723, 664, 270]], leute=leute, tuer=[x1 + 3, EG, 681])

# ── Haltestellen der Hochbahn ──
def hochbahn(P, stra, halte):
    L = [0]; [L.append(L[-1] + math.dist(a_, b_)) for a_, b_ in zip(P, P[1:])]; aus = []; y = EG + 12
    for name, ox, oz in halte:
        def stoert(i):
            x, z = P[i]; ax = abs(P[min(i + 3, len(P) - 1)][0] - P[max(0, i - 3)][0]) > abs(P[min(i + 3, len(P) - 1)][1] - P[max(0, i - 3)][1]); n = 0
            for k in range(-22, 23):
                for l in range(3, 13): X_, Z_ = (int(x + k), int(z - l)) if ax else (int(x - l), int(z + k)); n += bool(stra[Z_, X_])
            nb = [p for p in P if (abs(p[0] - x) if ax else abs(p[1] - z)) < 23 and math.dist(p, (x, z)) < 40]; w = [p[1] if ax else p[0] for p in nb]; return n * 3 + (max(w) - min(w)) * 4 + math.dist((x, z), (ox, oz)) * .12
        i = min((i for i in range(len(P)) if 30 < L[i] < L[-1] - 30 and math.dist(P[i], (ox, oz)) < 75), key=stoert); x, z = P[i]; ax = abs(P[i + 3][0] - P[i - 3][0]) > abs(P[i + 3][1] - P[i - 3][1])
        def mitte(k):                                                           # Gleismitte quer zur Achse an der Stelle k
            u = (x if ax else z) + k; j = min(range(max(0, i - 25), min(len(P) - 1, i + 25)), key=lambda j: abs((P[j][0] if ax else P[j][1]) - u) + 0); return P[j][1] if ax else P[j][0]
        lo = int(min(mitte(k) for k in range(-19, 20)) - 7); W = (lambda k, l: (int(x) + k, l)) if ax else (lambda k, l: (l, int(z) + k)); D = ('west', 'east', 'north', 'south') if ax else ('north', 'south', 'west', 'east')
        for k in range(-19, 20):
            m = mitte(k); re = int(m - 2.05)
            for l in range(lo - 3, re + 1): X_, Z_ = W(k, l); q(X_, y - 2, Z_, X_, y + 7, Z_, None)
            for l in range(lo, re + 1): X_, Z_ = W(k, l); s(X_, y, Z_, 'smooth_stone_slab[type=bottom]' if l < re else 'smooth_quartz_slab[type=bottom]'); s(X_, y - 1, Z_, 'light_gray_concrete'); l < re - 1 and s(X_, y + 5, Z_, 'light_gray_concrete' if k % 6 else 'sea_lantern')
            for l in range(re + 1, int(m - 1.6) + 1): X_, Z_ = W(k, l); g(X_, y - 2, Z_).startswith('polished_deepslate') and s(X_, y - 2, Z_, 'gravel')
            if not 0 <= k <= 2: X_, Z_ = W(k, lo); s(X_, y, Z_, 'light_gray_concrete'); s(X_, y + 1, Z_, 'light_blue_stained_glass'); k % 6 == 0 and q(X_, y + 1, Z_, X_, y + 4, Z_, 'polished_deepslate')
        for k in (-19, 19):
            for l in range(lo, int(mitte(k) - 2.05)): X_, Z_ = W(k, l); q(X_, y + 1, Z_, X_, y + 1, Z_, 'light_blue_stained_glass')
        for k in (-15, -5, 5, 15):
            for l in (lo + 1, lo + 2): X_, Z_ = W(k, l); stra[Z_, X_] or q(X_, EG, Z_, X_, y - 2, Z_, 'light_gray_concrete')
        for l in (lo - 1, lo - 2):                                              # Podest und Treppe nach unten
            for k in range(0, 3): X_, Z_ = W(k, l); s(X_, y, Z_, 'smooth_stone_slab[type=bottom]'); s(X_, y - 1, Z_, 'light_gray_concrete')
            for n in range(12): X_, Z_ = W(3 + n, l); yy = y - 1 - n; q(X_, yy + 1, Z_, X_, yy + 5, Z_, None); s(X_, yy, Z_, f'polished_andesite_stairs[facing={D[0]}]'); yy > EG and s(X_, yy - 1, Z_, 'light_gray_concrete')
        for k in range(0, 15): X_, Z_ = W(k, lo - 3); yy = y if k < 3 else y - (k - 2); q(X_, max(EG, yy - 1), Z_, X_, yy, Z_, 'light_gray_concrete'); s(X_, yy + 1, Z_, 'light_blue_stained_glass')
        for l in (lo - 1, lo - 2): X_, Z_ = W(-1, l); q(X_, y - 1, Z_, X_, y + 1, Z_, 'light_gray_concrete')
        for k in range(15, 19):
            for l in (lo - 1, lo - 2, lo - 3): X_, Z_ = W(k, l); stra[Z_, X_] or (q(X_, EG, Z_, X_, EG + 3, Z_, None), s(X_, B0, Z_, 'smooth_stone'))
        for k in (-12, 9): X_, Z_ = W(k, lo + 1); [s(*(W(k + j, lo + 1)[0], y + 1, W(k + j, lo + 1)[1]), f'clutch:bank_holz[facing={D[3]}]') for j in range(3)]; [s(W(k + j, lo + 1)[0], y, W(k + j, lo + 1)[1], 'light_gray_concrete') for j in range(3)]
        X_, Z_ = W(-9, lo); schirm(*( (X_, Z_) ), y + 1.05, 5.3, 3, D[3], len(aus) % 2)
        for j in range(6): X2, Z2 = W(-9 + j, lo); q(X2, y + 1, Z2, X2, y + 4, Z2, 'black_concrete')
        X_, Z_ = W(-3, lo + 3); aus.append(dict(name=name, s=round(L[i], 2), x=X_ + .5, z=Z_ + .5))
    aus.sort(key=lambda h: h['s']); return dict(y=y + .75, p=[[round(a_, 2), round(b_, 2)] for a_, b_ in P], halte=aus)

# ── Werbetafeln, Bildschirme an Häusern, Plakate ──
def werbung(wege, stra, geh, haeuser):
    r = random.Random(8); orte = []; n = 0; fern = lambda x, z, d: all(math.hypot(x - a_, z - b_) > d for a_, b_ in orte)
    for w in wege:                                                               # Tafeln am Straßenrand, von beiden Seiten lesbar
        for i in range(8, len(w) - 8, 3):
            (x, z), (u, v) = w[i], w[i + 1]; quer = abs(u - x) > abs(v - z); sd = r.choice((-1, 1)); X_, Z_ = (int(x), int(z + sd * 13)) if quer else (int(x + sd * 13), int(z))
            if not fern(X_, Z_, 105) or not (55 < X_ < SX - 55 and 55 < Z_ < SZ - 55): continue
            a0, b0, a1, b1 = (X_, Z_ - 5, X_, Z_ + 5) if quer else (X_ - 5, Z_, X_ + 5, Z_)
            if stra[b0 - 1:b1 + 2, a0 - 1:a1 + 2].any() or V[EG:EG + 14, b0:b1 + 1, a0:a1 + 1].any(): continue
            for t in (-3, 3): q(X_ + (0 if quer else t), EG, Z_ + (t if quer else 0), X_ + (0 if quer else t), EG + 4, Z_ + (t if quer else 0), 'polished_deepslate')
            q(a0, EG + 5, b0, a1, EG + 11, b1, 'black_concrete'); huelle(a0, EG + 5, b0, a1, EG + 5, b1, 'polished_blackstone')
            for f in (('west', 'east') if quer else ('north', 'south')): schirm(a0 + (0 if quer else 1), b0 + (1 if quer else 0), EG + 5.7, 9, 5.06, f, 10 + n % 8 if n % 3 else n // 3 % 2); n += 1
            orte.append((X_, Z_))
    m = len(orte); gross = 0
    dicht = np.array([voll(b) for b in PAL] + [False] * 4000); ist = lambda y0, y1, z0, z1, x0, x1: dicht[V[y0:y1, z0:z1, x0:x1]]
    for d_, b, h, y0, zahl, was in ((55, 9, 5, EG + 6, 26, 'gross'), (50, 5, 3, EG + 5, 22, 'gross'), (34, 2, 3, EG + 1, 46, 'plakat')):       # große Schirme über den Läden, Plakate auf Augenhöhe
        orte2 = orte if was == 'gross' else []; k = 0; hs = list(haeuser); r.shuffle(hs)
        for x0, z0, x1, z1 in hs * (1 if was == 'gross' else 3):
            if k >= zahl: break
            fertig = False
            for f in r.sample(list(RI), 4):
                quer = f in ('north', 'south'); dx, dz = RI[f]; lo_, hi = (x0, x1) if quer else (z0, z1)
                for t in range(lo_ + 1, hi - b):
                    for tief in range(3, -4, -1):
                        wx, wz = (t, (z0 if f == 'north' else z1) - tief * dz) if quer else ((x0 if f == 'west' else x1) - tief * dx, t); bb, tt = (b, 1) if quer else (1, b)
                        if not (6 < wx < SX - 20 and 6 < wz < SZ - 20): continue
                        W = ist(y0, y0 + h, wz, wz + tt, wx, wx + bb); 
                        if W.mean() < (.5 if was == 'gross' else .99): continue
                        frei = True
                        for e in range(2 if was == 'gross' else 1, 4): frei = frei and (V[y0:y0 + h, wz + dz * e:wz + dz * e + tt, wx + dx * e:wx + dx * e + bb] > 0).mean() < .04
                        if not frei or not any(geh[wz + dz * e, wx + dx * e] or stra[wz + dz * e, wx + dx * e] for e in range(2, 12)): continue
                        if any(math.hypot(wx - a_, wz - b_) < d_ for a_, b_ in orte2): continue
                        kasten(wx, wz, y0, b, h, f, k // 2 % 2 if k % 2 == 0 else 10 + k * 3 % 8) if was == 'gross' else schirm(wx + .05 * quer, wz + .05 * (not quer), y0 + .1, 1.9, 2.8, f, 40 + k % 9); orte2.append((wx, wz)); k += 1; fertig = True; break
                    if fertig: break
                if fertig: break
        if was == 'gross': gross += k
        else: print(m, 'Tafeln', gross, 'große Bildschirme', k, 'Plakate')

def turm(a0, b0, a1, b1):
    """riesige Bildschirme an drei Seiten des Senders"""
    y = EG + 24; m = (a0 + a1 + 1) / 2; n = (b0 + b1 + 1) / 2
    for f in ('south', 'west', 'east'):
        if f == 'south': kasten(int(m) - 11, b1 + 1, y, 23, 13, f, 0)
        else: kasten((a0 - 1 if f == 'west' else a1 + 1), int(n) - 11, y, 23, 13, f, 1)

# ── Drehorte ──
def drehorte(orte, stra, zen):
    r = random.Random(4); F = lambda n, f: f'clutch:{n}[facing={f}]'; fest_ = lambda x, z: voll(g(x, B0, z))
    mx, z1 = zen; c = mx + .5                                                      # roter Teppich vor CLUTCH TV mit Fans auf beiden Seiten
    for z in range(z1 + 6, z1 + 17):
        for x, sx_ in ((mx - 5, -1), (mx + 6, 1)): s(x, EG, z, F('absperrung', 'east' if sx_ < 0 else 'west')); z % 2 == 0 and DREH.append([x + .5 + sx_ * 1.3, EG, z + .5, 270 if sx_ < 0 else 90, 10])
    q(mx - 1, EG, z1 + 1, mx + 2, EG, z1 + 20, 'red_carpet'); s(mx - 3, EG, z1 + 18, F('filmkamera', 'north')); s(mx + 4, EG, z1 + 18, F('scheinwerfer', 'north')); s(mx - 4, EG, z1 + 4, F('scheinwerfer', 'south')); DREH.extend([[mx + 3.5, EG, z1 + 16.5, 180, 0], [mx - 1.5, EG, z1 + 17.5, 200, 2]])
    k = 0
    for name, cx, cz in orte:
        best = None
        for v in range(900):
            d = 8 + v / 9; w = v * 2.399; x, z = int(cx + math.cos(w) * d), int(cz + math.sin(w) * d)
            if not (60 < x < SX - 60 and 60 < z < SZ - 60) or stra[z - 5:z + 6, x - 5:x + 6].any() or V[EG:EG + 6, z - 5:z + 6, x - 5:x + 6].any() or not all(fest_(x + i, z + j) for i in (-5, 0, 5) for j in (-5, 0, 5)): continue
            best = (x, z); break
        if not best: print('kein Drehort bei', name); continue
        x, z = best; q(x - 3, EG, z - 3, x + 3, EG, z - 2, None); s(x - 1, EG, z + 3, F('filmkamera', 'north')); s(x - 4, EG, z + 1, F('scheinwerfer', 'north')); s(x + 4, EG, z + 1, F('scheinwerfer', 'north')); s(x + 2, EG, z + 4, F('regiestuhl', 'north')); s(x + 3, EG, z + 4, F('regiestuhl', 'north')); s(x + 4, EG, z + 4, F('kiste_metall', 'north')); s(x + 4, EG + 1, z + 4, F('monitor', 'south')); s(x - 3, EG, z + 4, F('kabel', 'north')); s(x - 2, EG, z + 4, F('kabel', 'north')); s(x, EG, z + 4, F('kabel', 'east'))
        q(x - 3, EG, z - 4, x + 3, EG + 3, z - 4, 'lime_wool'); [q(x + i, EG, z - 4, x + i, EG + 4, z - 4, 'polished_blackstone_wall') for i in (-4, 4)]; q(x - 2, B0, z - 3, x + 2, B0, z + 1, 'black_concrete')
        for i in (-5, 5): [s(x + i, EG, z + j, F('absperrung', 'east' if i < 0 else 'west')) for j in range(-2, 4)]
        DREH.extend([[x + .5, EG, z + 2.5, 180, 0], [x + 3.4, EG, z + .5, 130, 1], [x + 1.8, EG, z + 3.2, 180, 2], [x - .8, EG, z - 1.5, 290, 3], [x + 1.4, EG, z - 1, 110, 3], [x - 5.9, EG, z + 1.5, 270, 10], [x + 6.9, EG, z + 2.5, 90, 10]]); k += 1
    print(k + 1, 'Drehorte')
