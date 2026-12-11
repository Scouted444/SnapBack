package com.scouted444.snapback;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import ru.playsoftware.j2meloader.MainActivity;
import ru.playsoftware.j2meloader.config.Config;
import ru.playsoftware.j2meloader.settings.SettingsActivity;
import ru.woesss.j2me.jar.Descriptor;

/**
 * Bridge to the bundled J2ME emulator (J2ME Loader). Games installed through the
 * emulator live as converted folders under {@link Config#getAppDir()}; this class
 * lists them and starts them directly from the launcher.
 */
public final class JavaGames {
	public static final class Game {
		public final String name, vendor, version, path;
		public Bitmap icon;

		Game(String name, String vendor, String version, String path) {
			this.name = name;
			this.vendor = vendor;
			this.version = version;
			this.path = path;
		}
	}

	private JavaGames() {}

	public static List<Game> scan(int iconPx) {
		List<Game> out = new ArrayList<>();
		try {
			File appsDir = new File(Config.getAppDir());
			String[] names = appsDir.list();
			if (names == null) return out;
			for (String n : names) {
				File dir = new File(appsDir, n);
				if (!dir.isDirectory()) continue;
				if (!new File(dir, Config.MIDLET_DEX_FILE).isFile()) continue;
				try {
					Descriptor d = new Descriptor(new File(dir, Config.MIDLET_MANIFEST_FILE), false);
					String name = d.getName();
					Game g = new Game(name == null || name.isEmpty() ? n : name,
							d.getVendor(), d.getVersion(), dir.getAbsolutePath());
					File icon = new File(dir, Config.MIDLET_ICON_FILE);
					if (!icon.exists()) {
						try {
							String ic = d.getIcon();
							if (ic != null) icon = new File(dir, Config.MIDLET_RES_DIR + '/' + ic);
						} catch (Throwable ignored) {
						}
					}
					if (icon.isFile()) {
						Bitmap b = BitmapFactory.decodeFile(icon.getAbsolutePath());
						if (b != null) {
							g.icon = Bitmap.createScaledBitmap(b, iconPx, iconPx, false);
						}
					}
					out.add(g);
				} catch (Throwable ignored) {
					// half-installed or broken folder: the emulator's manager cleans these up
				}
			}
		} catch (Throwable ignored) {
		}
		Collections.sort(out, (a, b) -> a.name.toLowerCase(Locale.ROOT).compareTo(b.name.toLowerCase(Locale.ROOT)));
		return out;
	}

	/**
	 * Wraps the launcher so everything the emulator opens goes into its own task,
	 * not on top of the home screen (pressing Home would otherwise close the game).
	 */
	private static Context newTask(Context ctx) {
		return new ContextWrapper(ctx) {
			@Override
			public void startActivity(Intent intent) {
				intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				super.startActivity(intent);
			}
		};
	}

	/** Starts a game. The first launch shows the emulator's per-game setup screen. */
	public static void play(Context ctx, Game g) {
		Config.startApp(newTask(ctx), g.name, g.path, false);
	}

	public static void gameSettings(Context ctx, Game g) {
		Config.startApp(newTask(ctx), g.name, g.path, true);
	}

	/** Opens the full emulator manager (install, delete, rename, profiles...). */
	public static void openManager(Context ctx) {
		newTask(ctx).startActivity(new Intent(ctx, MainActivity.class));
	}

	public static void openEmulatorSettings(Context ctx) {
		newTask(ctx).startActivity(new Intent(ctx, SettingsActivity.class));
	}

	/** Hands a picked .jar / .jad to the emulator's installer. */
	public static void install(Context ctx, Uri uri) {
		Intent i = new Intent(Intent.ACTION_VIEW, uri, ctx, MainActivity.class);
		i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
		newTask(ctx).startActivity(i);
	}
}
