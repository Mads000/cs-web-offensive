# Clutch für Minecraft

Fabric-Mod für die Java Edition 1.21.1: die ganze offene Stadt aus Blöcken, die Zentrale, neun Missionen, zehn Nebenaufträge, Leute, Läden und Verkehr, sieben Fahrzeuge, zehn Skins, neun Waffen, Granaten, Butterfly, eigene Oberflächen und Möbel und eigene Lichteffekte.

## Installieren
1. Fabric für Minecraft 1.21.1 installieren (fabricmc.net).
2. `clutch-minecraft-<version>.jar` und die Fabric API für 1.21.1 in den Ordner `.minecraft/mods` legen. Eine ältere Clutch-Datei dort löschen.
3. Mit dem Fabric-Profil starten und im Hauptmenü auf **Spielen** klicken. Die Stadt ist sofort da.

Die Stadt liegt in einer eigenen Welt (`clutch-stadt`), andere Welten bleiben unberührt. Der **Testmodus** im Hauptmenü hat eine zweite Welt (`clutch-test`) mit eigenem Spielstand. Andere Shader (Iris, OptiFine) am besten ausschalten.
Läuft es zu langsam: Einstellungen, Lichteffekte auf „Mittel“ oder „Aus“.

## Tasten
Linksklick schießen, Rechtsklick zielen, R nachladen, G „Hände hoch!“, E benutzen (Missionstisch, Skins, Waffen, Geiseln, Beweise), 1 und 2 Waffe, 3 Butterfly, 4 bis 6 Granaten, V zustechen, M Stadtkarte, K Missionen, H Garage (im Auto Hupe), J Testmenü (nur im Testmodus). Im Auto: WASD, Leertaste Handbremse, E aussteigen.
Befehle: `/clutch`, `/clutch zentrale`, `/clutch abbruch`.

## Bauen
`gradle build` mit Gradle 9.9 und Java 25. Das Ergebnis liegt in `build/libs`.

- `werkzeug/welt.py` baut aus `stadt.json.gz` (Daten der Riesenmap aus `public/js/game.js`) die ganze Stadt, das Lampenlicht, die Einsatzpläne und die Karte. Danach `Stadt.FASSUNG` erhöhen, damit vorhandene Welten neu gebaut werden. `bau.py` enthält Häuser, Bäume und Schriftzüge, `moebel.py` die Einrichtung.
- `werkzeug/texturen.py` malt die Oberflächen, `werkzeug/bloecke.py` baut die Möbelblöcke. Beide vor `welt.py` ausführen.
- `werkzeug/paket.py <Zielordner>` packt nach `gradle build` die fertige ZIP mit Installer.
- `werkzeug/auftraege.py` enthält Gespräche und Nebenaufträge, danach `dateien.py` ausführen.
- `werkzeug/dateien.py` erzeugt Waffenmodelle, Lackierungen, Figuren, Töne und Texte.
