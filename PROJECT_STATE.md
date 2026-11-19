# Project state and cross-chat handoff

Updated: 2026-11-19. Read alongside [README.md](README.md) before making changes.

## Why this file exists

A user installed a regressed APK after an assistant unknowingly built from an October 15 pinned integration. It displayed the obsolete "no Anki cards due, resuming normal combat" toast and lacked Vampire Bite and Blood Guard. This must not happen again. All game modifications and build inputs must be committed in the canonical game repository; the exact source for each built APK must be archived.

## Source and builds

- GitHub: `kd40000-dot/AndorsTrail-Anki-Combat`.
- Canonical branch: **`main`**, promoted from the successful self-contained recovery build at commit `b9ce5363d7e79d96e5cb3e83f026d6328ed433e7`. Older divergent `main` preserved at `checkpoint/pre-canonical-source-recovery-2026-11-19`. Always check latest `main` HEAD, not recovery checkpoints.
- Overlay: `andors-trail-combat/overlay/`. Both APK workflows must assemble from **the exact checked-out overlay at the workflow head commit**, layered onto pinned upstream Andor's Trail source. No checkout of a game overlay from `Anki-Android`.
- Upstream Andor's Trail commit `0dfa1f63ea6d944df2c6d34e641000c09d3e917e` is pinned as the external game engine baseline for reproducibility; this is distinct from the **removed Oct 15 customized game overlay pin**. Do not automatically track upstream master.
- Workflows: `.github/workflows/build_andors_trail_anki_combat.yml` and `.github/workflows/build_andors_trail_ui_playground.yml`.
- Each successful run uploads an APK and exact-built-source artifact with commit provenance. A new chat must validate branch HEAD and the produced source before presenting an APK.
- Android packages: game `com.gpl.rpg.AndorsTrail.dev`; Anki provider `com.ichi2.anki.retry`. Preserve the Binder-UID permission contract documented in `andors-trail-combat/README_INTEGRATION.md`.

## Known implemented in November 9 checkpoint (source verified)

- Persistent Auto Attack toggle, including across encounters and fleeing; Momentum and safety gating.
- Three-stage Momentum review authorization and chained attack behavior.
- Flee without Anki cards, preserving standard AP/turn rules.
- Silent fallback to normal combat when no Anki cards are due (no obsolete toast).
- Vietnamese dictionary and word translation support.
- Legacy vampirism hunger, daylight condition, and regeneration systems.

## November 19 starvation modification (source verified)

In `controller/VampirismController.java`, setting `CONDITION_STARVING` after the feeding timeout no longer subtracts 1 HP each turn. A starving vampire remains weakened and cannot regenerate from feeding while starving. Outdoor/daylight penalties are independent and remain in place. Feeding can reset the starving state.

## Latest verified self-contained build

- Combat workflow run: `44475117408` (success), APK artifact `14505453406`, exact-source artifact `14505847650`.
- UI Playground workflow run: `44475117441` (success).
- Verified build source commit: `b9ce5363d7e79d96e5cb3e83f026d6328ed433e7` (promoted to `main`). Future commits supersede this anchor only after their own validated builds.

## Not recovered / NOT VERIFIED

The user reports a more recent playable version contained **Vampire Bite** and **Blood Guard** abilities (and possibly additional new vampire class/feeding/blood power gameplay). Neither ability has been located in the accessible source of the November 9 checkpoint or the October 15 pinned game overlay. **Do not present the current checkpoint as the most recent fully featured APK**. Do not invent ability values or silently rebuild features from guesses. First look for later branches, PRs, run source archives, uploaded APKs, or user-provided last-known-good APK. Preserve these features in the canonical branch after recovery.

## Required developer procedure in EVERY new chat

1. Open this file and README via connected GitHub, not chat memory alone. Inspect `main`, active recovery branches, latest commits, GitHub Actions workflow source and exact source artifacts.
2. Confirm latest **verified good** gameplay source versus latest **chronological** commit. Do not assume they are identical.
3. Before editing, checkpoint main where appropriate. Apply changes only to canonical game repo; do not use historical Anki-Android game overlay.
4. Update gameplay code, resources, tests/feature-preservation guards and this state file **together**; ensure the workflow assembles from the edited commit, not a historical checkout.
5. Build and verify the APK, check compiled source and explicitly check known regression-sensitive features: silent no-cards fallback, Momentum, Auto Attack, flee, starvation rules, Vampire Bite, Blood Guard (once recovered).
6. Promote validated code to `main` and record exact SHA, artifact run and known caveats here. Do not abandon completed work in an unmerged temporary branch.
7. Never promise a missing or unfinished feature is present. If uncommitted features exist only in an APK, recover their source or state the limitation before claiming a release.

## Immediate next engineering task

Recover the full post-November-9 vampire class from the last known-good APK/source (Bite, Blood Guard, feeding UI), merge it into the canonical game overlay and verify the build. Until then, the recovery branch is a partial source recovery, not a full restore.
