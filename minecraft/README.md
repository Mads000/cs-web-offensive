# Clutch für Minecraft

Fabric-Mod für die Java Edition 1.21.1: die ganze offene Stadt aus Blöcken, die Zentrale, neun Missionen, zehn Skins, sieben Waffen und eigene Lichteffekte.

## Installieren
1. Fabric für Minecraft 1.21.1 installieren (fabricmc.net).
2. `clutch-minecraft-<version>.jar` und die Fabric API für 1.21.1 in den Ordner `.minecraft/mods` legen. Eine ältere Clutch-Datei dort löschen.
3. Mit dem Fabric-Profil starten und im Hauptmenü auf **Spielen** klicken. Die Stadt ist sofort da.

Die Stadt liegt in einer eigenen Welt (`clutch-stadt`), andere Welten bleiben unberührt. Andere Shader (Iris, OptiFine) am besten ausschalten.
Läuft es zu langsam: Einstellungen, Lichteffekte auf „Mittel“ oder „Aus“.

## Tasten
Linksklick schießen, Rechtsklick zielen, R nachladen, G „Hände hoch!“, E benutzen (Missionstisch, Skins, Waffen, Geiseln, Beweise), 1 bis 3 Waffe, M Stadtkarte, K Missionen.
Befehle: `/clutch`, `/clutch zentrale`, `/clutch abbruch`.

## Bauen
`gradle build` mit Gradle 9.9 und Java 25. Das Ergebnis liegt in `build/libs`.

- `werkzeug/welt.py` baut aus `stadt.json.gz` (Daten der Riesenmap aus `public/js/game.js`) die ganze Stadt, das Lampenlicht, die Einsatzpläne und die Karte. Danach `Stadt.FASSUNG` erhöhen, damit vorhandene Welten neu gebaut werden. `bau.py` enthält Häuser, Bäume und Schriftzüge, `moebel.py` die Einrichtung.
- `werkzeug/dateien.py` erzeugt Waffenmodelle, Lackierungen, Figuren, Töne und Texte.
