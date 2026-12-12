# SnapBack

A flip-phone–style home screen, inspired by the classic RAZR era, for the **Vortex V3** flip phone (Android 11 Go, 2.4" 240×320 screen, keypad),
with a **built-in Java ME (J2ME) emulator** so old `.jar` phone games run right from the launcher.

![screens](docs/screens.png)

## What's in it

- **Idle screen**: carrier, big clock, date, signal and battery bars, glowing wallpaper.
  - Center key → **Main Menu** · Left soft key → **Favorites** · Right soft key / Back → **Java Games**
  - Type digits → big-number dialer (OK/Send to call, Left soft key to save a contact)
  - D-pad shortcuts: ↑ All Apps · ↓ Phonebook · ← Messages · → Web
- **3×3 Main Menu**: Recent Calls, Web Access, Java Games, Messages, Phonebook, Settings, Multimedia, Tools, All Apps. Keys 1–9 jump straight to an item.
- **All Apps**: every installed Android app with its icon. Number keys jump by letter (2 = ABC…). Options: Add to Favorites, App info, Uninstall.
- **Java Games**: lists installed J2ME games with their icons; play, per-game settings (screen size, keys, speed), install a new `.jar`/`.jad`, and the full emulator manager.
- **Settings**: 5 color styles (Electric Blue, Hot Pink, Midnight Black, Silver, Gold), wallpaper style or your own photo, 12/24-hour clock, key tones (DTMF beeps), default-home shortcut.
- **Skins (your own res folder)**: swap in your own font, dialer font, icons, wallpaper, key sound and startup sound, plus a text-size setting. See below.
- Works with touch too (tap items, tap the soft-key bar, drag lists).

## Skins

The launcher reads an optional `skin/` folder; anything missing falls back to the built-in look.

```
skin/
  font.ttf / font.otf          menus and labels
  font_dial.ttf                big clock and dialer digits
  wallpaper.png                idle wallpaper
  icons/<slot>.png             e.g. icons/messages.png (+ optional <slot>_selected.png)
  sounds/key.ogg               key press sound
  sounds/startup.ogg           plays when the launcher starts
```

**Included skin:** `skins/chrome-glow/chrome-glow.zip` – original chrome-and-glass icons, a deep-blue wallpaper and the Inter font (SIL Open Font License).

![Chrome Glow](skins/chrome-glow/preview.png)

`skin-template/` has the full slot list and the built-in icons as editable PNGs. Zip a `skin` folder and load it from
**Settings → Import skin (.zip)**, or copy it to `Android/data/com.scouted444.snapback/files/skin` over USB.
**Settings → Remove skin** goes back to the defaults. Only add files you have the rights to use.

## How it's built

The Java engine is [J2ME Loader](https://github.com/nikita36078/J2ME-Loader) (Apache-2.0). The launcher's code lives in
`overlay/` and is added on top of a pinned J2ME Loader commit (`UPSTREAM_COMMIT`) at build time, so everything ships as **one APK**.

- `overlay/app/src/open/` – launcher source (Java) and its manifest entry
- `tools/patch_upstream.py` – renames the app, sets the version, and hides J2ME Loader's own home icon
- `signing/` – a fixed signing key so new builds install over old ones
- `.github/workflows/build.yml` – builds on every push to `main` and publishes a release with the APK

To update the emulator, change `UPSTREAM_COMMIT` to a newer J2ME Loader commit.

## Install on the phone

1. Download the APK from the latest release and install it (allow installs from unknown sources).
2. Press **Home** and choose **SnapBack** → *Always*. (Or: Settings → Apps → Default apps → Home app.)
3. Java games: Main Menu → Java Games → *Install game* → pick a `.jar`. The first launch of each game opens its setup screen; press *Start*.

Key mapping note: the left soft key is read as `SOFT_LEFT` or `MENU`, the right soft key as `SOFT_RIGHT` or `BACK` – that covers how most Android flip phones report them.
