# Bees from Jarvis Phone: status, start, stop and controlled restart

Update Jarvis on the PC (`git pull --ff-only`, then restart jarvis.service). Reload
the workspace page in the phone app. Current Jarvis Phone already opens the same
workspace through long-press **Jarvis → JEV-Experiment**. The existing 0.14.2 APK
contains that shortcut; this change does not replace/sign/rebuild the APK.

PC must be awake, its Jarvis user service running, and the phone connected over
the existing Tailscale HTTPS setup. Stored Kraken/model credentials remain on the
PC. Opening the page reads saved status only and does not start trading. If the
Bees desktop service is stopped, use Bees verbinden, then LIVE starten. Neustart
is an explicit real-money watcher start, not a reboot of the PC or Jarvis service.

## Restart behavior

The same-origin POST is protected by the existing Host/Origin/CSRF guard. Jarvis
coordinates fixed authenticated loopback desktop API calls, so the installed Bees
backend need not be replaced merely to support the new button.

For an owned active watch process, send stop once, wait for process exit (45-second waiting budget, with individually bounded
status requests), verify no pending order/external watcher/invalid saved state, then
send start once with the selected auto-fee/reward options. An idle halted process
can be started through the same explicit restart action. Double clicks and other
start/maintenance actions are rejected during restart. Stopp cancels the queued
restart and requests stop from the owned backend. A terminal watcher or manual
account read is not replaced. No hard kill, ledger reset, pending clearance,
account-proof exception or order retry exists in this path.

The start response acknowledges a process request, not successful account checks
or completed trades. A new runner can still halt if its original safety checks
fail. An unconfirmed start is not repeated. Loss of the Jarvis connection shows
**Laufstatus unbekannt** and disables controls; a saved LIVE label is not retained
as evidence of a currently running watcher. Saved valuations remain visible.

Restart coordination is transient in the Jarvis process. Restarting Jarvis during
a pending stop/start interrupts that coordination; check status on reconnect and
make any further start explicit. The separately running owned Bees process may
continue when the phone page is closed or Jarvis is restarted. It still stops
with PC suspension/shutdown.

## Checks

19 focused Python bridge/review/control tests pass. The dashboard DOM test covers
the restart request, pending/in-progress gates, stop availability and connection
loss/recovery. Scenarios include confirmed stop-before-start, idle recovery,
double-click rejection, cancellation, stop timeout, newly pending state, external
watcher/maintenance/unknown status rejection and no repeated uncertain start.
No account/model calls, real orders or physical phone interactions were performed.
