# Andor's Trail + Anki Combat — canonical source

**Start here in every new ChatGPT / AI coding session.** First read the [LIVE HANDOFF](HANDOFF.md) for the last completed task, exact build status, outstanding verification, and cross-chat resume instructions. The authoritative game integration lives in this repository, not in an AnkiDroid snapshot.

## Source of truth

- Game repository: `kd40000-dot/AndorsTrail-Anki-Combat`
- Canonical development branch: **`main`**. All new changes and builds must derive from the latest verified `main` commit; the recovery branch is a historical checkpoint.
- Working source: `andors-trail-combat/overlay/AndorsTrail/`. GitHub Actions checks out its own exact commit and copies this overlay onto the upstream Andor's Trail checkout. **No separate historic Andor's Trail integration from `Anki-Android` may be used.**
- AnkiDroid is a separate provider app. Its source is `kd40000-dot/Anki-Android` / `chatgpt/typed-retry-andors-provider`. Never substitute this for the game repository.
- Build source provenance, exact source archive, and APK artifacts are uploaded by GitHub Actions.

## Build safety policy

1. Read [HANDOFF.md](HANDOFF.md), this README and [PROJECT_STATE.md](PROJECT_STATE.md) first. Check HEAD, branches, recent commits and workflows before modifying or building.
2. Make changes to the active canonical game overlay. Do not revert to, checkout, copy, or pin `c2a148e5c35a4bb70a1beb407be4787947759381` (October 15 game snapshot).
3. Keep all relevant game files in **this repository**, including new vampire classes, abilities, resources, UI and tests. Do not leave features only in a generated APK, temporary worktree, another chat, or separate unmerged branch.
4. Use a checkpoint branch before risky changes; merge/promote successful changes into `main`. After **every change**, update [HANDOFF.md](HANDOFF.md) with latest status, code/build evidence and next steps; at significant milestones also update [PROJECT_STATE.md](PROJECT_STATE.md), test guards and the canonical build. Never mark a missing feature as confirmed.
5. Verify *the source actually included in the built APK*, not just what a branch contains. Refuse to call a build 'latest/full' unless all features expected in PROJECT_STATE are present. Compare exact build-source artifact when uncertain.
6. Never infer that a commit date or a successful GitHub build means feature completeness. The latest previously **installed/tested** user APK can have newer features than GitHub if code was never committed.

## Current development status

The verified self-contained build retains Momentum, persistent Auto Attack, fleeing, the silent no-Anki-cards-due fallback, and non-damaging vampire starvation. Vampire Mastery ranks, skills and active powers **Crimson Claws** and **Predator's Senses** are implemented and build-tested as of November 19, 2026. The native combat Powers picker sits in the former Feed slot beside Auto Attack (Feed is now a menu option); there is no extra Powers bar. Active Claws and Senses conditions reuse their crimson skill icons with remaining hits/rounds shown on each status icon. Continue on the latest verified `main` source. These powers must still be verified on-device.

See [HANDOFF.md](HANDOFF.md) for the **live current handoff**, [PROJECT_STATE.md](PROJECT_STATE.md) for the full historical ledger, and [AGENTS.md](AGENTS.md) for mandatory handoff-update instructions. Each future change must refresh HANDOFF.md before the task is called complete.
