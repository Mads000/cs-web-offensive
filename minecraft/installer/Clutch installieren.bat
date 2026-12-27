@echo off
chcp 65001 >nul
title Clutch installieren
if not exist "%~dp0daten\clutch-installieren.ps1" (
  echo.
  echo Bitte zuerst die ganze ZIP entpacken: Rechtsklick auf die ZIP, "Alle extrahieren".
  echo Danach diese Datei im entpackten Ordner noch einmal doppelklicken.
  echo.
  pause
  exit /b 1
)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0daten\clutch-installieren.ps1"
