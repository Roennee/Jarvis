# Bees unter Investitionen

Aktualisiere zuerst `~/trading-experiment` mit `git pull --ff-only`, anschliessend
Jarvis mit `bash update.sh`. Das startet einen laufenden Jarvis-Benutzerdienst neu.
Bei manuellem Betrieb den alten Jarvis-Server stoppen und `bash start.sh` ausführen.
Ein alter Bees-Terminal-Watcher muss einmal mit Ctrl+C beendet werden.

Öffne **Investitionen → Bees verbinden → Zugänge**. Speichere das bereits zum
LIVE-Ledger gehörende Kraken-Key/Secret-Paar. Vorhandene Gemini/Jev-Konfiguration
bleibt nutzbar; leere Felder ändern sie nicht. System-Schlüsselbund (`secret-tool`,
entsperrter Desktop) oder ausdrücklich eine private **unverschlüsselte** Datei
wählen. Ein fehlender Schlüsselbund fällt niemals still auf eine Datei zurück.
Danach startet erst **LIVE starten · echtes Geld** den echten 30-Minuten-Watcher.
Die aktivierten Optionen erneuern Gebühren und gleichen belegte Prämien ab.
Unbekannte Kontodifferenzen und ungeklärte Orders bleiben gesperrt.

Auf dem Pixel wird dieselbe Serveroberfläche im bestehenden Workspace geladen;
kein neues APK nötig. Laptop und Jarvis müssen laufen und über die bereits
abgesicherte Tailscale-Verbindung erreichbar sein. Im Telefon-Menü den bestehenden
Workspace öffnen, dann Investitionen. Direktes öffentliches Portforwarding ist
kein Bestandteil dieser Einrichtung.

## Daten und Prozessgrenzen

- Jarvis zeigt gespeicherte Bewertungen, Analysezeit und Gebührenablauf getrennt.
  Eine Seitenabfrage fragt weder Kraken noch Modelle ab. Gebühren stecken bereits
  im Netto; persönliche Baseline/Reserven und KI-Kosten sind ausgeschlossen.
- Die neue `bees_bridge.py` importiert keinen Trading-Code. Ausschliesslich die
  fest benannten UI-Aktionen gehen serverseitig an 127.0.0.1 mit zufälligem Bearer
  aus der privaten Trading-Sitzungsdatei. Kein CORS, Redirect oder Umweltproxy.
  Herkunft, Host und bestehender Jarvis-CSRF-Token werden vor POST geprüft.
- API-Schlüssel werden nur bei explizitem Speichern durchgereicht, nicht in
  Jarvis-DB, Export, Chat, Browserstorage oder Logs gespeichert. GET liefert nur
  Verfügbarkeitsmetadaten. Zugangsdialog nur auf dem eigenen entsperrten Gerät
  verwenden. Backend und Jarvis laufen als derselbe Linux-Benutzer.
- `Bees verbinden` startet nur die lokale Oberfläche. Es handelt nicht. Ein
  extern gestarteter Watcher wird weder beendet noch dupliziert. Schliessen der
  Jarvis-Seite stoppt den Watcher nicht. **Handel stoppen** fordert SIGINT nur
  beim eigenen Watcher an, liquidiert nicht und löscht kein Pending. Ohne Watcher
  fehlen automatische Risikoprüfungen. Wartungsabfragen zuerst beenden lassen.
- Handelslogik, Limit/IOC-Ausführung, Rückverfolgung von Teilfills, Risiko- und
  Strategy-Governance verbleiben vollständig im Trading-Projekt. Die Jarvis-KI
  bekommt keine neuen Tools zur Handelssteuerung. Diagramm und Lernstatus sind
  Beobachtungen; sie belegen keinen kausalen oder zukünftigen Gewinn.
- Ohne verbundenen Dienst bleibt die alte `/api/bees/local`-Dateiansicht verfügbar.
  Depot-/Berichtsimporte bleiben getrennt und kompatibel.

## Prüfung

80 Python-Tests bestanden (darunter sieben Bridge-Tests und ein neuer HTTP-Test).
Vier Node-Testdateien bestanden: Agenda, Audio-Capture, fortlaufende Aufnahme
und Dashboard-DOM inklusive Start/Stopp, Pending-Sperre,
nur lesendem Öffnen und vergänglichen Zugangsfeldern. Die zusätzlichen 590
Trading-Tests laufen offline ohne echte Konto-/Modellabfrage oder Order.

Der parallel aktualisierte Jarvis-Stand mit Phone-Synchronisation, Modellanzeige
und fortlaufender Aufnahme wurde erhalten. Dessen Korrekturen datierter Kalender-/Sprach-Testdaten wurden ebenfalls
übernommen; das Kalenderverhalten wurde durch die Bees-Anbindung nicht verändert.

`tests/browser_bees.py` enthält einen synthetischen Playwright-Test für Desktop
und Pixel-Auflösung. Er konnte in dieser Umgebung wegen fehlender Chromium-Binary
nicht laufen. Auf einem Rechner mit Playwright-Browsern:

```
python tests/browser_bees.py
# Alternativ vorhandenes Chromium:
CHROMIUM_PATH=/pfad/zu/chromium python tests/browser_bees.py
```

Screenshots enthalten ausschliesslich synthetische Werte und liegen in /tmp.
Kein physischer Pixel-, LIVE-Order- oder echter Schlüsselbundtest ausgeführt.
