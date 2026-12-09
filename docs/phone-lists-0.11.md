# Jarvis Phone 0.11.0

- Lokale Notizen einzeln löschen, mit Bestätigung. Vorhandene Texte und Zeitpunkte
  bleiben erhalten; IDs werden ergänzt, damit die richtige Notiz gelöscht wird.
- Einkauf, To Do und eigene Listen: Einträge hinzufügen, abhaken und einzeln löschen.
- Offline-Zuordnung eindeutiger Formulierungen: „Milch kaufen“ → Einkauf,
  „Mischa anrufen“ → To Do. Explizite Liste hat Vorrang: „To Do: Milch kaufen“.
- Eigene Listen: Menü → Notizen & Listen → Neue Liste oder „Liste Camping: Zelt“.
- „Auf die Liste Batterie prüfen“ fragt nach der Liste. Unklare freie Texte bleiben
  beim bisherigen Jarvis-Dialog; keine Behauptung vollständiger KI-Erkennung.
- „Notiz: …“ bleibt bewusst eine Notiz. Ein sprachlich erkannter Listeneintrag wird
  wie eine Texteingabe behandelt. Einträge mit „und“ bleiben als zusammenhängender
  Eintrag erhalten, damit zusammengesetzte Aufgaben nicht falsch getrennt werden.
- Hauptmenü: Notizen & Listen, Still zuhören/Stoppen, Vorschläge, Einstellungen.
  App-Rückweg, Startbildschirmwechsel, Sprache und Foto unter Einstellungen.
- Listen und Notizen bleiben lokal auf dem Handy. Keine automatische Synchronisation
  mit Outlook/Microsoft To Do oder Laptop. Notizen weiterhin exportierbar.
- Paketname bleibt ch.jarvis.phone. APK nur mit bestehender Signatur verteilen.

## Prüfung am 9. Dezember 2026

APK-Build und JVM-Tests erfolgreich. 15 Android-Instrumentierungstests auf API 35
bestanden, einschliesslich vier PocketStore-Tests für Migration, gezieltes Löschen,
Erledigt-Zustand und Schutz vor Überschreiben fehlerhafter Daten. Signaturfingerprint
stimmt mit CI-Build 0.10.3 überein. Kein physischer Pixel-Test. Der separate
Laptop-Sprach-Roundtrip scheitert weiterhin wie bereits vor dieser Änderung mit
StopIteration in tests/speech_roundtrip.py:26; nicht durch diese Änderung behoben.
