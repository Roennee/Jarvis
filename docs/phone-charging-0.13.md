# Jarvis Phone 0.13 – stilles Zuhören am Strom

APK als Update installieren. Die Ladeautomatik ist entsprechend dem Auftrag
standardmässig aktiviert. Sie reagiert auf jede Stromversorgung, auch eine
Ladestation. Es gibt keine Erkennung der Wohnadresse.

Jarvis lange drücken → Einstellungen → Verbindung & Sprache → Ladeautomatik
einrichten. Mikrofon und Benachrichtigungen erlauben und Jarvis als digitalen
Standardassistenten wählen. Android ersetzt dabei den bisherigen Standardassistenten.
Die Auswahl ist für den Hintergrundstart bei gesperrtem Gerät erforderlich.
Bei sichtbarer Jarvis-App ist der Ladestart auch ohne Assistenten-Wechsel möglich.

Der vom System gebundene VoiceInteractionService beobachtet den Ladezustand.
Das Mikrofon läuft im vorhandenen sichtbaren Foreground-Service. Ausstecken
stoppt nur eine von der Ladeautomatik gestartete Sitzung. Ein manueller Stopp
unterdrückt den nächsten Autostart bis zum erneuten Einstecken. Der Schalter in
Verbindung & Sprache deaktiviert die Ladeautomatik dauerhaft.

Automatische Sitzungen laufen im Stillmodus, solange das Gerät eingesteckt ist.
Vorschläge und kurzlebige Audioverarbeitung nutzen denselben bestehenden Pfad zum
privaten Laptop. Tailscale, Laptop und Sprachverarbeitung müssen dafür erreichbar
sein. Androids Mikrofon-Indikator und die Stopp-Benachrichtigung bleiben sichtbar.
Nach erzwungenem Beenden der App ist ein erneutes Öffnen erforderlich. Der echte
Lade-/Sperrbildschirmablauf muss auf dem Pixel 10 Pro geprüft werden.

## Update bei altem Checkout

Fehlt update.sh, müssen zuerst die neuen Dateien geholt werden:

```bash
cd ~/Jarvis
git pull --ff-only
bash update.sh
```

Bei manuellem Serverbetrieb vorher Strg+C und anschliessend `bash start.sh`.
