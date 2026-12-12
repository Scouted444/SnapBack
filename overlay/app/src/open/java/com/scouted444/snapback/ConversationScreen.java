package com.scouted444.snapback;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import java.util.ArrayList;
import java.util.List;

/** A text conversation drawn as chat bubbles; Reply opens keypad typing. */
public final class ConversationScreen extends Screen {
	private final long threadId;
	private final String address, name;
	private List<PhoneApps.Msg> msgs = new ArrayList<>();
	private float scroll = -1;     // -1 = stick to the newest message
	private float contentH;
	private final RectF rf = new RectF();

	public ConversationScreen(RazrView host, long threadId, String address, String name) {
		super(host);
		this.threadId = threadId;
		this.address = address;
		this.name = name;
		onShow();
	}

	@Override public void onShow() {
		msgs = PhoneApps.thread(host.act, threadId);
		scroll = -1;
	}

	@Override public void onTick() { onShow(); }

	@Override public String title() { return name; }

	@Override public String softLeft() { return "Call"; }

	@Override public String softCenter() { return "Reply"; }

	@Override
	public void draw(Canvas c, float w, float top, float bottom) {
		Paint t = host.text;
		Theme th = host.theme;
		float pad = 6, maxW = w * 0.72f, lineH = 15;
		t.setTypeface(RazrView.PLAIN);
		t.setTextSize(12.5f);
		// measure everything first so we can scroll from the bottom
		List<List<String>> wrapped = new ArrayList<>();
		float total = pad;
		for (PhoneApps.Msg m : msgs) {
			List<String> lines = wrap(m.body, maxW - 14);
			wrapped.add(lines);
			total += lines.size() * lineH + 10 + 14 + pad;
		}
		contentH = total;
		float viewH = bottom - top;
		float maxScroll = Math.max(0, contentH - viewH);
		if (scroll < 0 || scroll > maxScroll) scroll = maxScroll;

		float y = top + pad - scroll;
		for (int i = 0; i < msgs.size(); i++) {
			PhoneApps.Msg m = msgs.get(i);
			List<String> lines = wrapped.get(i);
			float bw = 0;
			t.setTextSize(12.5f);
			for (String ln : lines) bw = Math.max(bw, t.measureText(ln));
			bw += 14;
			float bh = lines.size() * lineH + 10;
			float x0 = m.mine ? w - pad - bw : pad;
			if (y + bh + 14 >= top && y <= bottom) {
				rf.set(x0, y, x0 + bw, y + bh);
				host.fill.setShader(null);
				host.fill.setColor(m.mine ? th.accent : (th.light ? 0xFFFFFFFF : 0x38FFFFFF));
				c.drawRoundRect(rf, 7, 7, host.fill);
				t.setColor(m.mine ? 0xFFFFFFFF : (th.light ? 0xFF101418 : th.text));
				t.setTextAlign(Paint.Align.LEFT);
				float ly = y + 5 + 11.5f;
				for (String ln : lines) {
					c.drawText(ln, x0 + 7, ly, t);
					ly += lineH;
				}
				t.setTextSize(9.5f);
				t.setColor(th.textDim);
				t.setTextAlign(m.mine ? Paint.Align.RIGHT : Paint.Align.LEFT);
				c.drawText(PhoneApps.when(host.act, m.date), m.mine ? w - pad : pad, y + bh + 11, t);
			}
			y += bh + 14 + pad;
		}
		if (msgs.isEmpty()) {
			t.setTextSize(13);
			t.setTextAlign(Paint.Align.CENTER);
			t.setColor(th.textDim);
			c.drawText("No messages", w / 2, (top + bottom) / 2, t);
		}
	}

	private List<String> wrap(String s, float maxW) {
		Paint t = host.text;
		List<String> out = new ArrayList<>();
		for (String para : s.split("\n", -1)) {
			String rest = para;
			if (rest.isEmpty()) {
				out.add("");
				continue;
			}
			while (!rest.isEmpty()) {
				int n = rest.length();
				while (n > 1 && t.measureText(rest, 0, n) > maxW) n--;
				if (n < rest.length()) {
					int sp = rest.lastIndexOf(' ', n);
					if (sp > 0) n = sp + 1;
				}
				out.add(rest.substring(0, n).trim());
				rest = rest.substring(n);
			}
		}
		return out;
	}

	@Override
	public boolean onKey(int key, char ch) {
		switch (key) {
			case K_UP:
				scroll = Math.max(0, (scroll < 0 ? contentH : scroll) - 40);
				return true;
			case K_DOWN:
				scroll = scroll < 0 ? -1 : scroll + 40;
				return true;
			case K_OK:
				PhoneApps.compose(host, address, name);
				return true;
			case K_SOFT_L:
			case K_CALL:
				PhoneApps.call(host, address);
				return true;
		}
		return super.onKey(key, ch);
	}

	@Override
	public void onDrag(float dy) {
		scroll = Math.max(0, (scroll < 0 ? contentH : scroll) - dy);
	}
}
