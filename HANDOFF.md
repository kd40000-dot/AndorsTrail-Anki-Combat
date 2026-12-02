# LIVE HANDOFF — Andor's Trail + Anki Combat

**Start here in every new ChatGPT coding session.** This is the live, compact cross-chat status file. Read the [full chronological history](PROJECT_STATE.md) and [source/build safety rules](README.md) too. Last manually updated **2026-11-20**. GitHub main is authoritative: inspect actual HEAD and recent CI, since this document may lag an in-progress change.

## One-message resume prompt

> Continue my Andor's Trail + AnkiDroid project. Use connected GitHub to open https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/blob/main/HANDOFF.md and read PROJECT_STATE.md and README.md. Inspect current main HEAD, recent commits, Actions and exact compiled source. Resume from the latest verified state without losing implemented features. Update HANDOFF.md after **every change**.

## Repository and build source of truth

- **Canonical game repo:** [kd40000-dot/AndorsTrail-Anki-Combat](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat), **main** branch. Do not use a rollback branch as a release source. Preserve checkpoint branches for recovery.
- **Canonical game source:** andors-trail-combat/overlay/AndorsTrail/ in this repo. The two workflows assemble that checked-out overlay onto pinned upstream Andor's Trail engine SHA **0dfa1f63ea6d944df2c6d34e641000c09d3e917e**. A previous October 15 customized overlay from Anki-Android caused severe regression; never switch back.
- **Workflow paths:** .github/workflows/build_andors_trail_anki_combat.yml and .github/workflows/build_andors_trail_ui_playground.yml. They build APK + exact compiled source artifact; verify provenance and both workflow outcomes before claiming a release.
- **AnkiDroid provider:** separate repo [kd40000-dot/Anki-Android](https://github.com/kd40000-dot/Anki-Android), maintained branch **chatgpt/typed-retry-andors-provider**. User uses **AnkiDroid only**, not Anki Desktop.
- **Packages:** game **com.gpl.rpg.AndorsTrail.dev**; provider **com.ichi2.anki.retry**. Preserve Binder UID/permission contract in andors-trail-combat/README_INTEGRATION.md.
- **Avoid regressions:** Momentum, persistent Auto Attack, AP accounting for wrong/correct Anki cards, normal flee, silent no-cards-due fallback, Vietnamese word translation, vampire mechanics, and UI/sprite additions. Never restore obsolete "no Anki cards due" toast or deliver a partial game overlay.

## 2026-12-02 — AnkiDroid Retry false-positive typed answer (current external integration issue)

- **User screenshot confirmed:** On an AnkiDroid Retry card asking which ADB command lists connected devices with details, partial typed `adb devices` was marked `ANKI_CORRECT` though the required answer is `adb devices -l`. This is a **provider/card-template issue**, not Andor's Trail gameplay.
- **Diagnosed root cause:** the card's `card-retry-v2/back.html` accepted `.typeGood` with no `.typeBad` but ignored Anki's `.typeMissed` indicator for omitted characters. A matching prefix plus a missed suffix was therefore incorrectly considered correct.
- **Fix committed in the separate AnkiDroid repository:** [kd40000-dot/Anki-Android](https://github.com/kd40000-dot/Anki-Android), branch `chatgpt/typed-retry-andors-provider`, [source change 52cea019](https://github.com/kd40000-dot/Anki-Android/commit/52cea01999526cfc225fcbe9529dcd18b6ea24ed), followed by [handoff update 5a0d6bb](https://github.com/kd40000-dot/Anki-Android/commit/5a0d6bbf7f7bdfcbcd8058dcdd57389fe803651f). Updates the card template, adds a **native comparison guard** via `TypeAnswer` (which can correct false reports from an already-installed old back template), repairs the onscreen `ANKI_CORRECT` marker to `ANKI_WRONG` in that case, and adds regression tests. First-exposure blank exemption and existing Again retry logic were preserved.
- **Rollback:** `checkpoint/typed-retry-before-missing-character-fix-2026-12-02` in the AnkiDroid repository.
- **Release status:** source committed, but **no new AnkiDroid APK has been confirmed built**: as checked on Dec 2, GitHub Actions reported no new workflow run for the changed provider branch (last visible successful branch run was Oct 5, commit `95d8b65`). Do not claim this is fixed on the user's installed APK or offer an old APK as containing this fix.
- **Next:** investigate/trigger `build_typed_retry_apk.yml` on the maintained provider branch, verify new APK artifacts and actual compiled source; install on Android. Retest incomplete `adb devices` against `adb devices -l` → `ANKI_WRONG`, then full correct command → `ANKI_CORRECT`; verify eventual Again scheduling and dot display.
- Canonical **game** repository remains unchanged by the provider fix. Latest game APK recorded above remains the Vietnamese translation fix from 2026-11-20. User previously confirmed existing vampire powers worked on device and approved continuing Milestone 4, but the provider regression currently takes priority.

## Previous user-reported game issue and fix (2026-11-20)

- **Android screenshot:** tapping the compound **“thoả mãn”** in an Anki Vietnamese question displayed **“No offline dictionary entry.”** It means *satisfy; fulfill; meet (a requirement); be satisfied*.
- **Diagnosis:** bundled `anki_vietnamese_compounds.txt` correctly includes `thoả mãn`, and `AnkiWordTranslator` selects that compound, but the generated offline dictionary does not guarantee a matching headword; Java NFC normalization alone does not treat **thoả** and **thỏa** as the same spelling.
- **Source fix (committed in the same change as this note):** `tools/build_offline_anki_dictionary.py` guarantees both `thoả mãn` and `thỏa mãn` with equivalent English meanings and includes both as lexical compounds. Both APK workflows now assert the bilingual dictionary and segmentation assets contain both spellings. No runtime network service, translation UI, Anki review or game combat logic changes.
- **Exact compiled gameplay source:** [6f6185f59d524e5a2d9e8aae0a141b28026416ef](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/commit/6f6185f59d524e5a2d9e8aae0a141b28026416ef). This is the dictionary fix plus build guards and handoff; later documentation-only commits do not change compiled gameplay.
- **CI:** [Combat build/tests run 44695368213](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/actions/runs/44695368213) **success** (dictionary checks, Gradle unit tests, assembleDebug, ZIP validation); APK artifact **14609469842**, exact source artifact **14610357674**. [UI Playground run 44695368176](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/actions/runs/44695368176) **success**, APK artifact **14610343615**, source artifact **14610841209**.
- **Verified extracted APK:** `AndorsTrail-Vietnamese-Translation-Fix-2026-11-20.apk`, **122,428,505 bytes**, SHA-256 **02271519b2dfb9b61d2a54ef0084f116363f6fb64b86f3cec4953d43397ccb14**. GitHub artifact ZIP and APK archive verified, **2,516 APK entries**, manifest present, `jarsigner -verify` returned `jar verified.`; extracted APK assets independently checked to contain exact keys for **both** spelling forms in `assets/anki_vi_en_dictionary.tsv` and `assets/anki_vietnamese_compounds.txt`.
- **Status:** committed + CI build/tests passed + downloadable APK verified, **on-device visual/tap test not yet confirmed**. Next step: install the new APK and tap both spellings in an Anki question; do not treat old APK commit 30f7ed0 as containing this fix.

## Previous verified engineering request (2026-11-20)

**User's screenshots:** Crimson Claws appeared not to increase attack damage, and the Overview condition icons showed default icons rather than the Crimson Claws and Predator's Senses artwork.

**Code fix:**
- Combat already applied **+2 flat damage after a successful hit's armor resistance**, consuming one of **3 landed-hit charges** (misses do not consume them). The Overview stat widget was displaying the underlying base range without the bonus. Now Overview shows **21–25 → 23–27** while charges remain, without modifying the underlying range or double-applying damage.
- **Crimson Claws and Predator's Senses** actor conditions on Overview now use the same native-sized crimson claw/eye drawable assets as Skills/Powers and the in-combat status icons. Other condition artwork remains native. Countdown typography, icon dimensions and ordinary condition interactions remain native.
- Core files: HeroinfoActivity_Stats.java, CombatController.java, VampirismController.java, ActorConditionList.java, DisplayActiveActorConditionIcons.java, VampireConditionIconHelper.java and native TextView Bitmap method on TileManager. New unit tests and workflow guards cover these behaviors.
- **Exact compiled gameplay SHA:** [30f7ed0f407abf018567c15e1ee035c083071757](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/commit/30f7ed0f407abf018567c15e1ee035c083071757). Later documentation-only commit [bd508ccb](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/commit/bd508ccb10044ad188e8a39aa84f2abdb96ebba0) records validation, not new gameplay.
- **Combat Actions run:** [44690929993](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/actions/runs/44690929993) **success** (automated tests and APK), APK artifact **14608108444**, exact compiled-source artifact **14608707167**. **UI Playground run:** [44690929959](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/actions/runs/44690929959) **success**.
- **APK:** AndorsTrail-Vampire-Claws-Damage-Overview-Icons.apk; **122,428,468 bytes**, SHA-256 **9bc71723a108face4673bed1fcc7fffbe23054b5ad54532bb2515efa72e2b314**. Artifact ZIP, APK archive and debug signature verified; 2,516 APK ZIP members.
- **Rollback checkpoint:** checkpoint/pre-vampire-overview-damage-icons-2026-11-20.
- **Status distinction:** implementation completed; CI/build verified; artifact available; **NOT yet physically tested on the user's Android device**.

## Other implemented behavior to retain

- Integrated Anki combat with Momentum / attacks chaining and persistent Auto Attack (remains on until the user disables it). Wrong-card handling spends relevant AP without forcibly discarding every remaining action. Preserve normal Flee and silent no-card fallback.
- Vampire daylight/outside, hunger/feed, no starvation HP loss, Blood Power up to 100, and BP meter in bottom HUD even during Anki keyboard use. Saved WorldData counters preserve compatibility.
- Vampire Mastery rank/XP/points summary on **Overview**. Skills → **Vampire** uses native Andor's Trail skill-list and detail-dialog styling; Human skills remain intact.
- Active Anki-gated Rank-2 powers: **Crimson Claws** costs **15 BP**, adds **+2** after resistance to each of **3 successful melee hits** (no world-round decay, nonstacking refreshed charge count). **Predator's Senses** costs **10 BP**, adds **+8 attack / +5 block chance** for **five world rounds**, and refreshes rather than stacking. Both require attack AP, a correct card spends BP, and a wrong card costs AP but not BP.
- **Single Powers button in the former Feed slot next to Auto Attack**; no redundant separate Powers strip. **Feed** is inside the native dark/framed Powers menu. Only purchased powers appear; icons match Skills and current conditions. Claws status counts hits (3→2→1), Senses status counts rounds (5→0), in native status dimensions/text.
- Equipment-driven sprite customization and Vietnamese translation/cloze interactions are previous work areas: inspect current sources before changing or claiming runtime confirmation.

## Unresolved tests and next user-visible work

0. **Translation fix needs device confirmation:** install the **new verified APK from run 44695368213**, tap `thoả mãn` (and `thỏa mãn`) in an Anki question; expect English gloss, not “No offline dictionary entry.” APK asset inspection confirmed the definitions are bundled.
1. On device, compare attack range with Claws absent (e.g. 21–25) vs active (23–27), inspect actual landed damage for exactly +2 after resistance (not doubled), and check misses/world rounds don't waste hit charges.
2. On device, compare **Overview claw/eye icons** with skill/power picker and combat-HUD icons; check native status sizing, native countdowns, five-round Senses expiry, Feed inside Powers.
3. Regression-test Anki correct/wrong/no-due-card paths, persistent Auto Attack, Momentum, flee, BP, feeding, and older vampire saves as needed.
4. **Latest user task:** keep a GitHub handoff continuously refreshed so a new chat can resume. This file was added in response. There is no newer requested gameplay feature beyond the damage/icon change as of this entry.

## Mandatory handoff maintenance — after EVERY change

**This is a working requirement for all future assistants/agents on this project, not optional documentation.** Each code/resource/UI/test/config/build workflow modification must include a corresponding HANDOFF.md update before declaring the task complete. Update after a meaningful failed attempt or newly discovered blocker too. Prefer the **same commit/PR**; if tooling requires sequential file commits, publish the handoff before completion.

- Update **Last completed engineering request** with the exact change, files, reasons and intended behavior; keep PROJECT_STATE.md as detailed append-only history.
- Update **exact canonical gameplay source SHA**, checkpoints, workflow run outcomes and URLs, APK/source artifact IDs and verified hashes as applicable. Do not invent build provenance. Clearly separate **planned / committed / CI-built / artifact validated / user-device-tested**.
- Update the **unresolved tests**, regression risks, user-reported screenshots and next concrete action. Do not erase unresolved issues merely because CI passed.
- Preserve critical gameplay invariants, user preferences and known anti-regression rules. Note changed branch/purpose if temporarily working off main and whether promoted back to main.
- Before building, inspect live main HEAD, README, this file, PROJECT_STATE.md, the game overlay and workflow source; ensure compilation does not silently pull old Anki-Android integration. Compare exact built-source archive where relevant.
- Before any future chat claims success, independently check the source and Actions status. If actual GitHub files contradict HANDOFF.md, repair the handoff first.
- These instructions persist in GitHub, **not** in any one ChatGPT conversation. They do **not** mean a background process will update the file when nobody is working on it. Each new work session must follow them.

## Recent session timeline

- **2026-11-20 — tapped-word translation regression:** user screenshot showed `thoả mãn • No offline dictionary entry.` Lexical segmentation included the compound but generated vi→en dictionary did not guarantee it. Added both tone-placement spellings to the bundled dictionary builder and assertions in both workflows. **Both workflows passed**; new verified APK from gameplay commit `6f6185f`, checksum `02271519b2dfb9b61d2a54ef0084f116363f6fb64b86f3cec4953d43397ccb14`. The earlier `30f7ed0` APK is superseded. On-device tap test remains outstanding.
- **2026-11-20:** User requested an ongoing GitHub handoff, updated after every project change. Created HANDOFF.md at [ac22176](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/commit/ac22176eac69aba8f8fd8a19a818ee6a2dab4705); added [AGENTS.md](AGENTS.md) standing agent instructions at [fdf393d](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/commit/fdf393d7b2990afdee4c4da07cc04e060a7c3022); linked the handoff from README at [21ed92f](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/commit/21ed92fceb2e9c6ba415d69d8d4801ed6e611243); and updated PROJECT_STATE.md historical ledger at [7639c9f](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/commit/7639c9f22d5ab0e7a10459476e9b0fbe91a69ccc). No gameplay code changed; last compiled gameplay remains 30f7ed0. A live background update job has **not** been created: each agent must update this file after edits.
- **2026-11-20:** Verified Claws/Overview damage + shared vampire condition art code and successful APK build from exact code 30f7ed0. On-device testing still pending.
