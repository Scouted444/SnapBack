package com.scouted444.snapback;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;

/** Typing digits on the idle screen shows them big, like the old phone did. */
public final class DialScreen extends Screen {
	private final StringBuilder number = new StringBuilder();

	public DialScreen(RazrView host, char first) {
		super(host);
		number.append(first);
	}

	@Override public boolean transparent() { return true; }

	@Override public String softLeft() { return "Store"; }

	@Override public String softCenter() { return "Call"; }

	@Override public String softRight() { return "Delete"; }

	@Override
	public void draw(Canvas c, float w, float top, float bottom) {
		Paint t = host.text;
		host.fill.setShader(null);
		host.fill.setColor(0xB0000000);
		c.drawRect(0, top, w, bottom, host.fill);

		String s = number.toString();
		float size = 34;
		t.setTypeface(RazrView.DIAL);
		t.setTextAlign(Paint.Align.RIGHT);
		t.setTextSize(size);
		while (size > 18 && t.measureText(s) > w - 20) {
			size -= 2;
			t.setTextSize(size);
		}
		// wrap long numbers onto several lines, right-aligned
		float y = top + (bottom - top) * 0.45f;
		t.setColor(0xFFFFFFFF);
		int perLine = Math.max(1, (int) ((w - 20) / t.measureText("0")));
		int lines = (s.length() + perLine - 1) / perLine;
		for (int i = 0; i < lines; i++) {
			int a = i * perLine, b = Math.min(s.length(), a + perLine);
			c.drawText(s.substring(a, b), w - 10, y + (i - lines + 1) * (size + 4), t);
		}
		t.setTextSize(11);
		t.setTextAlign(Paint.Align.CENTER);
		t.setColor(0xA0FFFFFF);
		c.drawText("Press SEND or OK to call", w / 2, bottom - 14, t);
	}

	@Override
	public boolean onKey(int key, char ch) {
		switch (key) {
			case K_DIGIT:
				if (number.length() < 40) number.append(ch);
				return true;
			case K_OK:
			case K_CALL:
				host.launch(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number.toString()))));
				host.home();
				return true;
			case K_SOFT_L: {
				Intent i = new Intent(Intent.ACTION_INSERT).setType("vnd.android.cursor.dir/contact");
				i.putExtra("phone", number.toString());
				host.launch(i);
				host.home();
				return true;
			}
			case K_SOFT_R:
			case K_DEL:
			case K_BACK:
				if (number.length() > 0) number.setLength(number.length() - 1);
				if (number.length() == 0) host.pop();
				return true;
		}
		return false;
	}
}
