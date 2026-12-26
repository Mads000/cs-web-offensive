# Clutch für Minecraft

Fabric-Mod für die Java Edition 1.21.1. Enthält Folge 1, Geiselnahme, in der Altstadt aus Blöcken.

## Installieren
1. Fabric für Minecraft 1.21.1 installieren (fabricmc.net).
2. `clutch-minecraft-<version>.jar` und die Fabric API für 1.21.1 in den Ordner `.minecraft/mods` legen.
3. Mit dem Fabric-Profil starten, eine Welt öffnen, Taste **K** drücken.

Minecraft warnt beim erneuten Öffnen der Welt vor „experimentellen Einstellungen“, weil die Stadt eine eigene Dimension ist.
Inventar, Ort und Leben werden vor dem Einsatz gesichert und danach zurückgegeben, auch nach einem Abbruch.

## Tasten
Linksklick schießen, Rechtsklick zielen, befreien und festnehmen, R nachladen, G „Hände hoch!“, K Missionen.
Befehle: `/clutch`, `/clutch start <Waffe 1-3> <Eingang 1-3>`, `/clutch abbruch`, `/clutch neubau` (nur mit Rechten).

## Bauen
`gradle build` mit Gradle 9.9 und Java 25. Das Ergebnis liegt in `build/libs`.

- `werkzeug/karte.py` rechnet `altstadt.json` (Kartendaten aus `public/js/game.js`) in Blöcke um. Danach `Karte.FASSUNG` erhöhen.
- `werkzeug/dateien.py` erzeugt Waffenmodelle, Figuren, Töne und Texte.
