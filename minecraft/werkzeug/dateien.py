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
W = {  # Farbe, von x y z, bis x y z (Mitte x = 8, Griff um z = 9)
 'raptor': [('s', 7, 7, 4, 9, 9.5, 12), ('t', 7.1, 7.2, -2, 8.9, 9.3, 4), ('g', 7.6, 8, -7, 8.4, 8.8, -2), ('k', 7.4, 7.8, -9, 8.6, 9, -7), ('k', 7.3, 3.5, 5, 8.7, 7, 7.5), ('t', 7.3, 4.2, 10, 8.7, 7, 11.8), ('g', 7.5, 8, 12, 8.5, 9, 15), ('t', 7.2, 5.6, 15, 8.8, 9.4, 18), ('g', 7.5, 9.5, 3, 8.5, 10, 11), ('k', 7.2, 10, 5.5, 8.8, 11.8, 8.5), ('l', 7.5, 10.3, 5.4, 8.5, 11.4, 5.5), ('o', 6.95, 8.2, 8, 7, 8.8, 10)],
 'phantom': [('s', 7, 7, 4, 9, 9.3, 12), ('g', 7.2, 7.2, 0, 8.8, 9, 4), ('k', 7.1, 7.3, -7, 8.9, 9.1, 0), ('k', 7.4, 3, 4.5, 8.6, 7, 6.3), ('s', 7.3, 4, 9.6, 8.7, 7, 11.4), ('g', 7.6, 8, 12, 8.4, 8.8, 16), ('s', 7.2, 6, 16, 8.8, 9.2, 17), ('k', 7.4, 9.3, 6, 8.6, 10.6, 8), ('l', 7.6, 9.6, 5.9, 8.4, 10.4, 6), ('o', 6.95, 8, 8, 7, 8.5, 10)],
 'breacher': [('s', 7, 7, 4, 9, 9.4, 11), ('g', 7.5, 8.2, -9, 8.5, 9.2, 4), ('g', 7.6, 7, -7, 8.4, 7.9, 4), ('b', 7, 6.6, -4, 9, 8.2, 1), ('b', 7.3, 5, 10.5, 8.7, 8.4, 13), ('b', 7.2, 5, 13, 8.8, 8.6, 18), ('k', 7.6, 9.2, -8.6, 8.4, 9.7, -8), ('o', 8.95, 7.6, 5, 9.1, 8.3, 9)],
 'whisper': [('s', 7.2, 7.4, 3, 8.8, 9.2, 10), ('k', 7.2, 7.5, -4, 8.8, 9.1, 3), ('g', 7.3, 6.6, 4, 8.7, 7.4, 9.5), ('k', 7.3, 3, 7.6, 8.7, 6.8, 9.8), ('g', 7.7, 9.2, 9, 8.3, 9.6, 9.6), ('g', 7.7, 5.6, 5.6, 8.3, 5.9, 7.6)],
 'striker': [('g', 7.2, 7.4, 2, 8.8, 9.2, 10), ('s', 7.3, 6.6, 3, 8.7, 7.4, 9.5), ('s', 7.3, 3, 7.6, 8.7, 6.8, 9.8), ('k', 7.6, 7.9, 1.7, 8.4, 8.6, 2), ('g', 7.7, 9.2, 9, 8.3, 9.6, 9.6), ('s', 7.7, 5.6, 5.6, 8.3, 5.9, 7.6)]}
for n, teile in W.items():
    el = []
    for k, *q in teile:
        u, v = ORT[k]; uv = [u, v, u + 4, v + 4]
        el.append({'from': q[:3], 'to': q[3:], 'faces': {f: {'uv': uv, 'texture': '#w'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}})
    lang = n not in ('whisper', 'striker'); g = 0.85 if lang else 0.8
    js(f'models/item/{n}.json', {'gui_light': 'front', 'textures': {'w': 'clutch:item/waffen', 'particle': 'clutch:item/waffen'}, 'elements': el, 'display': {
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
    malen(d); a = np.array(b).astype(int); a[..., :3] += r.integers(-6, 7, (64, 64, 1)); Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(A + f'/textures/entity/{name}.png')
SK = (205, 160, 128)
def taeter(d):
    d.rectangle((8, 11, 15, 12), fill=SK); d.point([(9, 12), (14, 12)], (245, 245, 245)); d.point([(10, 12), (13, 12)], (40, 30, 26))        # Sturmhaube mit Sehschlitz
    d.rectangle((20, 21, 27, 28), fill=(58, 62, 50)); d.rectangle((32, 21, 39, 28), fill=(58, 62, 50))                                     # Weste
    for x in (20, 23, 26): d.rectangle((x, 25, x + 1, 27), fill=(40, 43, 34))
    d.rectangle((16, 30, 39, 31), fill=(28, 24, 20)); d.rectangle((23, 30, 24, 31), fill=(150, 140, 110))
    for x, y in ((40, 28), (32, 60)): d.rectangle((x, y, x + 15, y + 3), fill=(30, 30, 32))                                                # Handschuhe
    for x, y in ((0, 29), (16, 61)): d.rectangle((x, y, x + 15, y + 2), fill=(26, 24, 22))                                                 # Stiefel
haut('taeter', dict(kopf=(34, 35, 40), koerper=(74, 48, 44), armr=(74, 48, 44), arml=(74, 48, 44), beinr=(62, 66, 78), beinl=(62, 66, 78)), taeter)
def geisel(d):
    H = (92, 58, 34); d.rectangle((8, 0, 15, 7), fill=H); d.rectangle((0, 8, 7, 12), fill=H); d.rectangle((16, 8, 31, 13), fill=H); d.rectangle((8, 8, 15, 9), fill=H)
    d.point([(9, 12), (14, 12)], (245, 245, 245)); d.point([(10, 12), (13, 12)], (60, 90, 70)); d.rectangle((11, 14, 12, 14), fill=(150, 90, 80))
    d.rectangle((23, 20, 24, 30), fill=(60, 80, 120))                                                                                   # Krawatte
    for x, y in ((40, 28), (32, 60)): d.rectangle((x, y, x + 15, y + 3), fill=SK)
    for x, y in ((0, 30), (16, 62)): d.rectangle((x, y, x + 15, y + 1), fill=(50, 34, 24))
haut('geisel', dict(kopf=SK, koerper=(226, 226, 220), armr=(226, 226, 220), arml=(226, 226, 220), beinr=(52, 56, 70), beinl=(52, 56, 70)), geisel)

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
js('lang/de_de.json', {k: v[0] for k, v in T.items()}); js('lang/en_us.json', {k: v[1] for k, v in T.items()})
i = Image.open(os.path.join(A, '../../../../../../public/icon-512.png')).convert('RGBA').resize((128, 128)); i.save(A + '/icon.png')
