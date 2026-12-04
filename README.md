# Emojis

A simple emoji picker for the Light Phone III, built natively against the [Light SDK](https://github.com/lightphone/light-sdk).

Browse all emoji organized by category, search by name or keyword. Tap to add emoji to your selection, tap COPY to copy them, and CLEAR to start over.

---

## Features

- Full emoji set organized by category, plus search by name or keyword
- List button on the main screen jumps the grid to any category
- Tap any emoji to add it to your selection tray; COPY copies the selection, CLEAR resets it
- Recents tab: tracks usage counts and recency
- Optional "Most Used" section on the main screen (Settings), showing your most-used emoji at a glance

> **Known limitation:** the Light SDK doesn't yet expose a clipboard API, so COPY is currently a
> stub. It'll be wired up once the SDK supports it.

---

## Building

This app is built against the [Light SDK](https://github.com/lightphone/light-sdk).

### Prerequisites

- JDK 17
- Android SDK

### Steps

```bash
git clone --recurse-submodules https://github.com/zacksimpson/emoji-tool.git
cd emoji-tool
# if you cloned without --recurse-submodules:
git submodule update --init

./gradlew :tool:installDebug   # build + install to a connected device/emulator
./gradlew :tool:assembleRelease
```

---

## Installing on Light Phone III

Once Light's tool-distribution pipeline is live, this will be installable directly from the Light dashboard. Until then, sideload a debug/release build via `adb install`.

---

## Support

If any of my tools have been useful to you, I'd love to hear from you! Feel free to reach out [here](mailto:zacksimpson24@gmail.com). Another way to support is to [consider sponsoring](https://github.com/sponsors/zacksimpson). Either way, it means a lot!

---

## Credits

- [Unicode Full Emoji List](https://unicode.org/emoji/charts-13.1/full-emoji-list.html) – for the full official index of emojis, names, and keywords
- [The Light Phone](https://www.thelightphone.com) – for building a phone worth making apps for
