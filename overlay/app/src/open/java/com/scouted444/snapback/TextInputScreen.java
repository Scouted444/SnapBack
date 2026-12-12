package com.scouted444.snapback;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.List;

/**
 * Classic keypad typing: press 2 once for "a", twice for "b"... Pause (or press a
 * different key) to move on. # cycles Abc / abc / ABC / 123, * cycles symbols,
 * 0 is space, 1 is punctuation. Right soft key deletes; Left soft key or OK finishes.
 */
public final class TextInputScreen extends Screen {
	public interface Done { void onDone(String text); }

	public static final int MODE_SENTENCE = 0, MODE_LOWER = 1, MODE_UPPER = 2, MODE_NUMBER = 3;
	private static final String[] MODE_NAMES = {"Abc", "abc", "ABC", "123"};
	private static final String[] KEYS = {
			" 0", ".,?!'1-@:", "abc2", "def3", "ghi4", "jkl5", "mno6", "pqrs7", "tuv8", "wxyz9"};
	private static final String STAR = "*+-=/()&%#;\"$";
	private static final long CYCLE_MS = 1000;

	private final String title, doneLabel;
	private final StringBuilder text = new StringBuilder();
	private final int maxLen;
	private final Done done;
	private int mode;
	private char lastKey;
	private long lastTime;
	private int cycle;
	private boolean pending;   // last char can still change with the same key
	private final RectF rf = new RectF();
	private final Runnable tick = () -> host.invalidate();

	public TextInputScreen(RazrView host, String title, String initial, int startMode, int maxLen,
						   String doneLabel, Done done) {
		super(host);
		this.title = title;
		this.doneLabel = doneLabel;
		this.maxLen = maxLen;
		this.done = done;
		this.mode = startMode;
		if (initial != null) text.append(initial);
	}

	@Override public String title() { return title; }

	@Override public String softLeft() { return text.length() > 0 ? doneLabel : ""; }

	@Override public String softCenter() { return MODE_NAMES[mode]; }

	@Override public String softRight() { return text.length() > 0 ? "Delete" : "Back"; }

	private boolean pendingLive() {
		return pending && SystemClock.uptimeMillis() - lastTime < CYCLE_MS;
	}

	@Override
	public void draw(Canvas c, float w, float top, float bottom) {
		Paint t = host.text;
		Theme th = host.theme;
		float pad = 8;
		// text box
		rf.set(pad, top + pad, w - pad, bottom - 22);
		host.fill.setShader(null);
		host.fill.setColor(th.light ? 0xFFFFFFFF : 0x30FFFFFF);
		c.drawRoundRect(rf, 4, 4, host.fill);
		host.fill.setStyle(Paint.Style.STROKE);
		host.fill.setStrokeWidth(1);
		host.fill.setColor(th.accent);
		c.drawRoundRect(rf, 4, 4, host.fill);
		host.fill.setStyle(Paint.Style.FILL);

		t.setTypeface(RazrView.PLAIN);
		t.setTextSize(14);
		t.setTextAlign(Paint.Align.LEFT);
		t.setColor(th.light ? 0xFF101418 : th.text);
		float lineH = 18, x0 = rf.left + 6, maxW = rf.width() - 12;
		List<int[]> lines = wrap(text.toString(), maxW);
		int visible = Math.max(1, (int) ((rf.height() - 8) / lineH));
		int first = Math.max(0, lines.size() - visible);
		float y = rf.top + 16;
		float cursorX = x0, cursorY = y;
		for (int i = first; i < lines.size(); i++) {
			int[] ln = lines.get(i);
			String s = text.substring(ln[0], ln[1]);
			c.drawText(s, x0, y, t);
			if (i == lines.size() - 1) {
				cursorX = x0 + t.measureText(s);
				cursorY = y;
			}
			y += lineH;
		}
		// the character still being cycled is underlined; otherwise a blinking bar
		if (pendingLive() && text.length() > 0) {
			float cw = t.measureText(text.substring(text.length() - 1));
			host.fill.setColor(th.accent);
			c.drawRect(cursorX - cw, cursorY + 3, cursorX, cursorY + 5, host.fill);
		} else if ((SystemClock.uptimeMillis() / 500) % 2 == 0) {
			host.fill.setColor(th.light ? 0xFF101418 : th.text);
			c.drawRect(cursorX + 1, cursorY - 13, cursorX + 2.5f, cursorY + 3, host.fill);
		}
		// one timer drives the blink and ends the letter cycle; never stacks up
		host.removeCallbacks(tick);
		host.postDelayed(tick, pendingLive() ? Math.max(30, CYCLE_MS - (SystemClock.uptimeMillis() - lastTime)) : 500);

		// footer: characters used
		t.setTextSize(10.5f);
		t.setColor(th.textDim);
		t.setTextAlign(Paint.Align.RIGHT);
		c.drawText(text.length() + "/" + maxLen, w - pad, bottom - 7, t);
		t.setTextAlign(Paint.Align.LEFT);
		c.drawText("# mode   * symbols   0 space", pad, bottom - 7, t);
	}

	/** Word-wraps the text into [start, end) ranges that fit maxW. */
	private List<int[]> wrap(String s, float maxW) {
		Paint t = host.text;
		List<int[]> out = new ArrayList<>();
		int start = 0;
		while (start < s.length()) {
			int nl = s.indexOf('\n', start);
			int limit = nl < 0 ? s.length() : nl;
			int end = start;
			int lastSpace = -1;
			while (end < limit && t.measureText(s, start, end + 1) <= maxW) {
				if (s.charAt(end) == ' ') lastSpace = end;
				end++;
			}
			if (end < limit && lastSpace > start) end = lastSpace + 1;
			if (end == start) end = Math.min(limit, start + 1);
			out.add(new int[]{start, end});
			start = (end == limit && nl >= 0) ? end + 1 : end;
		}
		if (out.isEmpty() || s.endsWith("\n")) out.add(new int[]{s.length(), s.length()});
		return out;
	}

	@Override
	public boolean onKey(int key, char ch) {
		switch (key) {
			case K_DIGIT:
				type(ch);
				return true;
			case K_OK:
			case K_SOFT_L:
				if (text.length() > 0) {
					pending = false;
					host.pop();
					done.onDone(text.toString());
				}
				return true;
			case K_SOFT_R:
			case K_DEL:
			case K_BACK:
				if (text.length() > 0) {
					text.setLength(text.length() - 1);
					pending = false;
				} else {
					host.pop();
				}
				return true;
			case K_RIGHT:
				pending = false;   // confirm the current letter right away
				return true;
			case K_DOWN:
				if (text.length() < maxLen) text.append('\n');
				pending = false;
				return true;
		}
		return true;
	}

	private void type(char key) {
		long now = SystemClock.uptimeMillis();
		if (key == '#') {
			mode = (mode + 1) % MODE_NAMES.length;
			pending = false;
			return;
		}
		String set;
		if (key == '*') set = STAR;
		else if (mode == MODE_NUMBER) set = String.valueOf(key);
		else set = KEYS[key - '0'];

		boolean sameKey = pendingLive() && key == lastKey && set.length() > 1;
		if (sameKey) {
			cycle = (cycle + 1) % set.length();
			text.setCharAt(text.length() - 1, applyCase(set.charAt(cycle), text.length() - 1));
		} else {
			if (text.length() >= maxLen) return;
			// a finished capital in sentence mode drops back to lower case
			cycle = 0;
			text.append(applyCase(set.charAt(0), text.length()));
		}
		lastKey = key;
		lastTime = now;
		pending = set.length() > 1;
	}

	private char applyCase(char c, int index) {
		if (!Character.isLetter(c)) return c;
		switch (mode) {
			case MODE_UPPER:
				return Character.toUpperCase(c);
			case MODE_SENTENCE:
				return sentenceStart(index) ? Character.toUpperCase(c) : c;
			default:
				return c;
		}
	}

	/** True at the start of the text or after ". ", "! ", "? " or a new line. */
	private boolean sentenceStart(int index) {
		int i = index - 1;
		while (i >= 0 && text.charAt(i) == ' ') i--;
		if (i < 0) return true;
		char p = text.charAt(i);
		return p == '.' || p == '!' || p == '?' || p == '\n';
	}
}
