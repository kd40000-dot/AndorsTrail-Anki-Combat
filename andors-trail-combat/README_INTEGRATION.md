# Andor's Trail ↔ AnkiDroid integration contract

This combat integration targets the custom AnkiDroid Retry provider:

- package: `com.ichi2.anki.retry`
- provider authority: `com.ichi2.anki.retry.flashcards`
- allowed Andor's Trail package: `com.gpl.rpg.AndorsTrail.dev`

## Permission model

Do **not** depend on Android granting
`com.ichi2.anki.retry.permission.READ_WRITE_DATABASE` to Andor's Trail.

The compatible AnkiDroid Retry build identifies the caller by Binder UID and allows
provider access only when that UID belongs to `com.gpl.rpg.AndorsTrail.dev`.
This is the canonical permission path for all future edits.

Andor's Trail should query the provider directly and fail open to normal combat if
provider access is unavailable. Do not reintroduce runtime permission dialogs or
`requestPermissions()` for the Anki provider permission.

## Current development sources

- Canonical game repo and branch: `kd40000-dot/AndorsTrail-Anki-Combat`, **`main`**, promoted after verified self-contained build.
- Canonical game overlay: `andors-trail-combat/overlay/` **in this repo**. Do not fetch a game integration snapshot from any `Anki-Android` commit.
- AnkiDroid provider (separate project): `kd40000-dot/Anki-Android`, `chatgpt/typed-retry-andors-provider`.
- Read `README.md` and `PROJECT_STATE.md` at the root of this repository in every future chat before modifying or building.

Preserve the package/authority values above and verify compiled source provenance in GitHub Actions.

<!-- UI playground build trigger: themed question/input iteration -->

<!-- UI playground final trigger: centered question + themed input -->
