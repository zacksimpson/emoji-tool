# Emojis — Claude Context

Light Phone III app for browsing, searching, and copying emojis. Built natively in Kotlin/Jetpack
Compose against the [Light SDK](https://github.com/lightphone/light-sdk), targeting the LP3 only.

## Stack

- Kotlin, Jetpack Compose, against `light-sdk`'s `sdk:client`/`sdk:ui`/`sdk:shared` modules
- Gradle (Kotlin DSL), AGP, KSP (for the SDK's `@InitialScreen`/`@EntryPoint` registry)
- `kotlinx.serialization` for DataStore-persisted JSON
- Tool id: `com.zacksimpson.emojis` (see `tool/lighttool.toml`)

## Repo layout

`light-sdk` is a **git submodule** at the repo root, pinned to a specific commit — a **local build
dependency only**. The official Light build server extracts and builds only the `tool/` subtree
from this repo; everything else (including the submodule) is ignored server-side. Root-level
`settings.gradle.kts` points the SDK's Gradle modules (`:sdk:client`, `:sdk:ui`, `:sdk:shared`,
`:lint-rules`) and the plugin (`includeBuild`) at the submodule, and includes our own `:tool`
module — the same technique `light-sdk` itself uses for its `examples/*` modules with custom
`projectDir`s.

```
tool/                     — the actual app (this is the only thing Light's build server sees)
  lighttool.toml          — tool id/label/version/permissions
  build.gradle.kts
  src/main/kotlin/com/zacksimpson/emojis/
  src/main/res/drawable/  — custom (non-LightIcons) vector assets
light-sdk/                — git submodule, local build dep only, never shipped
settings.gradle.kts, build.gradle.kts, gradle.properties, gradle/  — root Gradle scaffold
sdk/.gitkeep              — placeholder so Gradle's structural `:sdk` parent project resolves
```

## Key conventions

- **No gray colors, no dividers** — Light Phone design language is strictly black/white. Never use
  `lighten = true` on `LightText`, `LightThemeColors.*.contentSecondary`, or any custom gray.
- **No comments** unless the why is non-obvious.
- Scaling: use the SDK's own `Float.gridUnitsAsDp()` / `Float.designVerticalPxToSp()` /
  `Float.designVerticalPxToDp()` (from `com.thelightphone.sdk.ui`) — these already normalize to
  the LP3's grid, matching every other Light tool.
- Custom icons not in `LightIcons` (e.g. the Recents tab icon) need **two pre-colored vector
  drawables** (`_white`/`_black`), since `LightBarButton.Icon` renders via a plain `Image`, not
  the tint-aware `LightIcon` composable — unlike `LightBarButton.LightIcon`, it won't auto-tint.
- `LightIcons.TOGGLE_STATE_ON`/`TOGGLE_STATE_OFF` (renamed from `TOGGLE_ON`/`TOGGLE_OFF` upstream)
  render correctly as of the SDK's `3fa2281` — no inversion needed. Their intended size is `2f`
  (`LightIcon`'s own default).

## Architecture

- **Single screen, mode-switching, not multi-screen navigation.** `EmojiToolScreen` is the app's
  only `@InitialScreen`; `EmojiToolViewModel` holds an `EmojiMode` (`Grid`/`Search`/`Recents`/`Categories`/
  `Settings`) that swaps rendered content. `LightScreen.navigateTo()` pushes a real back-stack
  entry, so using it for tab-like switching between our four "screens" would grow the stack every
  time the user tapped between them — this way it doesn't. `navigateTo` is unused; every drill-in
  is a mode switch with a back/close button instead.
- **Cross-cutting state lives in top-level singleton objects**, not the ViewModel — `LightScreen`
  gives every screen instance a fresh `ViewModelStore`, so state that must outlive a single
  screen's ViewModel can't live there:
  - `SelectionStore` — in-memory only (never persisted).
  - `RecentsStore` — DataStore-backed (usage counts, recency, sort mode, the "show most used
    preview" setting), behind a lazy `getInstance(dataStoreProvider)`
    singleton, since it needs `SealedLightContext.dataStore`, which is only reachable from
    inside a `LightScreen`.
- **`EmojiCell`'s tap handling is a raw `pointerInput` gesture**, not `Modifier.clickable`:
  `clickable` delays/suppresses its press interaction inside scrollable containers (to avoid a
  ripple flash during scroll flings), so a fast tap inside a lazy list never reported
  `isPressed` in time for the press-scale animation to render. The gesture mirrors the LP3
  keyboard's own `keyInput` modifier (`awaitFirstDown` → `waitForUpOrCancellation`).
- **The vertical grid is a list of 6-emoji rows, not a `LazyVerticalGrid`.** The SDK scroll
  indicator (`LightLazyScrollView`) needs a list with equal height items, so category headers are
  one cell tall. Category jump positions in `EmojiGrid.kt` count rows, and Recents mirrors the
  same spacing so nothing shifts between the two. Horizontal mode has no indicator.
- **Search types through the SDK's `editText`**, which opens the keyboard full screen. The search
  icon opens it straight away, submitting switches to the `Search` results mode, and tapping the
  query there edits it. Cancelling leaves you where you were. The query lives in the ViewModel so
  it survives the editor taking over the screen. Auto-caps is off.
- **`EMOJI_INDEX` (the ~1800-entry search index) is split across 13 `EmojiIndexPart*.kt` files.**
  Kotlin merges every top-level `val` initializer in one file into a single `<clinit>`, and one
  file with all ~1800 entries blows the JVM's 64KB per-method bytecode limit. Do not hand-edit
  the generated files.
- **Clipboard has no SDK support yet.** `EmojiToolViewModel.copySelection()` is a stub with a
  `TODO(clipboard)` — Light's internal team is aware and working on it. Wire in the real call
  (following the shape of `LightServiceMethod.SetRingtone`) once it ships.

## Dev workflow

```bash
git submodule update --init          # first clone only
./gradlew :tool:installDebug         # fast iteration — default for most changes
./gradlew :tool:installRelease       # verify real feel/perf before calling something done
```

**Always verify perf-sensitive changes (scrolling, animations, tap responsiveness) against a
release build, not debug.** Compose debug builds carry substantial tracing/tooling overhead that
R8 strips in release — on the LP3's hardware this is the difference between ~60% janky frames and
~1%. A debug-only perf complaint that reproduces in release is a real bug; one that doesn't is
just debug-build overhead.

## Build / release

`tool/lighttool.toml` holds the tool id, label, version, and permissions — Light's build server
generates the manifest from it; there's no hand-written `AndroidManifest.xml`. Bump `versionCode`
for every build submitted to Light.

Keep these in lockstep with the `light-sdk` submodule whenever it's bumped — the build server
compiles `tool/` against its own pinned SDK copy, so drift here means local builds stop matching
what Light ships:

- `gradle.properties` `sdkVersion` = the submodule's release tag (the server picks its builder
  image from this).
- `gradle/libs.versions.toml` = a straight copy of `light-sdk/gradle/libs.versions.toml`.
- Root `build.gradle.kts` `minSdk`/`targetSdk` = the SDK root's values (currently 34/34).
- `serverPackage` in `lighttool.toml` must be `com.lightos`; the build server rejects anything
  else.
- `permissions` stays empty and the tool makes no network calls (Light's guidelines require clear
  disclosure of any data leaving the device). The merged manifest still lists INTERNET/CAMERA/
  etc., but those are inherited from the SDK libraries' own manifests — the baseline every Light
  tool carries — not declared by us.

Use `lightClickable` (not Material `clickable`) for anything tappable outside the emoji cells —
it's the SDK's no-press-indication, haptic-on-finger-down convention.
