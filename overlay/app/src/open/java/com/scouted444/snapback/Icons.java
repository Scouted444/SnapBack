package com.scouted444.snapback;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/** Hand-drawn glossy menu icons, painted in code so they scale to any screen. */
public final class Icons {
	public static final int CALLS = 0, WEB = 1, JAVA = 2, MESSAGES = 3, CONTACTS = 4, SETTINGS = 5,
			MEDIA = 6, TOOLS = 7, APPS = 8, FAVS = 9, PLUS = 10, FOLDER = 11, CAMERA = 12, GALLERY = 13,
			MUSIC = 14, CALC = 15, CALENDAR = 16, ALARM = 17, INFO = 18, PALETTE = 19, CLOCK = 20,
			PHONE = 21, HOME = 22, WALLPAPER = 23, SOUND = 24, BACKSPACE = 25, FILES = 26;

	/** File names for skin icon slots (skin/icons/<name>.png), indexed by the constants above. */
	public static final String[] NAMES = {
			"calls", "web", "java", "messages", "contacts", "settings",
			"media", "tools", "apps", "favorites", "add", "folder", "camera", "pictures",
			"music", "calculator", "calendar", "alarm", "info", "colors", "clock",
			"phone", "home", "wallpaper", "sound", "delete", "files",
	};

	private static final int[] COLORS = {
			0xFF2E9B4F, 0xFF2A6FD6, 0xFFE0662A, 0xFFE0B020, 0xFF7A4FD0, 0xFF6B7480,
			0xFFD23C6E, 0xFF3C9DAA, 0xFF3B5BD6, 0xFFE3A21A, 0xFF2E9B4F, 0xFFC98A2A, 0xFF4A4F58, 0xFF2F8FD6,
			0xFFD23C6E, 0xFF5A6270, 0xFFD64538, 0xFFD6702A, 0xFF2A6FD6, 0xFFB04FD0, 0xFF3C9DAA,
			0xFF2E9B4F, 0xFF3B5BD6, 0xFF2F8FD6, 0xFFE0662A, 0xFF6B7480, 0xFFC98A2A,
	};

	private static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
	private static final Paint BMP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
	private static final Path PATH = new Path();
	private static final RectF R = new RectF();

	private Icons() {}

	/** Nearest-neighbour scaling so pixel-art skins stay sharp. */
	public static void setPixelated(boolean p) {
		BMP.setFilterBitmap(!p);
		BMP.setAntiAlias(!p);
	}

	public static int color(int kind) {
		return COLORS[Math.max(0, Math.min(COLORS.length - 1, kind))];
	}

	/** Draws a tile icon centred on (cx, cy) with the given edge size. */
	public static void draw(Canvas c, int kind, float cx, float cy, float size, boolean glow) {
		float h = size / 2f;
		if (kind >= 0 && kind < NAMES.length) {
			Bitmap b = glow && Skin.iconsSel[kind] != null ? Skin.iconsSel[kind] : Skin.icons[kind];
			if (b != null) {
				// keep the image's aspect ratio inside the icon box
				float s = size / Math.max(b.getWidth(), b.getHeight());
				float w = b.getWidth() * s / 2f, hh = b.getHeight() * s / 2f;
				R.set(cx - w, cy - hh, cx + w, cy + hh);
				c.drawBitmap(b, null, R, BMP);
				return;
			}
		}
		int base = color(kind);
		if (glow) {
			P.setStyle(Paint.Style.FILL);
			P.setShader(new RadialGradient(cx, cy, size * 0.95f,
					(base & 0x00FFFFFF) | 0x90000000, base & 0x00FFFFFF, Shader.TileMode.CLAMP));
			c.drawCircle(cx, cy, size * 0.95f, P);
			P.setShader(null);
		}
		R.set(cx - h, cy - h, cx + h, cy + h);
		float rad = size * 0.22f;
		P.setStyle(Paint.Style.FILL);
		P.setShader(new LinearGradient(0, cy - h, 0, cy + h, lighten(base, 0.35f), darken(base, 0.35f),
				Shader.TileMode.CLAMP));
		c.drawRoundRect(R, rad, rad, P);
		P.setShader(null);
		// gloss
		P.setColor(0x40FFFFFF);
		R.set(cx - h + size * 0.06f, cy - h + size * 0.04f, cx + h - size * 0.06f, cy);
		c.drawRoundRect(R, rad * 0.8f, rad * 0.8f, P);
		// rim
		P.setStyle(Paint.Style.STROKE);
		P.setStrokeWidth(Math.max(1f, size * 0.03f));
		P.setColor(0x66000000);
		R.set(cx - h, cy - h, cx + h, cy + h);
		c.drawRoundRect(R, rad, rad, P);

		glyph(c, kind, cx, cy, size * 0.62f);
	}

	private static void glyph(Canvas c, int kind, float cx, float cy, float s) {
		float u = s / 10f; // glyph unit: the glyph lives in a 10x10 box centred on (cx, cy)
		float x0 = cx - s / 2f, y0 = cy - s / 2f;
		P.setShader(null);
		P.setColor(0xFFFFFFFF);
		P.setStrokeCap(Paint.Cap.ROUND);
		P.setStrokeJoin(Paint.Join.ROUND);
		P.setStrokeWidth(Math.max(1f, u * 1.1f));
		switch (kind) {
			case CALLS:
			case PHONE: {
				fill();
				PATH.reset();
				PATH.moveTo(x0 + u * 1.2f, y0 + u * 2.2f);
				PATH.quadTo(x0 + u * 1.0f, y0 + u * 0.8f, x0 + u * 2.6f, y0 + u * 0.8f);
				PATH.lineTo(x0 + u * 3.8f, y0 + u * 3.2f);
				PATH.lineTo(x0 + u * 2.8f, y0 + u * 4.2f);
				PATH.quadTo(x0 + u * 4.0f, y0 + u * 6.4f, x0 + u * 5.8f, y0 + u * 7.2f);
				PATH.lineTo(x0 + u * 6.8f, y0 + u * 6.2f);
				PATH.lineTo(x0 + u * 9.2f, y0 + u * 7.4f);
				PATH.quadTo(x0 + u * 9.2f, y0 + u * 9.0f, x0 + u * 7.8f, y0 + u * 9.0f);
				PATH.quadTo(x0 + u * 1.4f, y0 + u * 8.0f, x0 + u * 1.2f, y0 + u * 2.2f);
				PATH.close();
				c.drawPath(PATH, P);
				if (kind == CALLS) {
					stroke();
					c.drawLine(x0 + u * 6f, y0 + u * 1f, x0 + u * 9f, y0 + u * 1f, P);
					c.drawLine(x0 + u * 6f, y0 + u * 3f, x0 + u * 9f, y0 + u * 3f, P);
				}
				break;
			}
			case WEB:
				stroke();
				c.drawCircle(cx, cy, u * 4.4f, P);
				R.set(cx - u * 2f, cy - u * 4.4f, cx + u * 2f, cy + u * 4.4f);
				c.drawOval(R, P);
				c.drawLine(cx - u * 4.4f, cy, cx + u * 4.4f, cy, P);
				c.drawLine(cx, cy - u * 4.4f, cx, cy + u * 4.4f, P);
				break;
			case JAVA: { // gamepad
				fill();
				R.set(x0 + u * 0.4f, y0 + u * 2.6f, x0 + u * 9.6f, y0 + u * 7.6f);
				c.drawRoundRect(R, u * 2.4f, u * 2.4f, P);
				P.setColor(color(JAVA));
				c.drawRect(x0 + u * 1.9f, y0 + u * 4.6f, x0 + u * 4.3f, y0 + u * 5.6f, P);
				c.drawRect(x0 + u * 2.6f, y0 + u * 3.9f, x0 + u * 3.6f, y0 + u * 6.3f, P);
				c.drawCircle(x0 + u * 6.6f, y0 + u * 4.4f, u * 0.65f, P);
				c.drawCircle(x0 + u * 7.8f, y0 + u * 5.7f, u * 0.65f, P);
				P.setColor(0xFFFFFFFF);
				break;
			}
			case MESSAGES:
				fill();
				R.set(x0 + u * 0.6f, y0 + u * 2f, x0 + u * 9.4f, y0 + u * 8.2f);
				c.drawRoundRect(R, u * 0.8f, u * 0.8f, P);
				P.setColor(color(MESSAGES));
				stroke();
				P.setColor(darken(color(MESSAGES), 0.3f));
				PATH.reset();
				PATH.moveTo(x0 + u * 1.0f, y0 + u * 2.6f);
				PATH.lineTo(cx, y0 + u * 5.6f);
				PATH.lineTo(x0 + u * 9.0f, y0 + u * 2.6f);
				c.drawPath(PATH, P);
				P.setColor(0xFFFFFFFF);
				break;
			case CONTACTS:
				fill();
				c.drawCircle(cx, y0 + u * 3.2f, u * 2.2f, P);
				R.set(x0 + u * 1.4f, y0 + u * 5.8f, x0 + u * 8.6f, y0 + u * 12f);
				c.save();
				c.clipRect(x0, y0, x0 + s, y0 + u * 9.4f);
				c.drawOval(R, P);
				c.restore();
				break;
			case SETTINGS: {
				fill();
				for (int i = 0; i < 8; i++) {
					c.save();
					c.rotate(i * 45f, cx, cy);
					c.drawRect(cx - u * 0.9f, cy - u * 4.6f, cx + u * 0.9f, cy - u * 2.6f, P);
					c.restore();
				}
				c.drawCircle(cx, cy, u * 3.2f, P);
				P.setColor(color(SETTINGS));
				c.drawCircle(cx, cy, u * 1.3f, P);
				P.setColor(0xFFFFFFFF);
				break;
			}
			case MEDIA:
			case MUSIC:
				fill();
				c.drawCircle(x0 + u * 2.8f, y0 + u * 7.6f, u * 1.6f, P);
				c.drawCircle(x0 + u * 7.4f, y0 + u * 6.6f, u * 1.6f, P);
				stroke();
				c.drawLine(x0 + u * 4.3f, y0 + u * 7.4f, x0 + u * 4.3f, y0 + u * 1.6f, P);
				c.drawLine(x0 + u * 8.9f, y0 + u * 6.4f, x0 + u * 8.9f, y0 + u * 0.8f, P);
				P.setStrokeWidth(u * 1.6f);
				c.drawLine(x0 + u * 4.3f, y0 + u * 1.8f, x0 + u * 8.9f, y0 + u * 1.0f, P);
				break;
			case TOOLS:
				stroke();
				P.setStrokeWidth(u * 1.6f);
				c.drawLine(x0 + u * 2f, y0 + u * 8f, x0 + u * 6.4f, y0 + u * 3.6f, P);
				P.setStrokeWidth(u * 1.1f);
				c.drawCircle(x0 + u * 7.2f, y0 + u * 2.8f, u * 1.8f, P);
				break;
			case APPS:
				fill();
				for (int r = 0; r < 3; r++) {
					for (int k = 0; k < 3; k++) {
						R.set(x0 + u * (0.6f + k * 3.2f), y0 + u * (0.6f + r * 3.2f),
								x0 + u * (2.8f + k * 3.2f), y0 + u * (2.8f + r * 3.2f));
						c.drawRoundRect(R, u * 0.5f, u * 0.5f, P);
					}
				}
				break;
			case FAVS:
				fill();
				star(c, cx, cy + u * 0.3f, u * 4.8f, u * 2.0f);
				break;
			case PLUS:
				stroke();
				P.setStrokeWidth(u * 1.8f);
				c.drawLine(cx, cy - u * 3.6f, cx, cy + u * 3.6f, P);
				c.drawLine(cx - u * 3.6f, cy, cx + u * 3.6f, cy, P);
				break;
			case FOLDER:
			case FILES:
				fill();
				R.set(x0 + u * 0.6f, y0 + u * 1.6f, x0 + u * 4.4f, y0 + u * 3.6f);
				c.drawRoundRect(R, u * 0.5f, u * 0.5f, P);
				R.set(x0 + u * 0.6f, y0 + u * 2.8f, x0 + u * 9.4f, y0 + u * 8.6f);
				c.drawRoundRect(R, u * 0.6f, u * 0.6f, P);
				break;
			case CAMERA:
				fill();
				R.set(x0 + u * 0.6f, y0 + u * 2.6f, x0 + u * 9.4f, y0 + u * 8.4f);
				c.drawRoundRect(R, u * 1f, u * 1f, P);
				c.drawRect(x0 + u * 3.4f, y0 + u * 1.4f, x0 + u * 6.6f, y0 + u * 3f, P);
				P.setColor(color(CAMERA));
				c.drawCircle(cx, y0 + u * 5.5f, u * 2.0f, P);
				P.setColor(0xFFFFFFFF);
				c.drawCircle(cx, y0 + u * 5.5f, u * 1.0f, P);
				break;
			case GALLERY:
			case WALLPAPER:
				stroke();
				R.set(x0 + u * 0.6f, y0 + u * 1.4f, x0 + u * 9.4f, y0 + u * 8.6f);
				c.drawRoundRect(R, u * 0.6f, u * 0.6f, P);
				fill();
				PATH.reset();
				PATH.moveTo(x0 + u * 1.2f, y0 + u * 8f);
				PATH.lineTo(x0 + u * 4f, y0 + u * 4.4f);
				PATH.lineTo(x0 + u * 6f, y0 + u * 6.6f);
				PATH.lineTo(x0 + u * 7.2f, y0 + u * 5.4f);
				PATH.lineTo(x0 + u * 8.8f, y0 + u * 8f);
				PATH.close();
				c.drawPath(PATH, P);
				c.drawCircle(x0 + u * 7.2f, y0 + u * 3.2f, u * 0.9f, P);
				break;
			case CALC:
				fill();
				R.set(x0 + u * 1.6f, y0 + u * 0.4f, x0 + u * 8.4f, y0 + u * 9.6f);
				c.drawRoundRect(R, u * 0.8f, u * 0.8f, P);
				P.setColor(color(CALC));
				c.drawRect(x0 + u * 2.6f, y0 + u * 1.4f, x0 + u * 7.4f, y0 + u * 3.4f, P);
				for (int r = 0; r < 3; r++) {
					for (int k = 0; k < 3; k++) {
						c.drawCircle(x0 + u * (3.3f + k * 1.7f), y0 + u * (5f + r * 1.6f), u * 0.55f, P);
					}
				}
				P.setColor(0xFFFFFFFF);
				break;
			case CALENDAR:
				fill();
				R.set(x0 + u * 0.8f, y0 + u * 1.4f, x0 + u * 9.2f, y0 + u * 9.2f);
				c.drawRoundRect(R, u * 0.8f, u * 0.8f, P);
				P.setColor(color(CALENDAR));
				c.drawRect(x0 + u * 1.6f, y0 + u * 3.6f, x0 + u * 8.4f, y0 + u * 8.4f, P);
				P.setColor(0xFFFFFFFF);
				for (int r = 0; r < 2; r++) {
					for (int k = 0; k < 3; k++) {
						c.drawRect(x0 + u * (2.4f + k * 2f), y0 + u * (4.4f + r * 2f),
								x0 + u * (3.6f + k * 2f), y0 + u * (5.6f + r * 2f), P);
					}
				}
				break;
			case ALARM:
			case CLOCK:
				stroke();
				c.drawCircle(cx, cy + u * 0.4f, u * 4f, P);
				c.drawLine(cx, cy + u * 0.4f, cx, cy - u * 2.2f, P);
				c.drawLine(cx, cy + u * 0.4f, cx + u * 1.8f, cy + u * 1.6f, P);
				if (kind == ALARM) {
					c.drawLine(x0 + u * 0.8f, y0 + u * 2f, x0 + u * 2.4f, y0 + u * 0.6f, P);
					c.drawLine(x0 + u * 9.2f, y0 + u * 2f, x0 + u * 7.6f, y0 + u * 0.6f, P);
				}
				break;
			case INFO:
				stroke();
				c.drawCircle(cx, cy, u * 4.4f, P);
				fill();
				c.drawCircle(cx, cy - u * 2.2f, u * 0.8f, P);
				c.drawRect(cx - u * 0.7f, cy - u * 0.6f, cx + u * 0.7f, cy + u * 3f, P);
				break;
			case PALETTE:
				fill();
				c.drawCircle(cx, cy, u * 4.4f, P);
				int[] dots = {0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFDD835};
				for (int i = 0; i < 4; i++) {
					double a = Math.toRadians(200 + i * 45);
					P.setColor(dots[i]);
					c.drawCircle(cx + (float) Math.cos(a) * u * 2.6f, cy + (float) Math.sin(a) * u * 2.6f,
							u * 0.9f, P);
				}
				P.setColor(0xFFFFFFFF);
				break;
			case HOME:
				fill();
				PATH.reset();
				PATH.moveTo(cx, y0 + u * 0.8f);
				PATH.lineTo(x0 + u * 9.4f, y0 + u * 5f);
				PATH.lineTo(x0 + u * 8f, y0 + u * 5f);
				PATH.lineTo(x0 + u * 8f, y0 + u * 9.2f);
				PATH.lineTo(x0 + u * 2f, y0 + u * 9.2f);
				PATH.lineTo(x0 + u * 2f, y0 + u * 5f);
				PATH.lineTo(x0 + u * 0.6f, y0 + u * 5f);
				PATH.close();
				c.drawPath(PATH, P);
				break;
			case SOUND:
				fill();
				PATH.reset();
				PATH.moveTo(x0 + u * 1f, y0 + u * 3.6f);
				PATH.lineTo(x0 + u * 3f, y0 + u * 3.6f);
				PATH.lineTo(x0 + u * 5.6f, y0 + u * 1.2f);
				PATH.lineTo(x0 + u * 5.6f, y0 + u * 8.8f);
				PATH.lineTo(x0 + u * 3f, y0 + u * 6.4f);
				PATH.lineTo(x0 + u * 1f, y0 + u * 6.4f);
				PATH.close();
				c.drawPath(PATH, P);
				stroke();
				R.set(x0 + u * 4.6f, y0 + u * 2.6f, x0 + u * 8.2f, y0 + u * 7.4f);
				c.drawArc(R, -50, 100, false, P);
				break;
			case BACKSPACE:
			default:
				stroke();
				c.drawCircle(cx, cy, u * 3.6f, P);
				break;
		}
		P.setStyle(Paint.Style.FILL);
	}

	private static void star(Canvas c, float cx, float cy, float outer, float inner) {
		PATH.reset();
		for (int i = 0; i < 10; i++) {
			double a = Math.toRadians(-90 + i * 36);
			float r = (i % 2 == 0) ? outer : inner;
			float x = cx + (float) Math.cos(a) * r;
			float y = cy + (float) Math.sin(a) * r;
			if (i == 0) PATH.moveTo(x, y);
			else PATH.lineTo(x, y);
		}
		PATH.close();
		c.drawPath(PATH, P);
	}

	private static void fill() { P.setStyle(Paint.Style.FILL); }

	private static void stroke() { P.setStyle(Paint.Style.STROKE); }

	public static int lighten(int c, float f) {
		int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
		r = (int) (r + (255 - r) * f);
		g = (int) (g + (255 - g) * f);
		b = (int) (b + (255 - b) * f);
		return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
	}

	public static int darken(int c, float f) {
		int r = (int) (((c >> 16) & 0xFF) * (1 - f));
		int g = (int) (((c >> 8) & 0xFF) * (1 - f));
		int b = (int) ((c & 0xFF) * (1 - f));
		return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
	}
}
