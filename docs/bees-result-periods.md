# Distinguish total result and strategy observation period

The result beneath each Bee's equity is now labelled **seit Experimentstart**.
The later figure is **Veränderung im Beobachtungszeitraum ab [recorded start]**.
The date comes from measurement_start_unix (the first verified mark), not from
strategy activation when no fresh measurement was available. Without that field,
the UI explicitly says the beginning was not recorded.

For the owner's screenshot, Trend has EUR226.78 of the original EUR300: total
net EUR-73.22. Its EUR-2.37 is only the change in the later observation period;
it is not the total result, refunded loss or extra deduction. Both use the same
saved marked book; old positions, fees and market movement are included under the
existing trial accounting. AI costs are excluded. Older losses remain in the total.

The review panel also explains when an alternate analyst was selected from a
previous successful full chain, or when no such verified alternative is saved.
Only allowlisted selection reasons are projected. The Trading component handles
model selection on a later scheduled review; Jarvis does not invoke an analyst,
change a strategy, or infer performance from the choice of model.

Checks: focused Python bridge/review/control tests and dashboard DOM assertions
cover both period labels and the recorded start display. No live model or account
calls and no physical phone test.
