#!/usr/bin/env python3
"""Packt die fertige Mod so, dass sie jeder starten kann: python3 paket.py <Zielordner>. Vorher "gradle build". Holt Fabric-Profil und Fabric API von fabricmc.net."""
import hashlib, io, json, os, sys, urllib.request, zipfile
from PIL import Image
HIER = os.path.dirname(os.path.abspath(__file__)); W = os.path.join(HIER, '..'); I = os.path.join(W, 'installer')
P = dict(z.strip().split('=', 1) for z in open(os.path.join(W, 'gradle.properties')) if '=' in z); V, MC, FL, FA = P['version'], P['minecraft_version'], P['loader_version'], P['fabric_api_version']
holen = lambda u: urllib.request.urlopen(u, timeout=60).read()
profil = json.loads(holen(f'https://meta.fabricmc.net/v2/versions/loader/{MC}/{FL}/profile/json')); profil['id'] = f'clutch-{MC}'
url = f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{FA}/fabric-api-{FA}.jar'; api = holen(url)
assert hashlib.sha1(api).hexdigest() == holen(url + '.sha1').decode().split()[0], 'Fabric API beschädigt'
mod = open(os.path.join(W, f'build/libs/clutch-minecraft-{V}.jar'), 'rb').read()
E4 = 'https://cdn.modrinth.com/data/qANg5Jrr/versions/8wsUJ306/e4mc-fabric-6.2.3.jar'; e4 = holen(E4); E4S = 'de52773df77c5653500b139781173386e4e779bcfae79a91c93e4c3cd31ba412c3b1110360701efa6433733a6f6cf7738c11cbdafc88fccad786ef7412eabf1a'
assert hashlib.sha512(e4).hexdigest() == E4S, 'e4mc beschädigt'                 # nicht in der ZIP: Installer und Modrinth App laden es selbst von Modrinth
symbol = io.BytesIO(); Image.open(os.path.join(W, 'src/main/resources/assets/clutch/icon.png')).resize((128, 128)).save(symbol, 'PNG')
mods = {f'clutch-minecraft-{V}.jar': mod, f'fabric-api-{FA}.jar': api}
text = lambda n: open(os.path.join(I, n), encoding='utf-8').read().replace('@V@', V).replace('@E4@', E4S.upper()).replace('@E4URL@', E4).replace('\r', '').replace('\n', '\r\n').encode()

mr = io.BytesIO()
with zipfile.ZipFile(mr, 'w', zipfile.ZIP_DEFLATED) as z:
    z.writestr('modrinth.index.json', json.dumps(dict(formatVersion=1, game='minecraft', versionId=V, name='Clutch', summary='Clutch in Minecraft', files=[dict(path='mods/e4mc-fabric-6.2.3.jar', hashes=dict(sha1=hashlib.sha1(e4).hexdigest(), sha512=E4S), env=dict(client='required', server='optional'), downloads=[E4], fileSize=len(e4))], dependencies={'minecraft': MC, 'fabric-loader': FL}), indent=1))
    for n, d in mods.items(): z.writestr('overrides/mods/' + n, d)
ziel = os.path.join(sys.argv[1], f'Clutch-Minecraft-{V}.zip'); O = f'Clutch-Minecraft-{V}/'
with zipfile.ZipFile(ziel, 'w', zipfile.ZIP_DEFLATED) as z:
    z.writestr(O + 'Clutch installieren.bat', text('Clutch installieren.bat')); z.writestr(O + 'LIESMICH.txt', b'\xef\xbb\xbf' + text('LIESMICH.txt'))
    z.writestr(O + 'daten/clutch-installieren.ps1', b'\xef\xbb\xbf' + text('clutch-installieren.ps1'))       # mit BOM, sonst liest Windows PowerShell die Umlaute falsch
    z.writestr(O + f'daten/clutch-{MC}.json', json.dumps(profil, indent=1)); z.writestr(O + 'daten/symbol.png', symbol.getvalue())
    for n, d in mods.items(): z.writestr(O + 'daten/mods/' + n, d)
    z.writestr(O + 'Clutch für Mac und Linux.mrpack', mr.getvalue())
print(ziel, round(os.path.getsize(ziel) / 1e6, 1), 'MB')
