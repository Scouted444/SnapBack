package com.scouted444.snapback;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.AlarmClock;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;

/** Builds every sub-menu, and wraps the phone's own apps behind each menu item. */
public final class Menus {
	private Menus() {}

	// ------------------------------------------------------------------ system app shortcuts

	/** Tries each intent in turn; shows "Not available" only if none work. */
	public static boolean launchAny(RazrView host, Intent... intents) {
		for (Intent i : intents) {
			if (i == null) continue;
			try {
				i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				host.act.startActivity(i);
				return true;
			} catch (ActivityNotFoundException | SecurityException ignored) {
			}
		}
		host.notice("Not available");
		return false;
	}

	private static Intent selector(String category) {
		return Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category);
	}

	public static void recentCalls(RazrView host) {
		launchAny(host,
				new Intent(Intent.ACTION_VIEW, CallLog.Calls.CONTENT_URI),
				new Intent(Intent.ACTION_DIAL));
	}

	public static void contacts(RazrView host) {
		launchAny(host,
				selector(Intent.CATEGORY_APP_CONTACTS),
				new Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI));
	}

	public static void messages(RazrView host) {
		launchAny(host,
				selector(Intent.CATEGORY_APP_MESSAGING),
				new Intent(Intent.ACTION_MAIN).setType("vnd.android-dir/mms-sms"),
				new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")));
	}

	public static void web(RazrView host) {
		BrowserScreen.open(host);
	}

	public static void phoneBrowser(RazrView host) {
		launchAny(host,
				selector(Intent.CATEGORY_APP_BROWSER),
				new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")));
	}

	// ------------------------------------------------------------------ apps & favourites

	private static void ensureApps(RazrView host) {
		if (host.apps.cached().isEmpty()) host.apps.reload(list -> host.refreshAll());
	}

	public static ListScreen allApps(final RazrView host) {
		ensureApps(host);
		return new ListScreen(host, "All Apps", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			for (final Apps.App a : host.apps.cached()) {
				out.add(new ListScreen.Item(a.label, Icons.APPS, () -> host.launch(Apps.launchIntent(a.component)))
						.bitmap(a.icon)
						.options(() -> host.push(appOptions(host, a))));
			}
			// installed Java games sit alongside the phone's apps
			if (host.prefs.javaInApps()) {
				for (final JavaGames.Game g : JavaGames.scan(48)) out.add(gameItem(host, g));
				java.util.Collections.sort(out, (x, y) -> x.label.compareToIgnoreCase(y.label));
			}
			return out;
		}).emptyText("Loading apps…").t9();
	}

	public static ListScreen favorites(final RazrView host) {
		ensureApps(host);
		return new ListScreen(host, "Favorites", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			List<JavaGames.Game> games = null;
			for (String key : host.prefs.favorites()) {
				if (key.startsWith(JAVA_KEY)) {
					if (games == null) games = JavaGames.scan(48);
					for (JavaGames.Game g : games) {
						if (key.equals(JAVA_KEY + g.path)) out.add(gameItem(host, g));
					}
					continue;
				}
				final Apps.App a = host.apps.find(key);
				if (a == null) continue;
				out.add(new ListScreen.Item(a.label, Icons.APPS, () -> host.launch(Apps.launchIntent(a.component)))
						.bitmap(a.icon)
						.options(() -> host.push(favOptions(host, a))));
			}
			out.add(new ListScreen.Item("Add favorite…", Icons.PLUS, () -> host.push(allApps(host)))
					.sub("Pick an app, then Options"));
			return out;
		});
	}

	private static ListScreen appOptions(final RazrView host, final Apps.App a) {
		return new ListScreen(host, a.label, () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			out.add(new ListScreen.Item("Open", Icons.HOME, () -> host.launch(Apps.launchIntent(a.component))));
			final boolean fav = host.prefs.isFavorite(a.key());
			out.add(new ListScreen.Item(fav ? "Remove from Favorites" : "Add to Favorites", Icons.FAVS, () -> {
				host.prefs.toggleFavorite(a.key());
				host.notice(fav ? "Removed" : "Added to Favorites");
				host.pop();
			}));
			out.add(new ListScreen.Item("App info", Icons.INFO, () -> host.launch(
					new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
							Uri.fromParts("package", a.component.getPackageName(), null)))));
			out.add(new ListScreen.Item("Uninstall", Icons.BACKSPACE, () -> {
				host.launch(new Intent(Intent.ACTION_DELETE,
						Uri.fromParts("package", a.component.getPackageName(), null)));
				host.pop();
			}));
			return out;
		});
	}

	private static ListScreen favOptions(final RazrView host, final Apps.App a) {
		return new ListScreen(host, a.label, () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			out.add(new ListScreen.Item("Open", Icons.HOME, () -> host.launch(Apps.launchIntent(a.component))));
			out.add(new ListScreen.Item("Move up", Icons.FAVS, () -> {
				moveFavorite(host, a.key(), -1);
				host.pop();
			}));
			out.add(new ListScreen.Item("Move down", Icons.FAVS, () -> {
				moveFavorite(host, a.key(), 1);
				host.pop();
			}));
			out.add(new ListScreen.Item("Remove", Icons.BACKSPACE, () -> {
				host.prefs.toggleFavorite(a.key());
				host.pop();
			}));
			return out;
		});
	}

	private static void moveFavorite(RazrView host, String key, int dir) {
		List<String> f = host.prefs.favorites();
		int i = f.indexOf(key), j = i + dir;
		if (i < 0 || j < 0 || j >= f.size()) return;
		f.set(i, f.get(j));
		f.set(j, key);
		host.prefs.setFavorites(f);
	}

	// ------------------------------------------------------------------ Java (J2ME) games

	public static ListScreen javaGames(final RazrView host) {
		final int iconPx = 48;
		return new ListScreen(host, "Java Games", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			for (final JavaGames.Game g : JavaGames.scan(iconPx)) {
				String sub = (g.vendor == null ? "" : g.vendor) + (g.version == null ? "" : "  v" + g.version);
				out.add(new ListScreen.Item(g.name, Icons.JAVA, () -> play(host, g))
						.sub(sub.trim().isEmpty() ? "Java ME" : sub.trim())
						.bitmap(g.icon)
						.options(() -> host.push(gameOptions(host, g))));
			}
			out.add(new ListScreen.Item("Install game", Icons.PLUS, () -> host.act.pickJar())
					.sub(".jar or .jad file"));
			out.add(new ListScreen.Item("Emulator manager", Icons.FOLDER,
					() -> safe(host, () -> JavaGames.openManager(host.act))).sub("Delete, rename, profiles"));
			out.add(new ListScreen.Item("Emulator settings", Icons.SETTINGS,
					() -> safe(host, () -> JavaGames.openEmulatorSettings(host.act))).sub("Screen, keys, sound"));
			return out;
		});
	}

	static final String JAVA_KEY = "java:";

	/** A Java game shown as an app: OK plays it, Options has favourites and settings. */
	private static ListScreen.Item gameItem(final RazrView host, final JavaGames.Game g) {
		return new ListScreen.Item(g.name, Icons.JAVA, () -> play(host, g))
				.bitmap(g.icon)
				.value(() -> "Java")
				.options(() -> host.push(gameAppOptions(host, g)));
	}

	private static ListScreen gameAppOptions(final RazrView host, final JavaGames.Game g) {
		return new ListScreen(host, g.name, () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			final String key = JAVA_KEY + g.path;
			out.add(new ListScreen.Item("Play", Icons.JAVA, () -> play(host, g)));
			final boolean fav = host.prefs.isFavorite(key);
			out.add(new ListScreen.Item(fav ? "Remove from Favorites" : "Add to Favorites", Icons.FAVS, () -> {
				host.prefs.toggleFavorite(key);
				host.notice(fav ? "Removed" : "Added to Favorites");
				host.pop();
			}));
			out.add(new ListScreen.Item("Game settings", Icons.SETTINGS,
					() -> safe(host, () -> JavaGames.gameSettings(host.act, g))));
			return out;
		});
	}

	private static void play(RazrView host, JavaGames.Game g) {
		safe(host, () -> JavaGames.play(host.act, g));
	}

	private static ListScreen gameOptions(final RazrView host, final JavaGames.Game g) {
		return new ListScreen(host, g.name, () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			out.add(new ListScreen.Item("Play", Icons.JAVA, () -> play(host, g)));
			final String key = JAVA_KEY + g.path;
			final boolean fav = host.prefs.isFavorite(key);
			out.add(new ListScreen.Item(fav ? "Remove from Favorites" : "Add to Favorites", Icons.FAVS, () -> {
				host.prefs.toggleFavorite(key);
				host.notice(fav ? "Removed" : "Added to Favorites");
				host.pop();
			}));
			out.add(new ListScreen.Item("Game settings", Icons.SETTINGS,
					() -> safe(host, () -> JavaGames.gameSettings(host.act, g)))
					.sub("Screen size, keys, speed"));
			out.add(new ListScreen.Item("Manage in emulator", Icons.FOLDER,
					() -> safe(host, () -> JavaGames.openManager(host.act))).sub("Delete or rename"));
			return out;
		});
	}

	private static void safe(RazrView host, Runnable r) {
		try {
			r.run();
		} catch (Throwable t) {
			host.notice("Couldn't start");
		}
	}

	// ------------------------------------------------------------------ multimedia & tools

	public static ListScreen multimedia(final RazrView host) {
		return new ListScreen(host, "Multimedia", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			out.add(new ListScreen.Item("Camera", Icons.CAMERA,
					() -> launchAny(host, new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))));
			out.add(new ListScreen.Item("Pictures", Icons.GALLERY,
					() -> launchAny(host, selector(Intent.CATEGORY_APP_GALLERY),
							new Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI))));
			out.add(new ListScreen.Item("Music", Icons.MUSIC,
					() -> launchAny(host, selector(Intent.CATEGORY_APP_MUSIC),
							new Intent(MediaStore.INTENT_ACTION_MUSIC_PLAYER))));
			out.add(new ListScreen.Item("Video camera", Icons.CAMERA,
					() -> launchAny(host, new Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA))));
			out.add(new ListScreen.Item("Voice recorder", Icons.SOUND,
					() -> launchAny(host, new Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION))));
			return out;
		});
	}

	public static ListScreen tools(final RazrView host) {
		return new ListScreen(host, "Tools", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			out.add(new ListScreen.Item("Calculator", Icons.CALC, () -> host.push(new CalculatorScreen(host))));
			out.add(new ListScreen.Item("Calendar", Icons.CALENDAR, () -> CalendarScreen.open(host)));
			out.add(new ListScreen.Item("Alarm Clock", Icons.ALARM,
					() -> launchAny(host, new Intent(AlarmClock.ACTION_SHOW_ALARMS))));
			out.add(new ListScreen.Item("Files", Icons.FILES, () -> {
				Intent files = new Intent(Intent.ACTION_VIEW);
				files.setDataAndType(DocumentsContract.buildRootUri(
						"com.android.externalstorage.documents", "primary"), "vnd.android.document/root");
				launchAny(host, files, selector(Intent.CATEGORY_APP_FILES));
			}));
			out.add(new ListScreen.Item("Java Games", Icons.JAVA, () -> host.push(javaGames(host))));
			return out;
		});
	}

	// ------------------------------------------------------------------ settings

	private static final String[] WALL_STYLES = {"Light ribbons", "Rings", "Plain"};

	public static ListScreen settings(final RazrView host) {
		return new ListScreen(host, "Settings", () -> {
			final Prefs p = host.prefs;
			List<ListScreen.Item> out = new ArrayList<>();
			out.add(new ListScreen.Item("Skins", Icons.PALETTE, () -> host.push(skins(host)))
					.value(() -> Skin.nameOf(p.skinId())));
			out.add(new ListScreen.Item("Display size", Icons.APPS, () -> {
				int[] steps = {100, 115, 130, 145};
				int next = steps[0];
				for (int i = 0; i < steps.length; i++) {
					if (steps[i] == p.uiPct()) { next = steps[(i + 1) % steps.length]; break; }
				}
				p.setUiPct(next);
				host.relayout();
			}).value(() -> p.uiPct() + "%"));
			out.add(new ListScreen.Item("Color style", Icons.PALETTE, () ->
					host.setTheme((p.themeIndex() + 1) % Theme.ALL.length))
					.value(() -> host.theme.name));
			out.add(new ListScreen.Item("Wallpaper", Icons.WALLPAPER, () -> {
				if (host.hasPhotoWallpaper()) {
					host.act.clearWallpaperPhoto();
				} else {
					p.setWallpaperStyle((p.wallpaperStyle() + 1) % WALL_STYLES.length);
					host.setTheme(p.themeIndex());
				}
			}).value(() -> host.hasPhotoWallpaper() ? "Photo (OK clears)" : WALL_STYLES[p.wallpaperStyle() % WALL_STYLES.length]));
			out.add(new ListScreen.Item("Wallpaper photo…", Icons.GALLERY, () -> host.act.pickWallpaper()));
			out.add(new ListScreen.Item("Text size", Icons.INFO, () -> {
				int[] steps = {85, 100, 115, 130};
				int next = steps[0];
				for (int i = 0; i < steps.length; i++) {
					if (steps[i] == p.textPct()) { next = steps[(i + 1) % steps.length]; break; }
				}
				p.setTextPct(next);
				host.applySkin();
			}).value(() -> p.textPct() + "%"));
			out.add(new ListScreen.Item("Clock", Icons.CLOCK, () -> p.setClock24(!p.clock24()))
					.value(() -> p.clock24() ? "24 hour" : "12 hour"));
			out.add(new ListScreen.Item("Key tones", Icons.SOUND, () -> p.setKeyBeep(!p.keyBeep()))
					.value(() -> p.keyBeep() ? "On" : "Off"));
			out.add(new ListScreen.Item("Java games in All Apps", Icons.JAVA,
					() -> p.setJavaInApps(!p.javaInApps())).value(() -> p.javaInApps() ? "On" : "Off"));
			out.add(new ListScreen.Item("Java emulator", Icons.JAVA,
					() -> safe(host, () -> JavaGames.openEmulatorSettings(host.act))));
			out.add(new ListScreen.Item("Default home app", Icons.HOME, () -> launchAny(host,
					new Intent(Settings.ACTION_HOME_SETTINGS), new Intent(Settings.ACTION_SETTINGS))));
			out.add(new ListScreen.Item("Phone settings", Icons.SETTINGS,
					() -> launchAny(host, new Intent(Settings.ACTION_SETTINGS))));
			out.add(new ListScreen.Item("About", Icons.INFO, () -> host.push(about(host))));
			return out;
		});
	}

	/** Pick a skin that ships with the app, import one, or go back to the plain look. */
	public static ListScreen skins(final RazrView host) {
		return new ListScreen(host, "Skins", () -> {
			final Prefs p = host.prefs;
			List<ListScreen.Item> out = new ArrayList<>();
			for (final String[] s : Skin.BUILT_IN) {
				out.add(new ListScreen.Item(s[1], Icons.PALETTE, () -> applyBuiltIn(host, s[0]))
						.value(() -> s[0].equals(p.skinId()) ? "\u2713" : ""));
			}
			out.add(new ListScreen.Item("No skin", Icons.BACKSPACE, () -> {
				Skin.clear(host.act);
				p.setSkinId("");
				host.applySkin();
				host.notice("Plain look");
			}).value(() -> p.skinId().isEmpty() ? "\u2713" : ""));
			out.add(new ListScreen.Item("Import from .zip\u2026", Icons.FOLDER, () -> host.act.pickSkin())
					.sub("Your own fonts, icons, wallpaper, sounds")
					.value(() -> "custom".equals(p.skinId()) ? "\u2713" : ""));
			return out;
		});
	}

	private static void applyBuiltIn(final RazrView host, final String id) {
		host.notice("Applying\u2026");
		new Thread(() -> {
			boolean ok;
			try {
				Skin.installBuiltIn(host.act, id);
				ok = true;
			} catch (Exception e) {
				ok = false;
			}
			final boolean fine = ok;
			host.act.runOnUiThread(() -> {
				if (fine) host.prefs.setSkinId(id);
				host.applySkin();
				host.notice(fine ? Skin.nameOf(id) : "Couldn't apply skin");
			});
		}, "razr-skin-apply").start();
	}

	private static ListScreen about(RazrView host) {
		return new ListScreen(host, "About", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			String ver = "?";
			try {
				ver = host.act.getPackageManager().getPackageInfo(host.act.getPackageName(), 0).versionName;
			} catch (Exception ignored) {
			}
			out.add(new ListScreen.Item("SnapBack", Icons.HOME, null).sub("Version " + ver));
			out.add(new ListScreen.Item("Java engine", Icons.JAVA, null).sub("J2ME Loader, Apache-2.0"));
			out.add(new ListScreen.Item("Device", Icons.PHONE, null).sub(Build.MANUFACTURER + " " + Build.MODEL));
			out.add(new ListScreen.Item("Android", Icons.INFO, null).sub(Build.VERSION.RELEASE));
			return out;
		});
	}
}
