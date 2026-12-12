package com.scouted444.snapback;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Keypad calculator: digits type numbers, the D-pad is + − × ÷ (up, down, left,
 * right), OK is =, * is the decimal point and # flips the sign.
 */
public final class CalculatorScreen extends Screen {
	private String entry = "0";
	private double acc;
	private char op;            // pending operator, 0 = none
	private boolean fresh = true;
	private String history = "";
	private final RectF rf = new RectF();

	public CalculatorScreen(RazrView host) { super(host); }

	@Override public String title() { return "Calculator"; }

	@Override public String softLeft() { return "Clear"; }

	@Override public String softCenter() { return "="; }

	@Override public String softRight() { return "0".equals(entry) && op == 0 ? "Back" : "Delete"; }

	@Override
	public void draw(Canvas c, float w, float top, float bottom) {
		Paint t = host.text;
		Theme th = host.theme;
		float pad = 8, dispH = 64;
		rf.set(pad, top + pad, w - pad, top + pad + dispH);
		host.fill.setShader(null);
		host.fill.setColor(th.light ? 0xFFFFFFFF : 0x30FFFFFF);
		c.drawRoundRect(rf, 5, 5, host.fill);
		t.setTextAlign(Paint.Align.RIGHT);
		t.setTypeface(RazrView.PLAIN);
		t.setTextSize(11.5f);
		t.setColor(th.textDim);
		c.drawText(host.ellipsize(history, w - 30), w - pad - 8, top + pad + 17, t);
		t.setTypeface(RazrView.DIAL);
		float size = 30;
		t.setTextSize(size);
		while (size > 14 && t.measureText(entry) > w - 34) {
			size -= 2;
			t.setTextSize(size);
		}
		t.setColor(th.light ? 0xFF101418 : th.text);
		c.drawText(entry, w - pad - 8, top + pad + dispH - 12, t);

		// D-pad legend
		float cy = top + pad + dispH + (bottom - top - pad - dispH) / 2f - 6, cx = w / 2, r = 22, gap = 44;
		drawKey(c, cx, cy, r, "=", true);
		drawKey(c, cx, cy - gap, r, "+", op == '+');
		drawKey(c, cx, cy + gap, r, "−", op == '-');
		drawKey(c, cx - gap * 1.2f, cy, r, "×", op == '*');
		drawKey(c, cx + gap * 1.2f, cy, r, "÷", op == '/');
		t.setTypeface(RazrView.PLAIN);
		t.setTextSize(10.5f);
		t.setTextAlign(Paint.Align.CENTER);
		t.setColor(th.textDim);
		c.drawText("* decimal point     # plus / minus", w / 2, bottom - 6, t);
	}

	private void drawKey(Canvas c, float x, float y, float r, String label, boolean lit) {
		Theme th = host.theme;
		if (lit) {
			host.drawHighlight(c, x - r, y - r * 0.75f, x + r, y + r * 0.75f);
		} else {
			host.fill.setShader(null);
			host.fill.setColor(th.light ? 0x22000000 : 0x26FFFFFF);
			rf.set(x - r, y - r * 0.75f, x + r, y + r * 0.75f);
			c.drawRoundRect(rf, 6, 6, host.fill);
		}
		Paint t = host.text;
		t.setTypeface(RazrView.BOLD);
		t.setTextSize(17);
		t.setTextAlign(Paint.Align.CENTER);
		t.setColor(lit ? 0xFFFFFFFF : (th.light ? 0xFF101418 : th.text));
		c.drawText(label, x, y + 6, t);
	}

	@Override
	public boolean onKey(int key, char ch) {
		switch (key) {
			case K_DIGIT:
				if (ch >= '0' && ch <= '9') digit(ch);
				else if (ch == '*') digit('.');
				else if (ch == '#') negate();
				return true;
			case K_UP: operator('+'); return true;
			case K_DOWN: operator('-'); return true;
			case K_LEFT: operator('*'); return true;
			case K_RIGHT: operator('/'); return true;
			case K_OK: equals(); return true;
			case K_SOFT_L:
				entry = "0";
				acc = 0;
				op = 0;
				fresh = true;
				history = "";
				return true;
			case K_SOFT_R:
			case K_DEL:
			case K_BACK:
				if ("0".equals(entry) && op == 0) {
					host.pop();
				} else if (fresh || "Error".equals(entry)) {
					entry = "0";
				} else {
					entry = entry.length() > 1 ? entry.substring(0, entry.length() - 1) : "0";
					if (entry.equals("-")) entry = "0";
				}
				return true;
		}
		return super.onKey(key, ch);
	}

	private void digit(char d) {
		if (fresh || "Error".equals(entry)) {
			entry = d == '.' ? "0." : String.valueOf(d);
			fresh = false;
			return;
		}
		if (d == '.' && entry.contains(".")) return;
		if (entry.replace("-", "").replace(".", "").length() >= 12) return;
		entry = "0".equals(entry) && d != '.' ? String.valueOf(d) : entry + d;
	}

	private void negate() {
		if ("0".equals(entry) || "Error".equals(entry)) return;
		entry = entry.startsWith("-") ? entry.substring(1) : "-" + entry;
	}

	private void operator(char o) {
		if (!fresh || op == 0) compute();
		op = o;
		fresh = true;
		history = format(acc) + " " + symbol(o);
	}

	private void equals() {
		if (op == 0) return;
		String lhs = format(acc) + " " + symbol(op) + " " + entry + " =";
		compute();
		history = lhs;
		op = 0;
		fresh = true;
	}

	private void compute() {
		double v;
		try {
			v = Double.parseDouble(entry);
		} catch (NumberFormatException e) {
			return;
		}
		switch (op) {
			case '+': acc += v; break;
			case '-': acc -= v; break;
			case '*': acc *= v; break;
			case '/':
				if (v == 0) {
					entry = "Error";
					acc = 0;
					op = 0;
					return;
				}
				acc /= v;
				break;
			default: acc = v;
		}
		entry = format(acc);
	}

	private static String symbol(char o) {
		return o == '+' ? "+" : o == '-' ? "−" : o == '*' ? "×" : "÷";
	}

	static String format(double v) {
		if (Double.isNaN(v) || Double.isInfinite(v)) return "Error";
		if (Math.abs(v) >= 1e12 || (v != 0 && Math.abs(v) < 1e-6)) return String.format(Locale.US, "%.6g", v);
		String s = new BigDecimal(v).round(new java.math.MathContext(12)).stripTrailingZeros().toPlainString();
		return s.equals("-0") ? "0" : s;
	}
}
