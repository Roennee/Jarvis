# Desktop und Jarvis Phone 0.12

## Gemeinsame Daten

Desktop aktualisieren und Phone-APK 0.12 als Update installieren. Am Handy dieselbe
HTTPS-Tailscale-Adresse unter Verbindung & Sprache verwenden. Bei geöffneter
Phone-App werden alle 15 Sekunden Änderungen abgeglichen. Ohne Verbindung bleiben
sie auf dem Handy. Der Laptop ist die gemeinsame Ablage.

Vorhandene Handy-Notizen und Listen werden beim ersten erfolgreichen Kontakt
übernommen. Desktop-Notizen erscheinen auf dem Handy, Phone-Notizen unter Notizen
am Desktop. To Do ist mit den Desktop-Aufgaben verknüpft. Einkauf und eigene Listen
liegen am Desktop unter Aufgaben → Gemeinsame Listen. Löschungen und Erledigt-Zustand
werden übertragen. Veraltete widersprüchliche Änderungen überschreiben keine neuere
Serverversion. Der lokale Wunsch wird als Konfliktnotiz zur Prüfung gesichert.

Die Synchronisation ersetzt den Handy-Speicher erst nach erfolgreicher Antwort.
Während des Abrufs erfasste Änderungen bleiben erhalten. Servermigration erstellt
vor der Umstellung eine Datenbanksicherung. Datenbankexport enthält die Listen.

## Zuhören zuhause

Unter Aufnehmen den Eingang auswählen und „Zuhause fortlaufend still zuhören“
aktivieren. Die Auswahl des Mikrofons und die Freigabe des Dauerbetriebs werden im
Browser gespeichert. Der nächste Seitenstart versucht die freigegebene Aufnahme
wieder aufzunehmen. Browser-Mikrofonberechtigung ist erforderlich.

Abschnitte dauern höchstens 30 Sekunden. Während Transkription/KI-Verarbeitung ist
die Aufnahme pausiert, sichtbar im Status. Dadurch bleibt die Warteschlange begrenzt.
Stoppen beziehungsweise Abwählen beendet den Dauerbetrieb. Laptop und Browser
müssen laufen. Schlafmodus, Browser-Hintergrundbeschränkungen und Mikrofonentzug
können die Aufnahme unterbrechen. Ein lückenloser systemweiter Hintergrunddienst
und eine automatische Erkennung des Aufenthalts zuhause sind noch nicht enthalten.
Audio und Transkripte des Stillmodus werden vom bestehenden kurzlebigen
Verarbeitungspfad entfernt. Vorschläge bleiben zur Bestätigung erhalten.

Für ein rauschendes Laptopmikrofon zuerst das Pixel im bestehenden stillen Modus
als Aufnahmegerät testen oder ein vorhandenes kabelgebundenes Headset nutzen.
Ein RNNoise-Filter über PipeWire ist nach Prüfung der lokalen Audioumgebung möglich.
Das Rauschen selbst und die Qualität auf Raffaels Laptop sind noch nicht gemessen.

## Modell und JEV

Die Kopfzeile nennt das konfigurierte Modell, tatsächlich in Ollama geladene Modelle
und das zuletzt zur Antwort verwendete Modell einschliesslich Cloud-Router-Ergebnis.

Investitionen zeigt aus ~/trading-experiment/data/live_bees/state.json die gespeicherten
Werte für vier Bees inklusive Parrondo. Alternativer Ordner über JARVIS_BEES_DIR.
Equity, Cash, Netto-P/L, Gebühren, Ausführungen und Positionen erscheinen als Tabelle.
Dateistand und letzte vollständige Analyse sind sichtbar. Gebühren werden nicht
nochmals vom gespeicherten Nettoergebnis abgezogen. Die Anzeige aktualisiert alle
30 Sekunden. Die Zustandsdatei liefert keine Bestätigung, dass der Watcher läuft.

## Validierung am 15. Dezember 2026

80 Python-Tests im integrierten Stand, JavaScript-Aufnahme-/Dauerbetrieb-Prüfungen, Android-Build,
JVM-Unit-Tests und 19 Android-Laufzeittests auf API 35 bestanden. Vier neue
Android-Tests prüfen stabile IDs, während des Abrufs eingegebene Änderungen,
Löschungen und die Sicherung von Abgleichkonflikten.

Die DOM-Integration mit temporärem Server und Testdaten prüft gemeinsame Listen,
Abhaken, Modellanzeige und JEV-Tabelle. Ein visueller Browser-/Gerätetest und die
reale Mikrofonqualität am Surface Book beziehungsweise Pixel stehen aus.

Der synthetische Piper/Whisper-Sprach-Rundlauf besteht ebenfalls wieder. Seine
Aufnahme wird jetzt ausdrücklich im Protokollmodus angelegt. Der Kalender-Test
nutzt ein relativ zum Testtag liegendes Datum.

Signatur-SHA256 der APK stimmt mit dem bisherigen 0.11-Build überein. Die
Serveränderungen sind noch auf dem Nutzer-Laptop einzuspielen.
