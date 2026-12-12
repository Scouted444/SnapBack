package com.scouted444.snapback;

import android.graphics.Canvas;
import android.graphics.Paint;

/** The 3x3 icon main menu. Keys 1–9 jump straight to an item. */
public final class MainMenuScreen extends Screen {
	private static final String[] LABELS = {
			"Recent Calls", "Web Access", "Java Games",
			"Messages", "Phonebook", "Settings",
			"Multimedia", "Tools", "All Apps",
	};
	private static final int[] ICONS = {
			Icons.CALLS, Icons.WEB, Icons.JAVA,
			Icons.MESSAGES, Icons.CONTACTS, Icons.SETTINGS,
			Icons.MEDIA, Icons.TOOLS, Icons.APPS,
	};

	private int sel = 2; // start on Java Games

	public MainMenuScreen(RazrView host) { super(host); }

	@Override public String title() { return LABELS[sel]; }

	@Override public String softLeft() { return "Exit"; }

	@Override public String softCenter() { return "Select"; }

	@Override public String softRight() { return "Back"; }

	@Override
	public void draw(Canvas c, float w, float top, float bottom) {
		float cw = w / 3f, ch = (bottom - top) / 3f;
		// Icons keep a fixed logical size, so Display size makes them bigger too. When the
		// cells get tight, the small labels go (the title bar still names the highlighted item)
		// and the icon gets the whole cell.
		boolean labels = ch >= 70;
		float icon = labels
				? Math.min(Math.min(cw * 0.66f, (ch - 22) / 1.22f), 40f)
				: Math.min((Math.min(cw, ch) - 4) / 1.22f, 40f);
		Paint t = host.text;
		for (int i = 0; i < 9; i++) {
			int col = i % 3, row = i / 3;
			float cx = col * cw + cw / 2, cy = top + row * ch + ch / 2 - (labels ? 5 : 0);
			boolean s = i == sel;
			if (s) {
				host.drawHighlight(c, col * cw + 4, top + row * ch + 4, (col + 1) * cw - 4, top + (row + 1) * ch - 4);
			}
			Icons.draw(c, ICONS[i], cx, cy, s ? icon * 1.22f : icon, s);
			if (labels) {
				t.setTypeface(s ? RazrView.BOLD : RazrView.PLAIN);
				t.setTextSize(9.5f);
				t.setTextAlign(Paint.Align.CENTER);
				t.setColor(s ? 0xFFFFFFFF : host.theme.textDim);
				c.drawText(host.ellipsize(LABELS[i], cw - 6), cx, top + (row + 1) * ch - 8, t);
			}
		}
		// number hints in the corner of each cell, like the keypad layout
		t.setTextSize(8);
		t.setTypeface(RazrView.BOLD);
		t.setTextAlign(Paint.Align.LEFT);
		for (int i = 0; i < 9; i++) {
			int col = i % 3, row = i / 3;
			t.setColor(i == sel ? 0xCCFFFFFF : (host.theme.textDim & 0x00FFFFFF) | 0x80000000);
			c.drawText(String.valueOf(i + 1), col * cw + 8, top + row * ch + 14, t);
		}
	}

	@Override
	public boolean onKey(int key, char ch) {
		switch (key) {
			case K_UP: sel = (sel + 6) % 9; return true;
			case K_DOWN: sel = (sel + 3) % 9; return true;
			case K_LEFT: sel = (sel + 8) % 9; return true;
			case K_RIGHT: sel = (sel + 1) % 9; return true;
			case K_OK: open(sel); return true;
			case K_SOFT_L: host.home(); return true;
			case K_DIGIT:
				if (ch >= '1' && ch <= '9') {
					sel = ch - '1';
					open(sel);
					return true;
				}
				return false;
			case K_CALL:
				PhoneApps.openRecentCalls(host);
				return true;
		}
		return super.onKey(key, ch);
	}

	@Override
	public void onTap(float x, float y, float w, float top, float bottom) {
		int col = (int) Math.min(2, Math.max(0, x / (w / 3f)));
		int row = (int) Math.min(2, Math.max(0, (y - top) / ((bottom - top) / 3f)));
		int i = row * 3 + col;
		if (i == sel) open(i);
		else sel = i;
	}

	private void open(int i) {
		switch (i) {
			case 0: PhoneApps.openRecentCalls(host); break;
			case 1: Menus.web(host); break;
			case 2: host.push(Menus.javaGames(host)); break;
			case 3: PhoneApps.openMessages(host); break;
			case 4: PhoneApps.openPhonebook(host); break;
			case 5: host.push(Menus.settings(host)); break;
			case 6: host.push(Menus.multimedia(host)); break;
			case 7: host.push(Menus.tools(host)); break;
			case 8: host.push(Menus.allApps(host)); break;
		}
	}
}
