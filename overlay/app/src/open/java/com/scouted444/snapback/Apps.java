package com.scouted444.snapback;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Loads the phone's launchable apps (label + icon) off the UI thread. */
public final class Apps {
	public static final class App {
		public final String label;
		public final ComponentName component;
		public Bitmap icon;

		App(String label, ComponentName component) {
			this.label = label;
			this.component = component;
		}

		public String key() { return component.flattenToShortString(); }
	}

	public interface Listener { void onAppsLoaded(List<App> apps); }

	private final Context context;
	private final Handler main = new Handler(Looper.getMainLooper());
	private volatile List<App> cache = Collections.emptyList();
	private volatile boolean loading;
	private final int iconPx;

	public Apps(Context context, int iconPx) {
		this.context = context.getApplicationContext();
		this.iconPx = Math.max(16, iconPx);
	}

	public List<App> cached() { return cache; }

	public App find(String key) {
		for (App a : cache) {
			if (a.key().equals(key)) return a;
		}
		return null;
	}

	public void reload(final Listener l) {
		if (loading) return;
		loading = true;
		new Thread(() -> {
			List<App> out = new ArrayList<>();
			try {
				PackageManager pm = context.getPackageManager();
				Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
				List<ResolveInfo> list = pm.queryIntentActivities(i, 0);
				String self = context.getPackageName();
				for (ResolveInfo ri : list) {
					if (ri.activityInfo == null) continue;
					if (self.equals(ri.activityInfo.packageName)) continue;
					CharSequence lbl = ri.loadLabel(pm);
					App a = new App(lbl == null ? ri.activityInfo.packageName : lbl.toString(),
							new ComponentName(ri.activityInfo.packageName, ri.activityInfo.name));
					try {
						a.icon = toBitmap(ri.loadIcon(pm));
					} catch (Throwable ignored) {
					}
					out.add(a);
				}
				Collections.sort(out, (x, y) -> x.label.toLowerCase(Locale.ROOT)
						.compareTo(y.label.toLowerCase(Locale.ROOT)));
			} catch (Throwable ignored) {
			}
			cache = out;
			loading = false;
			main.post(() -> { if (l != null) l.onAppsLoaded(out); });
		}, "razr-apps").start();
	}

	private Bitmap toBitmap(Drawable d) {
		if (d == null) return null;
		if (d instanceof BitmapDrawable) {
			Bitmap b = ((BitmapDrawable) d).getBitmap();
			if (b != null) return Bitmap.createScaledBitmap(b, iconPx, iconPx, true);
		}
		Bitmap b = Bitmap.createBitmap(iconPx, iconPx, Bitmap.Config.ARGB_8888);
		Canvas c = new Canvas(b);
		d.setBounds(0, 0, iconPx, iconPx);
		d.draw(c);
		return b;
	}

	public static Intent launchIntent(ComponentName cn) {
		return new Intent(Intent.ACTION_MAIN)
				.addCategory(Intent.CATEGORY_LAUNCHER)
				.setComponent(cn)
				.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
	}
}
