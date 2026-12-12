package com.scouted444.snapback;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.net.Uri;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.ArrayList;
import java.util.List;

/**
 * SnapBack's own web browser. The page is a real WebView sitting under the
 * launcher's bars; the D-pad moves an arrow, OK clicks, and text boxes are filled
 * with keypad typing. Keys: 2/8 page up/down, 4/6 back/forward, 0 address,
 * 1/3 zoom out/in, * reload, # bookmarks.
 */
public final class BrowserScreen extends Screen {
	static final String HOME = "https://www.google.com";

	private static WebView web;           // one browser for the whole launcher, kept between visits
	private static String title = "Web";
	private static int progress = 100;

	private float cx = -1, cy = -1;       // arrow position, logical pixels
	private long lastMove;
	private float speed = 4;
	private final Path arrow = new Path();
	private float top, bottom, w;

	private BrowserScreen(RazrView host) { super(host); }

	public static void open(RazrView host) { open(host, null); }

	public static void open(RazrView host, String url) {
		BrowserScreen s = new BrowserScreen(host);
		WebView v = webView(host);
		if (url != null) navigate(host, url);
		else if (v.getUrl() == null) navigate(host, host.prefs.browserHome());
		host.push(s);
	}

	/** Loads a web address, or SnapBack's themed start page for {@link StartPage#KEY}. */
	static void navigate(RazrView host, String url) {
		if (url == null || StartPage.KEY.equals(url)) {
			web.loadDataWithBaseURL(StartPage.BASE, StartPage.html(host), "text/html", "utf-8", StartPage.BASE);
		} else {
			web.loadUrl(url);
		}
	}

	static boolean onStartPage() {
		String u = web == null ? null : web.getUrl();
		return u != null && u.startsWith(StartPage.BASE);
	}

	/** Coming back from a skin or colour change: rebuild the start page so it matches. */
	@Override
	public void onShow() {
		if (web != null && onStartPage()) navigate(host, StartPage.KEY);
	}

	@SuppressLint("SetJavaScriptEnabled")
	static WebView webView(final RazrView host) {
		if (web != null) return web;
		web = new WebView(host.act);
		WebSettings st = web.getSettings();
		st.setJavaScriptEnabled(true);
		st.setDomStorageEnabled(true);
		st.setUseWideViewPort(true);
		st.setLoadWithOverviewMode(true);
		st.setSupportZoom(true);
		st.setBuiltInZoomControls(true);
		st.setDisplayZoomControls(false);
		web.setWebViewClient(new WebViewClient() {
			@Override
			public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
				String s = req.getUrl().getScheme();
				if ("http".equals(s) || "https".equals(s)) return false;
				// tel:, mailto:, intent: and app links go to the phone
				Menus.launchAny(host, new Intent(Intent.ACTION_VIEW, req.getUrl()));
				return true;
			}

			@Override
			public void onPageStarted(WebView view, String url, Bitmap favicon) {
				progress = 5;
				host.invalidate();
			}

			@Override
			public void onPageFinished(WebView view, String url) {
				progress = 100;
				if (url != null && !url.startsWith(StartPage.BASE)) host.prefs.setBrowserLast(url);
				host.invalidate();
			}
		});
		web.setWebChromeClient(new WebChromeClient() {
			@Override
			public void onReceivedTitle(WebView view, String t) {
				title = onStartPage() ? "Web" : (t == null || t.isEmpty() ? "Web" : t);
				host.invalidate();
			}

			@Override
			public void onProgressChanged(WebView view, int p) {
				progress = p;
				host.invalidate();
			}
		});
		web.setDownloadListener((url, ua, cd, mime, len) ->
				Menus.launchAny(host, new Intent(Intent.ACTION_VIEW, Uri.parse(url))));
		host.act.attachBrowser(web);
		return web;
	}

	@Override public String title() { return title; }

	@Override public String softLeft() { return "Options"; }

	@Override public String softCenter() { return "Select"; }

	@Override public String softRight() { return "Back"; }

	/** The page shows through this screen's content area. */
	@Override public boolean showsWebView() { return true; }

	@Override
	public void draw(Canvas c, float w, float top, float bottom) {
		this.top = top;
		this.bottom = bottom;
		this.w = w;
		if (cx < 0) {
			cx = w / 2;
			cy = (top + bottom) / 2;
		}
		// loading bar
		if (progress < 100) {
			host.fill.setShader(null);
			host.fill.setColor(host.theme.accent);
			c.drawRect(0, top, w * Math.max(0.05f, progress / 100f), top + 2.5f, host.fill);
		}
		// arrow cursor: white with a dark outline so it shows on any page
		float s = 1.15f;
		arrow.reset();
		arrow.moveTo(cx, cy);
		arrow.lineTo(cx, cy + 15 * s);
		arrow.lineTo(cx + 4 * s, cy + 11.5f * s);
		arrow.lineTo(cx + 7 * s, cy + 17.5f * s);
		arrow.lineTo(cx + 9.5f * s, cy + 16.3f * s);
		arrow.lineTo(cx + 6.6f * s, cy + 10.5f * s);
		arrow.lineTo(cx + 11 * s, cy + 10.5f * s);
		arrow.close();
		Paint p = host.fill;
		p.setStyle(Paint.Style.FILL);
		p.setColor(0xFFFFFFFF);
		c.drawPath(arrow, p);
		p.setStyle(Paint.Style.STROKE);
		p.setStrokeWidth(1.2f);
		p.setColor(0xFF000000);
		c.drawPath(arrow, p);
		p.setStyle(Paint.Style.FILL);
	}

	@Override
	public boolean onKey(int key, char ch) {
		if (web == null) return super.onKey(key, ch);
		switch (key) {
			case K_UP: move(0, -1); return true;
			case K_DOWN: move(0, 1); return true;
			case K_LEFT: move(-1, 0); return true;
			case K_RIGHT: move(1, 0); return true;
			case K_OK: click(); return true;
			case K_SOFT_L: host.push(options()); return true;
			case K_SOFT_R:
			case K_BACK:
				if (web.canGoBack()) web.goBack();
				else host.pop();
				return true;
			case K_DIGIT:
				switch (ch) {
					case '2': web.pageUp(false); return true;
					case '8': web.pageDown(false); return true;
					case '4': if (web.canGoBack()) web.goBack(); return true;
					case '6': if (web.canGoForward()) web.goForward(); return true;
					case '5': click(); return true;
					case '0': askAddress(); return true;
					case '1': web.zoomOut(); return true;
					case '3': web.zoomIn(); return true;
					case '*': web.reload(); return true;
					case '#': host.push(bookmarks()); return true;
				}
				return true;
		}
		return super.onKey(key, ch);
	}

	/** Moves the arrow, speeding up while the key is held; scrolls at the edges. */
	private void move(int dx, int dy) {
		long now = SystemClock.uptimeMillis();
		speed = now - lastMove < 180 ? Math.min(16, speed + 2) : 4;
		lastMove = now;
		float nx = cx + dx * speed, ny = cy + dy * speed;
		float scale = host.scale();
		if (ny < top + 2) {
			web.scrollBy(0, (int) ((ny - top - 2) * scale * 2));
			ny = top + 2;
		} else if (ny > bottom - 4) {
			web.scrollBy(0, (int) ((ny - bottom + 4) * scale * 2));
			ny = bottom - 4;
		}
		if (nx < 1) {
			web.scrollBy((int) ((nx - 1) * scale * 2), 0);
			nx = 1;
		} else if (nx > w - 4) {
			web.scrollBy((int) ((nx - w + 4) * scale * 2), 0);
			nx = w - 4;
		}
		cx = nx;
		cy = ny;
	}

	/** Taps the page under the arrow, then offers keypad typing if a text box got focus. */
	private void click() {
		float scale = host.scale();
		float x = cx * scale, y = (cy - top) * scale;
		long t = SystemClock.uptimeMillis();
		MotionEvent down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0);
		MotionEvent up = MotionEvent.obtain(t, t + 60, MotionEvent.ACTION_UP, x, y, 0);
		web.dispatchTouchEvent(down);
		web.dispatchTouchEvent(up);
		down.recycle();
		up.recycle();
		web.postDelayed(this::checkTextBox, 350);
	}

	private static final String FOCUSED_TEXT =
			"(function(){var e=document.activeElement;if(!e)return null;var t=(e.type||'').toLowerCase();"
					+ "if(e.isContentEditable)return e.innerText;"
					+ "if(e.tagName=='TEXTAREA'||(e.tagName=='INPUT'&&['text','search','email','url','tel','number','password',''].indexOf(t)>=0))"
					+ "return e.value||'';return null;})()";

	private void checkTextBox() {
		if (host.top() != this) return;
		web.evaluateJavascript(FOCUSED_TEXT, v -> {
			if (v == null || "null".equals(v)) return;
			String current = unquote(v);
			host.push(new TextInputScreen(host, "Type text", current, TextInputScreen.MODE_SENTENCE, 2000, "Go",
					text -> fillTextBox(text)));
		});
	}

	/** Puts the typed text into the focused box and presses Enter / submits single-line fields. */
	private void fillTextBox(String text) {
		String js = "(function(v){var e=document.activeElement;if(!e)return;"
				+ "if(e.isContentEditable){e.innerText=v;}else{"
				+ "var d=Object.getOwnPropertyDescriptor(Object.getPrototypeOf(e),'value');"
				+ "if(d&&d.set)d.set.call(e,v);else e.value=v;}"
				+ "e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}));"
				+ "if(e.tagName=='INPUT'){['keydown','keypress','keyup'].forEach(function(k){"
				+ "e.dispatchEvent(new KeyboardEvent(k,{key:'Enter',code:'Enter',keyCode:13,which:13,bubbles:true}));});"
				+ "if(e.form){if(e.form.requestSubmit)e.form.requestSubmit();else e.form.submit();}}})(" + quote(text) + ")";
		web.evaluateJavascript(js, null);
	}

	static String quote(String s) {
		StringBuilder b = new StringBuilder("\"");
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			switch (c) {
				case '"': b.append("\\\""); break;
				case '\\': b.append("\\\\"); break;
				case '\n': b.append("\\n"); break;
				case '\r': break;
				default:
					if (c < 0x20 || c == 0x2028 || c == 0x2029) b.append(String.format("\\u%04x", (int) c));
					else b.append(c);
			}
		}
		return b.append('"').toString();
	}

	static String unquote(String json) {
		if (json.length() < 2 || json.charAt(0) != '"') return json;
		StringBuilder b = new StringBuilder();
		for (int i = 1; i < json.length() - 1; i++) {
			char c = json.charAt(i);
			if (c == '\\' && i + 1 < json.length() - 1) {
				char n = json.charAt(++i);
				switch (n) {
					case 'n': b.append('\n'); break;
					case 't': b.append('\t'); break;
					case 'u':
						if (i + 4 < json.length()) {
							b.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
							i += 4;
						}
						break;
					default: b.append(n);
				}
			} else {
				b.append(c);
			}
		}
		return b.toString();
	}

	// ------------------------------------------------------------------ address bar, menu, bookmarks

	private void askAddress() {
		String cur = web.getUrl() == null ? "" : web.getUrl();
		host.push(new TextInputScreen(host, "Go to", cur, TextInputScreen.MODE_LOWER, 2000, "Go",
				text -> navigate(host, toUrl(text))));
	}

	static String toUrl(String t) {
		t = t.trim();
		boolean looksLikeUrl = !t.contains(" ") && (t.contains(".") || t.startsWith("localhost"));
		if (t.startsWith("http://") || t.startsWith("https://")) return t;
		if (looksLikeUrl) return "https://" + t;
		return "https://www.google.com/search?q=" + Uri.encode(t);
	}

	private ListScreen options() {
		return new ListScreen(host, "Browser", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			out.add(new ListScreen.Item("Go to address / search", Icons.WEB, () -> {
				host.pop();
				askAddress();
			}).sub("Key 0"));
			out.add(new ListScreen.Item("Bookmarks", Icons.FAVS, () -> {
				host.pop();
				host.push(bookmarks());
			}).sub("Key #"));
			if (!onStartPage()) {
				out.add(new ListScreen.Item("Bookmark this page", Icons.PLUS, () -> {
					host.prefs.addBookmark(title, web.getUrl());
					host.notice("Bookmarked");
					host.pop();
				}));
			}
			out.add(new ListScreen.Item("Back", Icons.HOME, () -> {
				host.pop();
				if (web.canGoBack()) web.goBack();
			}).sub("Key 4"));
			out.add(new ListScreen.Item("Forward", Icons.HOME, () -> {
				host.pop();
				if (web.canGoForward()) web.goForward();
			}).sub("Key 6"));
			out.add(new ListScreen.Item("Reload", Icons.CLOCK, () -> {
				host.pop();
				web.reload();
			}).sub("Key *"));
			out.add(new ListScreen.Item("Home page", Icons.HOME, () -> {
				host.pop();
				navigate(host, host.prefs.browserHome());
			}));
			if (onStartPage()) {
				if (!StartPage.KEY.equals(host.prefs.browserHome())) {
					out.add(new ListScreen.Item("Use start page as home", Icons.SETTINGS, () -> {
						host.prefs.setBrowserHome(StartPage.KEY);
						host.notice("Home page set");
						host.pop();
					}));
				}
			} else {
				out.add(new ListScreen.Item("Set as home page", Icons.SETTINGS, () -> {
					host.prefs.setBrowserHome(web.getUrl());
					host.notice("Home page set");
					host.pop();
				}));
			}
			out.add(new ListScreen.Item("Zoom in / out", Icons.INFO, () -> host.pop()).sub("Keys 3 and 1"));
			out.add(new ListScreen.Item("Open in phone's browser", Icons.APPS, () -> {
				host.pop();
				if (web.getUrl() != null) Menus.launchAny(host, new Intent(Intent.ACTION_VIEW, Uri.parse(web.getUrl())));
			}));
			out.add(new ListScreen.Item("Exit browser", Icons.BACKSPACE, () -> {
				host.pop();
				host.pop();
			}));
			return out;
		});
	}

	private ListScreen bookmarks() {
		return new ListScreen(host, "Bookmarks", () -> {
			List<ListScreen.Item> out = new ArrayList<>();
			for (final String[] b : host.prefs.bookmarks()) {
				out.add(new ListScreen.Item(b[0], Icons.FAVS, () -> {
					host.pop();
					navigate(host, b[1]);
				}).sub(b[1]).options(() -> {
					host.prefs.removeBookmark(b[1]);
					host.notice("Bookmark removed");
					host.refreshAll();
				}));
			}
			return out;
		}).emptyText("No bookmarks yet");
	}
}
