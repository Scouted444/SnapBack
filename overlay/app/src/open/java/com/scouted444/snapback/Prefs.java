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
