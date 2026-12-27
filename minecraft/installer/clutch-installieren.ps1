# Legt im Minecraft-Launcher das Profil "Clutch" an, mit eigenem Spielordner. Andere Profile, Mods und Welten bleiben unberührt.
param([string]$Minecraft = (Join-Path $env:APPDATA '.minecraft'), [switch]$Still)
$ErrorActionPreference = 'Stop'
$hier = Split-Path -Parent $MyInvocation.MyCommand.Path
function Ende([string]$text, [int]$code) {
	Write-Host ''; Write-Host $text; Write-Host ''
	if (-not $Still) { Read-Host 'Enter schließt dieses Fenster' | Out-Null }
	exit $code
}
function Schreiben([string]$pfad, [string]$text) { [IO.File]::WriteAllText($pfad, $text, (New-Object Text.UTF8Encoding($false))) }

try {
	Write-Host '=== CLUTCH FÜR MINECRAFT ==='; Write-Host ''
	$listen = @('launcher_profiles.json', 'launcher_profiles_microsoft_store.json') | ForEach-Object { Join-Path $Minecraft $_ } | Where-Object { Test-Path -LiteralPath $_ }
	if (-not $listen) { Ende "Minecraft Java wurde nicht gefunden.`nInstalliere Minecraft Java, starte den Launcher einmal, melde dich an und führe diese Datei dann noch einmal aus." 1 }
	for ($i = 0; $i -lt 2 -and -not $Still -and (Get-Process -Name 'MinecraftLauncher', 'Minecraft' -ErrorAction SilentlyContinue); $i++) {
		Read-Host 'Der Minecraft-Launcher ist noch offen. Bitte schließen und dann Enter drücken' | Out-Null    # sonst überschreibt er seine Profilliste wieder
	}

	$fassung = (Get-Content -LiteralPath (Join-Path $hier 'clutch-1.21.1.json') -Raw -Encoding UTF8 | ConvertFrom-Json).id
	$ziel = Join-Path (Join-Path $Minecraft 'versions') $fassung
	New-Item -ItemType Directory -Force -Path $ziel | Out-Null
	Copy-Item -LiteralPath (Join-Path $hier 'clutch-1.21.1.json') -Destination (Join-Path $ziel "$fassung.json") -Force

	$spiel = Join-Path $Minecraft 'clutch'; $mods = Join-Path $spiel 'mods'
	New-Item -ItemType Directory -Force -Path $mods | Out-Null
	Get-ChildItem -LiteralPath $mods -Filter '*.jar' | Where-Object { $_.Name -like 'clutch-minecraft-*' -or $_.Name -like 'fabric-api-*' } | Remove-Item -Force
	Get-ChildItem -LiteralPath (Join-Path $hier 'mods') -Filter '*.jar' | Copy-Item -Destination $mods -Force
	$e4 = Join-Path $mods 'e4mc-fabric-6.2.3.jar'; $summe = '@E4@'                                                                                                # e4mc: Spielen übers Internet, direkt von Modrinth
	try {
		if (-not (Test-Path -LiteralPath $e4) -or (Get-FileHash -LiteralPath $e4 -Algorithm SHA512).Hash -ne $summe) {
			[Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12; $ProgressPreference = 'SilentlyContinue'
			Invoke-WebRequest -UseBasicParsing -TimeoutSec 60 -Uri '@E4URL@' -OutFile "$e4.neu"
			if ((Get-FileHash -LiteralPath "$e4.neu" -Algorithm SHA512).Hash -ne $summe) { throw 'Prüfsumme stimmt nicht' }
			Move-Item -LiteralPath "$e4.neu" -Destination $e4 -Force
		}
	} catch { Remove-Item -LiteralPath "$e4.neu" -Force -ErrorAction SilentlyContinue; Write-Host ('Spielen übers Internet geht noch nicht (' + $_.Exception.Message + '). Clutch läuft trotzdem, führe diese Datei später noch einmal aus.') }
	$optionen = Join-Path $Minecraft 'options.txt'
	if ((Test-Path -LiteralPath $optionen) -and -not (Test-Path -LiteralPath (Join-Path $spiel 'options.txt'))) { Copy-Item -LiteralPath $optionen -Destination $spiel }   # Sprache, Tasten und Lautstärke übernehmen
	$alt = Join-Path $Minecraft 'saves/clutch-stadt'; $neuStadt = Join-Path $spiel 'saves/clutch-stadt'                                                      # Spielstand früherer Fassungen mitnehmen
	if ((Test-Path -LiteralPath $alt) -and -not (Test-Path -LiteralPath $neuStadt)) { New-Item -ItemType Directory -Force -Path (Split-Path $neuStadt) | Out-Null; Copy-Item -LiteralPath $alt -Destination $neuStadt -Recurse }
	Write-Host 'Dateien kopiert.'

	$bild = 'data:image/png;base64,' + [Convert]::ToBase64String([IO.File]::ReadAllBytes((Join-Path $hier 'symbol.png')))
	$jetzt = [DateTime]::UtcNow.ToString('yyyy-MM-ddTHH:mm:ss.fffZ')
	foreach ($liste in $listen) {
		$inhalt = [IO.File]::ReadAllText($liste)
		$daten = $inhalt | ConvertFrom-Json
		if (-not $daten.PSObject.Properties['profiles']) { $daten | Add-Member -NotePropertyName 'profiles' -NotePropertyValue (New-Object PSObject) }
		$profil = [ordered]@{ created = $jetzt; gameDir = $spiel; icon = $bild; javaArgs = '-Xmx4G -XX:+UseG1GC'; lastUsed = $jetzt; lastVersionId = $fassung; name = 'Clutch'; type = 'custom' }
		$daten.profiles | Add-Member -NotePropertyName 'clutch' -NotePropertyValue (New-Object PSObject -Property $profil) -Force
		$neu = $daten | ConvertTo-Json -Depth 32
		$probe = $neu | ConvertFrom-Json
		if ($probe.profiles.clutch.lastVersionId -ne $fassung) { throw 'Das neue Profil ließ sich nicht prüfen.' }
		if (-not (Test-Path -LiteralPath "$liste.vor-clutch")) { Schreiben "$liste.vor-clutch" $inhalt }                                                           # Sicherung der Launcher-Liste
		Schreiben $liste $neu
	}
	Ende "Fertig! Öffne den Minecraft-Launcher, wähle links neben SPIELEN das Profil `"Clutch`" und drück auf SPIELEN.`nBeim ersten Start lädt der Launcher Minecraft 1.21.1, das dauert ein paar Minuten." 0
} catch { Ende ("Das hat nicht geklappt: " + $_.Exception.Message) 1 }
