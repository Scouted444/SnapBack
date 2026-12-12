package com.scouted444.snapback;

import android.Manifest;
import android.content.ContentUris;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.provider.CalendarContract;

import java.text.DateFormatSymbols;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Month view: D-pad moves the day, * and # change month, OK lists that day's events. */
public final class CalendarScreen extends Screen {
	private final Calendar sel = Calendar.getInstance();
	private final Set<Integer> eventDays = new HashSet<>();
	private int loadedMonth = -1;

	public CalendarScreen(RazrView host) { super(host); }

	public static void open(final RazrView host) {
		host.act.withPermissions(new String[]{Manifest.permission.READ_CALENDAR},
				() -> host.push(new CalendarScreen(host)));
	}

	@Override public String title() {
		return new DateFormatSymbols().getMonths()[sel.get(Calendar.MONTH)] + " " + sel.get(Calendar.YEAR);
	}

	@Override public String softLeft() { return "Today"; }

	@Override public String softCenter() { return "View"; }

	@Override public void onShow() { loadedMonth = -1; }

	private void loadMonth() {
		int key = sel.get(Calendar.YEAR) * 12 + sel.get(Calendar.MONTH);
		if (key == loadedMonth) return;
		loadedMonth = key;
		eventDays.clear();
		Calendar a = (Calendar) sel.clone();
		a.set(Calendar.DAY_OF_MONTH, 1);
		zero(a);
		Calendar b = (Calendar) a.clone();
		b.add(Calendar.MONTH, 1);
		for (long[] ev : instances(a.getTimeInMillis(), b.getTimeInMillis())) {
			Calendar d = Calendar.getInstance();
			d.setTimeInMillis(ev[0]);
			if (d.get(Calendar.MONTH) == sel.get(Calendar.MONTH)) eventDays.add(d.get(Calendar.DAY_OF_MONTH));
		}
	}

	private static void zero(Calendar c) {
		c.set(Calendar.HOUR_OF_DAY, 0);
		c.set(Calendar.MINUTE, 0);
		c.set(Calendar.SECOND, 0);
		c.set(Calendar.MILLISECOND, 0);
	}

	/** {begin, end} of each event instance in the range. */
	private List<long[]> instances(long from, long to) {
		List<long[]> out = new ArrayList<>();
		if (!host.act.hasPermission(Manifest.permission.READ_CALENDAR)) return out;
		Uri.Builder u = CalendarContract.Instances.CONTENT_URI.buildUpon();
		ContentUris.appendId(u, from);
		ContentUris.appendId(u, to);
		try (Cursor c = host.act.getContentResolver().query(u.build(),
				new String[]{CalendarContract.Instances.BEGIN, CalendarContract.Instances.END}, null, null, null)) {
			while (c != null && c.moveToNext()) out.add(new long[]{c.getLong(0), c.getLong(1)});
		} catch (Exception ignored) {
		}
		return out;
	}

	@Override
	public void draw(Canvas c, float w, float top, float bottom) {
		loadMonth();
		Paint t = host.text;
		Theme th = host.theme;
		String[] wd = new DateFormatSymbols().getShortWeekdays();
		int firstDow = Calendar.getInstance().getFirstDayOfWeek();
		float cw = w / 7f, head = 18;
		t.setTypeface(RazrView.BOLD);
		t.setTextSize(10.5f);
		t.setTextAlign(Paint.Align.CENTER);
		t.setColor(th.textDim);
		for (int i = 0; i < 7; i++) {
			int dow = (firstDow - 1 + i) % 7 + 1;
			String s = wd[dow];
			c.drawText(s.length() > 2 ? s.substring(0, 2) : s, i * cw + cw / 2, top + 13, t);
		}
		Calendar first = (Calendar) sel.clone();
		first.set(Calendar.DAY_OF_MONTH, 1);
		int offset = (first.get(Calendar.DAY_OF_WEEK) - firstDow + 7) % 7;
		int days = sel.getActualMaximum(Calendar.DAY_OF_MONTH);
		float ch = (bottom - top - head - 4) / 6f;
		Calendar today = Calendar.getInstance();
		boolean thisMonth = today.get(Calendar.YEAR) == sel.get(Calendar.YEAR)
				&& today.get(Calendar.MONTH) == sel.get(Calendar.MONTH);
		for (int d = 1; d <= days; d++) {
			int cell = offset + d - 1, col = cell % 7, row = cell / 7;
			float x = col * cw, y = top + head + row * ch;
			boolean s = d == sel.get(Calendar.DAY_OF_MONTH);
			if (s) host.drawHighlight(c, x + 2, y + 1, x + cw - 2, y + ch - 1);
			boolean isToday = thisMonth && d == today.get(Calendar.DAY_OF_MONTH);
			t.setTypeface(isToday || s ? RazrView.BOLD : RazrView.PLAIN);
			t.setTextSize(13);
			t.setColor(s ? 0xFFFFFFFF : isToday ? th.accent : th.text);
			c.drawText(String.valueOf(d), x + cw / 2, y + ch / 2 + 3, t);
			if (eventDays.contains(d)) {
				host.fill.setShader(null);
				host.fill.setColor(s ? 0xFFFFFFFF : th.accent);
				c.drawCircle(x + cw / 2, y + ch - 6, 2f, host.fill);
			}
		}
	}

	@Override
	public boolean onKey(int key, char ch) {
		switch (key) {
			case K_LEFT: sel.add(Calendar.DAY_OF_MONTH, -1); return true;
			case K_RIGHT: sel.add(Calendar.DAY_OF_MONTH, 1); return true;
			case K_UP: sel.add(Calendar.DAY_OF_MONTH, -7); return true;
			case K_DOWN: sel.add(Calendar.DAY_OF_MONTH, 7); return true;
			case K_SOFT_L: sel.setTimeInMillis(System.currentTimeMillis()); return true;
			case K_OK: host.push(dayScreen()); return true;
			case K_DIGIT:
				if (ch == '*') sel.add(Calendar.MONTH, -1);
				else if (ch == '#') sel.add(Calendar.MONTH, 1);
				return true;
		}
		return super.onKey(key, ch);
	}

	private ListScreen dayScreen() {
		final Calendar day = (Calendar) sel.clone();
		zero(day);
		final long from = day.getTimeInMillis();
		day.add(Calendar.DAY_OF_MONTH, 1);
		final long to = day.getTimeInMillis();
		String title = android.text.format.DateFormat.format("EEE, MMM d", from).toString();
		return new ListScreen(host, title, () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			if (host.act.hasPermission(Manifest.permission.READ_CALENDAR)) {
				Uri.Builder u = CalendarContract.Instances.CONTENT_URI.buildUpon();
				ContentUris.appendId(u, from);
				ContentUris.appendId(u, to);
				try (Cursor cur = host.act.getContentResolver().query(u.build(), new String[]{
						CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN,
						CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.EVENT_ID},
						null, null, CalendarContract.Instances.BEGIN + " ASC")) {
					while (cur != null && cur.moveToNext()) {
						final long id = cur.getLong(3);
						String name = cur.getString(0);
						String when = cur.getInt(2) == 1 ? "All day" : PhoneApps.when(host.act, cur.getLong(1));
						out.add(new ListScreen.Item(name == null || name.isEmpty() ? "(No title)" : name, Icons.CALENDAR,
								() -> Menus.launchAny(host, new Intent(Intent.ACTION_VIEW,
										ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)))).sub(when));
					}
				} catch (Exception ignored) {
				}
			}
			out.add(new ListScreen.Item("New event", Icons.PLUS, () -> {
				Intent i = new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI);
				i.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, from + 9 * 3600_000L);
				i.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, from + 10 * 3600_000L);
				Menus.launchAny(host, i);
			}));
			out.add(new ListScreen.Item("Open phone's Calendar app", Icons.APPS,
					() -> Menus.launchAny(host, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))));
			return out;
		});
	}
}
