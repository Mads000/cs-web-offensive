"""Neue Häuser der Stadt: Wohnungen, Casino, Nachtclub mit Pool, Juwelier; dazu Baupläne und Grundstücke für den Gebietskampf."""
import random
from bau import *
SCHRIFT = dict(A=['###', '#.#', '###', '#.#', '#.#'], B=['##.', '#.#', '##.', '#.#', '##.'], C=['###', '#..', '#..', '#..', '###'], E=['###', '#..', '##.', '#..', '###'], I=['###', '.#.', '.#.', '.#.', '###'], J=['..#', '..#', '..#', '#.#', '###'], L=['#..', '#..', '#..', '#..', '###'], N=['###', '#.#', '#.#', '#.#', '#.#'], O=['###', '#.#', '#.#', '#.#', '###'], S=['###', '#..', '###', '..#', '###'], U=['#.#', '#.#', '#.#', '#.#', '###'], W=['#.#', '#.#', '###', '###', '#.#'])
def schrift(S, wort, y, b, grund=None, d=-1):
    """Leuchtschrift aus Blöcken vor einer Wand, von außen lesbar"""
    n = len(wort) * 4 - 1; t0 = (S.n - n) // 2
    if grund:
        for t in range(t0 - 1, t0 + n + 1):
            for k in range(-1, 6): S.s(t, d, y + k, grund)
    for i, c in enumerate(wort):
        for r in range(5):
            for k in range(3):
                if SCHRIFT[c][r][k] == '#': t = t0 + i * 4 + k; S.s(t if S.f in ('south', 'west') else S.n - 1 - t, d if not grund else d - 0, y + 4 - r, b)
def palme(x, z, h, y=EG):
    q(x, y, z, x, y + h - 1, z, 'jungle_log[axis=y]'); L = 'jungle_leaves[persistent=true]'; s(x, y + h, z, L)
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
        for k in range(1, 4 - (dx != 0 and dz != 0)): a(x + dx * k, y + h - (k == 3), z + dz * k, L)
def raum(x0, z0, x1, z1, h, wand, boden, decke, innen=None):
    """leerer Kasten: Boden, Wände außen und innen verschieden, Decke auf Höhe h"""
    q(x0, EG, z0, x1, EG + h + 8, z1, None); q(x0, B0, z0, x1, B0, z1, boden); huelle(x0, EG, z0, x1, EG + h, z1, wand)
    if innen: huelle(x0 + 1, EG, z0 + 1, x1 - 1, EG + h - 1, z1 - 1, innen)
    q(x0, EG + h, z0, x1, EG + h, z1, decke)
class In:
    """Innenraum von der Vorderseite aus gesehen: t quer, d in die Tiefe"""
    def __init__(self, f, x0, z0, x1, z1): self.S = Seite(f, x0, z0, x1, z1); self.f, self.i, self.n = self.S.f, self.S.i, self.S.n; self.T = (z1 - z0 if self.S.quer else x1 - x0) + 1; self.li, self.re = self.S.li, self.S.re; self.ax = self.S.ax
    def s(self, t, d, y, b): self.S.s(t, d, EG + y, b)
    def q(self, t0, d0, y0, t1, d1, y1, b):
        for t in range(t0, t1 + 1):
            for d in range(d0, d1 + 1):
                for y in range(y0, y1 + 1): self.S.s(t, d, EG + y, ruf(b))
    def m(self, t, d, y, n, f=None): self.s(t, d, y, f'clutch:{n}[facing={f or self.f}]')
    def p(self, t, d, y=0): x, z = self.S.p(t, d); return [x, EG + y, z]
    def yaw(self, f): return dict(south=0, west=90, north=180, east=270)[f]
    def kasten(self): x0, z0, x1, z1 = self.S.e; return [x0, z0, x1, z1]
def tuer2(R, t, holz='dark_oak', d=0):
    for k in (0, 1):
        R.q(t + k, 0, 0, t + k, 1, 2, None); R.s(t + k, d, 0, f"{holz}_door[half=lower,facing={R.i},hinge={'left' if (k == 0) == (R.f in ('north', 'east')) else 'right'}]"); R.s(t + k, d, 1, f"{holz}_door[half=upper,facing={R.i},hinge={'left' if (k == 0) == (R.f in ('north', 'east')) else 'right'}]"); R.s(t + k, d, 2, f'{holz}_slab[type=top]')
def fenster(R, seiten_, y, hoehe, abstand, glas, breite=2, ab=2):
    for S in seiten_:
        for t in range(ab, S.n - ab):
            if (t - ab) % abstand < breite and t < S.n - ab:
                for k in range(hoehe): S.s(t, 0, EG + y + k, glas); S.s(t, 1, EG + y + k, None)

# ── Wohnungen: Schale, Bad und Küche sind da, der Rest wird im Spiel eingerichtet ──
def wohnung(nr, f, x0, z0, x1, z1, preis, name):
    r = random.Random(nr + 90); R = In(f, x0, z0, x1, z1); n, T = R.n, R.T; hoch = (4, 9, 5)[nr]; m = n // 2 - 1
    wand, innen, boden, decke = [('white_terracotta', 'calcite', 'oak_planks', 'spruce_planks'), ('bricks', 'light_gray_concrete', 'dark_oak_planks', 'smooth_stone'), ('white_concrete', 'smooth_quartz', 'birch_planks', 'white_concrete')][nr]
    raum(x0, z0, x1, z1, hoch, wand, boden, decke, innen); S4 = seiten(x0, z0, x1, z1); tuer2(R, m, ('dark_oak', 'spruce', 'birch')[nr])
    if nr == 0:
        for S in S4:
            for t in range(S.n):
                if t % 5 == 0 or t == S.n - 1: [S.s(t, 0, EG + k, 'dark_oak_log[axis=y]') for k in range(4)]
                S.s(t, 0, EG + 4, f'dark_oak_log[axis={S.ax}]')
        fenster(R, [S for S in S4 if S.f != f], 1, 2, 5, 'glass_pane'); satteldach(x0, z0, x1, z1, EG + 5, 1 if x1 - x0 > z1 - z0 else 2, 'deepslate_tile', wand, False, 1, 'dark_oak', False)
    elif nr == 1:
        fenster(R, S4, 1, 3, 4, 'gray_stained_glass', 3); fenster(R, S4, 6, 2, 4, 'gray_stained_glass', 3); huelle(x0, EG + hoch + 1, z0, x1, EG + hoch + 1, z1, 'polished_blackstone'); klimageraet(x0 + 3, EG + hoch + 1, z0 + 3); wassertank(x1 - 6, EG + hoch + 1, z1 - 6); R.q(m - 1, 0, 0, m + 2, 1, 2, 'polished_blackstone'); tuer2(R, m, 'spruce')
        R.q(1, T - 7, 4, n - 2, T - 2, 4, 'dark_oak_planks'); [R.s(t, T - 7, 5, 'iron_bars') for t in range(1, n - 5)]                # Empore mit Treppe
        for k in range(5): R.q(n - 4, T - 12 + k, 0, n - 3, T - 12 + k, k - 1, 'dark_oak_planks'); R.q(n - 4, T - 12 + k, k, n - 3, T - 12 + k, k, f'dark_oak_stairs[facing={R.i}]')
    else:
        fenster(R, S4, 0, 4, 6, 'light_blue_stained_glass', 5); gesims(x0, z0, x1, z1, EG + hoch, 'smooth_quartz', 'smooth_quartz_slab[type=bottom]'); huelle(x0 + 6, EG + hoch + 1, z0 + 6, x1 - 6, EG + hoch + 2, z1 - 6, 'light_blue_stained_glass'); q(x0 + 6, EG + hoch + 3, z0 + 6, x1 - 6, EG + hoch + 3, z1 - 6, 'smooth_quartz'); q(x0 + 7, EG + hoch, z0 + 7, x1 - 7, EG + hoch + 2, z1 - 7, None)
        R.q(m - 1, 0, 0, m + 2, 1, 3, 'stripped_oak_wood'); tuer2(R, m, 'birch')
    # Bad hinten rechts, Küche hinten links
    b = 5; R.q(n - 2 - b, T - 6, 0, n - 2 - b, T - 2, 3, innen); R.q(n - 2 - b, T - 6, 0, n - 2, T - 6, 3, innen); R.q(n - 1 - b, T - 5, -1, n - 3, T - 3, -1, 'white_concrete'); R.q(n - 1 - b, T - 5, 0, n - 3, T - 3, 3, None); R.q(n - b, T - 6, 0, n - b, T - 6, 1, None)
    R.s(n - b, T - 6, 0, f'birch_door[half=lower,facing={R.i}]'); R.s(n - b, T - 6, 1, f'birch_door[half=upper,facing={R.i}]')
    R.m(n - 3, T - 3, 0, 'toilette'); R.m(n - 4, T - 3, 0, 'waschbecken'); R.m(n - 4, T - 3, 1, 'spiegel'); R.m(n - 3, T - 5, 0, 'dusche', R.li); R.m(n - 5, T - 4, 3, 'deckenlampe')
    ks = ['kuehlschrank_unten', 'kueche_schrank', 'kueche_spuele', 'kueche_herd', 'kueche_schrank'] if nr != 1 else ['kuehlschrank_unten', 'kuechedunkel_schrank', 'kueche_spuele', 'kueche_herd', 'kuechedunkel_schrank']
    for i, k in enumerate(ks): R.m(2 + i, T - 3, 0, k); R.m(2 + i, T - 3, 1 if i == 0 else 2, 'kuehlschrank_oben' if i == 0 else 'dunstabzug' if i == 3 else 'kuechedunkel_haenge' if nr == 1 else 'kueche_haenge')
    R.m(3, T - 3, 1, 'kaffeemaschine')
    # Planungstisch und Bett sind der Anfang
    y = 5 if nr == 1 else 0; tt = 3 if nr != 1 else 4; R.m(tt, 4, 0, 'lagetisch'); R.m(tt + 1, 4, 0, 'lagetisch'); R.m(tt, 4, 1, 'laptop')
    bt = n - 3 if nr != 1 else 3; bd = 4 if nr != 1 else T - 5; f1 = R.li if nr != 1 else R.f; R.m(bt, bd, y, f"bett_kopf_{('gruen', 'grau', 'blau')[nr]}", f1); x, _, z = R.p(bt, bd); dx, dz = RI[f1]; s(x + dx, EG + y, z + dz, f"clutch:bett_fuss_{('gruen', 'grau', 'blau')[nr]}[facing={f1}]")
    for t in range(4, n - 3, 5):
        for d in range(3, T - 7, 5): R.m(t, d, hoch - 1, 'deckenlampe' if nr != 1 else 'deckenlampe_kalt')
    if nr == 1: R.m(5, T - 5, 8, 'deckenlampe'); R.m(9, T - 5, 8, 'deckenlampe'); R.m(4, T - 5, 3, 'deckenlampe')
    # Waffenwand und Pokale: rechte und linke Innenwand
    wt = [[*R.p(n - 3, d, k), R.yaw(R.li)] for d in (7, 9, 11) for k in (1, 2, 3)] if T > 17 else [[*R.p(2, d, k), R.yaw(R.re)] for d in (6, 7, 8) for k in (1, 2, 3)]
    pk = [R.p(t, 2, 0) for t in ((2, 3, 4) if nr != 1 else (2, 3, 4))]
    for p in pk: s(p[0], p[1], p[2], f'clutch:kommode[facing={R.i}]')
    for d in (0,): R.m(m + 3, -1, 0, 'schild_kauf')
    R.q(m, -1, -1, m + 1, -2, -1, 'smooth_stone')
    for d in {7, 8, 9, 10, 11} if T > 17 else {6, 7, 8}:                                          # hinter den Waffen kein Fenster
        for k in (1, 2, 3): R.s(n - 2 if T > 17 else 1, d, k, innen); R.s(n - 1 if T > 17 else 0, d, k, wand)
    return dict(name=name, preis=preis, innen=innen, boden=boden, kasten=[*R.kasten(), EG - 1, EG + hoch], tuer=R.p(m, 3), yaw=R.yaw(R.i), schild=R.p(m + 3, -1), tisch=R.p(tt, 4), bett=R.p(bt, bd, y), wand=wt, pokale=[[p[0], p[1] + 1, p[2]] for p in pk], garage=R.p(m, -3))

# ── Casino ──
def casino(x0, z0, x1, z1):
    raum(x0, z0, x1, z1, 7, 'white_concrete', lambda: 'red_wool', 'spruce_planks', 'stripped_dark_oak_wood'); R = In('north', x0, z0, x1, z1); n, T = R.n, R.T; m = n // 2 - 1; r = random.Random(5)
    for t in range(1, n - 1):
        for d in range(1, T - 1):
            if (t + d) % 6 == 0 or (t - d) % 6 == 0: R.s(t, d, -1, 'orange_terracotta')
            if (t % 6, d % 6) == (3, 3): R.s(t, d, 7, 'ochre_froglight'); (t + d) % 12 or (R.s(t, d, 6, 'chain'), R.s(t, d, 5, 'clutch:tischlampe[facing=north]'))
        for d in (1, T - 2): R.s(t, d, 0, 'polished_blackstone'); R.s(t, d, 4, 'gold_block' if t % 5 else 'ochre_froglight'); R.s(t, d, 6, 'dark_oak_planks')
    for d in range(1, T - 1):
        for t in (1, n - 2): R.s(t, d, 0, 'polished_blackstone'); R.s(t, d, 4, 'gold_block' if d % 5 else 'ochre_froglight')
    for S in seiten(x0, z0, x1, z1):                                           # Fassade: weiß mit goldenen Pfeilern und Lichterkette
        for t in range(S.n):
            if t % 6 == 0 or t == S.n - 1: [S.a(t, -1, EG + k, 'quartz_pillar[axis=y]') for k in range(7)]; S.a(t, -1, EG + 7, 'gold_block')
            elif t % 6 in (2, 3, 4): [S.s(t, 0, EG + k, 'red_stained_glass') for k in (1, 2, 3)]
            S.a(t, -1, EG + 7, 'ochre_froglight' if t % 3 == 0 else 'smooth_quartz_stairs[facing=%s,half=top]' % S.i); S.s(t, 0, EG + 8, 'gold_block' if t % 2 else 'smooth_quartz')
    schrift(R.S, 'CASINO', EG + 10, 'ochre_froglight', 'red_concrete', 0)
    R.q(m - 1, -1, 0, m + 2, 1, 3, None); [R.q(t, 0, 0, t, 1, 3, 'gold_block') for t in (m - 2, m + 3)]; R.q(m - 1, 0, 4, m + 2, 1, 4, 'gold_block'); R.q(m - 1, -5, 0, m + 2, -1, 0, 'red_carpet'); R.q(m - 1, -5, -1, m + 2, -1, -1, 'smooth_quartz')
    for t in (m - 2, m + 3): palme(*[R.p(t, -4)[i] for i in (0, 2)], 5)
    aus = dict(automaten=[], roulette=[], karten=[], personal=[], gaeste=[])
    for d, f in ((6, R.f), (7, R.i), (12, R.f), (13, R.i), (18, R.f)):          # Automaten Rücken an Rücken
        for t in range(3, 11): 
            if t == 7: continue
            R.m(t, d, 0, 'automat_unten', f); R.m(t, d, 1, 'automat_oben', f); aus['automaten'].append(R.p(t, d)); dd = d + (-1 if f == R.f else 1); (t * 7 + d) % 3 or (R.m(t, dd, 0, 'hocker'), aus['gaeste'].append([*R.p(t, dd), R.yaw(GEG[f]), 1]) if (t + d) % 2 else None)
    for t in (14, 21):                                                          # Roulette: Kessel und Tableau
        for d in (7, 15): 
            R.m(t, d, 0, 'roulette_kessel', R.f); [R.m(t + k, d, 0, 'roulette_tisch', R.f) for k in (1, 2, 3)]; aus['roulette'].append(R.p(t + 1, d)); aus['personal'].append([*R.p(t, d + 1), R.yaw(R.f)]); aus['gaeste'].append([*R.p(t + 3, d - 1), R.yaw(R.i), 0])
            R.m(t + 1, d, 5, 'haengelampe'); R.m(t + 3, d, 5, 'haengelampe')
    for d in (6, 11, 16):                                                       # Kartentische
        for t in (29, 30, 31): R.m(t, d, 0, 'kartentisch', R.f)
        aus['karten'].append(R.p(30, d)); aus['personal'].append([*R.p(30, d + 1), R.yaw(R.f)]); [R.m(t, d - 1, 0, 'hocker') for t in (29, 31)]; aus['gaeste'].append([*R.p(31, d - 1), R.yaw(R.i), 1]); R.m(30, d, 5, 'haengelampe')
    for t in range(12, 27): R.m(t, T - 5, 0, 'theke', R.f); R.m(t, T - 3, 1, 'flaschenregal', R.f); R.m(t, T - 3, 2, 'flaschenregal', R.f); R.m(t, T - 3, 0, 'kueche_schrank', R.f); t % 3 or R.m(t, T - 6, 0, 'hocker'); t % 4 == 1 and R.m(t, T - 5, 1, 'cocktail')
    aus['personal'].append([*R.p(19, T - 4), R.yaw(R.f)]); aus['bar'] = R.p(19, T - 5); aus['gaeste'].append([*R.p(15, T - 6), R.yaw(R.i), 1]); aus['tuer'] = R.p(m, -3)
    for t, d in ((3, 2), (12, 2), (25, 2), (34, 2), (34, T - 3), (34, 13)): R.m(t, d, 0, 'pflanze_gross')
    for i in range(3): R.m(29 + i, T - 3, 0, f"sofa_{('links', 'mitte', 'rechts')[i] if R.f != 'north' else ('rechts', 'mitte', 'links')[i]}_leder", R.f)
    return aus

# ── Nachtclub mit Pool, Motto Poolparty ──
def club(x0, z0, x1, z1, xt):
    raum(x0, z0, x1, z1, 9, 'black_concrete', 'polished_blackstone', 'black_concrete', 'purple_terracotta'); R = In('west', x0, z0, x1, z1); n, T = R.n, R.T; m = n // 2 - 1
    for S in seiten(x0, z0, x1, z1):
        for t in range(S.n):
            for y, b in ((2, 'magenta_concrete'), (7, 'cyan_concrete')): S.s(t, 0, EG + y, b)
            if t % 7 == 0 or t == S.n - 1: [S.a(t, -1, EG + k, 'polished_blackstone') for k in range(10)]; S.s(t, -1, EG + 8, 'pearlescent_froglight')
    schrift(R.S, 'CLUB', EG + 10, 'pearlescent_froglight', 'black_concrete', 0); R.q(m - 1, -1, 0, m + 2, 1, 3, None); [R.q(t, 0, 0, t, 1, 3, 'pearlescent_froglight') for t in (m - 2, m + 3)]; R.q(m - 1, -4, 0, m + 2, -1, 0, 'magenta_carpet'); R.q(m - 1, -4, -1, m + 2, -1, -1, 'polished_blackstone')
    aus = dict(personal=[], gaeste=[], tanz=[], buehne=[], pool=[])
    for t in range(2, n - 2):                                                   # Decke mit Lichtpunkten
        for d in range(2, T - 2):
            if (t % 5, d % 5) == (2, 2): R.s(t, d, 9, 'pearlescent_froglight' if (t + d) % 2 else 'verdant_froglight')
    R.q(9, 9, -1, 22, 19, -1, lambda: 'clutch:tanzboden[facing=north]')
    for t, d in ((12, 12), (19, 12), (15, 15), (12, 17), (19, 17)): R.m(t, d, 8, 'discokugel')
    R.q(6, 23, 0, 25, T - 2, 0, 'dark_oak_planks'); R.q(6, 23, 0, 25, 23, 0, 'pearlescent_froglight')                                  # Bühne: Abendhimmel, Meer, Sonne
    for t in range(6, 26):
        for y in range(1, 9):
            e = (t - 15.5) ** 2 / 14 + (y - 3.4) ** 2 / 8; R.s(t, T - 2, y, 'blue_concrete' if y == 1 else 'light_blue_concrete' if y == 2 else 'ochre_froglight' if e < 1 else ['orange_concrete', 'orange_concrete', 'pink_concrete', 'magenta_concrete', 'purple_concrete', 'purple_concrete'][y - 3])
    for t in (8, 23): x, _, z = R.p(t, T - 4); palme(x, z, 4, EG + 1)
    for t, d in ((7, 24), (24, 24), (7, 27), (24, 27)): R.m(t, d, 1, 'schwimmreif' if t == 7 else 'wasserball')
    for i, (t, d) in enumerate(((11, 27), (13, 25), (15, 27), (17, 25), (19, 27))): aus['buehne'].append([*R.p(t, d, 1), R.yaw(R.f), i])
    for t in (5, 26): [R.m(t, 24, k, 'boxe') for k in (0, 1, 2)]
    for t in (2, 3, 4): R.q(t, 21, -1, t, 23, -1, 'pearlescent_froglight'); R.m(t, 21, 0, 'mischpult', R.f)
    aus['dj'] = [*R.p(3, 22), R.yaw(R.f)]; aus['pult'] = R.p(3, 21)
    for d in range(5, 20): R.m(n - 5, d, 0, 'theke', R.li); R.m(n - 3, d, 0, 'kueche_schrank', R.li); R.m(n - 3, d, 1, 'flaschenregal', R.li); R.m(n - 3, d, 2, 'flaschenregal', R.li); d % 3 or R.m(n - 6, d, 0, 'hocker'); d % 4 or R.m(n - 5, d, 1, 'cocktail'); d % 5 or R.m(n - 5, d, 5, 'haengelampe')
    aus['bar'] = R.p(n - 5, 12); aus['personal'] += [[*R.p(n - 4, 8), R.yaw(R.li)], [*R.p(n - 4, 15), R.yaw(R.li)]]; [aus['gaeste'].append([*R.p(n - 6, d), R.yaw(R.re), 1]) for d in (6, 12, 18)]
    R.q(2, 5, 0, 6, 18, 0, 'dark_oak_slab[type=bottom]')                                                                              # VIP: Podest mit Sofas
    for d in (6, 10, 14): [R.m(2, d + k, 0, 'sofa_mitte_rot', R.re) for k in (0, 1, 2)]; [R.q(2, d + k, -1, 2, d + k, -1, 'dark_oak_planks') for k in (0, 1, 2)]; R.m(4, d + 1, 0, 'couchtisch_dunkel'); 
    for d in range(5, 19): d in (11, 12) or R.s(6, d, 1, 'polished_blackstone_brick_wall') if d % 4 == 1 else None
    aus['vip'] = R.p(4, 11, 0); aus['gaeste'] += [[*R.p(2, 7), R.yaw(R.re), 1], [*R.p(2, 15), R.yaw(R.re), 1]]
    for t, d in ((10, 10), (13, 11), (17, 10), (21, 12), (11, 14), (14, 17), (18, 14), (20, 18), (16, 18)): aus['tanz'].append([*R.p(t, d), (t * 53 + d * 31) % 360])
    for t in (n - 5, n - 4, 2, 3): R.q(t, T - 2, 0, t, T - 1, 2, None)                                                                 # Ausgänge zum Pool
    # Terrasse
    q(x1 + 1, B0, z0, xt, B0, z1, lambda: 'smooth_sandstone'); q(x1 + 1, EG, z0, xt, EG + 12, z1, None)
    for S in (Seite('north', x1 + 1, z0, xt, z1), Seite('south', x1 + 1, z0, xt, z1), Seite('east', x1 + 1, z0, xt, z1)):
        for t in range(S.n): S.s(t, 0, EG, 'flowering_azalea_leaves[persistent=true]'); S.s(t, 0, EG + 1, 'azalea_leaves[persistent=true]'); t % 6 == 3 and (S.s(t, 0, EG + 1, 'spruce_fence'), S.s(t, 0, EG + 2, 'lantern'))
    px0, px1, pz0, pz1 = x1 + 8, xt - 5, z0 + 7, z1 - 7; q(px0 - 1, B0, pz0 - 1, px1 + 1, B0, pz1 + 1, 'white_concrete'); q(px0, B0 - 3, pz0, px1, B0 - 3, pz1, lambda: R_.choice(['light_blue_concrete', 'light_blue_concrete', 'cyan_concrete'])); huelle(px0 - 1, B0 - 3, pz0 - 1, px1 + 1, B0 - 1, pz1 + 1, 'light_blue_concrete'); q(px0, B0 - 2, pz0, px1, B0, pz1, 'water[level=0]')
    for z in (pz0 + 3, pz1 - 3): s(px0, B0 - 2, z, 'sea_lantern'); s(px1, B0 - 2, z, 'sea_lantern')
    for i in (0, 1): q(px0 + i, B0 - 2, pz0, px0 + i, B0 - 1 - i, pz0 + 2, 'white_concrete')                                            # Stufen ins Wasser
    for x, z, b in ((px0 + 4, pz0 + 5, 'schwimmreif'), (px0 + 7, pz0 + 11, 'schwimmreif'), (px0 + 2, pz1 - 2, 'wasserball'), (px1 - 1, pz0 + 2, 'schwimmreif')): s(x, EG, z, f'clutch:{b}[facing=north]')
    for i, z in enumerate(range(z0 + 5, z1 - 5, 4)):
        s(xt - 2, EG, z, 'clutch:sonnenliege_kopf[facing=west]'); s(xt - 3, EG, z, 'clutch:sonnenliege_fuss[facing=west]')
        if i % 2 == 0: s(xt - 2, EG, z + 2, 'clutch:sonnenschirm_unten[facing=north]'); s(xt - 2, EG + 1, z + 2, 'clutch:sonnenschirm_oben[facing=north]')
        if i % 3 != 1: aus['pool'].append([xt - 1.9, EG + .45, z + .5, 90, 2])
    for x, z in ((x1 + 3, z0 + 3), (xt - 3, z0 + 2), (xt - 3, z1 - 2), (x1 + 3, z1 - 9), (px0 + 6, z0 + 3)): palme(x, z, 6)
    for k in range(5): s(px0 + 3 + k, EG, z1 - 4, 'clutch:theke[facing=north]'); k % 2 or s(px0 + 3 + k, EG + 1, z1 - 4, 'clutch:cocktail[facing=north]'); a(px0 + 3 + k, EG + 3, z1 - 3, 'hay_block'); a(px0 + 3 + k, EG + 3, z1 - 4, 'hay_block'); 
    for k in (0, 4): q(px0 + 3 + k, EG + 1, z1 - 3, px0 + 3 + k, EG + 2, z1 - 3, 'bamboo_block[axis=y]')
    aus['personal'].append([px0 + 5, EG, z1 - 3, 180]); aus['pool'] += [[px0 + 4.5, EG, z1 - 5 + .3, 0, 0], [px0 + 7.5, EG, z1 - 5 + .3, 20, 0], [px0 - 2.5, EG, pz0 + 6.5, 270, 0], [px0 + 1.5, EG, pz0 - 2.5, 330, 0]]
    aus['pool'] += [[px0 + 4.5, B0 - .55, pz0 + 8.5, 200, 1], [px0 + 8.5, B0 - .55, pz0 + 6.5, 80, 1], [px0 + 6.5, B0 - .55, pz1 - 3.5, 300, 1], [px0 + 10.5, B0 - .55, pz1 - 6.5, 150, 1]]
    aus['tuer'] = R.p(m, -3); return aus
R_ = random.Random(8)

# ── Juwelier ──
def juwelier(f, x0, z0, x1, z1):
    raum(x0, z0, x1, z1, 5, 'smooth_quartz', 'polished_diorite', 'smooth_stone', 'light_gray_concrete'); R = In(f, x0, z0, x1, z1); n, T = R.n, R.T; m = n // 2 - 1; S4 = seiten(x0, z0, x1, z1)
    for S in S4:
        for t in range(S.n): S.s(t, 0, EG, 'polished_blackstone'); S.s(t, 0, EG + 5, 'gold_block' if t % 3 == 0 else 'polished_blackstone'); S.s(t, 0, EG + 6, 'polished_blackstone_slab[type=bottom]')
    for t in list(range(2, m - 1)) + list(range(m + 3, n - 2)): [R.q(t, 0, y, t, 0, y, 'light_blue_stained_glass') for y in (1, 2, 3)]; R.q(t, 1, 1, t, 1, 3, None); R.m(t, 1, 0, 'schmuckvitrine')
    tuer2(R, m, 'dark_oak'); schrift(R.S, 'JUWEL', EG + 7, 'ochre_froglight', 'polished_blackstone', 0) if n >= 21 else None
    R.q(1, T - 6, 0, n - 2, T - 6, 4, 'light_gray_concrete'); R.q(m + 3, T - 6, 0, m + 3, T - 6, 1, None); vit = []
    for d in (4, 6):
        for t in range(3, n - 3):
            if t not in (m, m + 1): R.m(t, d, 0, 'schmuckvitrine', R.f); (t % 2) or vit.append(R.p(t, d))
    for t in (4, n - 5): R.m(t, 5, 4, 'deckenlampe_kalt'); R.m(t, T - 4, 4, 'deckenlampe')
    R.m(m, T - 3, 0, 'tresor'); R.m(m + 1, T - 3, 0, 'tresor'); R.m(m, T - 3, 1, 'schliessfach'); R.m(m + 1, T - 3, 1, 'schliessfach'); R.m(3, T - 3, 0, 'schreibtisch'); R.m(3, T - 3, 1, 'laptop'); R.m(n - 3, T - 4, 1, 'schaltkasten', R.li); R.m(n - 3, 3, 0, 'pflanze_gross')
    return dict(tuer=R.p(m, 0), quer=R.S.quer, facing=R.i, vitrinen=vit, tresor=R.p(m, T - 4), alarm=R.p(n - 4, T - 4), wachen=[R.p(3, 3), R.p(n - 4, 8), R.p(4, T - 4)], verkauf=[*R.p(m + 2, 7), R.yaw(R.f)], vor=R.p(m, -5), kasten=R.kasten())

# ── Baupläne für den Gebietskampf ──
def plaene():
    """baut jeden Plan einmal auf freiem Boden auf, merkt ihn und räumt ihn wieder weg"""
    r = random.Random(12); aus = {}; X, Z = 60, 60; alt = V[:, Z - 4:Z + 26, X - 4:X + 26].copy()
    def nimm(n, g, h):
        t = V[B0:B0 + h, Z:Z + g, X:X + g]; pal = [int(i) for i in np.unique(t)]; aus[n] = dict(g=g, h=h, pal=[PAL[i] for i in pal], b=np.searchsorted(pal, t).ravel().tolist()); V[:, Z - 4:Z + 26, X - 4:X + 26] = alt
    def grund(g, b): q(X, B0, Z, X + g - 1, B0, Z + g - 1, b); q(X, EG, Z, X + g - 1, EG + 30, Z + g - 1, None)
    pf = mix('stone_bricks', 'andesite', 'stone_bricks', 'polished_andesite')
    grund(11, pf); x, z = X + 3, Z + 3                                         # 0 Wachturm
    for i, j in ((0, 0), (4, 0), (0, 4), (4, 4)): q(x + i, EG, z + j, x + i, EG + 11, z + j, 'stripped_spruce_log[axis=y]')
    q(x, EG + 8, z, x + 4, EG + 8, z + 4, 'spruce_planks'); huelle(x, EG + 9, z, x + 4, EG + 9, z + 4, 'clutch:sandsack[facing=north]'); q(x - 1, EG + 12, z - 1, x + 5, EG + 12, z + 5, 'spruce_slab[type=bottom]'); q(x + 2, EG, z, x + 2, EG + 8, z, 'spruce_planks'); q(x + 2, EG, z + 1, x + 2, EG + 8, z + 1, 'ladder[facing=south]'); s(x, EG + 10, z, 'stripped_spruce_log[axis=y]'); s(x + 2, EG + 11, z + 2, 'lantern[hanging=true]'); s(x + 4, EG + 10, z + 4, 'redstone_lamp[lit=true]')
    for i in (0, 4): [s(x + i, EG + k, z + 2, 'spruce_fence') for k in (3, 6)]; [s(x + 2, EG + k, z + 4, 'spruce_fence') for k in (3, 6)]
    nimm('turm', 11, 14)
    grund(11, 'smooth_stone'); huelle(X + 1, EG, Z + 1, X + 9, EG + 4, Z + 8, 'light_gray_concrete'); q(X + 1, EG + 5, Z + 1, X + 9, EG + 5, Z + 8, 'polished_deepslate'); q(X + 3, EG, Z + 8, X + 7, EG + 3, Z + 8, None); huelle(X + 1, EG + 4, Z + 1, X + 9, EG + 4, Z + 8, 'yellow_concrete')   # 1 Werkstatt
    for i in range(2, 9): s(X + i, EG, Z + 2, f"clutch:{'werkbank' if i % 3 else 'regal_lager'}[facing=south]"); s(X + i, EG + 1, Z + 2, 'clutch:regal_lager[facing=south]') if i % 3 == 0 else None
    for k in (4, 6): s(X + k, EG + 4, Z + 5, 'clutch:deckenlampe_kalt[facing=north]')
    s(X + 2, EG, Z + 5, 'clutch:reifenstapel[facing=east]'); s(X + 8, EG, Z + 5, 'clutch:fass_rot[facing=west]'); s(X + 1, EG + 2, Z + 5, 'light_blue_stained_glass'); s(X + 9, EG + 2, Z + 5, 'light_blue_stained_glass'); s(X + 9, EG, Z + 10, 'clutch:pylon[facing=north]'); s(X + 1, EG, Z + 10, 'clutch:pylon[facing=north]'); nimm('werkstatt', 11, 9)
    grund(11, pf); n = len(LAEDEN); markt(X + 1, Z + 1, X + 9, Z + 9, 'south', r); del LAEDEN[n:]; nimm('laden', 11, 12)                 # 2 Laden
    grund(11, pf)                                                              # 3 Mauer mit Sandsäcken und Tor
    for S in seiten(X, Z, X + 10, Z + 10):
        for t in range(11):
            if t in (4, 5, 6): continue
            S.s(t, 0, EG, 'polished_deepslate'); S.s(t, 0, EG + 1, 'polished_deepslate'); S.s(t, 0, EG + 2, 'iron_bars' if t % 5 else 'polished_deepslate'); t % 5 or S.s(t, 0, EG + 3, 'lantern'); t in (3, 7) and S.s(t, 2, EG, f'clutch:sandsack[facing={S.f}]')
    s(X + 5, EG, Z + 5, 'clutch:kiste_metall[facing=north]'); s(X + 4, EG, Z + 5, 'clutch:werkbank[facing=north]'); nimm('mauer', 11, 7)
    for i, (n, farbe_) in enumerate((('haus1', 'white_terracotta'), ('haus2', 'yellow_terracotta'))): grund(15, pf); fachwerk(X + 2, Z + 2, X + 12, Z + 12, 6.5, 'south', random.Random(40 + i), None, farbe_); nimm(n, 15, 30)   # 4, 5 Wohnhäuser zum Anbauen
    grund(15, 'smooth_stone'); hochhaus(X + 1, Z + 1, X + 13, Z + 13, 12, 'south', random.Random(44)); nimm('turmhaus', 15, 32)
    return aus

def grundstuecke(orte, belegt, stra, geh):
    """freie Plätze je Viertel: Posten für die Fahne, drei kleine Bauplätze und zwei zum Anbauen"""
    aus = []; hoch_frei = (V[EG:EG + 14] != 0).any(0); verboten = hoch_frei | stra | geh | belegt
    summe = np.pad(verboten.astype(int).cumsum(0).cumsum(1), ((1, 0), (1, 0))); voll_ = lambda x, z, g: summe[z + g, x + g] - summe[z, x + g] - summe[z + g, x] + summe[z, x]
    frei_ = lambda x, z, g: x >= M + 2 and z >= M + 2 and x + g < SX - M - 2 and z + g < SZ - M - 2 and voll_(x, z, g) == 0
    def sperren(x, z, g):
        nonlocal summe
        verboten[z:z + g, x:x + g] = True; summe = np.pad(verboten.astype(int).cumsum(0).cumsum(1), ((1, 0), (1, 0)))
    for k, name, cx, cz in orte:
        def suche(g, ab, bis):
            l = [((x - cx) ** 2 + (z - cz) ** 2, x, z) for x in range(cx - bis, cx + bis, 2) for z in range(cz - bis, cz + bis, 2) if ab * ab <= (x + g // 2 - cx) ** 2 + (z + g // 2 - cz) ** 2 and frei_(x, z, g)]; return min(l)[1:] if l else None
        p = suche(5, 0, 80); 
        if not p: print('kein Posten', name); continue
        sperren(*p, 5); klein, gross = [], []
        cx, cz = p[0] + 2, p[1] + 2
        for i in range(3):
            o = suche(13, 9, 110)
            if o: sperren(*o, 13); klein.append([o[0] + 1, o[1] + 1])
        for i in range(2):
            o = suche(17, 12, 150)
            if o: sperren(*o, 17); gross.append([o[0] + 1, o[1] + 1])
        x, z = p; q(x, B0, z, x + 4, B0, z + 4, 'polished_andesite'); huelle(x, B0, z, x + 4, B0, z + 4, 'polished_deepslate'); [s(x + 2, EG + y, z + 2, 'clutch:fahnenmast[facing=north]') for y in range(7)]; s(x, EG, z, 'clutch:kiste_metall[facing=south]'); s(x + 4, EG, z, 'clutch:sandsack[facing=south]')
        aus.append(dict(id=k, name=name, posten=[x + 2, EG, z + 2], klein=klein, gross=gross)); print(name, 'Posten', p, 'klein', len(klein), 'groß', len(gross))
    return aus
