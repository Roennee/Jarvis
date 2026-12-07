# Jarvis Phone 0.7.0 – Pixel-Test

Ziel: ein ruhiger nativer Startbildschirm, der ohne Laptop funktioniert. Dieses MVP
öffnet Apps und speichert lokale Textnotizen. Es bedient noch keine fremden
App-Oberflächen, sendet keine Nachrichten und führt keine Zahlungen aus.

## Installieren und Rückweg

1. Die bereitgestellte `JarvisPhone-MVP-0.7.0.apk` auf dem Pixel laden und
   installieren. Es ist ein lokaler Debug-Testbuild. Nach einer späteren Änderung
   des Signaturschlüssels kann eine Neuinstallation nötig sein; Notizen vorher
   exportieren. Ein späterer CI-Build liegt nach Freigabe im Actions-Artefakt
   `jarvis-android` für `feature/minimal-phone`.
2. Das Testpaket `ch.jarvis.phone` heisst **Jarvis Phone** und wird neben der
   bisherigen App installiert. Es ersetzt und löscht deren Daten nicht. Die
   Laptop-Adresse muss im Testpaket bei Bedarf erneut eingetragen werden.
3. Jarvis zunächst als normale App testen. Oben **Jarvis lange drücken** öffnet
   die versteckten Werkzeuge. Dieser Rückweg wird beim ersten Start erklärt.
4. Dort **Als Startbildschirm verwenden** wählen und Android bestätigen.
5. Rückwechsel: **Jarvis lange drücken → Pixel-Startbildschirm wählen**. Falls
   Jarvis selbst nicht startet: Android-Schnelleinstellungen → Zahnrad → Apps →
   Standard-Apps → Start-App → Pixel Launcher. Jarvis sperrt die Systemeinstellungen
   und den bisherigen Launcher nicht.

## Aufträge

- `Öffne WhatsApp`, `Öffne Kamera`, `Starte Spotify`: installierte App anhand ihres
  Namens öffnen; bei mehreren Treffern erscheint eine Auswahl.
- `Notiz: Milch kaufen` oder `Merke dir Milch kaufen`: lokal speichern.
- `Zeige Notizen`: lokale Notizen lesen. Export über Androids Teilen-Menü.
- `Telefon`, `Kamera`, `Dateien`, `Einstellungen`: passende Systemfunktion öffnen.
- **Sprechen**: nur die auf dem Gerät verfügbare Offline-Spracherkennung. Deutsches
  Sprachmodell kann nötig sein. Anschliessend Text prüfen und **Erledigen** tippen.
  Kein automatischer Wechsel zu einem Cloud-Sprachdienst. Schweizerdeutsch ist
  kein nachgewiesener Funktionsumfang.
- **Jarvis-Gespräch**: bisheriges Dashboard mit Laptopmodell und bisherigen
  Integrationen. Laptop und Tailscale müssen dafür weiterhin erreichbar sein.

Die Apps werden auf Jarvis' Oberfläche verborgen, nicht systemweit gesperrt.
Benachrichtigungsleiste, Zuletzt-verwendet-Ansicht und Android-Einstellungen bleiben
verfügbar. Der lokale Teil erzeugt keine Audiodateien und startet kein Hintergrund-
Mikrofon. Die bisherigen, separat aktivierbaren Sprachdienste bleiben unverändert.
Notizen werden im privaten App-Speicher gespeichert; noch keine automatische
Synchronisierung oder Sicherung. Vor Deinstallation exportieren. Unbekannte Aufträge
werden nicht als erledigt dargestellt und nicht automatisch später ausgeführt.

## Test am Pixel (Laptop ausdrücklich ausschalten)

- Erststart, Home-Taste/Geste, Sperren/Entsperren, Rotation und Neustart.
- App öffnen über Text, mehrdeutiger Name, unbekannter Appname.
- Notiz speichern, App beenden, erneut öffnen, Notiz prüfen und exportieren.
- Mikrofon verweigern: Texteingabe muss weiter funktionieren.
- Flugmodus: Notizen und Appstart; Sprache nur mit verfügbarem Offline-Modell.
- Versteckte Appübersicht und Rückwechsel zu Pixel Launcher.
- Laptop einschalten: bisherigen Jarvis separat öffnen und Verbindung prüfen.

CI kompiliert, signiert (bei vorhandenen Secrets) und führt Android-Runtime-Tests
auf API 35 aus. Das ersetzt keinen Test auf dem Pixel 10 Pro. Keine Behauptung,
dass der frühere gerätespezifische Startabsturz damit abschliessend behoben ist.

## Tatsächlicher Prüfstand dieser Lieferung (7. Dezember 2026)

- Lokaler Gradle-Build mit JDK 17, SDK 35: erfolgreich.
- Acht JVM-Unit-Tests: alle bestanden.
- APK-Signatur (v2) und ZIP-Ausrichtung für 16-KB-Seiten geprüft.
- Android-Instrumentierungstests einschliesslich `PhoneTest` kompiliert.
- Software-Emulator ohne Hardwarebeschleunigung: Boot nach 416 Sekunden, danach
  Timeout bei der APK-Installation (90 Sekunden). Die Instrumentierungstests
  wurden deshalb nicht ausgeführt; daraus folgt kein nachgewiesener Appfehler.
- Kein Test auf einem physischen Pixel. Insbesondere Appstart, Home-Rolle,
  Spracherkennung und Rückwechsel sind auf dem Gerät zu prüfen.
- APK lokal gebaut. Am 7. Dezember 2026 hat Raffael das Hochladen der Änderungen
  in `Roennee/Jarvis` freigegeben und festgelegt, Änderungen an Jarvis künftig
  jeweils ins Repository hochzuladen. Keine automatische Zusammenführung in `main`.
