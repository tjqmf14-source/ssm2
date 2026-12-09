# Offline stories and relic circuit implementation plan

**Goal:** Ship the accepted offline story replay and relic combo concepts, then update the USB phone while preserving its ledger.

**Architecture:** A separate adventure SQLite store persists pending/claimed story sessions and relic unlocks; existing idempotent reward ledger grants story rewards using stable event IDs. A pure Java, three-slot circuit interpreter emits bounded combat effects; derived hits never become root hits. Android dialogs provide replay, history, demo, and equipment selection.

**Tech stack:** Existing Android Java 17, SQLite, Canvas and JUnit. No new dependencies.

## Requirements
- Keep the current checkout and existing icon/motion changes together; no financial schema changes.
- Offline periods >= 5 minutes generate a persisted deterministic story; cap productive time at the existing storage cap. A first-run demo is visibly labeled and grants nothing.
- A story remains pending across restart until collected, cannot be overwritten by a later return, and rewards can be collected only once. Dismiss/replay do not collect.
- Three free starter relics demonstrate critical → acorn → lightning → shade on a lightning kill. Other relics unlock through story rewards. Three slots, no duplicates; order matters.
- One root proc per 1.5 seconds; at most three effects per root. Preserve ground/air targeting; no recursive proc or duplicate kill rewards.
- Update the existing personal package with the same signing certificate via install -r. Never uninstall, clear data, or execute destructive instrumentation against the personal package.

## Review focus
1. Clock rollback, first launch, short absence and offline cap.
2. Repeated resume, dismissal, process restart, duplicate collection, crash between reward grant and story completion.
3. Empty/duplicate/unknown relics, slot order, kill-gated shade and bounded chains.
4. Generated hit targeting, dead targets, stage transition and cooldown.
5. Existing signing identity, ledger row fingerprints and personal package safety.

## Tasks
- [x] Story model/store: deterministic scenes and loot, background marker, pending session, idempotent collection, history and reset. Test pure generation and QA-only persistence/reward retries.
- [x] Relic interpreter and selection: catalog, saved loadout, event progression and bounds. Test ordering, kill gates, unknown IDs and cooldown.
- [x] Connect Canvas combat effects and UI: story replay/skip/history/demo; camp circuit card and slot picker; deferred prompt after unlock; lifecycle-safe callbacks.
- [x] Verify unit suite, QA-only instrumented tests and debug build. Review the complete change and resolve findings.
- [x] Snapshot personal app/DB and signing certificate; build version 3.2.0; install -r; launch and inspect logcat; compare ledger fingerprints.
