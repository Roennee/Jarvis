# Verbindungen und Einrichtungsbedarf

## Google privat · Abruf und bestätigte Terminerstellung

1. Google Calendar API in einem eigenen Google-Cloud-Projekt aktivieren.
2. OAuth-Consent für privaten Nutzer konfigurieren; bei externer Test-App das eigene Konto als Testnutzer ergänzen.
3. OAuth-Client **Desktop-App** erstellen und die JSON ausschliesslich lokal unter `private/google-client.json` ablegen.
4. Auf dem Laptop `.venv/bin/python calendar_sync.py google-login` starten und im geöffneten Browser anmelden.
5. In Jarvis „Kalender → Google abrufen“. Es wird nur der primäre Kalender gelesen, inklusive Wiederholungen im Zeitfenster. Bestätigte Jarvis-Termine werden direkt in diesen Kalender geschrieben.

Scopes: `calendar.readonly` und `calendar.events`. Bestehende Anmeldung für Schreibzugriff erneut ausführen. Eine Test-App kann nach Ablauf ihrer Freigabe erneute Anmeldung benötigen. Der Adapter ist mit simulierten API-Antworten geprüft; persönliche Anmeldung und echte Kalenderdaten sind noch zu testen.

## Outlook geschäftlich · Abruf und bestätigte Terminerstellung

1. Eine vom Arbeitgeber zulässige Microsoft-Entra-Public-Client-App registrieren. Delegierte Berechtigung `Calendars.ReadWrite`, Device-Code/Public-Client-Flow erlauben. Tenant-Richtlinien können Administratorfreigabe benötigen.
2. Lokal `private/microsoft-app.json` erstellen: `{"client_id":"DEINE-APP-ID","tenant":"DEINE-TENANT-ID"}`.
3. `.venv/bin/python calendar_sync.py microsoft-login` starten. Den lokal angezeigten Anmeldecode ausschliesslich auf der angegebenen Microsoft-Seite eingeben, nicht im Chat teilen.
4. „Kalender → Outlook abrufen“. Es wird nur der Standardkalender gelesen. Wiederholungen werden über CalendarView aufgelöst; bestätigte Jarvis-Termine werden direkt angelegt.

Kalenderabrufe übertragen technisch notwendige Konto-/Anfragedaten an Google oder Microsoft. Die Modell- und Notizverarbeitung bleibt lokal. Token-Refresh erfolgt beim Abruf, zusätzlich ruft der laufende Jarvis-Server beide angemeldeten Konten alle 30 Minuten ab.

## Kalenderdateien und lokale Planung

ICS-Dateien aus Google oder Outlook lassen sich ohne OAuth importieren. Zeitraum: letzte 30 bis nächste 370 Tage. Wiederimport erkennt gleiche Einträge; entfernte Einträge werden bei ICS nicht gelöscht. Direkte Kontoabrufe ersetzen dagegen nur den zuvor gespeicherten Stand dieses Live-Anbieters und erst nach vollständig erfolgreichem Abruf. Lokal angelegte Termine bleiben getrennt. Zeiten werden als UTC gespeichert und in Europe/Zurich dargestellt. Schreibzugriff ab Server 0.9.3 ausschliesslich für bestätigte Terminvorschläge im gewählten Standardkalender.

## Tokenablage

Tokens liegen mit Dateirechten 0600 unter `private/`, nicht zusätzlich verschlüsselt. Benutzerzugang und Datenträgerverschlüsselung schützen sie. `private/` ist von Git und JSON-Export ausgeschlossen. Keine Kennwörter, Client-Dateien oder Tokens im Chat oder öffentlichen Repository teilen.

## Training

Eigene Oberfläche oder CSV mit `day,title,plan,result`. Beispiele unter samples sind Formatbeispiele, keine Trainingsvorgaben. Eine bestehende Trainings-App wird erst nach Auswahl der tatsächlichen Datenquelle angebunden.

## Depot

CSV `symbol,quantity,price,currency` erzeugt eine Momentaufnahme. Datum ist der Importzeitpunkt. Dezimalpunkt, Währung dreistellig. Die Historie bleibt erhalten; keine Livekurse, Währungsumrechnung oder automatische Handelsausführung. Depot und Bees sind getrennt.

## Bees · direkter lokaler Leseadapter

Nach Prüfung von `live_bees.py` und `live_experiment_report.py` im Trading-Repository liest Jarvis ausschliesslich `data/live_bees/state.json` unter `~/trading-experiment` (alternativ Umgebungsvariable `JARVIS_BEES_DIR`). Angezeigt werden nur `capital_eur`, gespeicherte `last_equity`-/`fees_eur`-Werte bekannter Bees und das Vorhandensein von Pending. Unbekannte Beträge bleiben unbekannt. Gebühren werden nicht ein zweites Mal abgezogen; externe AI-Kosten sind nicht enthalten.

Keine Imports des Trading-Codes, Subprozesse, Markt-/Kontenabfragen oder Zugriffe auf Konfigurationsdateien und Schlüssel. Dateizeitpunkt ist kein Beleg für laufenden Watcher oder aktuelle Preise. Feldauswahl mit synthetischem Zustand und Secret-Ausschluss getestet; echte Surface-Datei noch zu prüfen. Zusätzliche JSON-Berichte können manuell importiert werden.

## Pixel-Aufnahme

Browser: Seite offen und entsperrt halten. Android-Prototyp unter `android/`: Quick-Settings-Kachel öffnet die App, bei Bedarf nach Entsperren. Aufnahme startet aus sichtbarer Activity nach Mikrofonfreigabe. Microphone-Foreground-Service mit Stop-Benachrichtigung, lokale Speicherung, begrenzte Wake-Lock-Dauer und anschliessender expliziter Upload über Tailscale. Erfolgreicher APK-Build ist kein Gerätetest. Aufnahme ohne Entsperren wird nicht zugesagt.

## Gerätetests bei Rückkehr

1. Bestehende Notizen und neuer Chat bleiben nach Reload erhalten.
2. Piper-Serverstimme am Pixel nach bewusstem Klick testen.
3. 20 Sekunden Standarddeutsch aufnehmen, speichern und transkribieren.
4. Gleicher Text auf Schweizerdeutsch; Korrekturbeispiele speichern.
5. Mobilfunk, Netzunterbrechung und lokaler Audiodownload prüfen.
6. Kalenderanmeldung und Termine gegen Originalkalender vergleichen.
7. Android-App: Kachel, Mikrofonfreigabe, Sperren, Stoppen und Upload testen.

## Agenda und Pixel-Widget (Server 0.9.1 / Android 0.6.0)

Der Kalender zeigt anstehende Termine nach Tagen, mit Tagesauswahl, Kalenderfilter
und Titelsuche. Einrichtung und Terminformular sind eingeklappt. Beschreibungen
erscheinen erst beim Öffnen eines Termins als Text; Outlook-HTML wird für die
Anzeige bereinigt, der ursprüngliche Import bleibt erhalten. Neue Pixel-Importe
übertragen Kalendername und Ganztagskennzeichen. Bei alten Importen dienen
Mitternacht-zu-Mitternacht-Termine als Ganztags-Fallback. Erneut über das Pixel
abrufen, um die expliziten Angaben zu übernehmen.

Nach Installation der neuen APK in der Kalenderansicht „Schwarzes Agenda-Widget
hinzufügen“ wählen, oder auf dem Pixel den Startbildschirm gedrückt halten →
Widgets → Jarvis → Termine & Aufgaben. Auf einer eigenen Startseite platzieren
und an den Rändern möglichst gross ziehen. Die nutzbare Fläche und Abstände
bestimmt der Pixel Launcher; Systemleisten bleiben bestehen.

Das schwarze Widget zeigt drei laufende/anstehende Termine und drei offene
Jarvis-Aufgaben. Aufgaben mit Datum kommen zuerst (überfällige vor späteren),
danach Aufgaben ohne Datum, neueste zuerst. Tippen auf Termine/Aufgaben öffnet
die passende Jarvis-Seite; ↻ fordert einen Abruf an. Keine Aufgaben werden durch
Tippen auf das Widget erledigt.

Während mindestens ein Widget vorhanden ist, wird ein Android-Systemjob ungefähr
alle 30 Minuten und beim Öffnen/Verlassen der App angefordert. Android kann ihn
im Ruhemodus verschieben. Beim Abruf werden die auf dem Pixel zuletzt bestätigten
Kalender und bereits angemeldete Google-/Microsoft-Kontokalender aktualisiert,
danach die nächsten Termine/Aufgaben geladen. Die Pixel-Auswahl nach dem Update
einmal erneut bestätigen. Geräteprofile und vorhandene Berechtigungen bleiben
massgeblich. Jeder Kalender sollte nur über einen Abrufweg verbunden sein, damit
keine doppelten Termine entstehen. Es wird keine Quelle automatisch dedupliziert.

Laptop/Jarvis und Tailscale müssen für einen neuen Abruf erreichbar sein. Offline
bleibt der letzte erfolgreiche Widget-Stand mit Zeitstempel und Offline-Hinweis
sichtbar. Abgelaufene Termine werden bei der nächsten Widget-Darstellung
herausgefiltert. Ein fehlgeschlagener Kalenderabruf wird im Widget als Hinweis
angezeigt; bereits importierte Termine bleiben sichtbar. „Stand“ ist der Zeitpunkt
des Widget-Abrufs, keine Garantie, dass ein Kalenderanbieter aktuelle Daten geliefert
hat. Neuimporte können nur so aktuell sein wie die Android-Kalendersynchronisation.

Die bis zu sechs Einträge liegen im privaten App-Speicher (nicht in Android-Backups).
Bei Entfernen des letzten Widgets wird dieser Cache gelöscht und die Jobs beendet.
Der Startbildschirm zeigt die gewählten Termintitel und Aufgaben offen an. Der
Widget-Abruf führt keine KI-, Mikrofon-, Handels- oder Kalender-Schreibaktionen aus.

Validierung: Python-Projektions- und HTTP-Tests prüfen Rohdaten-Erhalt, HTML-Text,
Ganztagsmetadaten, sichere fehlgeschlagene Imports, Zeitgrenzen und begrenzte
Widget-Daten. JavaScript-Tests prüfen Zurich-Daten und Filter. Ein Browser-Check
mit synthetischen Terminen prüft Desktop/Pixel-Layouts und Fehlerzustände; die
Android-Pipeline kompiliert die APK und führt vorhandene Java-Tests aus. Ein echter
Pixel-Test von Launcher-Grösse, Kalenderberechtigungen, Offlinebetrieb und
Android-Hintergrundplanung bleibt nach der Installation erforderlich.


## Direkte Kalenderintegration (Server 0.9.3)

Einrichtung aktualisieren:

```bash
source .venv/bin/activate
python calendar_sync.py google-login
python calendar_sync.py microsoft-login
```

Beim Google-Login beide angezeigten Kalenderrechte erlauben. Bei Microsoft muss die Entra-App die delegierte Berechtigung `Calendars.ReadWrite` erlauben; ggf. ist eine Freigabe der Organisation nötig. Anmeldedaten bleiben lokal. Bereits eingerichtete reine Pixel-Kalenderimporte ersetzen diese OAuth-Schreibfreigabe nicht.

Bei einem Terminvorschlag zeigt Jarvis den Zielkalender an. Arbeit schlägt Outlook, Privat/Training/Studium/Investieren Google vor. Vor dem Bestätigen lässt sich das ändern; bei unklarer Kategorie muss ein Ziel gewählt werden. Ein Termin wird nur im gewählten Kalender angelegt, nicht in beiden. Ein allgemeines gesprochenes „Ja“ ohne Zielauswahl verweist auf den Vorschlag in der Oberfläche.

Bestätigen schreibt direkt in Google `primary` bzw. den Outlook-Standardkalender. Erst nach Bestätigung durch den Anbieter wird der Vorschlag angenommen. Bei Fehlern bleibt er offen. Wiederholungen verwenden dieselbe Google-Termin-ID bzw. Microsoft-transactionId. Nach einer bereits begonnenen Anfrage darf der Zielanbieter nicht gewechselt werden, damit eine unklare Netzwerkantwort keine Kopie im zweiten Kalender erzeugt. Der nächste Kontoabruf verwendet dieselbe externe Termin-ID und erzeugt keinen zweiten lokalen Eintrag. Keine Einladungen an Teilnehmer werden aus Gesprächsinhalten versendet.

Der laufende Server ruft beide angemeldeten Kalender beim Start und anschliessend alle 30 Minuten ab. Der Fehler eines Anbieters verhindert den Abruf des anderen nicht. Die Kalenderansicht zeigt pro Anbieter den letzten erfolgreichen Abruf oder einen Fehler. Offline bleiben die zuletzt erfolgreich abgerufenen Daten sichtbar. Das Dashboard selbst lädt keine frischen Anbietertermine bei jedem Klick. Das Widget kann zusätzlich einen Abruf anfordern.

Pro Kalender einen Abrufweg verwenden: den gleichen Kalender nicht gleichzeitig über Pixel und OAuth importieren, um doppelte Ansichten zu vermeiden. Der direkte Schreibweg funktioniert auch ohne Widget. Installation, OAuth-Freigabe und echter Schreibtest im persönlichen Konto sind nach dem Update noch erforderlich.
