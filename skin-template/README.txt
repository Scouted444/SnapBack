RAZR V3 Launcher - skin template
================================
Everything is optional. Anything you leave out uses the launcher's built-in look.

skin/
  font.ttf  (or .otf)            main font for menus and labels
  font_dial.ttf  (or .otf)       big clock and dialer digits
  wallpaper.png / .jpg / .webp   idle-screen wallpaper
  icons/<slot>.png               menu icons (any size, square works best)
  icons/<slot>_selected.png      optional: shown when the icon is highlighted
  sounds/key.ogg / .wav / .mp3   key press sound (replaces the beeps)
  sounds/startup.ogg / ...       plays when the launcher starts

Icon slots (the PNGs in icons/ are the built-in icons, ready to edit or replace):
  Main menu: calls, web, java, messages, contacts, settings, media, tools, apps
  Lists:     favorites, add, folder, camera, pictures, music, calculator, calendar,
             alarm, info, colors, clock, phone, home, wallpaper, sound, delete, files

To install: zip the "skin" folder, then on the phone go to
Settings > Import skin (.zip).  Settings > Remove skin goes back to the built-in look.
You can also copy the folder straight to Android/data/com.scouted444.razrv3/files/skin
over USB and restart the launcher.
