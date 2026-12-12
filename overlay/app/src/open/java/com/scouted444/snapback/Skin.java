package com.scouted444.snapback;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * User-supplied "res" folder. Everything is optional; anything missing falls back
 * to the launcher's built-in look. Layout (all names lower-case):
 *
 * <pre>
 * skin/
 *   font.ttf | font.otf            main UI font
 *   font_dial.ttf | font_dial.otf  big dialer / clock digits
 *   wallpaper.png | .jpg | .webp   idle wallpaper (a picked photo still wins)
 *   icons/&lt;slot&gt;.png              menu icon, e.g. icons/messages.png
 *   icons/&lt;slot&gt;_selected.png     optional highlighted version
 *   sounds/key.ogg | .wav | .mp3   key press sound (replaces the beeps)
 *   sounds/startup.ogg | ...       played when the launcher starts
 * </pre>
 *
 * Slot names are listed in {@link Icons#NAMES}. The folder lives at
 * Android/data/com.scouted444.snapback/files/skin on the phone, or can be
 * imported from a .zip in Settings.
 */
public final class Skin {
	private static final String[] IMG = {".png", ".webp", ".jpg", ".jpeg"};
	private static final String[] SND = {".ogg", ".wav", ".mp3"};
	private static final String[] FNT = {".ttf", ".otf"};

	public static Typeface font, fontDial;
	public static Bitmap wallpaper, menuKey;
	/** skin.txt: pixelated=true keeps pixel art crisp; flat=true drops gloss from bars and highlights. */
	public static boolean pixelated, flat;
	private static final java.util.Map<String, Integer> colors = new java.util.HashMap<>();
	public static final Bitmap[] icons = new Bitmap[Icons.NAMES.length];
	public static final Bitmap[] iconsSel = new Bitmap[Icons.NAMES.length];
	private static File keySound, startupSound;

	private static SoundPool pool;
	private static int keyId;

	/** Skins bundled in the APK (assets/skins/<id>/), as {id, display name}. */
	public static final String[][] BUILT_IN = {
			{"pixel-chrome", "Pixel Chrome"}, {"aero-bubble", "Aero Bubble"}, {"glass-seven", "Glass Seven"},
			{"tile-eight", "Tile Eight"}, {"flat-ten", "Flat Ten"}, {"chrome-glow", "Chrome Glow"},
	};

	private Skin() {}

	public static String nameOf(String id) {
		if (id == null || id.isEmpty()) return "None";
		if (id.equals("custom")) return "Imported";
		for (String[] s : BUILT_IN) if (s[0].equals(id)) return s[1];
		return id;
	}

	/** Copies a bundled skin into the skin folder and loads it. */
	public static void installBuiltIn(Context c, String id) throws Exception {
		File d = dir(c);
		deleteTree(d);
		//noinspection ResultOfMethodCallIgnored
		d.mkdirs();
		copyAsset(c.getAssets(), "skins/" + id, d);
		load(c);
	}

	private static void copyAsset(android.content.res.AssetManager am, String path, File out) throws Exception {
		String[] kids = am.list(path);
		if (kids != null && kids.length > 0) {
			//noinspection ResultOfMethodCallIgnored
			out.mkdirs();
			for (String k : kids) copyAsset(am, path + "/" + k, new File(out, k));
			return;
		}
		InputStream in;
		try {
			in = am.open(path);
		} catch (java.io.FileNotFoundException emptyFolder) {
			return; // an empty folder lists no children and can't be opened: nothing to copy
		}
		try (InputStream src = in; OutputStream os = new FileOutputStream(out)) {
			byte[] buf = new byte[16384];
			int n;
			while ((n = src.read(buf)) > 0) os.write(buf, 0, n);
		}
	}

	public static File dir(Context c) {
		File base = c.getExternalFilesDir(null);
		if (base == null) base = c.getFilesDir();
		return new File(base, "skin");
	}

	/** Reloads everything from the skin folder. Safe to call any time. */
	public static synchronized void load(Context c) {
		File d = dir(c);
		//noinspection ResultOfMethodCallIgnored
		new File(d, "icons").mkdirs();
		//noinspection ResultOfMethodCallIgnored
		new File(d, "sounds").mkdirs();

		font = typeface(find(d, "font", FNT));
		fontDial = typeface(find(d, "font_dial", FNT));
		wallpaper = decode(find(d, "wallpaper", IMG), 1280);
		menuKey = decode(find(d, "menu_key", IMG), 256);
		readOptions(new File(d, "skin.txt"));
		File id = new File(d, "icons");
		for (int i = 0; i < Icons.NAMES.length; i++) {
			icons[i] = decode(find(id, Icons.NAMES[i], IMG), 256);
			iconsSel[i] = decode(find(id, Icons.NAMES[i] + "_selected", IMG), 256);
		}
		File sd = new File(d, "sounds");
		keySound = find(sd, "key", SND);
		startupSound = find(sd, "startup", SND);

		if (pool != null) {
			pool.release();
			pool = null;
		}
		keyId = 0;
		if (keySound != null) {
			try {
				//noinspection deprecation
				pool = new SoundPool(4, AudioManager.STREAM_SYSTEM, 0);
				keyId = pool.load(keySound.getAbsolutePath(), 1);
			} catch (Throwable t) {
				pool = null;
			}
		}
	}

	private static void readOptions(File f) {
		pixelated = false;
		flat = false;
		colors.clear();
		if (!f.isFile()) return;
		try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f))) {
			String line;
			while ((line = r.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) continue;
				int eq = line.indexOf('=');
				if (eq < 0) continue;
				String k = line.substring(0, eq).trim().toLowerCase(Locale.ROOT);
				String v = line.substring(eq + 1).trim();
				if (k.equals("pixelated")) pixelated = v.equalsIgnoreCase("true");
				else if (k.equals("flat")) flat = v.equalsIgnoreCase("true");
				else if (k.equals("light")) colors.put("light", v.equalsIgnoreCase("true") ? 1 : 0);
				else if (v.startsWith("#")) {
					try {
						long c = Long.parseLong(v.substring(1), 16);
						if (v.length() == 7) c |= 0xFF000000L;
						colors.put(k, (int) c);
					} catch (NumberFormatException ignored) {
					}
				}
			}
		} catch (Exception ignored) {
		}
	}

	/** The chosen colour style with any colours from skin.txt laid on top. */
	public static Theme themed(Theme base) {
		if (colors.isEmpty()) return base;
		return base.with(colors);
	}

	/** True when the skin folder supplies at least one file. */
	public static boolean active() {
		if (!colors.isEmpty() || menuKey != null) return true;
		if (font != null || fontDial != null || wallpaper != null || keySound != null || startupSound != null)
			return true;
		for (Bitmap b : icons) if (b != null) return true;
		return false;
	}

	/** Plays the skin's key sound; returns false when the skin has none. */
	public static boolean playKey() {
		if (pool == null || keyId == 0) return false;
		pool.play(keyId, 1f, 1f, 1, 0, 1f);
		return true;
	}

	public static void playStartup() {
		if (startupSound == null) return;
		try {
			MediaPlayer mp = new MediaPlayer();
			mp.setDataSource(startupSound.getAbsolutePath());
			mp.setOnCompletionListener(MediaPlayer::release);
			mp.prepare();
			mp.start();
		} catch (Throwable ignored) {
		}
	}

	/** Replaces the skin folder with the contents of a .zip the user picked. */
	public static int importZip(Context c, Uri zip) throws Exception {
		File d = dir(c);
		clear(c);
		//noinspection ResultOfMethodCallIgnored
		d.mkdirs();
		String root = d.getCanonicalPath() + File.separator;
		int count = 0;
		byte[] buf = new byte[16384];
		try (InputStream in = c.getContentResolver().openInputStream(zip);
			 ZipInputStream z = new ZipInputStream(in)) {
			ZipEntry e;
			while ((e = z.getNextEntry()) != null) {
				if (e.isDirectory()) continue;
				String name = e.getName().replace('\\', '/');
				// accept zips that wrap everything in one top folder (e.g. "myskin/icons/web.png")
				int skinAt = name.toLowerCase(Locale.ROOT).indexOf("skin/");
				if (skinAt >= 0) name = name.substring(skinAt + 5);
				else if (!startsWithKnown(name) && name.indexOf('/') > 0) name = name.substring(name.indexOf('/') + 1);
				name = name.toLowerCase(Locale.ROOT);
				if (name.isEmpty()) continue;
				File out = new File(d, name);
				if (!out.getCanonicalPath().startsWith(root)) continue; // no zip-slip
				//noinspection ResultOfMethodCallIgnored
				out.getParentFile().mkdirs();
				try (OutputStream os = new FileOutputStream(out)) {
					int n;
					while ((n = z.read(buf)) > 0) os.write(buf, 0, n);
				}
				count++;
			}
		}
		load(c);
		return count;
	}

	private static boolean startsWithKnown(String n) {
		String l = n.toLowerCase(Locale.ROOT);
		return l.startsWith("icons/") || l.startsWith("sounds/") || l.startsWith("font") || l.startsWith("wallpaper");
	}

	public static void clear(Context c) {
		deleteTree(dir(c));
		load(c);
	}

	private static void deleteTree(File f) {
		File[] kids = f.listFiles();
		if (kids != null) for (File k : kids) deleteTree(k);
		//noinspection ResultOfMethodCallIgnored
		f.delete();
	}

	private static File find(File dir, String base, String[] exts) {
		for (String e : exts) {
			File f = new File(dir, base + e);
			if (f.isFile()) return f;
		}
		return null;
	}

	private static Typeface typeface(File f) {
		if (f == null) return null;
		try {
			return Typeface.createFromFile(f);
		} catch (Throwable t) {
			return null;
		}
	}

	private static Bitmap decode(File f, int maxEdge) {
		if (f == null) return null;
		try {
			BitmapFactory.Options o = new BitmapFactory.Options();
			o.inJustDecodeBounds = true;
			BitmapFactory.decodeFile(f.getAbsolutePath(), o);
			int s = 1;
			while (Math.max(o.outWidth, o.outHeight) / (s * 2) >= maxEdge) s *= 2;
			BitmapFactory.Options o2 = new BitmapFactory.Options();
			o2.inSampleSize = s;
			return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
		} catch (Throwable t) {
			return null;
		}
	}
}
