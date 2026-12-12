package com.scouted444.snapback;

import android.graphics.Canvas;

/** One page of the launcher UI. Coordinates are logical pixels (240 wide). */
public abstract class Screen {
	// logical keys, mapped from the phone's keypad in RazrActivity
	public static final int K_UP = 1, K_DOWN = 2, K_LEFT = 3, K_RIGHT = 4, K_OK = 5,
			K_SOFT_L = 6, K_SOFT_R = 7, K_BACK = 8, K_CALL = 9, K_DIGIT = 10, K_DEL = 11;

	protected final RazrView host;

	protected Screen(RazrView host) { this.host = host; }

	/** Title shown in the bar under the status bar, or null for none (idle screen). */
	public String title() { return null; }

	public String softLeft() { return ""; }

	public String softCenter() { return ""; }

	public String softRight() { return "Back"; }

	/** Draws the content area between {@code top} and {@code bottom}. */
	public abstract void draw(Canvas c, float w, float top, float bottom);

	/** Handles a key; {@code ch} is the digit/char for K_DIGIT. Returns true if consumed. */
	public boolean onKey(int key, char ch) {
		if (key == K_SOFT_R || key == K_BACK) {
			host.pop();
			return true;
		}
		return false;
	}

	/** Tap inside the content area (logical coordinates). */
	public void onTap(float x, float y, float w, float top, float bottom) {}

	/** Vertical drag inside the content area, in logical pixels. */
	public void onDrag(float dy) {}

	public void onShow() {}

	/** True for the browser: its content area is a hole the web page shows through. */
	public boolean showsWebView() { return false; }

	/** Whether the wallpaper shows through behind this screen. */
	public boolean transparent() { return false; }

	/** Periodic refresh (clock ticks, battery) — redraw is requested by the host. */
	public void onTick() {}
}
