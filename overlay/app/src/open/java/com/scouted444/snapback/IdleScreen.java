package com.scouted444.snapback;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** The idle ("home") screen: carrier, big clock, date, and soft keys. */
public final class IdleScreen extends Screen {

	public IdleScreen(RazrView host) { super(host); }

	@Override public boolean transparent() { return true; }

	@Override public String softLeft() { return "Favorites"; }

	@Override public String softCenter() { return "MENU"; }

	@Override public String softRight() { return "Java"; }

	public static String timeString(boolean h24, boolean withAmPm) {
		Calendar cal = Calendar.getInstance();
		if (h24) return String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE));
		int h = cal.get(Calendar.HOUR);
		if (h == 0) h = 12;
		String t = String.format(Locale.US, "%d:%02d", h, cal.get(Calendar.MINUTE));
		return withAmPm ? t : t + (cal.get(Calendar.AM_PM) == Calendar.AM ? "am" : "pm");
	}

	@Override
	public void draw(Canvas c, float w, float top, float bottom) {
		Paint t = host.text;
		Theme th = host.theme;
		int shadow = th.light ? 0x60FFFFFF : 0xA0000000;
		int fg = th.light ? 0xFF101418 : 0xFFFFFFFF;

		// carrier name
		t.setTypeface(RazrView.BOLD);
		t.setTextAlign(Paint.Align.CENTER);
		t.setTextSize(14);
		String carrier = host.carrier == null || host.carrier.isEmpty() ? "No Service" : host.carrier;
		shadowText(c, host.ellipsize(carrier, w - 20), w / 2, top + 22, fg, shadow);

		// clock
		boolean h24 = host.prefs.clock24();
		String time = timeString(h24, true);
		float cy = top + (bottom - top) * 0.46f;
		t.setTypeface(RazrView.DIAL);
		t.setTextSize(52);
		t.setLetterSpacing(-0.02f);
		shadowText(c, time, w / 2, cy, fg, shadow);
		t.setLetterSpacing(0f);
		if (!h24) {
			String ampm = Calendar.getInstance().get(Calendar.AM_PM) == Calendar.AM ? "AM" : "PM";
			t.setTypeface(RazrView.DIAL);
			t.setTextSize(52);
			float tw = t.measureText(time);
			t.setTypeface(RazrView.BOLD);
			t.setTextSize(12);
			t.setTextAlign(Paint.Align.LEFT);
			shadowText(c, ampm, w / 2 + tw / 2 + 3, cy - 30, fg, shadow);
			t.setTextAlign(Paint.Align.CENTER);
		}

		// date
		t.setTypeface(RazrView.BOLD);
		t.setTextSize(13);
		String date = new SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(new Date());
		shadowText(c, date, w / 2, cy + 24, fg, shadow);

		// battery percentage, small
		if (host.battery >= 0) {
			t.setTypeface(RazrView.PLAIN);
			t.setTextSize(11);
			shadowText(c, host.battery + "%" + (host.charging ? "  charging" : ""), w / 2, bottom - 10,
					(fg & 0x00FFFFFF) | 0xC0000000, shadow);
		}
	}

	private void shadowText(Canvas c, String s, float x, float y, int fg, int shadow) {
		Paint t = host.text;
		t.setColor(shadow);
		c.drawText(s, x + 1, y + 1, t);
		t.setColor(fg);
		c.drawText(s, x, y, t);
	}

	@Override
	public boolean onKey(int key, char ch) {
		switch (key) {
			case K_OK:
				host.push(new MainMenuScreen(host));
				return true;
			case K_SOFT_L:
				host.push(Menus.favorites(host));
				return true;
			case K_SOFT_R:
			case K_BACK:
				host.push(Menus.javaGames(host));
				return true;
			case K_DIGIT:
				host.push(new DialScreen(host, ch));
				return true;
			case K_CALL:
				PhoneApps.openRecentCalls(host);
				return true;
			case K_UP:
				host.push(Menus.allApps(host));
				return true;
			case K_DOWN:
				PhoneApps.openPhonebook(host);
				return true;
			case K_LEFT:
				PhoneApps.openMessages(host);
				return true;
			case K_RIGHT:
				Menus.web(host);
				return true;
		}
		return false;
	}

	@Override
	public void onTap(float x, float y, float w, float top, float bottom) {
		host.push(new MainMenuScreen(host));
	}
}
