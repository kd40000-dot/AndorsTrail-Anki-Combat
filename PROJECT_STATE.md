# Project state and cross-chat handoff

Updated: 2026-11-20. **Start with [HANDOFF.md](HANDOFF.md) for live current status**, then read this full historical record alongside [README.md](README.md) before making changes.

## Why this file exists

A user installed a regressed APK after an assistant unknowingly built from an October 15 pinned integration. It displayed the obsolete "no Anki cards due, resuming normal combat" toast and lacked features from the user's more recent app. This must not happen again. All game modifications and build inputs must be committed in the canonical game repository; the exact source for each built APK must be archived.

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

## Blood Power milestone 1 (implemented and build-verified)

- Blood Power is independent of the 8/20-round hunger states. Capacity 100; transformation and first load of an older vampire save initialize 50; feeding on eligible prey adds 25 (capped at 100).
- No passive Blood Power decay or spending yet. A guarded `trySpendBloodPower` API exists for future abilities, but no existing attacks or spells consume it.
- Saved using the existing serialized `WorldData` timer map with a new namespaced integer counter; no save-file layout/version change.
- The persistent bottom character-status panel shows a native-styled BP meter alongside HP and XP only while playing as a vampire. The BP meter remains visible while answering Anki cards.
- Rollback: `checkpoint/pre-blood-power-milestone-2026-11-19`. Main implementation: `4d15681e7d88567eb0d79aa22dc2aeb33a2f1226`.

## Latest verified self-contained build

- **Milestone 1 combat workflow**: [run 44485133111](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/actions/runs/44485133111) — success, including `WorldDataCounterTest` and APK archive verification.
- **Milestone 1 combat APK artifact**: `14510218657`; exact-source artifact: `14510566306`.
- **Milestone 1 UI Playground workflow**: [run 44485133071](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/actions/runs/44485133071) — success.
- **Verified gameplay-source commit:** `47a0eb887a7164e9b50556b0a308673da52669b5` on `main`. The APK corresponds to this exact commit. A future documentation-only commit does not supersede gameplay source; use latest validated code commit for APK provenance.
- Rollback: `checkpoint/pre-blood-power-milestone-2026-11-19`.

## Deferred scope

At the user's request, recovery of the uncommitted vampire abilities previously discussed is **on hold**. Their absence is not a release blocker, and a new assistant should not bring them up or attempt recovery unless the user explicitly requests it. Other existing features and their regression checks remain in scope.

## Required developer procedure in EVERY new chat

1. Open this file and README via connected GitHub, not chat memory alone. Inspect `main`, active recovery branches, latest commits, GitHub Actions workflow source and exact source artifacts.
2. Confirm latest **verified good** gameplay source versus latest **chronological** commit. Do not assume they are identical.
3. Before editing, checkpoint main where appropriate. Apply changes only to canonical game repo; do not use historical Anki-Android game overlay.
4. Update gameplay code, resources, tests/feature-preservation guards and this state file **together**; ensure the workflow assembles from the edited commit, not a historical checkout.
5. Build and verify the APK, check compiled source and explicitly check known regression-sensitive features: silent no-cards fallback, Momentum, Auto Attack, flee, and starvation rules. Do not gate builds on deferred abilities.
6. Promote validated code to `main` and record exact SHA, artifact run and known caveats here. Do not abandon completed work in an unmerged temporary branch.
7. Never promise a missing or unfinished feature is present. If uncommitted features exist only in an APK, recover their source or state the limitation before claiming a release.

## Immediate next engineering task

Continue feature work from the latest verified `main` source and follow the source provenance/build validation process. No deferred vampire-ability recovery work is planned.
## 2026-11-19 character HUD and keyboard fix (build verified)

- Keep character portrait, HP, XP, and vampire-only BP visible above the soft keyboard using IME-aware root layout insets and `adjustResize` on MainActivity.
- Move BP from the combat action bar (hidden during Anki prompts) into `StatusView` and `statusview.xml`. Refresh at turn transitions and after kills.
- Preserve native RangeBar styling, gameplay HUD positions, and the persistent source-build safety checks.
- Rollback checkpoint: `checkpoint/pre-statusbar-keyboard-bp-fix-2026-11-19`.

- Exact gameplay commit: `2307352c824db6aa306a0811fd2349f5e956cfbc`.
- Combat run `44500698247` succeeded (tests plus APK verification), APK artifact `14517655929`, exact source artifact `14517641376`.
- UI Playground run `44500698254` succeeded.
- IME behavior is code/build verified but still needs on-device confirmation with the user's Vietnamese keyboard.

## 2026-11-19 Anki quiz UI cleanup

- Removed the duplicate Flee button next to the Anki Momentum heading (`combatview_anki_quiz_flee`) and its click listener. The main combat bar Flee button and underlying flee logic remain untouched.
- Combat and UI workflows succeeded for gameplay commit `88ac3ed1a91a93e63b92aced2b7232a9df4be20f` (runs `44503279011` and `44503279048`). Combat APK artifact: `14518192832`; exact built-source archive: `14518885963`.
- Rollback checkpoint: `checkpoint/pre-remove-duplicate-quiz-flee-2026-11-19`.

## 2026-11-19 vampire Milestone 2 — active feeding

- **Combat feeding**: vampires may choose **Feed** against an adjacent, living humanoid/animal/giant/reptile; available once per target per encounter. Requires an Anki review when cards are due, costs one normal attack's AP, grants +15 BP and resets hunger; unsuccessful review loses attack AP and gives no blood. The selected action can be changed to Feed even while an Anki question is already open. No special damage or victim kill is generated by this action.
- **Inventory feeding**: `Feed (6 raw meat)` appears for vampires when at least six of the base game's `meat` item are in inventory. A single selection removes exactly six, resets hunger and grants +10 BP. Item-use AP cost applies in combat. Does not apply six individual food item effects.
- **Automatic feeding on kills** remains unchanged (+25 BP and +2 HP for eligible prey).
- **Compatibility**: hunger/starvation, Momentum authorization, flee, keyboard-safe status bar, AP, and silent no-card fallback are retained. A no-due-card fallback may authorize feeding under standard combat AP rules.
- Working branch: `chatgpt/vampire-active-feeding-m2-2026-11-19`; rollback branch: `checkpoint/pre-vampire-active-feeding-2026-11-19`. Build verified from canonical source (details below).

### Milestone 2 verified build and handoff

- **Gameplay/compiled source commit:** `5ce1d36f32966ee2e6635494a06b97cc1e912e1b` on canonical `main`.
- **Combat build and tests:** GitHub Actions run `44506377323`, success. APK artifact `14520276216`; exact source archive `14520231472`.
- **UI Playground build:** GitHub Actions run `44506377489`, success.
- **APK SHA-256:** `b21deed513395785197d719cd4202c621211f52898874fe862a6e6c0dfe7fc80`.
- APK zip integrity and direct Android APK format verified; on-device combat/inventory interactions still require a playtest.
- Checkpoint: `checkpoint/pre-vampire-active-feeding-2026-11-19`.

## 2026-11-19 Manual feeding → Auto Attack handoff

- Fixed the Momentum 2/3 regression: a successful Anki-gated Feed now rejoins the normal automatic attack scheduling path when Auto ON, authorization, AP, target, and health safety allow it. Previously Feed only called `continueMomentumOrRequestCard()`, never `scheduleAutoAttack()`, so it could stall until Attack was tapped manually.
- Applies only to manual feeding against living prey; once-per-enemy and BP gain unchanged. Momentum 1 still requires a new card for further actions.
- Rollback checkpoint: `checkpoint/pre-feed-auto-attack-resume-2026-11-19`.

### Feed-to-Auto-Attack fix — verified build

- Gameplay commit `868596772271d6d83b1d2127ff02d9c7231e9e97` on canonical `main`. Auto ON resumes after manual feeding at Momentum 2/3 with existing authorization, AP, selected target, health threshold and Anki gating intact.
- Combat build/test run `44513312140` succeeded. APK artifact `14523783087` and exact build-source archive `14523269199`.
- UI Playground run `44513312080` succeeded.
- Verified ZIP integrity and extracted APK format. APK SHA-256: `94e0d4544661759b8070c4d0f8452d237526f35e45468481fe52f006f102b41f`. Device-level playtest is still required to confirm interaction timing.
- Rollback checkpoint: `checkpoint/pre-feed-auto-attack-resume-2026-11-19`.

## 2026-11-19 Vampire Mastery foundation (Milestone 3A)

- Newly turned and existing vampires start at **Rank 1 Fledgling** with **0 mastery XP and 0 spendable points**. No supernatural powers are granted upon transformation or rank-up.
- Five ranks: Fledgling (0 XP), Night Stalker (100), Blood Adept (250), Vampire Lord (450), Elder Vampire (700). Each rank gained grants one unspent mastery point. Points are reserved for a later explicit purchase UI: no active abilities can be purchased or used yet.
- XP awards: manual feeding +5; eligible kill/feeding +2; complete a qualifying encounter while still starving +5 once per encounter. Six raw meats award zero mastery XP. Quest rewards reserved for later.
- Mastery counters persist in WorldData without save format changes; tests cover counter serialization. Stats tab shows rank, progress, and unspent points only for vampires.
- Rollback: `checkpoint/pre-vampire-mastery-2026-11-19`. UI still requires an on-device playtest.

### Vampire Mastery 3A — verified build

- Gameplay source commit `6c9542566353d3ec317b85b96a1e5633d428358e` (main). Combat build/test run `44516907532` succeeded; UI Playground run `44516907356` succeeded.
- Combat APK artifact `14524949465`; exact built-source archive `14524969552` from the same SHA.
- APK tested as ZIP with 2,513 members; SHA-256 `5fa56b5d13a1750b61e328c3495cb51bf66f313639eccced55de8c24e37c8fba`.
- In-game progression/UI still needs a device-level playtest. Milestones 3B (unlock purchasing) and 3C (first powers) are **not yet implemented**.

### Mastery 3A successful Android builds

- Canonical gameplay source `6c9542566353d3ec317b85b96a1e5633d428358e`; the following GitHub Actions runs built from this exact SHA.
- Combat build and unit tests: run `44516907532` **success**, APK artifact `14524949465`, exact compiled-source archive `14524969552`.
- UI Playground build: run `44516907356` **success**.
- Extracted APK integrity verified; SHA-256 `5fa56b5d13a1750b61e328c3495cb51bf66f313639eccced55de8c24e37c8fba`.
- Device gameplay validation outstanding. Neither active powers nor skill-purchase controls are in 3A; those are separate milestones.

## 2026-11-19 Vampire Mastery XP progress bar

- Added a native, crimson-themed RangeBar inside the Overview → Vampire Mastery section, matching the character HP/XP/AP progress-bar styling.
- The bar shows **XP earned within the current rank**, not all-time XP. At Rank 2 with 120 total Mastery XP it shows 20/150; at maximum rank it displays a full bar. Existing text continues to show total Mastery XP and threshold.
- Vampire-only visibility remains controlled by the existing section. No new powers, unlocks, combat changes, or save-format changes.
- Rollback checkpoint: `checkpoint/pre-vampire-mastery-xp-bar-2026-11-19`.

### Mastery XP progress bar — verified build

- Game source commit: `1daed574f2eb801d68654b3eab2385984df65733` on canonical `main`.
- Combat build/tests: GitHub Actions run `44522089726` **success**. APK artifact `14528336590`; exact compiled-source archive `14527949115`.
- UI Playground run `44522089703` **success**.
- APK archive integrity verified; SHA-256 `0a012cb846ef0e5df4e785bdce38dc1bd130c58709ea5b771159810156e18335`.
- Native rank-relative Vampire Mastery XP meter on Overview, hidden for non-vampires. At max rank it remains full. Gameplay behavior unchanged. On-device UI still requires confirmation.

## 2026-11-19 Vampire Mastery ability-unlock interface (Milestone 3B)

- Added two ability rows directly under the Vampire Mastery XP bar on the character Overview screen: **Crimson Claws** and **Predator's Senses**. Both require Vampire Rank 2 and cost **1 mastery point** apiece.
- Locked states distinguish rank requirement vs insufficient mastery points; unlocked state is displayed after explicit user confirmation. Purchase is permanent, cannot be repeated, and deducts points only upon a successful authorized purchase. Rank-up alone grants no power.
- Unlocks stored in a namespaced bitmask integer counter (`vampire_unlocked_abilities`) inside the existing serialized `WorldData` map. Transformation and non-vampire reset clear the counter. Save/load test expanded and a pure eligibility regression test added.
- **Important scope boundary:** the unlocks are saved choices for the future ability implementation. Crimson Claws and Predator's Senses have **no combat effects or activation controls** in Milestone 3B. The purchase confirmation and purchased state explicitly disclose this.
- Rollback: `checkpoint/pre-vampire-ability-unlock-ui-2026-11-19`. Gameplay/Anki behaviors unchanged.

### Milestone 3B verified build and provenance

- Gameplay commit: `2455743d1cd98404ef1f3d95fd1055d67ba44a65` on canonical `main`.
- Combat build and regression tests: GitHub Actions run `44537175489` **success**; APK artifact `14535827939`; exact compiled-source archive `14537335605`.
- UI Playground build: run `44537175552` **success**.
- Purchase requirements and confirmations are compiled, with saved bitmask plus save/load and eligibility tests. The unlocked effects remain intentionally inactive until 3C. Device UI interaction still requires a playtest.

- Verified APK archive integrity (2,513 APK members), SHA-256 `0e3f83489b3c32eeec21e48a0786deb579dec150a20d1ced6d4f43bb6eb62b2e`. Android archive extracted as `AndorsTrail-Vampire-Ability-Unlock-Interface.apk`.

## 2026-11-19 Skills page form tabs and Vampire Mastery relocation

- **Human** and **Vampire** are dynamic form tabs beneath the existing All/Unsorted skill filters. Human keeps the upstream Skills list, upgrades, sorting and category behavior. Vampire hosts the entire existing Mastery panel (rank, XP bar, rank points, ability locks/purchases/confirmations), removed from Overview.
- **Eligibility:** Human is always registered; Vampire appears only while the player currently has the Vampirism condition. Normal humans see no vampire tab. When a new form is implemented, register its ID, name, availability predicate, and panel factory in `SkillFormRegistry`; tabs are generated from all eligible forms and horizontally scroll if needed. A conceptual Werewolf form is not implemented or shown.
- **Screen ownership:** `HeroinfoActivity_Skills.java` (overlaid), `heroinfo_skill_list.xml`, `SkillFormRegistry.java`, `VampireSkillPanel.java`, `heroinfo_vampire_skill_panel.xml`. Overview no longer contains vampire-specific UI. Form selection is transient fragment UI state, not a save-file field.
- No changes to Vampire XP, mastery purchasing, Anki gating, buffs, AP, or save data. Unlocks remain purchased but cannot be activated until the future abilities milestone.
- Rollback checkpoint `checkpoint/pre-polymorphic-skills-tabs-2026-11-19`.

### Dynamic Skills form tabs — verified APK

- Exact compiled gameplay commit: `cfd6cab263f5ec107d67aa69acd6da47cf23c634` on canonical `main`.
- Combat APK build and unit tests: GitHub Actions run `44546286499` **success**, APK artifact `14539783127`; exact built source artifact `14541791880`.
- UI Playground build: run `44546286349` **success**.
- APK ZIP validated (2,514 members) and AndroidManifest.xml checked. APK SHA-256: `df3859b786c3a67b1c0b285afe7998f443fe745490f61514d7b5a63cc2b9f001`.
- Extracted APK: `AndorsTrail-Skills-Form-Tabs-Vampire.apk`. Device UI playtest remains outstanding; future Werewolf is an extension point only, not an enabled tab.

## 2026-11-19 Vampire Skills native list + Mastery Summary correction

- User screenshot confirmed that previous migration moved too much. **Overview** once again holds only Vampire Mastery rank, XP-to-next-rank text, rank-relative crimson XP bar, and available Mastery points; no purchase buttons or ability entries are on Overview.
- **Skills → Vampire** contains only individual vampire ability entries, now inflated from the same native `skill_listentry_view` as Human skills; two distinct crimson vector icons for Crimson Claws and Predator's Senses; native separator and matching text sizing. All/Unsorted remain Human filters.
- Tapping a Vampire skill opens `VampireSkillInfoActivity` using the same `skill_info_view` and dialog theme as the regular `SkillInfoActivity`, with title icon, detail, planned effects clearly marked not yet active, requirements, and **Level up / Close**. Level up preserves the existing 1-point, Rank 2, once-only permanent purchase rules and confirmation; disabled for insufficient points or already unlocked.
- `HeroinfoActivity_Skills.onResume()` refreshes Vampire rows after the popup. Future form registry retained unchanged. No ability combat effects, vampire XP thresholds, AP/Anki changes, or save-layout changes.
- Rollback: `checkpoint/pre-vampire-skill-list-native-popup-2026-11-19`.

### Native Vampire Skills list and Overview summary — verified APK

- Exact built gameplay source: `b00c4b91c4be0627f1a22ac8c1bd69b1582051c8` on canonical `main`.
- Combat workflow run `44550018395`: **success**, including Gradle build/tests, APK artifact `14544085384`, exact source archive `14543106079`.
- UI Playground run `44550018482`: **success**.
- Extracted APK `AndorsTrail-Vampire-Skills-Native-Popup.apk`: valid Android APK/ZIP; SHA-256 `9e6528de7438475dbe3d0ed428a9672d17bf7c76e921632c761d6353aece9763`.
- On-device visual and interaction verification still required. Specifically confirm the Overview Mastery section, crimson icon rendering, native skill dialog layout, purchase button disabling after unlock, and refreshed skill rows after return.

## 2026-11-19 Vampire skill bright/gray state parity

- Inspected upstream `SkillListAdapter.getView()`: when unspent normal skill points exist, enable only skills eligible for an upgrade; otherwise, enable skills already owned. `icon.setEnabled`, `title.setEnabled`, and `description.setEnabled` supply the game theme's native brighter/gray styling.
- Vampire skill rows now use exactly this policy with **Vampire Mastery points** and `VampirismController.canUnlockAbility / hasUnlockedAbility`, rather than always enabling `unlocked || canUnlock`. Rows remain tappable even when gray, so requirements are readable in the detail popup.
- Rank, point spending, unlock persistence, Anki, and combat effects unchanged. Rollback: `checkpoint/pre-vampire-skill-enabled-parity-2026-11-19`.

### Vampire skill enabled-color parity — verified APK

- Exact gameplay source commit `5ff5690b21f83926ff04dc69d62317ac77daf20b` on `main`.
- Combat build/tests run `44568965763`: **success**, APK artifact `14552279172`, exact build-source artifact `14554675552`.
- UI Playground run `44568965556`: **success**.
- Extracted APK `AndorsTrail-Vampire-Skill-Highlight-Fix.apk` ZIP integrity verified, SHA-256 `1d8d6d6a65103e330a2d526964db2d1ea80ba1877f9df867c8aa40f8bdbdbca5`.
- On-device verification still needed to confirm actual icon/text enabled-state color under the user's game theme.

## 2026-11-19 Vampire Milestone 3C: active Blood Power abilities

- **Crimson Claws**: previously purchased Rank 2 unlock required. Anki-gated activation costs one normal attack AP and 15 Blood Power, grants **three successful melee hits** with +2 damage after resistance; misses do not consume charges; charges persist in `WorldData` counter and apply to autoattacks too. Recast refreshes rather than stacks.
- **Predator's Senses**: purchased unlock required. Anki-gated activation costs attack AP and 10 BP, applies +8 attack chance/+5 block chance via a new nonstacking `vampire_predator_senses` actor condition; lasts five world rounds using a persisted world-time expiry counter; recast refreshes only. Expiration removes the condition and recalculates stats.
- **Combat UI**: one collapsible **Powers** menu in a small, dedicated row below the combat action bar. Shows *only purchased powers*, their costs and remaining hit charges/rounds in a status label. It is reachable while an Anki question is open; tapping chooses the pending power for that card. Updated skill detail text reflects usable powers.
- **Anki**: a correct card resolves exactly one chosen ability; wrong/Again spends attack AP but no BP. The silent no-due-card fallback activates under normal AP/BP rules. Stage 1 authorization is consumed; higher Momentum stages and optional Auto ON resume under existing guards. Powers are unavailable when starving even with saved BP.
- **Persistence**: existing `WorldData` map stores both effect counters without save-version changes. Expanded `WorldDataCounterTest`. Existing passive effects and feeding remain unchanged.
- Rollback: `checkpoint/pre-vampire-powers-3c-2026-11-19`.

### Milestone 3C final verified APK and handoff

- **Canonical compiled gameplay commit:** `20005d24759bc350e66848ef5d1fa2023c0da3b0` (the final UI refresh fix, including all active ability changes).
- **Combat build and tests:** GitHub Actions run `44583052880` **success**, APK artifact `14559792350` and exact compiled-source archive `14559656638`.
- **UI Playground build:** run `44583052962` **success**.
- **Extracted APK:** `AndorsTrail-Vampire-Powers-Milestone3C.apk`, 117 MB, Android APK signature/archive validated, SHA-256 `3fcbb8b13cff3eadb3eeb17aae6d3cb4dca0737456688c5b80a8c35b8c1460da`.
- Device interactions remain to be playtested, particularly: correct/incorrect Anki activation, no-due-card fallback, charge reduction on hit versus miss, senses expiry/recast, and autoattack handoff. GitHub builds do not constitute on-device confirmation.

## 2026-11-19 Vampire skill purchase uses native Level up UI

- Removed the extra Android `AlertDialog` shown after tapping **Level up** on a Vampire skill. Regular Human skills do not show a second confirmation; Vampire mastery unlocks now use their existing native `skill_info_view` Level up / Close flow directly.
- `VampirismController.unlockAbility` remains the single guarded purchase transaction: Rank 2, one unspent point, once-only purchase, and persistent counters are unchanged. The native detail dialog still explains that spending is permanent and cannot be refunded.
- No changes to the main skill list, Vampire powers, AP, Anki gates, combat buffs, or save data.
- Source checkpoint: `checkpoint/before-vampire-native-skill-ui-2026-11-19`.
- Gameplay change commit `af07760d76462497b6eae0ec23b0994824733139`; canonical build head `9c06869cbafe03545c2397e06e6db9869224bc99` includes workflow guard updates only.
- Main game GitHub Actions run `44583945649` **success**, APK artifact `14561246172`, exact compiled-source archive `14561281163`; UI Playground run `44583945525` **success**.
- Extracted APK `AndorsTrail-AnkiCombat-Native-Vampire-Skills.apk` (122,426,379 bytes), ZIP verified, JAR signature verified, SHA-256 `2cb14a1d5cdfe5ec78c384f52b6b275f75066daaa80d0df23cd813ebc46615a7`; digest matches the workflow's APK SHA-256.
- Native UI and upgrade behavior require user device verification.

## 2026-11-19 Native Vampire Powers picker and Predator's Senses countdown

- Screenshot-confirmed: combat Powers used a white/gray Android `AlertDialog`, inconsistent with the rest of Andor's Trail. Replaced it with the upstream game's `CustomDialogFactory` (rich framed title, native text buttons, Close) and native `skill_listentry_view` option rows with crimson skill icons, ability cost, and current charges/rounds. The same `prepareVampireAbility` + Anki flow remains unchanged.
- Screenshot-confirmed: the Predator's Senses status icon showed `∞` because its `ActorCondition.duration` was `DURATION_FOREVER` even though `WorldData` expired it after five rounds. New casts use native finite `PREDATORS_SENSES_ROUNDS=5` duration; recasts refresh the existing duration and notify the condition icon listener. The stored world-time expiry still authoritatively expires the buff after five world rounds; the native round controller decrements the displayed icon each round.
- Existing saves: `MainActivity` resume synchronizes an already-active legacy permanent Senses condition to the actual remaining rounds from saved world time, notifying UI listeners. No save format/version change.
- Expanded unit test `WorldDataCounterTest.predatorSensesUsesNativeFiniteFiveRoundCountdown` for 5→4→1→0 and native temporary-effect semantics. Added preservation guards to both build workflows.
- Rollback: `checkpoint/pre-native-vampire-power-menu-and-senses-timer-2026-11-19`. On-device visual review remains outstanding.

### Native Vampire Powers and Senses countdown — verified build

- Final **compiled gameplay source commit**: `12ba25358a71a42b6e6f20e478a27ddd44251400` on `main`. Java import fix in `MainActivity` included; both workflows enforce it. Exact source artifact provenance remains tied to the code commit, not later documentation changes.
- Main combat GitHub Actions workflow run `44627255626`: **success**, including tests and verified Android archive, APK artifact `14580960125`, exact build-source artifact `14580430429`.
- UI Playground workflow run `44627255619`: **success**.
- Extracted and validated `AndorsTrail-Native-Vampire-Powers-Countdown-Fix.apk`: 122,426,615 bytes; ZIP integrity passed for the artifact and APK (2,515 entries), AndroidManifest.xml present, SHA-256 `5cf1bad455f6a832ab4b6a381c043b08a77c4a50598f277033f1ba3104f5eccf`.
- The earlier attempt `5d61696a66a613971893529c48b22bd3baf35570` failed Java compile due to missing `VampirismController` import in `MainActivity`; fixed at final compiled commit.
- User device testing still needed: check dark native menu, active Senses icon countdown after one round, and migration of an active infinite-icon legacy save.

## 2026-11-19 Vampire Powers HUD consolidation and matching effect icons

- At user request, the separate `combatview_vampire_power_strip` and redundant BP/active-effect text line have been removed. The **Powers ▾** button now occupies the former **Feed** button slot, directly after Auto Attack, inside the native monster HP / combat selection bar. Nonvampires never show it. Existing bottom HUD Blood Power meter and Anki card controls remain intact.
- **Feed** moved into the native-framed Powers picker as a crimson droplet row (always visible to vampires, dimmed unless a living adjacent target can be fed on). Retains the same selected-target constraints, one-feed-per-victim limit, cost, Anki correctness, Momentum handoff and silent no-due-card fallback as the prior standalone Feed button. Explicitly prevents choosing Feed while a pending supernatural action exists.
- **Status icon parity**: both actual power effects now use the exact same drawable resources as in their Skills and Powers menus: `ui_icon_vampire_claws.xml` and `ui_icon_vampire_senses.xml`. Added a narrow, game-themed numeral badge to `DisplayActiveActorConditionIcons` through `VampireConditionIconDrawable`, leaving non-vampire effects on upstream rendering.
- **Crimson Claws** gains a no-stat-effect condition indicator `vampire_crimson_claws` that follows persisted hit charges (3→2→1, removed at zero). It is not a timed condition and cannot decay with world rounds. The condition is rebuilt on resume/world round for existing saves with a nonzero saved charge count. Predator's Senses keeps the separate existing five-round world-time expiry and displays its active remaining rounds on the matching eye vector.
- Retained existing `WorldData` counters and save-version compatibility. Added guard coverage to both build workflows and a test showing Crimson Claws charge counters are not altered by time passage.
- Rollback: `checkpoint/pre-vampire-power-menu-consolidation-and-icons-2026-11-19`. User device verification still outstanding.

### Consolidated Vampire Powers UI + matching effect icons — verified APK

- **Exact compiled gameplay source:** `40e02310111f70563d35398655e3958541a57479`, canonical `main`. All five new/edit source/resource paths and both workflow source guards compiled from this revision. Subsequent documentation-only updates do not change the gameplay APK.
- **Main combat build and tests:** GitHub Actions run `44630506666` **success**, APK artifact `14581153918`, exact compiled-source artifact `14581580919`.
- **UI Playground:** GitHub Actions run `44630506692` **success**, same gameplay commit.
- **APK:** `AndorsTrail-Vampire-Powers-Merged-Status-Icons.apk`, 122,428,620 bytes, artifact ZIP integrity checked, Android APK ZIP integrity checked (2,516 members), AndroidManifest.xml present, JAR signature verified via `jarsigner`; SHA-256 `3c35b53e0f6bb59e8b3d5d55a5ee16f45c658a2904b0f10a64fdc08166f5ec2a`.
- New screenshot-driven UI and runtime effects **still need physical device validation**: new Powers slot and Feed option, Crimson Claws 3→2→1 successful-hit icon, Senses 5-round icon, legacy charged save migration, reactivation, and Anki-gated feeding/abilities. CI success verifies compilation/regressions but not game look-and-feel or Android interactions.

## 2026-11-19 Vampire power status icon size + number style parity

- User screenshot confirms that the earlier custom `VampireConditionIconDrawable` rendered the native 40dp vector too large and used a non-native black number badge. Both active-power icons now **rasterize the existing crimson vector drawable to `TileManager.tileSize`** and call `TileManager.setImageViewTile(..., Bitmap, false, null, duration)`, exactly the same sizing, density scaling and `TextDrawable.Align.BOTTOM_RIGHT` numeral overlay used by every normal actor condition. `R.string.actorcondition_icon_duration` supplies the native formatted count.
- Crimson Claws counts remaining successful hits, Predator's Senses counts remaining world rounds. No changes to activation, BP, AP, Momentum, condition durations, or save persistence.
- Removed the obsolete custom `VampireConditionIconDrawable.java` renderer. Both workflows now enforce native size and native countdown text path and fail if the old renderer returns.
- Rollback: `checkpoint/pre-native-vampire-status-icon-dimensions-2026-11-19`.

### Native-size vampire power icon UI — verified build

- Exact compiled gameplay source: `df286b3b77a766e897afc8223e80f72f09cec4cb`.
- Combat build + automated tests: GitHub Actions run `44632718676` **success**. APK artifact ID `14582437507`; exact compiled-source artifact ID `14582662042`.
- UI Playground: GitHub Actions run `44632718730` **success**.
- Extracted APK `AndorsTrail-Vampire-Status-Icons-Native-Size.apk`: 122,427,802 bytes; artifact and APK ZIP integrity passed (2,516 APK entries), AndroidManifest.xml present; `jarsigner -verify` succeeded with expected self-signed debug certificate warnings.
- SHA-256: `27fcbf781ec16138b8dcd4dfae397242afb13bd32868831a1ee164b1fa46836f`.
- On-device visual confirmation still needed. Both powers render using the native `TileManager` sizing and native `TextDrawable` countdown overlay; prior 40dp bespoke overlay was deleted.

## 2026-11-20 Crimson Claws Overview damage and power condition icons

- Screenshot-confirmed: with Crimson Claws active, Overview's "Attack damage" was still 21–25. CombatController already added +2 **after successful hit and damage resistance**, so there was no missing combat damage; the stats widget was reporting the unmodified `Player.damagePotential`. Now Overview displays a **temporary +2 range adjustment** (21–25 → 23–27 during charged hits) through a copy of the base range, without mutating player stats or doubling the actual hit bonus. The combat hit branch now uses one explicit, unit-tested `applyCrimsonClawsHitBonus` function, after a successful-hit charge consumption. Expiration immediately restores unmodified values on reopening Overview.
- Screenshot-confirmed: the Overview `ActorConditionList` used generic actorconditions sprite IDs instead of custom vampire power icons. The new `VampireConditionIconHelper` maps only Crimson Claws and Predator's Senses to the exact `ui_icon_vampire_claws` and `ui_icon_vampire_senses` vector resources; both Overview and active HUD reuse its same native tile-size rasterizer. The generic icons for ordinary vampire and human conditions remain unchanged, and clicking a condition still opens the original info popup.
- New unit tests verify the 23–27 display without mutating the base 21–25, the one-time damage bonus, and exact icon resource mappings. Both GitHub workflow guards enforce Overview and HUD parity and combat resolver preservation.
- Rollback: `checkpoint/pre-vampire-overview-damage-icons-2026-11-20`. Device verification still required.

### Crimson Claws displayed damage and Overview condition icons — verified APK

- **Exact compiled gameplay code HEAD:** `30f7ed0f407abf018567c15e1ee035c083071757`. This includes the native `TileManager.setImageViewTile(Resources,TextView,Bitmap)` visibility fix after the first attempt failed compilation. Subsequent documentation-only commits do not change the built game.
- **Combat build and automated unit tests:** GitHub Actions run `44690929993` **success**, debug APK artifact `14608108444`, exact compiled-source archive `14608707167`.
- **UI Playground:** run `44690929959` **success**, same compiled code commit.
- **APK:** `AndorsTrail-Vampire-Claws-Damage-Overview-Icons.apk`, 122,428,468 bytes. Artifact ZIP integrity and APK ZIP integrity verified (2,516 APK members); `AndroidManifest.xml` present and `jarsigner -verify` passed (expected debug signature warnings).
- **SHA-256:** `9bc71723a108face4673bed1fcc7fffbe23054b5ad54532bb2515efa72e2b314`.
- **On-device playtest still needed:** compare 21–25 damage with buff absent to 23–27 with Crimson Claws active; verify regular successful hit damage includes exactly +2 after armor with no double application and misses do not consume charges; check eye and claw icons in Overview are exactly the same crimson designs as in Skills/Powers and the combat HUD.

## 2026-11-20 — Permanent live cross-chat handoff instituted

- At the user's request, root [HANDOFF.md](HANDOFF.md) is the current cross-chat starting point. It summarizes canonical repo/branch/source, last implementation, exact compiled-game commit, run and artifact IDs, rollback, unresolved device tests and a reusable new-chat prompt.
- Root [AGENTS.md](AGENTS.md) adds standing instructions requiring the handoff to be refreshed **after every change**, including code, UI, tests, resources, workflow, build-status and meaningful blocker changes. README now links the handoff prominently.
- This file remains the detailed historical ledger. **HANDOFF.md is the short current state; both must be read**. Changes to the handoff and documentation did not modify gameplay; newest verified compiled game SHA remains `30f7ed0f407abf018567c15e1ee035c083071757`, combat Actions run `44690929993` success, debug APK artifact `14608108444`. On-device test remains outstanding.
- The policy governs future chat sessions using connected GitHub, not a separately scheduled background process; agents must read and update it explicitly as part of every task.

## 2026-11-20 — Missing offline translation for “thoả mãn”

- User-supplied Android screenshot: Anki question tapped word `thoả mãn` resulted in `No offline dictionary entry` even though the compound was highlighted correctly.
- Source diagnosis: `AnkiWordTranslator` looks up the entire normalized tap span by exact dictionary key. Source VNTK compounds file already contains `thoả mãn`; generated VNEDICT-based `anki_vi_en_dictionary.tsv` had no guaranteed entry for the exact spelling. NFC normalization does not unify `thoả` and `thỏa` tone placement.
- Updated `tools/build_offline_anki_dictionary.py` common glosses to include **both** `thoả mãn` and `thỏa mãn` → `satisfy; fulfill; meet (a requirement); be satisfied`, with both required headwords/lexical compounds. Both combat and UI Playground workflows assert exact entries in generated Vietnamese→English dictionary and the segmentation lexicon, preventing future omissions. All offline assets are bundled at build time; no network needed on the user's device.
- Change has no interaction with combat/Anki scheduler, vampire powers, save format or HUD. Source/build status: **new GitHub Actions build pending at commit time**. New APK must be build-tested and checked before presenting it as ready. On-device check remains pending: tap both orthographic forms.

### Missing 'thoả mãn' dictionary entry — verified APK

- **Exact compiled game+dictionary code commit:** `6f6185f59d524e5a2d9e8aae0a141b28026416ef` on canonical `main`.
- **Combat build and automated tests:** GitHub Actions run [44695368213](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/actions/runs/44695368213) **success**, APK artifact `14609469842`, exact compiled-source artifact `14610357674`.
- **UI Playground build:** run [44695368176](https://github.com/kd40000-dot/AndorsTrail-Anki-Combat/actions/runs/44695368176) **success**, APK artifact `14610343615`, source artifact `14610841209`.
- **Extracted APK:** `AndorsTrail-Vietnamese-Translation-Fix-2026-11-20.apk`, **122,428,505 bytes**, SHA-256 `02271519b2dfb9b61d2a54ef0084f116363f6fb64b86f3cec4953d43397ccb14`. Artifact ZIP verified, APK ZIP verified (2,516 entries), AndroidManifest.xml present, `jarsigner -verify` confirmed. Inspected the **actual APK assets**: `assets/anki_vi_en_dictionary.tsv` includes both tone placement spellings with their English meanings; `assets/anki_vietnamese_compounds.txt` also includes both.
- No Java runtime or game mechanic changed. Remaining **device test**: in the newly installed APK tap `thoả mãn` and `thỏa mãn` on the Anki question to confirm expected offline text appears. If user still sees no entry, verify installed app version/package and capture new screenshot.

## 2026-12-02 — AnkiDroid Retry false-positive typed answer (current external integration issue)

- **User screenshot confirmed:** On an AnkiDroid Retry card asking which ADB command lists connected devices with details, partial typed `adb devices` was marked `ANKI_CORRECT` though the required answer is `adb devices -l`. This is a **provider/card-template issue**, not Andor's Trail gameplay.
- **Diagnosed root cause:** the card's `card-retry-v2/back.html` accepted `.typeGood` with no `.typeBad` but ignored Anki's `.typeMissed` indicator for omitted characters. A matching prefix plus a missed suffix was therefore incorrectly considered correct.
- **Fix committed in the separate AnkiDroid repository:** [kd40000-dot/Anki-Android](https://github.com/kd40000-dot/Anki-Android), branch `chatgpt/typed-retry-andors-provider`, [source change 52cea019](https://github.com/kd40000-dot/Anki-Android/commit/52cea01999526cfc225fcbe9529dcd18b6ea24ed), followed by [handoff update 5a0d6bb](https://github.com/kd40000-dot/Anki-Android/commit/5a0d6bbf7f7bdfcbcd8058dcdd57389fe803651f). Updates the card template, adds a **native comparison guard** via `TypeAnswer` (which can correct false reports from an already-installed old back template), repairs the onscreen `ANKI_CORRECT` marker to `ANKI_WRONG` in that case, and adds regression tests. First-exposure blank exemption and existing Again retry logic were preserved.
- **Rollback:** `checkpoint/typed-retry-before-missing-character-fix-2026-12-02` in the AnkiDroid repository.
- **Release status:** source committed, but **no new AnkiDroid APK has been confirmed built**: as checked on Dec 2, GitHub Actions reported no new workflow run for the changed provider branch (last visible successful branch run was Oct 5, commit `95d8b65`). Do not claim this is fixed on the user's installed APK or offer an old APK as containing this fix.
- **Next:** investigate/trigger `build_typed_retry_apk.yml` on the maintained provider branch, verify new APK artifacts and actual compiled source; install on Android. Retest incomplete `adb devices` against `adb devices -l` → `ANKI_WRONG`, then full correct command → `ANKI_CORRECT`; verify eventual Again scheduling and dot display.
- Canonical **game** repository remains unchanged by the provider fix. Latest game APK recorded above remains the Vietnamese translation fix from 2026-11-20. User previously confirmed existing vampire powers worked on device and approved continuing Milestone 4, but the provider regression currently takes priority.

