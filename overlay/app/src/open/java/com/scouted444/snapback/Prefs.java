package com.scouted444.snapback;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Launcher settings, kept apart from the emulator's own preferences. */
public final class Prefs {
	private static final String FILE = "razr_launcher";
	private final SharedPreferences sp;

	public Prefs(Context context) {
		sp = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
	}

	public int themeIndex() { return sp.getInt("theme", 0); }
	public void setThemeIndex(int i) { sp.edit().putInt("theme", i).apply(); }

	public boolean clock24() { return sp.getBoolean("clock24", false); }
	public void setClock24(boolean b) { sp.edit().putBoolean("clock24", b).apply(); }

	public boolean keyBeep() { return sp.getBoolean("beep", true); }
	public void setKeyBeep(boolean b) { sp.edit().putBoolean("beep", b).apply(); }

	/** Display size in percent; 115 by default so the UI is a bit bigger than 1:1. */
	public int uiPct() { return sp.getInt("uiPct", 115); }
	public float uiScale() { return uiPct() / 100f; }
	public void setUiPct(int p) { sp.edit().putInt("uiPct", p).apply(); }

	/** Id of the built-in skin in use, "custom" for an imported zip, "" for none. */
	public String skinId() { return sp.getString("skinId", ""); }
	public void setSkinId(String s) { sp.edit().putString("skinId", s).apply(); }

	public boolean javaInApps() { return sp.getBoolean("javaInApps", true); }
	public void setJavaInApps(boolean b) { sp.edit().putBoolean("javaInApps", b).apply(); }

	public String browserHome() { return sp.getString("webHome", BrowserScreen.HOME); }
	public void setBrowserHome(String u) { if (u != null) sp.edit().putString("webHome", u).apply(); }
	public void setBrowserLast(String u) { if (u != null) sp.edit().putString("webLast", u).apply(); }

	/** Bookmarks as {title, url}. */
	public List<String[]> bookmarks() {
		String raw = sp.getString("bookmarks", "Google\thttps://www.google.com\nWikipedia\thttps://en.m.wikipedia.org");
		List<String[]> out = new ArrayList<>();
		for (String line : raw.split("\n")) {
			int tab = line.indexOf('\t');
			if (tab > 0) out.add(new String[]{line.substring(0, tab), line.substring(tab + 1)});
		}
		return out;
	}

	private void saveBookmarks(List<String[]> list) {
		StringBuilder sb = new StringBuilder();
		for (String[] b : list) {
			if (sb.length() > 0) sb.append('\n');
			sb.append(b[0].replace('\t', ' ').replace('\n', ' ')).append('\t').append(b[1]);
		}
		sp.edit().putString("bookmarks", sb.toString()).apply();
	}

	public void addBookmark(String title, String url) {
		if (url == null) return;
		List<String[]> l = bookmarks();
		for (String[] b : l) if (b[1].equals(url)) return;
		l.add(new String[]{title == null || title.isEmpty() ? url : title, url});
		saveBookmarks(l);
	}

	public void removeBookmark(String url) {
		List<String[]> l = bookmarks();
		for (int i = l.size() - 1; i >= 0; i--) if (l.get(i)[1].equals(url)) l.remove(i);
		saveBookmarks(l);
	}

	public float textScale() { return sp.getInt("textPct", 100) / 100f; }
	public int textPct() { return sp.getInt("textPct", 100); }
	public void setTextPct(int p) { sp.edit().putInt("textPct", p).apply(); }

	public int wallpaperStyle() { return sp.getInt("wallStyle", 0); }
	public void setWallpaperStyle(int i) { sp.edit().putInt("wallStyle", i).apply(); }

	public String wallpaperUri() { return sp.getString("wallUri", null); }
	public void setWallpaperUri(String s) { sp.edit().putString("wallUri", s).apply(); }

	/** Favourites as "package/class" strings, in the order the user added them. */
	public List<String> favorites() {
		String raw = sp.getString("favs", "");
		List<String> out = new ArrayList<>();
		for (String s : raw.split("\n")) {
			if (!s.isEmpty()) out.add(s);
		}
		return out;
	}

	public void setFavorites(List<String> favs) {
		StringBuilder sb = new StringBuilder();
		for (String s : favs) {
			if (sb.length() > 0) sb.append('\n');
			sb.append(s);
		}
		sp.edit().putString("favs", sb.toString()).apply();
	}

	public boolean isFavorite(String key) { return favorites().contains(key); }

	public void toggleFavorite(String key) {
		List<String> f = favorites();
		if (!f.remove(key)) f.add(key);
		setFavorites(f);
	}
}
