package com.scouted444.snapback;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the whole launcher on one canvas, scaled from a 240-pixel-wide logical
 * screen (the Vortex V3's 2.4" QVGA panel maps 1:1).
 */
public final class RazrView extends View {
	/** Logical screen width; smaller = everything drawn bigger (Display size setting). */
	public float LW = 240f;
	public static final float STATUS_H = 18f, TITLE_H = 22f, SOFT_H = 24f;

	public final RazrActivity act;
	public final Prefs prefs;
	public final Apps apps;
	public Theme theme;

	// status info, updated by the activity
	public int battery = -1;
	public boolean charging;
	public int signal = -1;       // 0..4, -1 unknown
	public String carrier = "";

	private final List<Screen> stack = new ArrayList<>();
	private float scale = 1f, lh = 320f;
	private Bitmap wallpaper;
	private Bitmap wallCache;
	private int wallCacheKey;

	private String notice;
	private long noticeUntil;

	private ToneGenerator tone;

	public final ScaledPaint text = new ScaledPaint(Paint.ANTI_ALIAS_FLAG);
	public final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Rect tmpR = new Rect();
	private final RectF tmpRF = new RectF();
	private final Path tmpPath = new Path();

	public static Typeface BOLD = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
	public static Typeface PLAIN = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL);
	public static Typeface DIAL = PLAIN;

	/** Picks up fonts from the skin folder (or goes back to the built-in ones). */
	public void applySkin() {
		Typeface base = Skin.font != null ? Skin.font : Typeface.SANS_SERIF;
		PLAIN = Typeface.create(base, Typeface.NORMAL);
		BOLD = Typeface.create(base, Typeface.BOLD);
		DIAL = Skin.fontDial != null ? Skin.fontDial : PLAIN;
		text.scale = prefs.textScale();
		theme = Skin.themed(Theme.get(prefs.themeIndex()));
		Icons.setPixelated(Skin.pixelated);
		relayout();
		wallCache = null;
		invalidate();
	}

	/** Paint whose text sizes follow the "Text size" setting. */
	public static final class ScaledPaint extends Paint {
		public float scale = 1f;

		public ScaledPaint(int flags) { super(flags); }

		@Override
		public void setTextSize(float size) { super.setTextSize(size * scale); }
	}

	public RazrView(RazrActivity act) {
		super(act);
		this.act = act;
		this.prefs = new Prefs(act);
		this.theme = Skin.themed(Theme.get(prefs.themeIndex()));
		float density = act.getResources().getDisplayMetrics().widthPixels / LW;
		this.apps = new Apps(act, Math.round(24 * Math.max(1f, density)));
		setFocusable(true);
		setFocusableInTouchMode(true);
		setKeepScreenOn(false);
		text.scale = prefs.textScale();
		stack.add(new IdleScreen(this));
	}

	// ------------------------------------------------------------------ navigation

	public Screen top() { return stack.get(stack.size() - 1); }

	public void push(Screen s) {
		stack.add(s);
		s.onShow();
		stackChanged();
	}

	private void stackChanged() {
		act.onStackChanged();
		invalidate();
	}

	/** Device pixels per logical pixel. */
	public float scale() { return scale; }

	/** Top of the content area (under the title bar) in device pixels, for the current screen. */
	public int contentTopPx() { return Math.round(contentTop(top()) * scale); }

	public int contentBottomInsetPx() { return Math.round(SOFT_H * scale); }

	public void replaceTop(Screen s) {
		if (stack.size() > 1) stack.remove(stack.size() - 1);
		push(s);
	}

	public void pop() {
		if (stack.size() > 1) {
			stack.remove(stack.size() - 1);
			top().onShow();
		}
		stackChanged();
	}

	public void home() {
		while (stack.size() > 1) stack.remove(stack.size() - 1);
		top().onShow();
		stackChanged();
	}

	public void refreshAll() {
		for (Screen s : stack) s.onTick();
		top().onShow();
		invalidate();
	}

	public void setTheme(int index) {
		prefs.setThemeIndex(index);
		theme = Skin.themed(Theme.get(index));
		wallCache = null;
		invalidate();
	}

	public void setWallpaper(Bitmap b) {
		wallpaper = b;
		wallCache = null;
		invalidate();
	}

	public boolean hasPhotoWallpaper() { return wallpaper != null; }

	/** Starts an activity; shows a notice instead of crashing if nothing handles it. */
	public boolean launch(Intent i) {
		try {
			i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
			act.startActivity(i);
			return true;
		} catch (ActivityNotFoundException | SecurityException e) {
			notice("Not available");
			return false;
		}
	}

	public void notice(String msg) {
		notice = msg;
		noticeUntil = SystemClock.uptimeMillis() + 1800;
		invalidate();
		postDelayed(this::invalidate, 1900);
	}

	// ------------------------------------------------------------------ sound

	public void beep(int key, char ch) {
		if (!prefs.keyBeep()) return;
		if (Skin.playKey()) return;
		try {
			if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_SYSTEM, 35);
			int t = ToneGenerator.TONE_PROP_BEEP;
			if (key == Screen.K_DIGIT) {
				if (ch >= '0' && ch <= '9') t = ToneGenerator.TONE_DTMF_0 + (ch - '0');
				else if (ch == '*') t = ToneGenerator.TONE_DTMF_S;
				else if (ch == '#') t = ToneGenerator.TONE_DTMF_P;
			}
			tone.startTone(t, 60);
		} catch (Throwable ignored) {
			tone = null;
		}
	}

	public void release() {
		if (tone != null) {
			tone.release();
			tone = null;
		}
	}

	// ------------------------------------------------------------------ input

	public boolean key(int key, char ch) {
		boolean used = top().onKey(key, ch);
		if (used) {
			beep(key, ch);
			invalidate();
		}
		return used;
	}

	private float downX, downY, lastY;
	private boolean dragging;

	@Override
	public boolean onTouchEvent(MotionEvent e) {
		float x = e.getX() / scale, y = e.getY() / scale;
		switch (e.getActionMasked()) {
			case MotionEvent.ACTION_DOWN:
				// in the browser, touches on the page go to the page itself
				if (top().showsWebView() && y > contentTop(top()) && y < lh - SOFT_H) return false;
				downX = x;
				downY = y;
				lastY = y;
				dragging = false;
				return true;
			case MotionEvent.ACTION_MOVE:
				if (!dragging && Math.abs(y - downY) > 8) dragging = true;
				if (dragging) {
					top().onDrag(y - lastY);
					lastY = y;
					invalidate();
				}
				return true;
			case MotionEvent.ACTION_UP:
				if (!dragging) tap(downX, downY);
				return true;
			default:
				return true;
		}
	}

	private void tap(float x, float y) {
		if (y >= lh - SOFT_H) {
			int k = x < LW / 3 ? Screen.K_SOFT_L : (x > LW * 2 / 3 ? Screen.K_SOFT_R : Screen.K_OK);
			key(k, '\0');
			return;
		}
		Screen s = top();
		float t = contentTop(s);
		if (y < t) return;
		s.onTap(x, y, LW, t, lh - SOFT_H);
		beep(Screen.K_OK, '\0');
		invalidate();
	}

	private float contentTop(Screen s) {
		return STATUS_H + (s.title() != null ? TITLE_H : 0);
	}

	// ------------------------------------------------------------------ drawing

	@Override
	protected void onSizeChanged(int w, int h, int ow, int oh) {
		relayout();
	}

	/** Recomputes the scale from the screen size and the Display size setting. */
	public void relayout() {
		int w = getWidth(), h = getHeight();
		LW = 240f / prefs.uiScale();
		if (w <= 0 || h <= 0) return;
		scale = w / LW;
		lh = h / scale;
		wallCache = null;
		act.onStackChanged();
		invalidate();
	}

	public float logicalHeight() { return lh; }

	@Override
	protected void onDraw(Canvas c) {
		c.save();
		c.scale(scale, scale);
		Screen s = top();
		float top = contentTop(s);
		float bottom = lh - SOFT_H;
		if (s.showsWebView()) {
			// leave the content area see-through so the web page below shows
			c.save();
			c.clipRect(0, 0, LW, top);
			drawWallpaper(c);
			c.restore();
			c.save();
			c.clipRect(0, bottom, LW, lh);
			drawWallpaper(c);
			c.restore();
		} else {
			drawWallpaper(c);
		}
		if (!s.transparent() && !s.showsWebView()) {
			fill.setShader(null);
			fill.setColor(theme.panel);
			c.drawRect(0, top, LW, bottom, fill);
		}
		c.save();
		c.clipRect(0, top, LW, bottom);
		s.draw(c, LW, top, bottom);
		c.restore();
		drawStatusBar(c);
		if (s.title() != null) drawTitle(c, s.title());
		drawSoftKeys(c, s);
		if (notice != null && SystemClock.uptimeMillis() < noticeUntil) drawNotice(c);
		c.restore();
	}

	private void drawWallpaper(Canvas c) {
		Bitmap wp = wallpaper != null ? wallpaper : Skin.wallpaper;
		int key = theme.hashCode() * 31 + (wp == null ? 0 : wp.hashCode()) + (Skin.pixelated ? 3 : 0)
				+ prefs.wallpaperStyle() * 7 + (int) lh;
		if (wallCache == null || wallCacheKey != key) {
			int pw = Math.max(1, getWidth()), ph = Math.max(1, getHeight());
			try {
				wallCache = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888);
				Canvas wc = new Canvas(wallCache);
				wc.scale(scale, scale);
				paintWallpaper(wc);
				wallCacheKey = key;
			} catch (OutOfMemoryError e) {
				wallCache = null;
				paintWallpaper(c);
				return;
			}
		}
		c.save();
		c.scale(1f / scale, 1f / scale);
		c.drawBitmap(wallCache, 0, 0, null);
		c.restore();
	}

	private void paintWallpaper(Canvas c) {
		Paint p = new Paint(Skin.pixelated ? Paint.ANTI_ALIAS_FLAG : Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
		Bitmap wallpaper = this.wallpaper != null ? this.wallpaper : Skin.wallpaper;
		if (wallpaper != null) {
			float sw = LW / wallpaper.getWidth(), sh = lh / wallpaper.getHeight();
			float s = Math.max(sw, sh);
			float dw = wallpaper.getWidth() * s, dh = wallpaper.getHeight() * s;
			tmpRF.set((LW - dw) / 2, (lh - dh) / 2, (LW + dw) / 2, (lh + dh) / 2);
			c.drawBitmap(wallpaper, null, tmpRF, p);
			p.setColor(0x33000000);
			c.drawRect(0, 0, LW, lh, p);
			return;
		}
		p.setShader(new LinearGradient(0, 0, 0, lh, theme.bgTop, theme.bgBottom, Shader.TileMode.CLAMP));
		c.drawRect(0, 0, LW, lh, p);
		int style = prefs.wallpaperStyle();
		if (style == 2) return; // plain
		int g = theme.glow & 0x00FFFFFF;
		// soft light pool
		p.setShader(new RadialGradient(LW * 0.5f, lh * 0.42f, LW * 0.9f, g | 0x55000000, g,
				Shader.TileMode.CLAMP));
		c.drawRect(0, 0, LW, lh, p);
		p.setShader(null);
		p.setStyle(Paint.Style.STROKE);
		p.setStrokeCap(Paint.Cap.ROUND);
		if (style == 0) {
			// glowing sweeping light ribbons
			for (int i = 0; i < 7; i++) {
				float off = i * 14f;
				tmpPath.reset();
				tmpPath.moveTo(-20, lh * 0.70f + off * 0.6f);
				tmpPath.cubicTo(LW * 0.30f, lh * 0.38f + off, LW * 0.62f, lh * 0.95f - off * 0.4f,
						LW + 20, lh * 0.50f + off * 0.5f);
				for (int pass = 0; pass < 2; pass++) {
					p.setStrokeWidth(pass == 0 ? 6f : 1.4f);
					p.setColor(g | ((pass == 0 ? 0x18 : 0x90) - i * (pass == 0 ? 2 : 10)) << 24);
					c.drawPath(tmpPath, p);
				}
			}
		} else {
			// concentric rings (keypad-light look)
			for (int i = 1; i < 12; i++) {
				p.setStrokeWidth(1.2f);
				p.setColor(g | (Math.max(0x10, 0x70 - i * 8)) << 24);
				c.drawCircle(LW * 0.5f, lh * 1.05f, i * 26f, p);
			}
		}
	}

	private void drawStatusBar(Canvas c) {
		fill.setShader(new LinearGradient(0, 0, 0, STATUS_H, theme.barTop, theme.barBottom, Shader.TileMode.CLAMP));
		c.drawRect(0, 0, LW, STATUS_H, fill);
		fill.setShader(null);
		if (!Skin.flat) {
			fill.setColor(0x40FFFFFF);
			c.drawRect(0, STATUS_H - 1, LW, STATUS_H, fill);
		}

		int col = theme.barText;
		// signal: antenna + 5 rising bars
		fill.setColor(col);
		float x = 5, base = STATUS_H - 4;
		fill.setStrokeWidth(1.2f);
		c.drawLine(x + 2, 4, x + 2, base, fill);
		c.drawLine(x, 4, x + 4, 4, fill);
		c.drawLine(x, 4, x + 2, 7, fill);
		c.drawLine(x + 4, 4, x + 2, 7, fill);
		x += 7;
		int bars = signal < 0 ? 0 : signal + 1;
		for (int i = 0; i < 5; i++) {
			float bh = 2.5f + i * 2f;
			fill.setColor(i < bars ? col : (col & 0x00FFFFFF) | 0x40000000);
			c.drawRect(x + i * 4, base - bh, x + i * 4 + 2.6f, base, fill);
		}

		// battery
		float bw = 22, bx = LW - bw - 7, by = 4, bh = STATUS_H - 8;
		fill.setStyle(Paint.Style.STROKE);
		fill.setColor(col);
		fill.setStrokeWidth(1.2f);
		tmpRF.set(bx, by, bx + bw, by + bh);
		c.drawRoundRect(tmpRF, 1.5f, 1.5f, fill);
		fill.setStyle(Paint.Style.FILL);
		c.drawRect(bx + bw, by + 3, bx + bw + 2.5f, by + bh - 3, fill);
		int lvl = battery < 0 ? 3 : Math.max(0, Math.min(3, (battery + 12) / 25));
		if (battery >= 0 && battery <= 15 && !charging) fill.setColor(0xFFFF4040);
		for (int i = 0; i < lvl; i++) {
			c.drawRect(bx + 2 + i * 6.6f, by + 2, bx + 2 + i * 6.6f + 5.4f, by + bh - 2, fill);
		}
		if (charging) {
			fill.setColor(0xFFFFE040);
			tmpPath.reset();
			tmpPath.moveTo(bx - 9, by - 1);
			tmpPath.lineTo(bx - 12, by + bh / 2 + 1);
			tmpPath.lineTo(bx - 9, by + bh / 2 + 1);
			tmpPath.lineTo(bx - 11, by + bh + 1);
			tmpPath.lineTo(bx - 6, by + bh / 2 - 1);
			tmpPath.lineTo(bx - 9, by + bh / 2 - 1);
			tmpPath.close();
			c.drawPath(tmpPath, fill);
		}

		// small clock in the middle when not on the idle screen
		if (!(top() instanceof IdleScreen)) {
			text.setTypeface(BOLD);
			text.setTextSize(11);
			text.setColor(col);
			text.setTextAlign(Paint.Align.CENTER);
			c.drawText(IdleScreen.timeString(prefs.clock24(), false), LW / 2, STATUS_H - 5, text);
		}
	}

	private void drawTitle(Canvas c, String title) {
		float y0 = STATUS_H, y1 = STATUS_H + TITLE_H;
		if (Skin.flat) {
			fill.setShader(null);
			fill.setColor(theme.accent);
			c.drawRect(0, y0, LW, y1, fill);
		} else {
			fill.setShader(new LinearGradient(0, y0, 0, y1, theme.accent, theme.accentDark, Shader.TileMode.CLAMP));
			c.drawRect(0, y0, LW, y1, fill);
			fill.setShader(null);
			fill.setColor(0x30FFFFFF);
			c.drawRect(0, y0, LW, y0 + TITLE_H / 2, fill);
		}
		text.setTypeface(BOLD);
		text.setTextSize(13);
		text.setTextAlign(Paint.Align.CENTER);
		String t = ellipsize(title, LW - 16);
		if (!Skin.flat) {
			text.setColor(0x80000000);
			c.drawText(t, LW / 2 + 0.8f, y1 - 6.2f, text);
		}
		text.setColor(0xFFFFFFFF);
		c.drawText(t, LW / 2, y1 - 7, text);
	}

	private void drawSoftKeys(Canvas c, Screen s) {
		float y0 = lh - SOFT_H;
		fill.setShader(new LinearGradient(0, y0, 0, lh, theme.barTop, theme.barBottom, Shader.TileMode.CLAMP));
		c.drawRect(0, y0, LW, lh, fill);
		fill.setShader(null);
		if (!Skin.flat) {
			fill.setColor(0x50FFFFFF);
			c.drawRect(0, y0, LW, y0 + 1, fill);
		}

		text.setTypeface(BOLD);
		text.setTextSize(12);
		text.setColor(theme.barText);
		float ty = lh - 8;
		text.setTextAlign(Paint.Align.LEFT);
		c.drawText(ellipsize(s.softLeft(), 76), 6, ty, text);
		text.setTextAlign(Paint.Align.RIGHT);
		c.drawText(ellipsize(s.softRight(), 76), LW - 6, ty, text);

		String mid = s.softCenter();
		if ("MENU".equals(mid) && Skin.menuKey != null) {
			Bitmap mk = Skin.menuKey;
			float boxH = SOFT_H - 4, ks = Math.min(boxH / mk.getHeight(), 60f / mk.getWidth());
			float w = mk.getWidth() * ks, h = mk.getHeight() * ks, cx = LW / 2, cy = y0 + SOFT_H / 2;
			tmpRF.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
			Paint bp = new Paint(Skin.pixelated ? 0 : Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
			c.drawBitmap(mk, null, tmpRF, bp);
		} else if ("MENU".equals(mid)) {
			// the centre "menu" glyph: a little 2x2 grid in a pill
			float cx = LW / 2, cy = y0 + SOFT_H / 2;
			tmpRF.set(cx - 14, cy - 8, cx + 14, cy + 8);
			fill.setColor((theme.barText & 0x00FFFFFF) | 0x30000000);
			c.drawRoundRect(tmpRF, 8, 8, fill);
			fill.setColor(theme.barText);
			for (int i = 0; i < 2; i++) {
				for (int j = 0; j < 2; j++) {
					c.drawRect(cx - 5 + i * 6, cy - 5 + j * 6, cx - 1 + i * 6, cy - 1 + j * 6, fill);
				}
			}
		} else if (mid != null && !mid.isEmpty()) {
			text.setTextAlign(Paint.Align.CENTER);
			c.drawText(ellipsize(mid, 70), LW / 2, ty, text);
		}
	}

	private void drawNotice(Canvas c) {
		text.setTypeface(BOLD);
		text.setTextSize(13);
		text.setTextAlign(Paint.Align.CENTER);
		float w = Math.min(LW - 30, text.measureText(notice) + 30);
		float cy = lh / 2;
		tmpRF.set(LW / 2 - w / 2, cy - 22, LW / 2 + w / 2, cy + 22);
		fill.setColor(0xEE000000);
		c.drawRoundRect(tmpRF, 6, 6, fill);
		fill.setStyle(Paint.Style.STROKE);
		fill.setStrokeWidth(1.5f);
		fill.setColor(theme.accent);
		c.drawRoundRect(tmpRF, 6, 6, fill);
		fill.setStyle(Paint.Style.FILL);
		text.setColor(0xFFFFFFFF);
		c.drawText(ellipsize(notice, w - 16), LW / 2, cy + 5, text);
	}

	// ------------------------------------------------------------------ helpers for screens

	/** Draws the glossy selection bar used by lists. */
	public void drawHighlight(Canvas c, float l, float t, float r, float b) {
		if (Skin.flat) {
			fill.setShader(null);
			fill.setColor(theme.accent);
			c.drawRect(l, t, r, b, fill);
			return;
		}
		fill.setShader(new LinearGradient(0, t, 0, b, Icons.lighten(theme.accent, 0.15f), theme.accentDark,
				Shader.TileMode.CLAMP));
		tmpRF.set(l, t, r, b);
		c.drawRoundRect(tmpRF, 4, 4, fill);
		fill.setShader(null);
		fill.setColor(0x35FFFFFF);
		tmpRF.set(l + 1, t + 1, r - 1, (t + b) / 2);
		c.drawRoundRect(tmpRF, 3, 3, fill);
	}

	public String ellipsize(String s, float maxW) {
		if (s == null) return "";
		if (text.measureText(s) <= maxW) return s;
		String dots = "…";
		int n = s.length();
		while (n > 0 && text.measureText(s, 0, n) + text.measureText(dots) > maxW) n--;
		return s.substring(0, n) + dots;
	}

	public Rect textBounds(String s) {
		text.getTextBounds(s, 0, s.length(), tmpR);
		return tmpR;
	}
}
