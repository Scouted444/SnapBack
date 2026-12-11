package com.scouted444.snapback;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import java.util.ArrayList;
import java.util.List;

/** A scrolling, keypad-driven list (apps, games, settings, sub-menus). */
public class ListScreen extends Screen {

	public interface ValueSource { String get(); }

	public static final class Item {
		public String label;
		public String sub;          // optional second line
		public ValueSource value;   // optional right-aligned value
		public int iconKind = -1;
		public Bitmap bitmap;
		public Runnable action;
		public Runnable options;    // left soft key "Options"

		public Item(String label, int iconKind, Runnable action) {
			this.label = label;
			this.iconKind = iconKind;
			this.action = action;
		}

		public Item sub(String s) { this.sub = s; return this; }

		public Item value(ValueSource v) { this.value = v; return this; }

		public Item bitmap(Bitmap b) { this.bitmap = b; return this; }

		public Item options(Runnable r) { this.options = r; return this; }
	}

	public interface Loader { List<Item> load(); }

	private final String title;
	protected List<Item> items = new ArrayList<>();
	private final Loader loader;
	protected int sel;
	private float scroll;
	private String empty = "Empty";
	private boolean t9Jump;
	private final RectF rf = new RectF();

	public ListScreen(RazrView host, String title, Loader loader) {
		super(host);
		this.title = title;
		this.loader = loader;
		reload();
	}

	public ListScreen emptyText(String s) { empty = s; return this; }

	/** Number keys jump to labels starting with that key's letters (2=ABC ...). */
	public ListScreen t9() { t9Jump = true; return this; }

	public void reload() {
		Item keep = sel < items.size() ? items.get(sel) : null;
		String keepLabel = keep == null ? null : keep.label;
		items = loader.load();
		if (keepLabel != null) {
			for (int i = 0; i < items.size(); i++) {
				if (keepLabel.equals(items.get(i).label)) { sel = i; break; }
			}
		}
		if (sel >= items.size()) sel = Math.max(0, items.size() - 1);
	}

	@Override public void onShow() { reload(); }

	@Override public String title() { return title; }

	@Override public String softLeft() {
		Item it = current();
		return it != null && it.options != null ? "Options" : "";
	}

	@Override public String softCenter() { return current() != null ? "Select" : ""; }

	protected Item current() { return sel >= 0 && sel < items.size() ? items.get(sel) : null; }

	private float rowH(Item it) { return it.sub != null ? 34f : 26f; }

	@Override
	public void draw(Canvas c, float w, float top, float bottom) {
		Paint t = host.text;
		Theme th = host.theme;
		if (items.isEmpty()) {
			t.setTypeface(RazrView.PLAIN);
			t.setTextSize(13);
			t.setTextAlign(Paint.Align.CENTER);
			t.setColor(th.textDim);
			c.drawText(empty, w / 2, (top + bottom) / 2, t);
			return;
		}
		// keep selection visible
		float selTop = 0;
		for (int i = 0; i < sel; i++) selTop += rowH(items.get(i));
		float selH = rowH(items.get(sel));
		float viewH = bottom - top - 4;
		if (selTop - scroll < 0) scroll = selTop;
		if (selTop + selH - scroll > viewH) scroll = selTop + selH - viewH;
		if (scroll < 0) scroll = 0;

		float y = top + 2 - scroll;
		float total = 0;
		for (int i = 0; i < items.size(); i++) {
			Item it = items.get(i);
			float h = rowH(it);
			total += h;
			if (y + h >= top && y <= bottom) drawRow(c, it, i == sel, y, h, w);
			y += h;
		}
		// scroll bar
		if (total > viewH) {
			float barH = Math.max(14, viewH * viewH / total);
			float barY = top + 2 + (viewH - barH) * (scroll / (total - viewH));
			host.fill.setColor((th.text & 0x00FFFFFF) | 0x30000000);
			rf.set(w - 4, top + 2, w - 1.5f, bottom - 2);
			c.drawRoundRect(rf, 1.5f, 1.5f, host.fill);
			host.fill.setColor(th.accent);
			rf.set(w - 4, barY, w - 1.5f, barY + barH);
			c.drawRoundRect(rf, 1.5f, 1.5f, host.fill);
		}
	}

	private void drawRow(Canvas c, Item it, boolean s, float y, float h, float w) {
		Paint t = host.text;
		Theme th = host.theme;
		float right = w - 7;
		if (s) host.drawHighlight(c, 3, y + 1, right, y + h - 1);
		float x = 8;
		float icon = it.sub != null ? 24 : 18;
		float cy = y + h / 2;
		if (it.bitmap != null) {
			rf.set(x, cy - icon / 2, x + icon, cy + icon / 2);
			c.drawBitmap(it.bitmap, null, rf, null);
			x += icon + 7;
		} else if (it.iconKind >= 0) {
			Icons.draw(c, it.iconKind, x + icon / 2, cy, icon, false);
			x += icon + 7;
		}
		int fg = s ? 0xFFFFFFFF : th.text;
		int dim = s ? 0xD0FFFFFF : th.textDim;
		float valW = 0;
		if (it.value != null) {
			String v = it.value.get();
			t.setTypeface(RazrView.PLAIN);
			t.setTextSize(11.5f);
			t.setTextAlign(Paint.Align.RIGHT);
			t.setColor(dim);
			v = host.ellipsize(v, 90);
			valW = t.measureText(v) + 8;
			c.drawText(v, right - 6, cy + 4, t);
		}
		t.setTextAlign(Paint.Align.LEFT);
		t.setTypeface(s ? RazrView.BOLD : RazrView.PLAIN);
		t.setTextSize(13);
		t.setColor(fg);
		float maxW = right - 6 - x - valW;
		if (it.sub != null) {
			c.drawText(host.ellipsize(it.label, maxW), x, y + 15, t);
			t.setTypeface(RazrView.PLAIN);
			t.setTextSize(10.5f);
			t.setColor(dim);
			c.drawText(host.ellipsize(it.sub, maxW), x, y + 28, t);
		} else {
			c.drawText(host.ellipsize(it.label, maxW), x, cy + 4.5f, t);
		}
	}

	@Override
	public boolean onKey(int key, char ch) {
		int n = items.size();
		switch (key) {
			case K_UP:
				if (n > 0) sel = (sel + n - 1) % n;
				return true;
			case K_DOWN:
				if (n > 0) sel = (sel + 1) % n;
				return true;
			case K_LEFT:
				if (n > 0) sel = Math.max(0, sel - pageSize());
				return true;
			case K_RIGHT:
				if (n > 0) sel = Math.min(n - 1, sel + pageSize());
				return true;
			case K_OK: {
				Item it = current();
				if (it != null && it.action != null) it.action.run();
				return true;
			}
			case K_SOFT_L: {
				Item it = current();
				if (it != null && it.options != null) it.options.run();
				return true;
			}
			case K_DIGIT:
				return digit(ch);
		}
		return super.onKey(key, ch);
	}

	private int pageSize() {
		return Math.max(1, (int) ((host.logicalHeight() - 90) / 26f) - 1);
	}

	private static final String[] T9 = {" ", "", "abc", "def", "ghi", "jkl", "mno", "pqrs", "tuv", "wxyz"};

	private boolean digit(char ch) {
		if (ch < '0' || ch > '9' || items.isEmpty()) return false;
		if (!t9Jump) {
			int i = ch == '0' ? 9 : ch - '1';
			if (i < items.size()) {
				sel = i;
				Item it = current();
				if (it != null && it.action != null) it.action.run();
			}
			return true;
		}
		String letters = T9[ch - '0'];
		if (ch == '1') letters = "0123456789";
		if (letters.isEmpty()) return true;
		int n = items.size();
		for (int k = 1; k <= n; k++) {
			int i = (sel + k) % n;
			String l = items.get(i).label;
			if (!l.isEmpty() && letters.indexOf(Character.toLowerCase(l.charAt(0))) >= 0) {
				sel = i;
				return true;
			}
		}
		return true;
	}

	@Override
	public void onTap(float x, float y, float w, float top, float bottom) {
		float yy = top + 2 - scroll;
		for (int i = 0; i < items.size(); i++) {
			float h = rowH(items.get(i));
			if (y >= yy && y < yy + h) {
				if (i == sel) {
					Item it = current();
					if (it != null && it.action != null) it.action.run();
				} else {
					sel = i;
				}
				return;
			}
			yy += h;
		}
	}

	private float dragAcc;

	@Override
	public void onDrag(float dy) {
		dragAcc += dy;
		while (dragAcc > 22 && sel > 0) { sel--; dragAcc -= 22; }
		while (dragAcc < -22 && sel < items.size() - 1) { sel++; dragAcc += 22; }
		if (Math.abs(dragAcc) > 22) dragAcc = 0;
	}
}
