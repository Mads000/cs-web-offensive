"""Möbel der begehbaren Häuser: übersetzt die Einrichtung des Browserspiels in Blöcke."""
from bau import *
DIR = {'n': ('south', (1, 0), (0, 1)), 's': ('north', (1, 0), (0, -1)), 'w': ('east', (0, 1), (1, 0)), 'o': ('west', (0, 1), (-1, 0))}
BETT = ['red', 'blue', 'green', 'white', 'cyan', 'gray', 'orange']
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
    klein = lambda: r.choice(['potted_fern', 'candle[candles=2,lit=true]', 'flower_pot', 'potted_azure_bluet', 'lantern', 'potted_dandelion'])
    if art in ('kueche', 'ofen'):
        for u in range(L):
            P(u, 0, 0, [f'smoker[facing={f},lit={str(not alt).lower()}]', f'barrel[facing={f}]', 'water_cauldron[level=3]', f'furnace[facing={f}]'][u % 4])
            if u % 4 in (1, 3): P(u, 0, 1, 'smooth_stone_slab[type=bottom]' if u % 4 == 1 else klein())
            P(u, 0, 2, f'barrel[facing={f}]' if u % 4 else f'polished_andesite_stairs[facing={H},half=top]'); u % 4 == 0 and A(u, 0, 3, 'andesite_wall')
        P(L - 1, 0, 0, 'iron_block'); P(L - 1, 0, 1, 'iron_block'); P(L - 1, 0, 2, 'iron_trapdoor[half=bottom,open=false]')
    elif art == 'kochinsel':
        Q(0, L - 1, 0, T - 1, 0, 0, 'smooth_quartz'); P(1, 1, 0, 'smoker[facing=%s]' % f); P(2, 1, 0, 'smoker[facing=%s]' % f); P(L - 2, 1, 0, 'water_cauldron[level=3]'); P(0, 0, 1, klein()); P(L - 1, T - 1, 1, 'cake')
    elif art == 'theke':
        for u in range(L): P(u, min(1, T - 1), 0, f'stripped_{holz}_wood'); P(u, min(1, T - 1), 1, f'{holz}_pressure_plate' if u % 3 else klein()); (u % 2) and zeichen(x, y) and P(u, 0, 0, f'barrel[facing={f}]')
        for u in range(0, L, 3): P(u, min(1, T - 1), 0, f'{holz}_planks')
    elif art == 'bistro':
        P(1, 0, 0, f'{holz}_fence'); P(1, 0, 1, f'{holz}_pressure_plate'); P(0, 0, 0, f'{holz}_stairs[facing={li}]'); P(2, 0, 0, f'{holz}_stairs[facing={re}]')
    elif art == 'werktisch':
        for u in range(L): P(u, 0, 0, ['crafting_table', 'smithing_table', 'fletching_table', 'cartography_table'][u % 4])
        P(0, 0, 1, 'stonecutter[facing=%s]' % f); P(L - 1, 0, 1, 'lantern')
    elif art == 'werkinsel': Q(0, L - 1, 0, T - 1, 0, 0, 'smithing_table'); P(0, 0, 1, 'anvil[facing=%s]' % f); P(L - 1, T - 1, 1, 'lantern')
    elif art in ('schreibtisch', 'regie', 'spiegel', 'labortisch', 'packtisch', 'falttisch'):
        pl = {'regie': 'polished_blackstone_slab', 'labortisch': 'smooth_quartz_slab', 'falttisch': 'birch_slab', 'packtisch': 'spruce_slab'}.get(art, f'{holz}_slab'); tief = min(T, 2) - 1
        for u in range(L): P(u, 0, 0, f'{pl}[type=top]'); tief and art != 'schreibtisch' and P(u, 1, 0, f'{pl}[type=top]')
        P(0, 0, 0, f'barrel[facing={f}]')
        if art == 'schreibtisch': P(1, 0, 1, 'daylight_detector' if not alt else 'candle[candles=1,lit=false]'); P(L - 1, 0, 1, klein()); P(1, 1, 0, f'{holz}_stairs[facing={f}]')
        elif art == 'regie':
            for u in range(L): P(u, 0, 1, 'black_concrete' if u % 3 == 0 else 'sea_lantern'); P(u, 0, 2, 'black_concrete' if u % 3 == 1 else 'verdant_froglight'); P(u, 1, 1, 'daylight_detector' if u % 2 else 'stone_pressure_plate')
        elif art == 'spiegel':
            for u in range(L): P(u, 0, 1, 'light_blue_stained_glass'); P(u, 0, 2, 'ochre_froglight' if u % 3 == 0 else 'light_blue_stained_glass'); u % 2 and P(u, 2 if T > 2 else 1, 0, f'{holz}_stairs[facing={f}]')
        elif art == 'labortisch':
            for u in range(L): P(u, 0, 1, ['brewing_stand', 'glass', 'air', 'candle[candles=3]', 'potted_cactus', 'lime_stained_glass'][(u + x) % 6])
        elif art == 'packtisch':
            for u in range(1, L): P(u, 0, 1, ['barrel[facing=up]', 'air', 'brown_carpet', 'white_carpet'][(u + y) % 4])
        else:
            for u in range(L): P(u, 0, 1, ['white_wool', 'white_carpet', 'light_blue_carpet', 'yellow_wool'][u % 4])
    elif art in ('tisch', 'konferenz'):
        a0, a1, b0, b1 = 1, L - 2, 1, T - 2; Q(a0, a1, b0, b1, 0, 0, f'{holz}_slab[type=top]'); P((a0 + a1) // 2, (b0 + b1) // 2, 1, 'candle[candles=3,lit=true]' if not alt else 'flower_pot')
        for u in range(a0, a1 + 1): P(u, 0, 0, f'{holz}_stairs[facing={H}]'); P(u, T - 1, 0, f'{holz}_stairs[facing={f}]')
        if art == 'konferenz':
            for u in range(a0, a1 + 1, 2): P(u, b0, 1, 'white_carpet'); P(u, b1, 1, 'white_carpet')
    elif art == 'lounge':
        c = r.choice(['mangrove', 'warped', 'dark_oak', 'cherry']); Q(0, L - 1, 0, T - 1, 0, 0, 'gray_carpet')
        for u in range(1, L - 1): P(u, 0, 0, f'{c}_stairs[facing={H}]'); u % 3 == 1 and P(u, T - 1, 0, f'{c}_stairs[facing={f}]')
        Q(2, 3, 2, 3, 0, 0, 'dark_oak_slab[type=bottom]'); P(2, 2, 1, 'air'); P(0, 0, 0, 'composter'); P(0, 0, 1, 'flowering_azalea')
    elif art in ('sofa', 'couch', 'sessel', 'bank'):
        c = {'bank': 'polished_andesite' if k in ('de_bank', 'de_bahnhof') else 'spruce'}.get(art) or r.choice(['mangrove', 'warped', 'crimson', 'dark_oak', 'cherry']); e = L if art != 'sessel' else 1
        for u in range(e): P(u, 0, 0, f'{c}_stairs[facing={H}]')
        if art in ('sofa', 'couch'): P(0, 0, 0, f'{c}_stairs[facing={li},half=bottom]'); P(e - 1, 0, 0, f'{c}_stairs[facing={re},half=bottom]')
        if art == 'sessel' and L > 1: P(1, 0, 0, f'{holz}_fence'); P(1, 0, 1, 'lantern')
    elif art == 'bett':
        c = r.choice(BETT) if not alt else 'white'
        for u in (0, 1): P(u, 0, 0, f'{c}_bed[facing={H},part=head]'); P(u, 1, 0, f'{c}_bed[facing={H},part=foot]')
        P(2, 0, 0, f'barrel[facing={f}]'); P(2, 0, 1, 'lantern'); [P(u, T - 1, 0, f'{c}_carpet') for u in range(L)]
    elif art == 'matratze': P(0, 0, 0, f'brown_bed[facing={li},part=head]'); P(1, 0, 0, f'brown_bed[facing={li},part=foot]'); P(L - 1, 0, 0, 'candle[candles=2,lit=true]')
    elif art == 'liege':
        P(0, 0, 0, f'light_blue_bed[facing={H},part=head]'); P(0, 1, 0, f'light_blue_bed[facing={H},part=foot]'); P(1, 0, 0, 'iron_bars'); P(1, 0, 1, 'iron_trapdoor[half=bottom,open=false]')
    elif art == 'kommode': P(0, 0, 0, f'barrel[facing={f}]'); P(1, 0, 0, f'barrel[facing={f}]'); P(0, 0, 1, klein())
    elif art == 'schrank':
        for u in range(L): P(u, 0, 0, f'{holz}_planks'); P(u, 0, 1, f'{holz}_planks'); P(u, 0, 2, f'{holz}_slab[type=bottom]'); [A(u, 1, h, f'{holz}_trapdoor[facing={f},open=true]') for h in (0, 1)]
    elif art == 'kleider':
        for u in range(L): P(u, 0, 0, f'{holz}_planks'); P(u, 0, 1, f'{WOLLE[(u * 3 + x) % len(WOLLE)]}_wool'); P(u, 0, 2, f'{holz}_slab[type=top]')
    elif art in ('buecher', 'regal', 'lagerregal'):
        hoch = 3 if art != 'regal' else 7
        for u in range(L):
            for v in range(1 if art != 'regal' else T):
                for h in range(hoch):
                    rand = art == 'regal' and u % 4 == 0; P(u, v, h, 'bookshelf' if art == 'buecher' and (u + h + x) % 7 else 'polished_deepslate_wall' if rand else ('smooth_stone_slab[type=top]' if h % 2 else r.choice(['barrel[facing=%s]' % f, 'spruce_planks', 'white_wool', 'brown_wool', 'air', 'light_blue_wool', 'barrel[facing=up]'])) if art != 'buecher' else 'chiseled_bookshelf[facing=%s,slot_0_occupied=true,slot_2_occupied=true,slot_4_occupied=true]' % f)
    elif art == 'buchinsel': Q(0, L - 1, 0, 1, 0, 1, 'bookshelf'); [P(u, v, 2, f'{holz}_slab[type=bottom]') for u in range(L) for v in (0, 1)]
    elif art in ('wand', 'paravent'):
        for u in range(L): [P(u, 0, h, ('stripped_dark_oak_log[axis=y]' if u % 3 == 0 else 'white_wool') if art == 'paravent' else 'birch_planks' if h else 'dark_oak_planks') for h in range(4 if art == 'wand' else 2)]
    elif art in ('brote', 'saecke'):
        for u in range(L): P(u, 0, 0, 'hay_block' if u % 2 == 0 else 'composter'); P(u, 0, 1, 'yellow_carpet' if u % 2 == 0 else 'brown_carpet') if art == 'brote' else (u % 3 == 0 and P(u, 0, 1, 'white_wool'))
    elif art in ('stoffe', 'webstuhl'):
        fa = ['red_wool', 'light_blue_wool', 'yellow_wool', 'green_wool', 'white_wool', 'magenta_wool']
        for u in range(L): P(u, 0, 0, f'loom[facing={f}]' if art == 'webstuhl' else fa[u % 6]); (u % 3 != 1) and P(u, 0, 1, fa[(u * 2 + 1) % 6])
    elif art == 'kamin':
        for u in range(L): [P(u, 0, h, 'bricks' if h < 2 else 'stone_bricks') for h in range(4)]; P(u, 1, 1, 'stone_brick_slab[type=top]') if u in (0, L - 1) else P(u, 0, 0, f'campfire[lit=true,facing={f}]')
        for u in (0, L - 1): P(u, 1, 0, 'stone_brick_wall'); P(u, 1, 1, 'lantern')
        P(1, 0, 1, f'stone_brick_stairs[facing={H},half=top]'); P(2, 0, 1, f'stone_brick_stairs[facing={H},half=top]')
    elif art in ('pflanze', 'kuebel', 'beet'):
        if art == 'beet': Q(0, L - 1, 0, T - 1, 0, 0, 'moss_block'); [P(u, v, 1, r.choice(['flowering_azalea', 'fern', 'oxeye_daisy', 'azalea', 'poppy'])) for u in range(L) for v in range(T)]
        else:
            for u in range(0, L if art == 'kuebel' else 1, 2): P(u, 0, 0, 'composter'); P(u, 0, 1, r.choice(['flowering_azalea', 'azalea', 'fern']) if not alt else 'dead_bush')
    elif art == 'case':
        for u in range(L): P(u, 0, 0, 'chest[facing=%s,type=%s]' % (f, 'single'))
    elif art == 'rack':
        for u in range(L): [P(u, 0, h, 'black_concrete' if (u + h) % 2 else 'observer[facing=%s]' % H) for h in range(3)]; P(u, 0, 1, 'sea_lantern' if u % 2 else 'black_concrete')
    elif art == 'tresor': Q(0, 1, 0, 1, 0, 1, 'iron_block'); P(0, 1, 1, 'chiseled_quartz_block'); A(0, 2, 1, f'stone_button[face=wall,facing={f}]')
    elif art == 'schliess':
        for u in range(L): [P(u, 0, h, f'dropper[facing={f}]') for h in range(3)]
    elif art == 'spinde':
        for u in range(L): P(u, 0, 0, 'light_gray_concrete'); P(u, 0, 1, 'light_gray_concrete'); [A(u, 1, h, f'iron_trapdoor[facing={f},open=true]') for h in (0, 1)]
    elif art == 'automat':
        for u in range(L): P(u, 0, 0, 'red_concrete' if u // 2 % 2 else 'blue_concrete'); P(u, 0, 1, 'light_blue_stained_glass' if u % 2 else 'white_concrete'); P(u, 0, 2, 'ochre_froglight' if not alt else 'black_concrete')
    elif art == 'monitore':
        for u in range(L): P(u, 0, 0, 'black_concrete'); P(u, 0, 1, 'sea_lantern' if u % 3 and not alt else 'black_concrete'); P(u, 0, 2, 'verdant_froglight' if u % 3 == 1 and not alt else 'black_concrete')
    elif art == 'vitrine':
        for u in range(L): P(u, 0, 0, f'{holz}_planks'); P(u, 0, 1, 'glass'); P(u, 0, 2, 'smooth_quartz_slab[type=bottom]')
    elif art in ('faesser', 'palette', 'koffer'):
        if art == 'koffer':
            for u in range(L): P(u, 0, 0, ['brown_wool', 'red_wool', 'chest[facing=%s,type=single]' % f, 'black_wool'][(u + x) % 4]); u % 3 == 1 and P(u, 0, 1, 'brown_carpet')
        else:
            for u in range(L):
                for v in range(T): P(u, v, 0, f'barrel[facing={r.choice(["up", f, f])}]' if art == 'faesser' else 'spruce_slab[type=bottom]' if r.random() < .2 else r.choice(['spruce_planks', 'barrel[facing=up]', 'stripped_spruce_wood', 'white_wool'])); r.random() < .5 and P(u, v, 1, 'barrel[facing=%s]' % f if G(u, v, 0).find('slab') < 0 else 'air')
    elif art in ('leuchte', 'stehlampe'): P(0, 0, 0, f'{holz}_fence'); P(0, 0, 1, f'{holz}_fence'); P(0, 0, 2, 'ochre_froglight' if not alt else 'lantern')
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
    elif art == 'teppich':
        c = r.choice(['red', 'blue', 'green', 'gray', 'purple', 'cyan'])
        for u in range(L):
            for v in range(4): A(u, v, 0, f'{c}_carpet' if u in (0, L - 1) or v in (0, 3) else 'white_carpet' if (u + v) % 3 == 0 else f'{c}_carpet')
    elif art == 'bild':
        c = r.sample(['orange', 'light_blue', 'yellow', 'magenta', 'lime', 'cyan', 'red'], 3)
        for u in range(min(L, 3)): P(u, -1, 1, f'{c[u % 3]}_glazed_terracotta[facing={f}]') if voll(G(u, -1, 1)) else 0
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
    elif art == 'wagen' or art == 'geldwagen':
        for u in range(L): P(u, 0, 0, 'iron_trapdoor[half=top,open=false]' if u % 3 == 2 else 'chest[facing=%s,type=single]' % f if u % 2 else 'white_wool' if art == 'wagen' else 'gold_block')
    elif art in ('auto', 'wrack'):
        if quer: q(ox, y0, oz, ox + L - 1, y0 + 2, oz + T - 1, None)
        xx, zz = min(pos(0, 0)[0], pos(L - 1, T - 1)[0]), min(pos(0, 0)[1], pos(L - 1, T - 1)[1]); lang = (w0 >= h0); q(xx, y0, zz, xx + w0 * 2 - 1, y0 + 2, zz + h0 * 2 - 1, None); auto(xx + 1 if lang else xx, zz if lang else zz + 1, lang, r, None if art == 'auto' else 'brown'); 
        if art == 'wrack': efeu_ = [a(xx + r.randint(0, w0 * 2 - 1), y0 + 3, zz + r.randint(0, h0 * 2 - 1), 'moss_carpet') for _ in range(5) if 0]
    elif art == 'reifen': P(0, 0, 0, 'black_concrete'); P(0, 0, 1, 'polished_blackstone_slab[type=bottom]'); P(1, 0, 0, 'polished_blackstone_slab[type=bottom]')
    elif art == 'waschm':
        for u in range(L): P(u, 0, 0, 'white_concrete' if u % 2 else f'dropper[facing={f}]' if 0 else 'white_concrete'); P(u, 0, 1, 'smooth_quartz_slab[type=bottom]' if u % 3 else 'white_wool'); A(u, 1, 0, f'iron_trapdoor[facing={f},open=true]') if u % 2 else 0
    elif art == 'leine':
        P(0, 0, 0, 'spruce_fence'); P(L - 1, 0, 0, 'spruce_fence'); P(0, 0, 1, 'spruce_fence'); P(L - 1, 0, 1, 'spruce_fence'); [P(u, 0, 2, f'chain[axis={ax}]') for u in range(L)]; [P(u, 0, 1, f'{WOLLE[(u * 2) % 7]}_stained_glass_pane') for u in range(1, L - 1) if u % 3]
    elif art == 'korb': [P(u, 0, 0, 'composter') for u in range(0, L, 2)]
    elif art == 'kessel': Q(0, L - 1, 0, T - 1, 0, 2, 'waxed_copper_block'); P(0, T - 1, 0, 'blast_furnace[facing=%s,lit=%s]' % (f, str(not alt).lower())); P(1, 1, 3, 'waxed_cut_copper'); P(L - 1, T - 1, 1, 'iron_block')
    elif art == 'rohre': [A(u, 0, 3, f'lightning_rod[facing={re}]' if 0 else f'chain[axis={ax}]') for u in range(L)]; [A(u, 0, 2, 'waxed_weathered_cut_copper_slab[type=top]') for u in range(L)]
    elif art == 'kabel': [A(u, 0, 0, 'black_carpet') for u in range(L) if r.random() < .8]
    elif art == 'klavier': Q(0, L - 1, 0, 1, 0, 0, 'polished_blackstone'); [P(u, 1, 1, 'air') for u in range(L)]; [P(u, 0, 1, 'polished_blackstone_slab[type=bottom]') for u in range(L)]; Q(1, 2, 1, 1, 0, 0, 'smooth_quartz_slab[type=top]'); P(1, 2, 0, f'dark_oak_stairs[facing={f}]')
    elif art == 'pultinsel': Q(0, L - 1, 0, T - 1, 0, 0, 'polished_blackstone'); P(1, 1, 1, 'lectern[facing=%s]' % f); P(2, 2, 1, 'daylight_detector'); P(1, 2, 1, 'lantern')
    elif art == 'rollstuhl': P(0, 0, 0, f'polished_blackstone_brick_stairs[facing={H}]')
    elif art == 'tropf': P(0, 0, 0, 'iron_bars'); P(0, 0, 1, 'iron_bars'); P(0, 0, 2, 'light_blue_stained_glass_pane')
    elif art == 'vorhang': [A(u, 0, h, 'light_blue_stained_glass_pane') for u in range(L) for h in range(3) if u % 4 != 3]
    elif art == 'oplampe': P(1, 1, 3, 'sea_lantern'); [A(1 + i, 1 + j, 3, 'smooth_quartz_slab[type=top]') for i in (-1, 0, 1) for j in (-1, 0, 1)]; P(1, 1, 0, f'light_blue_bed[facing={H},part=head]'); P(1, 2, 0, f'light_blue_bed[facing={H},part=foot]')
    elif art == 'roentgen': [P(u, -1, h, 'sea_lantern' if u % 2 else 'black_concrete') for u in range(L) for h in (1, 2) if voll(G(u, -1, h))]
    elif art == 'kuehlfach': [P(u, 0, h, 'iron_block' if (u + h) % 2 else f'dropper[facing={f}]') for u in range(L) for h in range(3)]
    elif art == 'duschen': [A(u, 0, 3, 'lightning_rod[facing=down]') for u in range(0, L, 2)]; [P(u, 0, h, 'white_stained_glass_pane') for u in range(1, L, 2) for h in (0, 1)]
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
    else: Q(0, L - 1, 0, T - 1, 0, 0, 'barrel[facing=up]')
