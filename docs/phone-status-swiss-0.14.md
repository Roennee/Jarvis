# Jarvis Phone 0.14 – Verbindung, Modelltransparenz und Dialekt

Die bestehende Startseite bleibt erhalten. Unter Jarvis steht eine permanente,
anklickbare Statusanzeige. Sie prüft den Jarvis-Dienst alle fünf Sekunden, solange
die Startseite sichtbar ist, und zeigt das Alter der letzten Prüfung. Das ist
keine systemweite Überlagerung über andere Apps. Keine Hintergrund-Polling-Schleife.

Die Anzeige unterscheidet Laptop-Verbindung, eingestelltes KI-Modell, eine gerade
laufende Anfrage und die letzte erfolgreich bestätigte Modellantwort. Bei Cloud
wird der vom Anbieter zurückgemeldete Modellname als zuletzt verwendet gezeigt;
ein Router-Alias ist bis dahin nur die Einstellung. Keine erfundenen Anbieter oder
Fable-Modelle. Keine Behauptung über geladene Ollama-Modelle aus einem Heartbeat.
Androids lokaler Sprachdienst nennt sein internes Modell nicht. Handy-Befehle
sind Regeln, kein Handy-LLM. Audioaufnahme ist nicht dasselbe wie KI-Verarbeitung.

Der neue /api/phone/status-Heartbeat fragt weder Ollama noch Cloud-Anbieter ab.
Auch Sprach-Uploads, Listen-Synchronisation und die Vorbereitung eines Phone-Befehls verwenden ihn statt des bisherigen
/api/status, das zwei Ollama-Abfragen ausführt. Das entfernt vermeidbare Wartezeit,
ist aber noch kein gemessener Ende-zu-Ende-Latenzgewinn.

Beim Sprachknopf wird de-CH angefragt. Meldet Android das als nicht unterstützt
oder nicht installiert, wird einmal lokal mit de-DE neu gestartet. Es wird keine
Aufnahme zu Google hochgeladen und kein Sprachmodell automatisch heruntergeladen.
Ein Schweizer Locale-Tag garantiert keine gute Berndeutsch-Erkennung. Teilresultate
werden bereits während des Sprechens angezeigt; ausgeführt wird erst das finale
Ergebnis über den bestehenden Bestätigungsablauf.

Explizite Befehle wie «Mach mer d'Spotify uf», «Märk der Anja chunnt morn»,
«Ig muess Mischa alüte» und «Tue mer Milch uf d Iichoufslischte» werden lokal
zugeordnet. Notizinhalt und Namen bleiben erhalten. Das ersetzt kein akustisches
Dialektmodell und kein allgemeines Sprachverständnis. Verneinungen werden von
dieser zusätzlichen Dialektregel nicht in positive Befehle umgeschrieben.

Die Laptop-Interpretation hat einen präziseren Schweizerdeutsch-Prompt und folgt
nun der bestehenden Lokal-/Cloud-Einstellung inklusive Cloud-Sprachfreigabe über die gemeinsame generate-Funktion.
Der vorhandene Stillmodus bevorzugt bereits das installierte Schweizerdeutsch-
Whisper-Profil. Auf den Nutzergeräten werden keine Modelle automatisch heruntergeladen oder Einstellungen geändert.
Ein grosser Dialekt-Whisper ist auf dem Surface Book CPU voraussichtlich langsamer;
Qualität und Latenz müssen mit Raffaels echten, freiwillig aufgenommenen Beispielen
verglichen werden. Keine Behauptung eines besten Modells oder Skydive-Parität.

Update: APK darüber installieren (gleiche Signatur). Auf dem Laptop:

```bash
cd ~/Jarvis
git pull --ff-only
bash update.sh
```

Beim manuellen Betrieb vorher Strg+C und danach bash start.sh. Physischer Test
auf Pixel 10 Pro mit Berndeutsch und wechselnder Tailscale-Verbindung steht aus.

Signierte APKs erscheinen nach erfolgreichen Workspace-, Sprach- und Android-Buildchecks
auch als versionierte GitHub-Releases. Vorhandene Release-Dateien werden nicht
überschrieben. SHA256SUMS.txt wird mitgeliefert.
