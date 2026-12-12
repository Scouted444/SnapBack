package com.scouted444.snapback;

import android.content.Context;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

/**
 * The browser's home page, generated from the current skin and colour style:
 * wallpaper, font, accent colours and glossy/flat/pixel look, plus a search box
 * and the bookmarks as tiles. Everything is inlined, so it works offline.
 */
public final class StartPage {
	/** Stored as the home page setting to mean "SnapBack's own start page". */
	public static final String KEY = "snapback:home";
	public static final String BASE = "https://snapback.home/";

	private StartPage() {}

	public static String html(RazrView host) {
		Theme th = host.theme;
		Context c = host.act;
		boolean flat = Skin.flat, pixel = Skin.pixelated, light = th.light;
		String accent = css(th.accent), accentDark = css(th.accentDark), text = css(th.text),
				dim = css(th.textDim), panel = cssA(th.panel), bar = css(th.barTop), barBottom = css(th.barBottom),
				barText = css(th.barText);

		File skin = Skin.dir(c);
		String wall = dataUri(find(skin, "wallpaper", ".png", ".jpg", ".jpeg", ".webp"));
		String font = dataUri(find(skin, "font", ".ttf", ".otf"));
		String radius = flat ? "0" : "12px";

		StringBuilder h = new StringBuilder(4096);
		h.append("<!DOCTYPE html><html><head><meta charset='utf-8'>")
				.append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
				.append("<title>Home</title><style>");
		if (font != null) h.append("@font-face{font-family:SkinFont;src:url(").append(font).append(");}");
		h.append("*{box-sizing:border-box}")
				.append("html,body{margin:0;min-height:100%}")
				.append("body{font-family:").append(font != null ? "SkinFont," : "").append("sans-serif;")
				.append("color:").append(light ? "#101418" : "#fff").append(";padding:14px 12px 20px;")
				.append("background:").append(wall != null
						? "url(" + wall + ") center/cover fixed"
						: "radial-gradient(circle at 50% 30%," + cssA((th.glow & 0x00FFFFFF) | 0x55000000) + ",transparent 70%),"
						+ "linear-gradient(" + css(th.bgTop) + "," + css(th.bgBottom) + ") fixed")
				.append(";").append(pixel ? "image-rendering:pixelated;" : "").append("}")
				.append("h1{margin:6px 0 2px;text-align:center;font-size:26px;letter-spacing:.5px;")
				.append(flat ? "" : "text-shadow:0 1px 3px rgba(0,0,0,.45);").append("}")
				.append(".date{text-align:center;font-size:12px;opacity:.85;margin-bottom:12px}")
				// search box
				.append("form{display:flex;margin:0 0 14px;border-radius:").append(radius).append(";overflow:hidden;")
				.append("border:2px solid ").append(accent).append(";")
				.append(flat ? "" : "box-shadow:0 2px 8px rgba(0,0,0,.35),inset 0 1px 0 rgba(255,255,255,.4);").append("}")
				.append("input{flex:1;min-width:0;border:0;padding:10px;font:inherit;font-size:15px;outline:none;")
				.append("background:").append(light ? "#fff" : "rgba(255,255,255,.92)").append(";color:#101418}")
				.append("button{border:0;padding:0 14px;font:inherit;font-size:14px;font-weight:bold;color:#fff;")
				.append("background:").append(flat ? accent : "linear-gradient(" + accent + "," + accentDark + ")").append("}")
				// panel + tiles
				.append(".panel{background:").append(panel).append(";border-radius:").append(radius).append(";padding:8px;")
				.append(flat ? "" : "box-shadow:0 2px 10px rgba(0,0,0,.3);").append("}")
				.append(".panel h2{margin:2px 4px 8px;font-size:13px;color:").append(dim).append(";font-weight:normal}")
				.append(".grid{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}")
				.append("a.tile{display:block;text-decoration:none;color:").append(text).append(";text-align:center;font-size:11px;")
				.append("padding:8px 2px 6px;border-radius:").append(flat ? "0" : "10px").append(";overflow:hidden;white-space:nowrap;text-overflow:ellipsis}")
				.append("a.tile b{display:block;margin:0 auto 5px;width:38px;height:38px;line-height:38px;font-size:18px;color:#fff;")
				.append("border-radius:").append(flat ? "0" : pixel ? "6px" : "50%").append(";")
				.append("background:").append(flat ? accent : "linear-gradient(" + accent + "," + accentDark + ")").append(";")
				.append(flat ? "" : "box-shadow:inset 0 2px 0 rgba(255,255,255,.45),0 2px 4px rgba(0,0,0,.35);").append("}")
				.append(".bar{margin-top:14px;text-align:center;font-size:11px;color:").append(barText).append(";")
				.append("background:").append(flat ? bar : "linear-gradient(" + bar + "," + barBottom + ")").append(";")
				.append("border-radius:").append(radius).append(";padding:6px}")
				.append("</style></head><body>");

		String date = android.text.format.DateFormat.format("EEEE, MMMM d", System.currentTimeMillis()).toString();
		h.append("<h1>Web</h1><div class='date'>").append(esc(date)).append("</div>")
				.append("<form action='https://www.google.com/search' method='get'>")
				.append("<input name='q' type='search' placeholder='Search the web' autocomplete='off'>")
				.append("<button type='submit'>Go</button></form>");

		List<String[]> marks = host.prefs.bookmarks();
		h.append("<div class='panel'><h2>Bookmarks</h2>");
		if (marks.isEmpty()) {
			h.append("<div style='padding:6px 4px;font-size:12px;color:").append(dim)
					.append("'>Options &rsaquo; Bookmark this page to add one.</div>");
		} else {
			h.append("<div class='grid'>");
			for (String[] b : marks) {
				String name = b[0].isEmpty() ? b[1] : b[0];
				String letter = name.substring(0, 1).toUpperCase(Locale.ROOT);
				h.append("<a class='tile' href='").append(esc(b[1])).append("'><b>").append(esc(letter))
						.append("</b>").append(esc(name)).append("</a>");
			}
			h.append("</div>");
		}
		h.append("</div><div class='bar'>Keys: 0 address &middot; # bookmarks &middot; 2/8 page</div></body></html>");
		return h.toString();
	}

	private static String css(int c) {
		return String.format(Locale.US, "#%06X", c & 0xFFFFFF);
	}

	private static String cssA(int c) {
		return String.format(Locale.US, "rgba(%d,%d,%d,%.2f)", (c >> 16) & 255, (c >> 8) & 255, c & 255,
				((c >>> 24) & 255) / 255f);
	}

	static String esc(String s) {
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;").replace("\"", "&quot;");
	}

	private static File find(File dir, String base, String... exts) {
		for (String e : exts) {
			File f = new File(dir, base + e);
			if (f.isFile()) return f;
		}
		return null;
	}

	/** Inlines a skin file (wallpaper, font) as a data: URI; skipped if missing or very large. */
	private static String dataUri(File f) {
		if (f == null || f.length() > 4_000_000) return null;
		String n = f.getName().toLowerCase(Locale.ROOT);
		String mime = n.endsWith(".png") ? "image/png" : n.endsWith(".webp") ? "image/webp"
				: n.endsWith(".ttf") ? "font/ttf" : n.endsWith(".otf") ? "font/otf" : "image/jpeg";
		try (InputStream in = new FileInputStream(f)) {
			ByteArrayOutputStream out = new ByteArrayOutputStream((int) f.length());
			byte[] buf = new byte[16384];
			int r;
			while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
			return "data:" + mime + ";base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
		} catch (Exception e) {
			return null;
		}
	}
}
