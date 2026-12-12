<p align="center">
  <img src="docs/banner.png" alt="SnapBack: the flip-phone home screen, with Java games built in" width="100%">
</p>

<p align="center">
  <a href="https://github.com/Scouted444/SnapBack/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/Scouted444/SnapBack?style=for-the-badge&color=2f84f0&label=download&logo=android&logoColor=white"></a>
  <a href="https://github.com/Scouted444/SnapBack/actions/workflows/build.yml"><img alt="Build" src="https://img.shields.io/github/actions/workflow/status/Scouted444/SnapBack/build.yml?branch=main&style=for-the-badge&label=build&logo=githubactions&logoColor=white"></a>
  <img alt="Android 11+" src="https://img.shields.io/badge/android-11%2B%20(Go)-3ddc84?style=for-the-badge&logo=android&logoColor=white">
  <img alt="Keypad first" src="https://img.shields.io/badge/keypad-first-ff9f1c?style=for-the-badge">
</p>

<p align="center">
  <b>SnapBack</b> turns a modern Android flip phone into a proper 2000s-style handset:<br>
  a keypad-driven home screen, built-in phone apps, a web browser, swappable skins,<br>
  and a <b>Java ME (J2ME) emulator</b> so classic <code>.jar</code> phone games run right from the menu.
</p>

<p align="center">
  Made for the <b>Vortex V3</b> (Android 11 Go, 2.4" 240×320 screen) · works on any Android 11+ phone with a keypad or touch screen.
</p>

---

## 📸 Screens

<table>
  <tr>
    <td align="center"><img src="docs/screens/home_pixel.png" width="200"><br><sub><b>Home</b> · Pixel Chrome</sub></td>
    <td align="center"><img src="docs/screens/menu_aero.png" width="200"><br><sub><b>Main menu</b> · Aero Bubble</sub></td>
    <td align="center"><img src="docs/screens/chat_aero.png" width="200"><br><sub><b>Messages</b> · multi-tap typing</sub></td>
    <td align="center"><img src="docs/screens/browser_aero.png" width="200"><br><sub><b>Web</b> · themed start page</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/apps_pixel.png" width="200"><br><sub><b>All Apps</b> · Java games mixed in</sub></td>
    <td align="center"><img src="docs/screens/phonebook_eight.png" width="200"><br><sub><b>Phonebook</b> · Tile Eight</sub></td>
    <td align="center"><img src="docs/screens/calc_ten.png" width="200"><br><sub><b>Calculator</b> · Flat Ten</sub></td>
    <td align="center"><img src="docs/screens/calendar_chrome.png" width="200"><br><sub><b>Calendar</b> · Chrome Glow</sub></td>
  </tr>
</table>

## ✨ Features

| | |
|---|---|
| 🏠 **Home screen** | Carrier, big clock, date, signal and battery. Type digits to dial straight from the home screen. |
| 🔢 **3×3 main menu** | Glossy icons; keys **1–9** jump straight to an item. |
| 🎮 **Java games, built in** | The J2ME Loader emulator ships inside the APK. Install `.jar`/`.jad` games, then play them from **Java Games**, **All Apps** or **Favorites**. |
| 📞 **Phone apps** | Phonebook, Recent Calls and Messages, drawn in your skin. Calls go out directly; texts are typed the classic **multi-tap** way. |
| 🌐 **Web browser** | A D-pad arrow cursor, OK to click, keypad typing into search boxes, bookmarks, and a start page that matches your skin. |
| 🧮 **Tools** | Keypad calculator (D-pad = + − × ÷) and a month calendar with your events. |
| 🎨 **Skins** | Six built-in skins plus five color styles. Import your own skin as a `.zip`: fonts, icons, wallpaper, sounds and colors. |
| 🔍 **Display size** | Scale the whole UI: icons, text and bars, from 100% to 145%. |
| ⭐ **Favorites** | Pin any app or Java game to the left soft key. |
| 🔤 **T9 jump** | In long lists, press 2 for A/B/C, 3 for D/E/F… |

## 🎨 Skins

<p align="center"><img src="docs/skins.png" alt="All skins" width="100%"></p>

Pick one in **Settings → Skins**. Everything here is original artwork made for SnapBack.

| Skin | Look | Font |
|---|---|---|
| **Pixel Chrome** | 2000s pixel art: dithered chrome icons, a pixel wallpaper and a pixel menu button | SnapPixel (original) |
| **Aero Bubble** | Frutiger Aero: glossy orbs, sky, bubbles and green hills | Source Sans 3 |
| **Glass Seven** | Late-2000s glass: glossy tiles and blue light swooshes | Open Sans |
| **Tile Eight** | Flat colored tiles, purple ribbons and flat bars | Open Sans |
| **Flat Ten** | Dark and flat, with one accent color and light beams | Inter |
| **Chrome Glow** | Smooth chrome-rimmed glass icons on deep blue | Inter |

<details>
<summary><b>Make your own skin</b></summary>

A skin is a folder (or a `.zip` of it) named `skin/`. Every file is optional; anything missing falls back to the built-in look.

```
skin/
  font.ttf / font.otf        menus and labels
  font_dial.ttf              big clock, dialer and calculator digits
  wallpaper.png / .jpg       idle wallpaper
  menu_key.png               the center soft-key button
  icons/<slot>.png           e.g. icons/messages.png
  icons/<slot>_selected.png  optional highlighted version
  sounds/key.ogg             key press sound
  sounds/startup.ogg         plays when the launcher starts
  skin.txt                   options and colors (see below)
```

**Icon slots:** `calls web java messages contacts settings media tools apps` (main menu), plus
`favorites add folder camera pictures music calculator calendar alarm info colors clock phone home wallpaper sound delete files`.

**skin.txt**
```ini
flat=true          # no gloss on bars and highlights
pixelated=true     # keep pixel art sharp when scaled
light=true         # dark text for light themes
accent=#1FA8E0     # also: accent_dark, text, text_dim, bar_top, bar_bottom, bar_text, panel, bg_top, bg_bottom
```

`skin-template/` has a starter skin with every built-in icon as an editable PNG. Load a skin with **Settings → Skins → Import from .zip**, or copy it to `Android/data/com.scouted444.snapback/files/skin`. Only use files you have the rights to.
</details>

## ⌨️ Keys

<table>
<tr><th>Home screen</th><th>Everywhere</th><th>Web browser</th></tr>
<tr valign="top"><td>

| Key | Action |
|---|---|
| Center / OK | Main menu |
| Left soft | Favorites |
| Right soft / Back | Java Games |
| 0–9 \* # | Dial |
| Send | Recent Calls |
| ↑ | All Apps |
| ↓ | Phonebook |
| ← | Messages |
| → | Web |

</td><td>

| Key | Action |
|---|---|
| D-pad | Move |
| OK | Select |
| Left soft | Options |
| Right soft | Back |
| 1–9 | Jump to menu item |
| 2–9 in lists | T9 letter jump |

**Typing (multi-tap)**

| Key | Action |
|---|---|
| 2–9 | Letters (tap repeatedly) |
| 0 | Space |
| 1 | Punctuation |
| \* | Symbols |
| # | Abc / abc / ABC / 123 |

</td><td>

| Key | Action |
|---|---|
| D-pad | Move the arrow |
| OK / 5 | Click |
| 2 / 8 | Page up / down |
| 4 / 6 | Back / forward |
| 0 | Address or search |
| 1 / 3 | Zoom out / in |
| \* | Reload |
| # | Bookmarks |

</td></tr>
</table>

## 📲 Install

1. Download the newest **`SnapBack-x.y.z.apk`** from [**Releases**](https://github.com/Scouted444/SnapBack/releases/latest).
2. Open it on the phone and allow installs from this source.
3. Press **Home** and choose **SnapBack → Always** (or Settings → Apps → Default apps → Home app).
4. **Java games:** Main Menu → Java Games → *Install game* → pick a `.jar`. The first launch of each game opens its setup screen; press *Start*.

Updates install over the old version. Your settings, skin and games stay.

## 🛠️ How it's built

SnapBack's launcher code lives in `overlay/` and is layered on top of a pinned commit of
[J2ME Loader](https://github.com/nikita36078/J2ME-Loader) at build time, so the launcher and the emulator ship as **one APK**.

| Path | What |
|---|---|
| `overlay/app/src/open/` | Launcher source (Java) and its manifest |
| `skins/` | Built-in skins (bundled into the APK automatically) |
| `skin-template/` | Starter kit for your own skins |
| `tools/patch_upstream.py` | Renames the app, sets the version and hides the emulator's own icon |
| `tools/make_pixel_font.py` | Builds the SnapPixel font |
| `tools/release_notes.sh` | Writes each release's notes |
| `UPSTREAM_COMMIT` | The J2ME Loader version used |
| `.github/workflows/build.yml` | Builds on every push to `main` and publishes a release |

## 🙏 Credits

- **[J2ME Loader](https://github.com/nikita36078/J2ME-Loader)**: the Java ME emulator, Apache-2.0 (see `LICENSE-J2ME-Loader`).
- **Fonts**: [Inter](https://rsms.me/inter/), [Source Sans 3](https://github.com/adobe-fonts/source-sans) and [Open Sans](https://github.com/googlefonts/opensans), all under the SIL Open Font License (license files inside each skin). **SnapPixel** is original.
- Icons, wallpapers and the banner were made for SnapBack.

<p align="center"><sub>Not affiliated with Motorola, Microsoft or any phone maker.</sub></p>
