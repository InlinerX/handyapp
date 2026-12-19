# MYHUB

Persönliche All-in-One-Android-App (Kotlin, Jetpack Compose, Material 3, Room, DataStore).

## Stand der Module

| Modul | Status |
|---|---|
| Projektgerüst, Theme (Dark/Light, Akzentfarben), Navigation | fertig |
| Startseite (Begrüßung, Uhrzeit, Schnellzugriff, zuletzt geöffnet, Favoriten, Speicher) | fertig (Musik/Notizen-Kacheln folgen mit ihren Modulen) |
| Link-Manager (speichern, bearbeiten, löschen, Kategorien, Favoriten, Suche, Sortierung, Doppelte erkennen, Teilen-Menü) | fertig, QR-Code pro Link folgt mit dem QR-Modul |
| Einstellungen/Profil (Name, Theme, Akzentfarbe, Version, Zurücksetzen) | fertig, Export/Import folgt |
| **Wetter** (online, Open-Meteo, kostenlos ohne Schlüssel) | fertig (neu in 0.2.0) |
| **Fokus-Timer** (offline, Statistik der letzten 7 Tage) | fertig (neu in 0.2.0) |
| **Videos**: YouTube-Links im offiziellen Player ansehen, eigene Videodateien offline abspielen | fertig (neu in 0.2.0) |
| **Notizen** (Checklisten, Farben, Favoriten, Suche, Autospeichern) | fertig (neu in 0.3.0) |
| **Musik-Player** (Import vom Handy, Cover, Playlists, Favoriten, Shuffle/Wiederholen, Suche, Hintergrundwiedergabe, Benachrichtigung/Sperrbildschirm) | fertig (neu in 0.4.0), "Spotify öffnen" öffnet nur die Spotify-Seite/App; Konto-Anbindung folgt |
| Dateien, Passwort-Safe, QR, Clipboard, Kalender | noch offen |

## APK über GitHub bauen

1. Projekt in ein GitHub-Repository hochladen (Branch `main`).
2. Reiter **Actions** öffnen. Der Workflow "Android Build" startet bei jedem Push automatisch (oder manuell über "Run workflow").
3. Nach ca. 5–10 Minuten den fertigen Lauf anklicken, ganz unten bei **Artifacts** `MyHub-release-apk` herunterladen (ZIP, darin liegt die APK).

## Release veröffentlichen

```
git tag v0.1.0
git push origin v0.1.0
```
Der Workflow "Release" baut die APK und hängt sie an eine neue Seite unter **Releases**.
Vor jedem Update `versionCode` (+1) und `versionName` in `app/build.gradle.kts` erhöhen.

### Eigener Signaturschlüssel (optional, empfohlen ab Version 1.0)
Ohne Schlüssel wird mit dem Debug-Schlüssel signiert (installierbar, aber nicht für den Play Store geeignet).
Eigene Schlüssel als GitHub-Secrets anlegen: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
Wichtig: Den Schlüssel sicher aufbewahren. Mit einem anderen Schlüssel lässt sich eine installierte App nicht überinstallieren.
