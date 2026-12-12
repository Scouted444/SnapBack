package com.scouted444.snapback;

/** Colour schemes modelled on the classic V3 handset finishes. */
public final class Theme {
	public final String name;
	public final int bgTop, bgBottom;      // wallpaper gradient
	public final int glow;                 // wallpaper glow lines
	public final int accent, accentDark;   // selection highlight
	public final int text, textDim;        // text on content area
	public final int barTop, barBottom;    // status / soft-key bars
	public final int barText;
	public final int panel;                // list / menu background
	public final boolean light;

	private Theme(String name, int bgTop, int bgBottom, int glow, int accent, int accentDark,
				  int text, int textDim, int barTop, int barBottom, int barText, int panel, boolean light) {
		this.name = name;
		this.bgTop = bgTop;
		this.bgBottom = bgBottom;
		this.glow = glow;
		this.accent = accent;
		this.accentDark = accentDark;
		this.text = text;
		this.textDim = textDim;
		this.barTop = barTop;
		this.barBottom = barBottom;
		this.barText = barText;
		this.panel = panel;
		this.light = light;
	}

	public static final Theme[] ALL = {
			new Theme("Electric Blue", 0xFF0A3A8C, 0xFF00081C, 0xFF6FD0FF, 0xFF35A8FF, 0xFF0B4FA8,
					0xFFFFFFFF, 0xFF9DB8D9, 0xFF2B3F5E, 0xFF0B1424, 0xFFE8F2FF, 0xE6081226, false),
			new Theme("Hot Pink", 0xFF8C0A55, 0xFF1C0010, 0xFFFF8FD0, 0xFFFF4FB0, 0xFFA8125F,
					0xFFFFFFFF, 0xFFE0A6C6, 0xFF5E2B46, 0xFF240B18, 0xFFFFE8F4, 0xE6260818, false),
			new Theme("Midnight Black", 0xFF2A2A2E, 0xFF000000, 0xFF8A8F99, 0xFFD8DCE2, 0xFF5A5F68,
					0xFFFFFFFF, 0xFFA0A4AA, 0xFF3A3B40, 0xFF0C0C0E, 0xFFF0F0F0, 0xE6101012, false),
			new Theme("Silver", 0xFFE4E8EE, 0xFF8A929E, 0xFFFFFFFF, 0xFF1D5FD1, 0xFF0E3A8A,
					0xFF101418, 0xFF4A525C, 0xFFF4F6F8, 0xFFAEB5BF, 0xFF101418, 0xEEF2F4F7, true),
			new Theme("Gold", 0xFF6B4A06, 0xFF140C00, 0xFFFFD86B, 0xFFFFC83D, 0xFF9C6B00,
					0xFFFFFFFF, 0xFFD9C08A, 0xFF5E4A1E, 0xFF1E1606, 0xFFFFF4D8, 0xE61A1204, false),
	};

	/** Copy with colours replaced from a skin's skin.txt (keys like accent, bar_top, text...). */
	public Theme with(java.util.Map<String, Integer> c) {
		return new Theme(name,
				pick(c, "bg_top", bgTop), pick(c, "bg_bottom", bgBottom), pick(c, "glow", glow),
				pick(c, "accent", accent), pick(c, "accent_dark", accentDark),
				pick(c, "text", text), pick(c, "text_dim", textDim),
				pick(c, "bar_top", barTop), pick(c, "bar_bottom", barBottom), pick(c, "bar_text", barText),
				pick(c, "panel", panel),
				c.containsKey("light") ? c.get("light") != 0 : light);
	}

	private static int pick(java.util.Map<String, Integer> c, String k, int def) {
		Integer v = c.get(k);
		return v == null ? def : v;
	}

	public static Theme get(int index) {
		if (index < 0 || index >= ALL.length) index = 0;
		return ALL[index];
	}
}
