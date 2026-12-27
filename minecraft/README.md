# Clutch für Minecraft

Fabric-Mod für die Java Edition 1.21.1: die ganze offene Stadt aus Blöcken, die Zentrale, vierzehn Missionen mit Geschichte, zehn Nebenaufträge, Fahndung, Überfall und Gebietskampf als SWAT oder Bande, eigene Wohnung, Casino mit Spielgeld, Nachtclub, U-Bahn, Leute, Läden und Verkehr, Hubschrauber und acht Fahrzeuge, neun Waffen, ein Editor für eigene Missionen und Koop im eigenen Netz.

## Installieren
1. Fabric für Minecraft 1.21.1 installieren (fabricmc.net).
2. `clutch-minecraft-<version>.jar` und die Fabric API für 1.21.1 in den Ordner `.minecraft/mods` legen. Eine ältere Clutch-Datei dort löschen.
3. Mit dem Fabric-Profil starten und im Hauptmenü auf **Spielen** klicken. Die Stadt ist sofort da.

Die Stadt liegt in einer eigenen Welt (`clutch-stadt`), andere Welten bleiben unberührt. Der **Testmodus** im Hauptmenü hat eine zweite Welt (`clutch-test`) mit eigenem Spielstand. Andere Shader (Iris, OptiFine) am besten ausschalten.
Läuft es zu langsam: Einstellungen, Lichteffekte auf „Mittel“ oder „Aus“.

## Tasten
Linksklick schießen, Rechtsklick zielen, R nachladen, G „Hände hoch!“, E benutzen (Missionstisch, Skins, Waffen, Geiseln, Beweise), 1 und 2 Waffe, 3 Butterfly, 4 bis 6 Granaten, V zustechen, L Lampe und Laser, B Anruf annehmen, N ablehnen, M Stadtkarte, K Planung (Missionen, Fahndung, Überfall, Gebiete, Eigene), H Garage (im Auto Hupe), J Testmenü (nur im Testmodus). Im Auto: WASD, Leertaste Handbremse, E aussteigen.
Hubschrauber (auf dem Dach der SWAT-Station oder über H, Garage): W und S vor und zurück, A und D drehen, Leertaste steigen, Strg sinken, H Scheinwerfer, E aussteigen. Im Einsatz ruft B einmal einen Hubschrauber, der zwei Leute absetzt. Rote Fässer explodieren.

Editor (K, Reiter „Eigene“): R setzen, V löschen, K Menü, E Blöcke. Jede Mission liegt als Datei in `clutch/missionen` im Spielordner und lässt sich an Freunde weitergeben.
Koop: Escape, „Mit Freunden spielen“, „Stadt öffnen“. Mit der Mod e4mc (lädt der Installer von Modrinth) steht dort eine Internetadresse, ohne sie die im eigenen Netz. Freunde geben sie im Hauptmenü unter „Mit Freunden spielen“ ein.

Beim ersten Start läuft die Ankunft am Filmset (`Ankunft.java`, `Vorspann.java`), Leertaste überspringt. Vor jeder Folge steht die Anfahrt (`Anfahrt.java`), N überspringt.
Befehle: `/clutch`, `/clutch zentrale`, `/clutch abbruch`.

## Bauen
`gradle build` mit Gradle 9.9 und Java 25. Das Ergebnis liegt in `build/libs`.

- `werkzeug/welt.py` baut aus `stadt.json.gz` (Daten der Riesenmap aus `public/js/game.js`) die ganze Stadt, das Lampenlicht, die Einsatzpläne und die Karte. Danach `Stadt.FASSUNG` erhöhen, damit vorhandene Welten neu gebaut werden. `bau.py` enthält Häuser, Bäume und Schriftzüge, `moebel.py` die Einrichtung.
- `werkzeug/texturen.py` malt die Oberflächen, `werkzeug/bloecke.py` baut die Möbelblöcke. Beide vor `welt.py` ausführen.
- `werkzeug/film.py` baut SWAT-Station, Haltestellen der Hochbahn, Bildschirme, Plakate und Drehorte (von `welt.py` aufgerufen), `werkzeug/sendung.py` enthält Texte und Bilder von CLUTCH TV.
- `werkzeug/paket.py <Zielordner>` packt nach `gradle build` die fertige ZIP mit Installer.
- `werkzeug/auftraege.py` enthält Gespräche und Nebenaufträge, danach `dateien.py` ausführen.
- `werkzeug/dateien.py` erzeugt Waffenmodelle, Lackierungen, Figuren, Töne und Texte.
