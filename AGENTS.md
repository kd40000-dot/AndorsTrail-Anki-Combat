# Instructions to agents working in this repository

## Required first read

1. Open [HANDOFF.md](HANDOFF.md) — current compact cross-chat status, last requested change, latest build and outstanding validation.
2. Open [PROJECT_STATE.md](PROJECT_STATE.md) — detailed historical ledger and regression notes.
3. Open [README.md](README.md) — canonical overlay and build provenance safety.
4. Inspect live main HEAD, recent commits and workflow status. If handoff conflicts with code, investigate and update it.

## Mandatory after every change

**Always update root HANDOFF.md after any modification** to gameplay, UI, resources, tests, build scripts, configuration or release status, and record significant failed attempts or blockers. Prefer a single code+handoff commit or PR. Do not claim a task finished if the handoff remains stale. Record:

- user request, precise implementation, changed paths, relevant decisions;
- exact source SHA or branch (pending vs committed); checkpoint/rollback;
- test/build run outcome, GitHub run and artifact IDs, hashes when verified;
- distinctions between implemented, compiled, APK available, and confirmed on an Android device;
- unresolved regressions, screenshots, next concrete step;
- behavior to preserve from previous work.

Keep full engineering history in PROJECT_STATE.md, not solely in chat memory. Update README when canonical source/build procedures change.

## Build invariants

- Canonical game repo is kd40000-dot/AndorsTrail-Anki-Combat main; source overlay is andors-trail-combat/overlay/AndorsTrail/.
- Game workflows must assemble from their own checked-out overlay, not older customized source in kd40000-dot/Anki-Android.
- Preserve Momentum/AP flow, AnkiDroid integration, persistent Auto Attack, normal Flee, silent no-due-card fallback, vampire hunger without HP damage, Blood Power, mastery and powers, and native Andor's Trail UI.
- Never claim device confirmation based on GitHub Actions alone, and never invent a downloadable APK.
- Do not work asynchronously or promise future work; make and document changes in the current session.

**A fresh chat can resume by asking the assistant to read root HANDOFF.md via connected GitHub before editing.**
