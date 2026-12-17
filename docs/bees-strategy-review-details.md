# Saved strategy review details

Each Bee card now shows the specific saved failure and expandable review details.
A timeout means the analyst request did not return in time. KEEP means the review
completed and retained the current strategy; it is neither an adopted adaptation
nor proof of profitability. The owner's reported Trend failure was a timeout;
Rebound and Adaptive had accepted analyst + Jev responses and selected KEEP.

The same-origin dashboard response adds review_details from bees_review_status.py.
Only known local status labels, HTTP codes, known network/validation labels,
configured-model identifiers, timestamps and reservation metadata are returned.
No prompts, provider messages, account credentials or executable model output are
returned. Latest saved report time is distinct from current strategy status; a
changed status is explicitly labelled. Next-attempt time is a lower bound and
requires a running watcher and successful account/risk poll.

Projection reads at most 64 recent regular JSON reports (each <=1MB), rejects
symlinks, caches for 15 seconds, and isolates malformed files. It has no trading
imports, exchange calls, model calls, state writes or strategy activation path.
It runs in Jarvis so an existing Bees backend need not be replaced merely to show
these details. The Trading update increases the next background worker's socket
limit from 120 to 180 seconds; restart the owned watcher to use that change.

Checks: 12 focused Python bridge/projection tests and the Node dashboard DOM test
pass, including timeout/KEEP distinction, retry display, latest-report selection,
invalid-file isolation, cache expiry and suppression of untrusted source text.
No physical Pixel or real model invocation in this change.
