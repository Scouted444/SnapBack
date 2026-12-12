package com.scouted444.snapback;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.Window;
import android.view.WindowManager;

import java.io.InputStream;

/** Home-screen activity. All UI lives in {@link RazrView}; this class wires up the phone. */
public final class RazrActivity extends Activity {
	private static final int REQ_JAR = 41, REQ_WALL = 42, REQ_SKIN = 43;
	private static boolean startedOnce;
	private static final int REQ_PERMS = 50;
	private Runnable afterPerms;

	/**
	 * Runs {@code then} once every permission is granted, asking the user first if
	 * needed. If they say no, shows a notice and does nothing.
	 */
	public void withPermissions(String[] perms, Runnable then) {
		if (Build.VERSION.SDK_INT < 23) {
			then.run();
			return;
		}
		java.util.List<String> missing = new java.util.ArrayList<>();
		for (String p : perms) {
			if (checkSelfPermission(p) != android.content.pm.PackageManager.PERMISSION_GRANTED) missing.add(p);
		}
		if (missing.isEmpty()) {
			then.run();
			return;
		}
		afterPerms = then;
		requestPermissions(missing.toArray(new String[0]), REQ_PERMS);
	}

	public boolean hasPermission(String p) {
		return Build.VERSION.SDK_INT < 23
				|| checkSelfPermission(p) == android.content.pm.PackageManager.PERMISSION_GRANTED;
	}

	@Override
	public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
		super.onRequestPermissionsResult(req, perms, results);
		if (req != REQ_PERMS) return;
		boolean all = results.length > 0;
		for (int r : results) all &= r == android.content.pm.PackageManager.PERMISSION_GRANTED;
		Runnable r = afterPerms;
		afterPerms = null;
		if (all && r != null) r.run();
		else view.notice("Permission needed");
	}

	private RazrView view;
	private android.widget.FrameLayout root;
	private android.webkit.WebView web;

	/** Puts the browser's WebView under the launcher (called once, on first use). */
	public void attachBrowser(android.webkit.WebView w) {
		web = w;
		web.setVisibility(View.GONE);
		root.addView(web, 0, new android.widget.FrameLayout.LayoutParams(-1, -1));
		onStackChanged();
	}

	/** Shows the web page only while the browser screen is on top, sized to its content area. */
	public void onStackChanged() {
		if (web == null || view == null) return;
		boolean show = view.top().showsWebView();
		android.widget.FrameLayout.LayoutParams lp = (android.widget.FrameLayout.LayoutParams) web.getLayoutParams();
		int t = view.contentTopPx(), b = view.contentBottomInsetPx();
		if (lp.topMargin != t || lp.bottomMargin != b) {
			lp.topMargin = t;
			lp.bottomMargin = b;
			web.setLayoutParams(lp);
		}
		web.setVisibility(show ? View.VISIBLE : View.GONE);
		if (show) web.onResume();
	}

	private final BroadcastReceiver receiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context c, Intent i) {
			if (Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) {
				readBattery(i);
			} else {
				readSignal();
				view.refreshAll();
			}
			view.invalidate();
		}
	};

	@Override
	protected void onCreate(Bundle state) {
		super.onCreate(state);
		requestWindowFeature(Window.FEATURE_NO_TITLE);
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
		if (Build.VERSION.SDK_INT >= 28) {
			// draw over a display cutout too, so no black strip is left at the top
			getWindow().getAttributes().layoutInDisplayCutoutMode =
					WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
		}
		view = new RazrView(this);
		root = new android.widget.FrameLayout(this);
		root.addView(view, new android.widget.FrameLayout.LayoutParams(-1, -1));
		setContentView(root);
		view.requestFocus();
		view.apps.reload(list -> view.refreshAll());
		loadWallpaper();
		loadSkin(!startedOnce);
		startedOnce = true;
	}

	private void loadSkin(final boolean playStartup) {
		new Thread(() -> {
			Skin.load(this);
			runOnUiThread(() -> {
				view.applySkin();
				if (playStartup) Skin.playStartup();
			});
		}, "razr-skin").start();
	}

	public void pickSkin() {
		Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
		i.addCategory(Intent.CATEGORY_OPENABLE);
		i.setType("*/*");
		try {
			startActivityForResult(i, REQ_SKIN);
		} catch (Exception e) {
			view.notice("Copy files to Android/data/" + getPackageName() + "/files/skin");
		}
	}

	@Override
	protected void onResume() {
		super.onResume();
		hideSystemBars();
		IntentFilter f = new IntentFilter();
		f.addAction(Intent.ACTION_TIME_TICK);
		f.addAction(Intent.ACTION_TIME_CHANGED);
		f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
		f.addAction(Intent.ACTION_BATTERY_CHANGED);
		Intent sticky;
		if (Build.VERSION.SDK_INT >= 33) {
			sticky = registerReceiver(receiver, f, Context.RECEIVER_EXPORTED);
		} else {
			sticky = registerReceiver(receiver, f);
		}
		if (sticky != null) readBattery(sticky);
		registerPackageWatcher();
		readSignal();
		view.refreshAll();
	}

	@Override
	protected void onPause() {
		super.onPause();
		if (web != null) web.onPause();
		try { unregisterReceiver(receiver); } catch (Exception ignored) {}
		try { unregisterReceiver(packages); } catch (Exception ignored) {}
	}

	@Override
	protected void onDestroy() {
		view.release();
		super.onDestroy();
	}

	// app installs/removals change the app list
	private final BroadcastReceiver packages = new BroadcastReceiver() {
		@Override
		public void onReceive(Context c, Intent i) {
			view.apps.reload(list -> view.refreshAll());
		}
	};

	private void registerPackageWatcher() {
		IntentFilter f = new IntentFilter();
		f.addAction(Intent.ACTION_PACKAGE_ADDED);
		f.addAction(Intent.ACTION_PACKAGE_REMOVED);
		f.addAction(Intent.ACTION_PACKAGE_CHANGED);
		f.addDataScheme("package");
		if (Build.VERSION.SDK_INT >= 33) {
			registerReceiver(packages, f, Context.RECEIVER_EXPORTED);
		} else {
			registerReceiver(packages, f);
		}
		// catch changes made while we were paused
		view.apps.reload(list -> view.refreshAll());
	}

	@Override
	protected void onNewIntent(Intent intent) {
		super.onNewIntent(intent);
		// Home key pressed while we're already in front: go back to the idle screen.
		if (Intent.ACTION_MAIN.equals(intent.getAction())) view.home();
	}

	@Override
	public void onBackPressed() {
		// handled as a key in dispatchKeyEvent; never leave the home screen
	}

	/** Hides both the status bar and the bottom navigation bar ("Back" bar) for good. */
	@SuppressWarnings("deprecation")
	private void hideSystemBars() {
		View d = getWindow().getDecorView();
		if (Build.VERSION.SDK_INT >= 30) {
			getWindow().setDecorFitsSystemWindows(false);
			WindowInsetsController c = d.getWindowInsetsController();
			if (c != null) {
				c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
				c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
			}
		}
		d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
				| View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
				| View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
				| View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
				| View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
				| View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
	}

	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		// dialogs and the volume panel can bring the bars back; hide them again
		if (hasFocus) hideSystemBars();
	}

	// ------------------------------------------------------------------ keypad

	@Override
	public boolean dispatchKeyEvent(KeyEvent e) {
		int code = e.getKeyCode();
		int k = mapKey(code);
		if (k == 0) return super.dispatchKeyEvent(e);
		if (e.getAction() == KeyEvent.ACTION_DOWN) {
			char ch = '\0';
			if (k == Screen.K_DIGIT) {
				if (code >= KeyEvent.KEYCODE_0 && code <= KeyEvent.KEYCODE_9) ch = (char) ('0' + code - KeyEvent.KEYCODE_0);
				else if (code == KeyEvent.KEYCODE_STAR) ch = '*';
				else if (code == KeyEvent.KEYCODE_POUND) ch = '#';
			}
			// long-press 0..9 on the idle screen repeats are ignored
			if (e.getRepeatCount() > 0 && k != Screen.K_UP && k != Screen.K_DOWN
					&& k != Screen.K_LEFT && k != Screen.K_RIGHT && k != Screen.K_DEL) {
				return true;
			}
			view.key(k, ch);
		}
		return true;
	}

	private static int mapKey(int code) {
		switch (code) {
			case KeyEvent.KEYCODE_DPAD_UP: return Screen.K_UP;
			case KeyEvent.KEYCODE_DPAD_DOWN: return Screen.K_DOWN;
			case KeyEvent.KEYCODE_DPAD_LEFT: return Screen.K_LEFT;
			case KeyEvent.KEYCODE_DPAD_RIGHT: return Screen.K_RIGHT;
			case KeyEvent.KEYCODE_DPAD_CENTER:
			case KeyEvent.KEYCODE_ENTER:
			case KeyEvent.KEYCODE_NUMPAD_ENTER:
				return Screen.K_OK;
			case KeyEvent.KEYCODE_SOFT_LEFT:
			case KeyEvent.KEYCODE_MENU:
				return Screen.K_SOFT_L;
			case KeyEvent.KEYCODE_SOFT_RIGHT:
				return Screen.K_SOFT_R;
			case KeyEvent.KEYCODE_BACK:
				return Screen.K_BACK;
			case KeyEvent.KEYCODE_DEL:
			case KeyEvent.KEYCODE_CLEAR:
				return Screen.K_DEL;
			case KeyEvent.KEYCODE_CALL:
				return Screen.K_CALL;
			case KeyEvent.KEYCODE_0: case KeyEvent.KEYCODE_1: case KeyEvent.KEYCODE_2:
			case KeyEvent.KEYCODE_3: case KeyEvent.KEYCODE_4: case KeyEvent.KEYCODE_5:
			case KeyEvent.KEYCODE_6: case KeyEvent.KEYCODE_7: case KeyEvent.KEYCODE_8:
			case KeyEvent.KEYCODE_9: case KeyEvent.KEYCODE_STAR: case KeyEvent.KEYCODE_POUND:
				return Screen.K_DIGIT;
			default:
				return 0;
		}
	}

	// ------------------------------------------------------------------ status info

	private void readBattery(Intent i) {
		int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
		int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
		if (level >= 0 && scale > 0) view.battery = level * 100 / scale;
		int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
		view.charging = status == BatteryManager.BATTERY_STATUS_CHARGING
				|| status == BatteryManager.BATTERY_STATUS_FULL;
	}

	private void readSignal() {
		try {
			TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
			if (tm == null) return;
			String name = tm.getNetworkOperatorName();
			if (tm.getSimState() == TelephonyManager.SIM_STATE_ABSENT) name = "Insert SIM";
			view.carrier = name == null ? "" : name;
			if (Build.VERSION.SDK_INT >= 28) {
				SignalStrength ss = tm.getSignalStrength();
				view.signal = ss == null ? -1 : ss.getLevel();
			} else {
				view.signal = tm.getSimState() == TelephonyManager.SIM_STATE_READY ? 4 : -1;
			}
		} catch (Throwable ignored) {
		}
	}

	// ------------------------------------------------------------------ pickers

	public void pickJar() {
		Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
		i.addCategory(Intent.CATEGORY_OPENABLE);
		i.setType("*/*");
		try {
			startActivityForResult(i, REQ_JAR);
		} catch (Exception e) {
			try {
				Intent g = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
				startActivityForResult(g, REQ_JAR);
			} catch (Exception e2) {
				// no system file picker on this phone: the emulator has its own
				view.notice("Opening emulator…");
				JavaGames.openManager(this);
			}
		}
	}

	public void pickWallpaper() {
		Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
		i.addCategory(Intent.CATEGORY_OPENABLE);
		i.setType("image/*");
		try {
			startActivityForResult(i, REQ_WALL);
		} catch (Exception e) {
			view.notice("No picture picker");
		}
	}

	public void clearWallpaperPhoto() {
		view.prefs.setWallpaperUri(null);
		view.setWallpaper(null);
	}

	@Override
	protected void onActivityResult(int req, int res, Intent data) {
		super.onActivityResult(req, res, data);
		if (res != RESULT_OK || data == null || data.getData() == null) return;
		Uri uri = data.getData();
		if (req == REQ_JAR) {
			try {
				JavaGames.install(this, uri);
			} catch (Exception e) {
				view.notice("Couldn't install");
			}
		} else if (req == REQ_SKIN) {
			view.notice("Importing skin\u2026");
			new Thread(() -> {
				String msg;
				try {
					int n = Skin.importZip(this, uri);
					if (n > 0) view.prefs.setSkinId("custom");
					msg = n == 0 ? "No files in that zip" : "Skin loaded (" + n + " files)";
				} catch (Exception e) {
					msg = "Not a valid skin zip";
				}
				final String m = msg;
				runOnUiThread(() -> {
					view.applySkin();
					view.notice(m);
				});
			}, "razr-skin-import").start();
		} else if (req == REQ_WALL) {
			try {
				getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
			} catch (Exception ignored) {
			}
			view.prefs.setWallpaperUri(uri.toString());
			loadWallpaper();
		}
	}

	private void loadWallpaper() {
		String s = view.prefs.wallpaperUri();
		if (s == null) {
			view.setWallpaper(null);
			return;
		}
		final Uri uri = Uri.parse(s);
		final int target = Math.max(getResources().getDisplayMetrics().widthPixels,
				getResources().getDisplayMetrics().heightPixels);
		new Thread(() -> {
			Bitmap b = null;
			try {
				BitmapFactory.Options o = new BitmapFactory.Options();
				o.inJustDecodeBounds = true;
				try (InputStream in = getContentResolver().openInputStream(uri)) {
					BitmapFactory.decodeStream(in, null, o);
				}
				int sample = 1;
				while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= target) sample *= 2;
				BitmapFactory.Options o2 = new BitmapFactory.Options();
				o2.inSampleSize = sample;
				try (InputStream in = getContentResolver().openInputStream(uri)) {
					b = BitmapFactory.decodeStream(in, null, o2);
				}
			} catch (Throwable ignored) {
			}
			final Bitmap fb = b;
			runOnUiThread(() -> {
				if (fb == null) view.notice("Couldn't load picture");
				view.setWallpaper(fb);
			});
		}, "razr-wall").start();
	}
}
