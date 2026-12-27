"""Möbel der begehbaren Häuser: übersetzt die Einrichtung des Browserspiels in Blöcke."""
from bau import *
DIR = {'n': ('south', (1, 0), (0, 1)), 's': ('north', (1, 0), (0, -1)), 'w': ('east', (0, 1), (1, 0)), 'o': ('west', (0, 1), (-1, 0))}
SCHILD = ['red_concrete', 'blue_concrete', 'yellow_concrete', 'green_concrete', 'orange_concrete', 'cyan_concrete', 'white_concrete', 'light_blue_concrete', 'lime_concrete']
def moebel(K, k, X, Z, lo, hi, m, r):
    l, voll_art, x, y, w, n, d = m[:7]; art, _, nr_ = voll_art.partition(':'); nr_ = int(nr_ or 0)
    f, du, dv = DIR[w]; y0 = OG if l else EG; D = max(d, 1); quer = w in 'ns'; w0, h0 = (n, D) if quer else (D, n)
    L_ = hi if l else lo; zeichen = lambda a_, b_: L_[b_][a_] if 0 <= b_ < len(L_) and 0 <= a_ < len(L_[b_]) else '#'
    if d and any(zeichen(a_, b_) in '#DW:123456789' for a_ in range(x, x + w0) for b_ in range(y, y + h0)): return
    ox = X(x + w0 - 1) + 1 if w == 'o' else X(x); oz = Z(y + h0 - 1) + 1 if w == 's' else Z(y); L, T = n * 2, D * 2; H = GEG[f]; ax, qx = ('x', 'z') if quer else ('z', 'x')
    # u läuft an der Wand entlang, v von der Wand weg, h nach oben; f zeigt in den Raum, H zur Wand
    pos = lambda u, v: (ox + du[0] * u + dv[0] * v, oz + du[1] * u + dv[1] * v)
    def P(u, v, h, b): x_, z_ = pos(u, v); s(x_, y0 + h, z_, b)
    def A(u, v, h, b): x_, z_ = pos(u, v); a(x_, y0 + h, z_, b)
    G = lambda u, v, h: g(pos(u, v)[0], y0 + h, pos(u, v)[1]); Q = lambda u0, u1, v0, v1, h0_, h1, b: [P(u, v, h, ruf(b)) for u in range(u0, u1 + 1) for v in range(v0, v1 + 1) for h in range(h0_, h1 + 1)]
    li, re = ('west', 'east') if quer else ('north', 'south'); alt = K.get('alt') or K.get('verfallen'); holz = 'spruce' if alt else r.choice(['dark_oak', 'spruce', 'oak'])
    C = lambda n, f_=None: f'clutch:{n}[facing={f_ or f}]'; hol = {'dark_oak': 'dunkel', 'spruce': 'holz', 'oak': 'hell'}[holz]; polster = r.choice(['rot', 'blau', 'petrol', 'senf', 'grau', 'leder']); rn = lambda *l: C(r.choice(l))
    klein = lambda: rn('pflanze_klein', 'tasse', 'buchstapel', 'tischlampe', 'papiere') if not alt else r.choice(['candle[candles=2,lit=true]', C('papiere'), 'air'])
    if art in ('kueche', 'ofen'):
        ku = 'kueche' if alt or (x + y) % 2 else 'kuechedunkel'
        for u in range(L):
            if u == L - 1 and L > 2: P(u, 0, 0, C('kuehlschrank_unten')); P(u, 0, 1, C('kuehlschrank_oben')); continue
            P(u, 0, 0, C({1: 'kueche_spuele', 2: 'kueche_herd'}.get(u % 5, ku + '_schrank'))); P(u, 0, 2, C('dunstabzug' if u % 5 == 2 else ku + '_haenge'))
            if u % 5 not in (1, 2): P(u, 0, 1, rn('kaffeemaschine', 'mikrowelle', 'obstschale', 'tasse', 'pflanze_klein') if r.random() < .75 else 'air')
    elif art == 'kochinsel':
        for u in range(L):
            for v in range(T): P(u, v, 0, C('kueche_herd' if u in (1, 2) and v == T - 1 else 'kueche_schrank', f if v >= T // 2 else H))
        P(0, 0, 1, C('obstschale')); P(L - 1, T - 1, 1, klein()); [P(u, -1, 0, C('hocker')) for u in range(0, L, 2) if leer(*(lambda p: (p[0], y0, p[1]))(pos(u, -1)))]
    elif art == 'theke':
        v = min(1, T - 1)
        for u in range(L): P(u, v, 0, C('theke')); P(u, v, 1, C('kasse') if u == L // 2 else rn('tasse', 'papiere', 'pflanze_klein', 'obstschale') if u % 3 == 0 else 'air'); A(u, v + 1, 0, C('hocker')) if u % 2 else 0
    elif art == 'bistro': P(1, 0, 0, C('tisch_' + hol)); P(1, 0, 1, klein()); P(0, 0, 0, C('stuhl_' + hol, re)); P(2, 0, 0, C('stuhl_' + hol, li))
    elif art == 'werktisch': [P(u, 0, 0, C('werkbank')) for u in range(L)]
    elif art == 'werkinsel': [P(u, v, 0, C('werkbank' if 0 else 'tisch_holz')) for u in range(L) for v in range(T)]; P(0, 0, 1, C('kiste_metall')); P(L - 1, T - 1, 1, C('tischlampe'))
    elif art in ('schreibtisch', 'regie', 'spiegel', 'labortisch', 'packtisch', 'falttisch'):
        if art == 'schreibtisch':
            for u in range(L): P(u, 0, 0, C('schreibtisch_fach' if u % 2 == 0 else 'schreibtisch')); P(u, 0, 1, C('monitor') if u % 3 == 1 and not alt else rn('papiere', 'telefon', 'tasse', 'buchstapel', 'laptop', 'tischlampe') if not alt else C('papiere')); u % 3 == 1 and P(u, 1, 0, C('buerostuhl', H))
        elif art == 'regie':
            for u in range(L): P(u, 0, 0, C('schreibtisch')); P(u, 0, 1, C('monitor')); P(u, 0, 2, C('kamerawand')); u % 2 and T > 1 and P(u, 1, 0, C('buerostuhl', H))
        elif art == 'spiegel':
            for u in range(L): P(u, 0, 0, C('schreibtisch_fach')); P(u, 0, 1, C('spiegel')); u % 2 and P(u, 2 if T > 2 else 1, 0, C('hocker'))
        elif art == 'labortisch':
            for u in range(L): P(u, 0, 0, C('labortisch')); P(u, 0, 1, [C('mikroskop'), 'air', C('glaeser'), C('papiere'), C('glaeser'), C('monitor')][(u + x) % 6]); min(T, 2) > 1 and P(u, 1, 0, 'air')
        elif art == 'packtisch':
            for u in range(L): P(u, 0, 0, C('tisch_holz' if u % 2 == 0 else 'tischmitte_holz')); P(u, 0, 1, [C('karton'), 'air', C('papiere'), C('karton')][(u + y) % 4])
        else:
            for u in range(L): P(u, 0, 0, C('tisch_hell' if u % 2 == 0 else 'tischmitte_hell')); P(u, 0, 1, C('waeschestapel') if u % 2 else C('waeschekorb') if u % 4 == 0 else 'air')
    elif art in ('tisch', 'konferenz'):
        a0, a1, b0, b1 = 1, L - 2, 1, T - 2
        for u in range(a0, a1 + 1):
            for v in range(b0, b1 + 1): P(u, v, 0, C('tisch_' + hol if (u + v) % 2 == 0 or (a1 - a0) * (b1 - b0) < 2 else 'tischmitte_' + hol))
            P(u, 0, 0, C('stuhl_' + hol if art == 'tisch' else 'buerostuhl', f)); P(u, T - 1, 0, C('stuhl_' + hol if art == 'tisch' else 'buerostuhl', H))
            if art == 'konferenz': P(u, b0 if u % 2 else b1, 1, rn('papiere', 'laptop', 'tasse'))
        P((a0 + a1) // 2, (b0 + b1) // 2, 1, C('obstschale' if art == 'tisch' else 'pflanze_klein') if not alt else 'candle[candles=3,lit=true]')
    elif art == 'lounge':
        te = r.choice(['rot', 'blau', 'grau']); [P(u, v, 0, C('teppich_' + te)) for u in range(L) for v in range(T)]
        for u in range(1, L - 1): P(u, 0, 0, C(f"sofa_{'rechts' if u == 1 else 'links' if u == L - 2 else 'mitte'}_{polster}" if f in ('north', 'west') else f"sofa_{'links' if u == 1 else 'rechts' if u == L - 2 else 'mitte'}_{polster}"))
        for u in range(1, L - 1, 3): P(u, T - 1, 0, C('sessel_' + polster, H))
        [P(u, 2, 0, C('couchtisch_' + hol)) for u in range(2, L - 2)] if T > 3 else 0; P(0, 0, 0, C('pflanze_gross')); P(L - 1, 0, 0, C('stehlampe_unten')); P(L - 1, 0, 1, C('stehlampe_oben'))
    elif art in ('sofa', 'couch', 'sessel', 'bank'):
        if art == 'bank': [P(u, 0, 0, C('wartebank' if k in ('de_bank', 'de_bahnhof', 'de_klinik') else 'bank_holz')) for u in range(L)]
        elif art == 'sessel': P(0, 0, 0, C('sessel_' + polster)); L > 1 and (P(1, 0, 0, C('stehlampe_unten')), P(1, 0, 1, C('stehlampe_oben')))
        else:
            seite = ('rechts', 'links') if f in ('north', 'west') else ('links', 'rechts')
            for u in range(L): P(u, 0, 0, C(f"sofa_{seite[0] if u == 0 else seite[1] if u == L - 1 else 'mitte'}_{polster}"))
            if T > 2 and L > 2 and all(leer(pos(u, 2)[0], y0, pos(u, 2)[1]) for u in range(L)): [P(u, 2, 0, C('couchtisch_' + hol)) for u in range(1, L - 1)]
    elif art == 'bett':
        c = r.choice(['rot', 'blau', 'gruen', 'senf', 'rosa']) if not alt else 'grau'
        for u in (0, 1): P(u, 0, 0, C('bett_kopf_' + c)); P(u, 1, 0, C('bett_fuss_' + c))
        P(2, 0, 0, C('nachttisch')); [A(u, 2, 0, C('teppich_' + r.choice(['rot', 'blau']))) for u in range(L)] if T > 2 else 0
    elif art == 'matratze': P(0, 0, 0, C('matratze')); P(L - 1, 0, 0, 'candle[candles=2,lit=true]')
    elif art == 'liege': P(0, 0, 0, C('liege_kopf')); P(0, 1, 0, C('liege_fuss')); P(1, 0, 0, C('infusion_unten')); P(1, 0, 1, C('infusion_oben'))
    elif art == 'kommode': [P(u, 0, 0, C('kommode')) for u in range(min(L, 2))]; P(0, 0, 1, C('fernseher') if (x + y) % 3 == 0 and not alt else klein())
    elif art == 'schrank':
        w_ = 'weiss' if (x + y) % 3 == 0 else 'holz'
        for u in range(L): P(u, 0, 0, C('schrank_unten_' + w_)); P(u, 0, 1, C('schrank_oben_' + w_))
    elif art == 'kleider': [P(u, 0, 0, C('kleiderstange')) for u in range(L)]
    elif art in ('buecher', 'regal', 'lagerregal'):
        hoch = 2 if art == 'buecher' else 3 if art == 'lagerregal' else 5; n_ = 'buecher' if art == 'buecher' else 'lager'
        for u in range(L):
            for v in range(1 if art != 'regal' else T): [P(u, v, h, C('regal_' + ('akten' if art == 'buecher' and k in ('de_bank', 'de_labor', 'sender') else n_), f if v % 2 == 0 or art != 'regal' else H)) for h in range(hoch)]
    elif art == 'buchinsel': [P(u, v, h, C('regal_buecher', H if v == 0 else f)) for u in range(L) for v in (0, 1) for h in (0, 1)]
    elif art in ('wand', 'paravent'):
        for u in range(L): [P(u, 0, h, ('stripped_dark_oak_log[axis=y]' if u % 3 == 0 else 'white_wool') if art == 'paravent' else 'birch_planks' if h else 'dark_oak_planks') for h in range(4 if art == 'wand' else 2)]
    elif art in ('brote', 'saecke'):
        for u in range(L): P(u, 0, 0, C('regal_ware' if art == 'brote' else 'kiste_holz')); P(u, 0, 1, C('regal_ware') if art == 'brote' else C('karton') if u % 3 == 0 else 'air')
    elif art in ('stoffe', 'webstuhl'):
        for u in range(L): P(u, 0, 0, C('kleiderstange' if art == 'webstuhl' and u % 2 else 'regal_ware')); u % 3 != 1 and P(u, 0, 1, C('waeschestapel'))
    elif art == 'kamin':
        for u in range(L): [P(u, 0, h, 'bricks' if h < 2 else 'stone_bricks') for h in range(4)]; P(u, 1, 1, 'stone_brick_slab[type=top]') if u in (0, L - 1) else P(u, 0, 0, f'campfire[lit=true,facing={f}]')
        for u in (0, L - 1): P(u, 1, 0, 'stone_brick_wall'); P(u, 1, 1, 'lantern')
        P(1, 0, 1, f'stone_brick_stairs[facing={H},half=top]'); P(2, 0, 1, f'stone_brick_stairs[facing={H},half=top]')
    elif art in ('pflanze', 'kuebel', 'beet'):
        if art == 'beet': Q(0, L - 1, 0, T - 1, 0, 0, 'moss_block'); [P(u, v, 1, r.choice(['flowering_azalea', 'fern', 'oxeye_daisy', 'azalea', 'poppy'])) for u in range(L) for v in range(T)]
        else: [P(u, 0, 0, rn('pflanze_gross', 'pflanze_busch') if not alt else 'dead_bush' if 0 else C('karton')) for u in range(0, L if art == 'kuebel' else 1, 2)]
    elif art == 'case': [P(u, 0, 0, C('kiste_metall')) for u in range(L)]
    elif art == 'rack': [P(u, 0, h, C('server_rack')) for u in range(L) for h in (0, 1)]
    elif art == 'tresor': [P(u, 0, h, C('tresor')) for u in range(min(L, 2)) for h in (0, 1)]
    elif art == 'schliess': [P(u, 0, h, C('schliessfach')) for u in range(L) for h in range(3)]
    elif art == 'spinde': [(P(u, 0, 0, C('spind_unten')), P(u, 0, 1, C('spind_oben'))) for u in range(L)]
    elif art == 'automat':
        for u in range(L): n_ = 'geldautomat' if k == 'de_bank' else ('getraenke', 'snack', 'fahrkarten' if k == 'de_bahnhof' else 'getraenke')[u % 3]; P(u, 0, 0, C(n_ + '_unten')); P(u, 0, 1, C(n_ + '_oben'))
    elif art == 'monitore':
        for u in range(L): P(u, 0, 0, C('schreibtisch')); P(u, 0, 1, C('kamerawand' if not alt else 'regal_akten')); P(u, 0, 2, C('kamerawand')) if not alt else 0
    elif art == 'vitrine': [P(u, 0, 0, C('vitrine')) for u in range(L)]
    elif art in ('faesser', 'palette', 'koffer'):
        for u in range(L):
            for v in range(T if art != 'koffer' else 1):
                if art == 'faesser': P(u, v, 0, rn('fass_blau', 'fass_rot', 'fass_blau')); r.random() < .3 and P(u, v, 1, rn('fass_blau', 'fass_rot'))
                elif art == 'koffer': P(u, v, 0, rn('kiste_metall', 'karton', 'kartonstapel'))
                else: P(u, v, 0, rn('palette_voll', 'palette_voll', 'palette', 'kiste_holz')); G(u, v, 0).find('kiste_holz') > 0 and r.random() < .6 and P(u, v, 1, rn('kiste_holz', 'karton'))
    elif art in ('leuchte', 'stehlampe'): P(0, 0, 0, C('stehlampe_unten')); P(0, 0, 1, C('stehlampe_oben') if not alt else 'lantern')
    elif art == 'mast': [P(0, 0, h, 'polished_blackstone_wall') for h in range(5)]; P(0, 0, 5, 'sea_lantern')
    elif art == 'kamera': P(0, 0, 0, 'dark_oak_fence'); P(0, 0, 1, f'observer[facing={H}]')
    elif art == 'cam': A(0, 0, 3, f'observer[facing={H}]')
    elif art == 'saeule':
        oben = next((h for h in range(3, 14) if voll(G(0, 0, h))), 4); inn = K['haus'] and voll(G(0, 0, oben))
        for h in range(oben if inn else 4): P(0, 0, h, 'quartz_pillar[axis=y]' if k in ('de_bank', 'de_villa', 'de_bahnhof') else 'stone_brick_wall')
        for u, v, q_ in ((1, 0, li), (-1, 0, re), (0, 1, H), (0, -1, f)):
            A(u, v, 0, f'quartz_stairs[facing={q_}]' if k in ('de_bank', 'de_villa', 'de_bahnhof') else 'air'); inn and k in ('de_bank', 'de_villa', 'de_bahnhof') and A(u, v, oben - 1, f'quartz_stairs[facing={q_},half=top]')
    elif art == 'statue':
        c = r.choice(['smooth_quartz', 'waxed_oxidized_copper', 'polished_deepslate']); P(0, 0, 0, 'chiseled_quartz_block' if c == 'smooth_quartz' else 'chiseled_stone_bricks'); P(0, 0, 1, 'quartz_pillar[axis=y]' if c == 'smooth_quartz' else c); P(0, 0, 2, 'skeleton_skull' if 0 else 'end_rod[facing=up]')
    elif art == 'teppich': c = r.choice(['rot', 'blau', 'grau']); [A(u, v, 0, C('teppich_' + c)) for u in range(L) for v in range(4)]
    elif art == 'bild': [voll(G(u, -1, 1)) and A(u, 0, 1, C(f'bild_{(x + y + u) % 4}')) for u in range(0, min(L, 3), 2)]
    elif art == 'marke': A(0, 0, 2, f'{r.choice(WOLLE)}_wall_banner[facing={f}]')
    elif art == 'schild':
        for u in range(L): voll(G(u, -1, 3)) and (P(u, -1, 3, SCHILD[nr_ % 9]), P(u, -1, 2, SCHILD[nr_ % 9] if u % 2 else 'white_concrete') if voll(G(u, -1, 2)) else 0)
    elif art == 'spur':
        for u in range(L):
            for v in range(3): r.random() < .45 and voll(G(u, v, -1)) and G(u, v, -1) not in ('grass_block',) and P(u, v, -1, ['red_terracotta', 'brown_terracotta', 'packed_mud', 'gray_concrete_powder'][nr_ % 4])
    elif art in ('pfuetze', 'bewuchs'):
        for u in range(L):
            for v in range(3):
                if r.random() < .6 and voll(G(u, v, -1)): P(u, v, -1, 'moss_block' if art == 'bewuchs' else 'light_blue_glazed_terracotta' if 0 else 'cyan_terracotta'); art == 'bewuchs' and A(u, v, 0, r.choice(['short_grass', 'fern', 'moss_carpet', 'azalea', 'flowering_azalea', 'short_grass']))
        art == 'bewuchs' and [A(u, 0, h, f'vine[{H}=true]') for u in range(L) for h in range(4) if voll(G(u, -1, h)) and r.random() < .7]
    elif art == 'birke': xx, zz = pos(0, 0); baum(xx, zz, 'birke', r, y0)
    elif art == 'truemmer': [P(u, v, h, r.choice(['cobblestone', 'cracked_stone_bricks', 'cobblestone_slab[type=bottom]', 'gravel', 'tuff'])) for u in range(L) for v in range(T) for h in (0, 1) if r.random() < (.75 if h == 0 else .25) and (h == 0 or voll(G(u, v, 0)))]
    elif art == 'feuertonne': P(0, 0, 0, 'cauldron'); P(0, 0, 1, 'campfire[lit=true]'); P(1, 1, 0, 'spruce_log[axis=x]')
    elif art == 'wagen' or art == 'geldwagen': [P(u, 0, 0, C('waeschekorb' if art == 'wagen' else 'geldbuendel')) for u in range(L)]
    elif art in ('auto', 'wrack'):
        if quer: q(ox, y0, oz, ox + L - 1, y0 + 2, oz + T - 1, None)
        xx, zz = min(pos(0, 0)[0], pos(L - 1, T - 1)[0]), min(pos(0, 0)[1], pos(L - 1, T - 1)[1]); lang = (w0 >= h0); q(xx, y0, zz, xx + w0 * 2 - 1, y0 + 2, zz + h0 * 2 - 1, None); auto(xx + 1 if lang else xx, zz if lang else zz + 1, lang, r, None if art == 'auto' else 'brown'); 
        if art == 'wrack': efeu_ = [a(xx + r.randint(0, w0 * 2 - 1), y0 + 3, zz + r.randint(0, h0 * 2 - 1), 'moss_carpet') for _ in range(5) if 0]
    elif art == 'reifen': [P(u, 0, 0, C('reifenstapel')) for u in range(min(L, 2))]
    elif art == 'waschm': [(P(u, 0, 0, C('waschmaschine')), P(u, 0, 1, C('waschmaschine') if u % 4 < 2 else C('waeschestapel'))) for u in range(L)]
    elif art == 'leine':
        P(0, 0, 0, 'spruce_fence'); P(L - 1, 0, 0, 'spruce_fence'); P(0, 0, 1, 'spruce_fence'); P(L - 1, 0, 1, 'spruce_fence'); [P(u, 0, 2, f'chain[axis={ax}]') for u in range(L)]; [P(u, 0, 1, f'{WOLLE[(u * 2) % 7]}_stained_glass_pane') for u in range(1, L - 1) if u % 3]
    elif art == 'korb': [P(u, 0, 0, C('waeschekorb')) for u in range(0, L, 2)]
    elif art == 'kessel': Q(0, L - 1, 0, T - 1, 0, 2, 'waxed_copper_block'); P(0, T - 1, 0, 'blast_furnace[facing=%s,lit=%s]' % (f, str(not alt).lower())); P(1, 1, 3, 'waxed_cut_copper'); P(L - 1, T - 1, 1, 'iron_block')
    elif art == 'rohre': [A(u, 0, 3, f'lightning_rod[facing={re}]' if 0 else f'chain[axis={ax}]') for u in range(L)]; [A(u, 0, 2, 'waxed_weathered_cut_copper_slab[type=top]') for u in range(L)]
    elif art == 'kabel': [A(u, 0, 0, C('kabel')) for u in range(L) if r.random() < .8]
    elif art == 'klavier': [P(u, 0, 0, C('klavier')) for u in range(min(L, 2))]; P(0, 1, 0, C('hocker'))
    elif art == 'pultinsel': [P(u, v, 0, C('lagetisch')) for u in range(L) for v in range(T)]
    elif art == 'rollstuhl': P(0, 0, 0, C('rollstuhl'))
    elif art == 'tropf': P(0, 0, 0, C('infusion_unten')); P(0, 0, 1, C('infusion_oben'))
    elif art == 'vorhang': [A(u, 0, h, 'light_blue_stained_glass_pane') for u in range(L) for h in range(3) if u % 4 != 3]
    elif art == 'oplampe': P(1, 1, 2, C('oplampe')); P(1, 1, 3, 'chain'); P(1, 1, 0, C('liege_kopf')); P(1, 2, 0, C('liege_fuss')); P(0, 1, 0, C('labortisch')); P(0, 1, 1, C('glaeser'))
    elif art == 'roentgen': [A(u, 0, 1, C('roentgenbild')) for u in range(L)]
    elif art == 'kuehlfach': [P(u, 0, h, C('schliessfach' if 0 else 'spind_oben' if h else 'spind_unten')) for u in range(L) for h in range(2)]
    elif art == 'duschen': [P(u, 0, 0, C('dusche')) for u in range(0, L, 2)]; [P(u, 0, h, 'white_stained_glass_pane') for u in range(1, L, 2) for h in (0, 1)]
    elif art == 'startblock': [P(u, 0, 0, 'white_concrete') for u in range(0, L, 2)]
    elif art == 'sprungturm':
        [P(0, 0, h, 'white_concrete') for h in range(7)]; [P(1, 0, h, f'ladder[facing={re}]') for h in range(5)]; Q(0, 1, 0, 1, 3, 3, 'smooth_quartz_slab[type=top]'); P(1, 0, 3, f'ladder[facing={re}]'); [P(0, v, 3, 'light_blue_concrete') for v in range(0, 5)]
    elif art == 'container':
        c = WOLLE[nr_ % 10] + '_concrete'; Q(0, L - 1, 0, max(T, 4) - 1, 0, 3, c); hoch = 3
        for u in range(0, L, 2): [P(u, v, h, WOLLE[nr_ % 10] + '_terracotta') for v in range(max(T, 4)) for h in range(hoch)]
        for h in range(3): P(L - 1, 1, h, 'iron_block'); P(L - 1, 2, h, 'iron_block')
    elif art == 'sattel':
        c = WOLLE[nr_ % 10] + '_concrete'; Q(0, 3, 0, 5, 1, 5, 'white_concrete'); Q(0, 3, 0, 5, 3, 3, c); Q(0, 3, 0, 5, 0, 0, 'gray_concrete'); Q(0, 3, 7, T - 1, 0, 3, c); Q(0, 3, 6, 6, 0, 0, 'black_concrete'); Q(1, 2, T - 1, T - 1, 2, 3, 'gray_stained_glass'); [P(u, T - 1, 1, 'ochre_froglight') for u in (0, 3)]; [P(u, v, 0, 'black_concrete') for u in (0, 3) for v in (1, 3, 7)]
    elif art == 'stapler': P(0, 0, 0, 'yellow_concrete'); P(1, 0, 0, 'yellow_concrete'); P(0, 0, 1, 'iron_bars'); P(1, 0, 1, 'iron_bars'); P(0, 0, 2, 'yellow_concrete'); P(1, 0, 2, 'yellow_concrete'); P(0, 1, 0, 'iron_trapdoor[half=bottom,open=false]'); P(1, 1, 0, 'iron_trapdoor[half=bottom,open=false]')
    elif art == 'band': Q(0, L - 1, 0, T - 1, 0, 0, 'polished_blackstone_slab[type=top]'); [P(u, 0, 1, 'barrel[facing=up]') for u in range(1, L, 5)]; [P(u, v, 0, 'yellow_concrete') for u in range(0, L, 6) for v in (0, T - 1)]
    elif art == 'rolltor': [P(u, -1, h, 'iron_block' if h % 2 else 'light_gray_concrete') for u in range(L) for h in range(4) if voll(G(u, -1, h))]
    elif art == 'saege': Q(0, L - 1, 0, T - 1, 0, 0, 'spruce_planks'); P(L // 2, 1, 1, f'stonecutter[facing={f}]'); [P(u, 1, 1, f'stripped_spruce_log[axis={ax}]') for u in range(0, L // 2 - 1)]; P(L - 1, 0, 1, 'barrel[facing=up]')
    elif art == 'stamm': [P(u, v, h, f'spruce_log[axis={ax}]') for h in range(3) for v in range(h // 2, T - h // 2) for u in range(L) if h < T]
    elif art == 'hochsitz':
        for u in (0, 3): [P(u, v, h, 'spruce_fence') for v in (0, 3) for h in range(5)]
        Q(0, 3, 0, 3, 5, 5, 'spruce_planks'); [P(u, v, h, 'spruce_fence' if h == 6 else 'air') for u in range(4) for v in range(4) for h in (6,) if u in (0, 3) or v in (0, 3)]; [P(u, v, 7, 'spruce_fence') for u in (0, 3) for v in (0, 3)]; Q(-1, 4, -1, 4, 8, 8, 'spruce_slab[type=bottom]')
    elif art == 'rampe': Q(0, L - 1, 0, T - 1, 0, 0, 'spruce_planks'); [P(u, T - 1, 0, 'spruce_slab[type=bottom]') for u in range(L)]
    elif art == 'tankdach':
        for u in (1, L - 2): [P(u, 1, h, 'white_concrete') for h in range(6)]
        Q(-1, L, -1, 5, 6, 6, 'white_concrete'); [P(u, v, 6, 'red_concrete') for u in range(-1, L + 1) for v in (-1, 5)]; [P(u, 2, 6, 'sea_lantern') for u in range(2, L, 4)]
    elif art == 'zapf': [(P(u, 0, 0, 'red_concrete'), P(u, 0, 1, 'white_concrete'), P(u, 0, 2, 'polished_blackstone_slab[type=bottom]')) for u in range(0, L, 3)]
    elif art == 'gleis':
        for u in range(L): [P(u, v, -1, 'gravel') for v in range(0, 6)]; u % 2 == 0 and [P(u, v, -1, f'stripped_dark_oak_log[axis={qx}]') for v in range(1, 5)]; A(u, 1, 0, f"rail[shape={'east_west' if quer else 'north_south'}]") if 0 else [A(u, v, 0, 'air') for v in (1, 4)]
        for u in range(L): [P(u, v, -1, 'iron_block') for v in (1, 4)]
    elif art == 'kante': [P(u, 0, -1, 'yellow_concrete' if u % 2 else 'white_concrete') for u in range(L)]
    elif art == 'wagendach': [P(u, v, 5, 'light_gray_concrete') for u in range(L) for v in range(0, 6)] if 0 else None
    elif art == 'zug':
        Q(0, L - 1, 0, T - 1, 0, 0, 'red_concrete'); Q(0, L - 1, 0, T - 1, 1, 3, None)
        for u in range(L):
            for v in (0, T - 1): [P(u, v, h, 'red_concrete' if h == 3 else 'white_concrete' if u % 11 in (0, 1) else 'gray_stained_glass') for h in (1, 2, 3)]
            for v in range(1, T - 1): u in (0, L - 1) and [P(u, v, h, 'gray_stained_glass' if h == 2 else 'red_concrete') for h in (1, 2, 3)]; P(u, v, 4, 'light_gray_concrete')
            for v in (0, T - 1): P(u, v, 4, 'smooth_stone_slab[type=bottom]')
            u % 4 == 2 and P(u, 2, 3, 'sea_lantern')
        for u in (0, L - 1): P(u, 1, 1, 'ochre_froglight'); P(u, T - 2, 1, 'ochre_froglight')
    elif art == 'wagenende': pass
    else: [P(u, v, 0, C('kiste_holz')) for u in range(L) for v in range(T)]
