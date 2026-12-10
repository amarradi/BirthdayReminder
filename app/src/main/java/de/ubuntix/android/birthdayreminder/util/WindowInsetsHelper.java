package de.ubuntix.android.birthdayreminder.util;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * The activities are drawn edge-to-edge. The app bars handle the status bar
 * (fitsSystemWindows), this helper keeps scrolling content clear of the
 * navigation bar and display cutouts.
 */
public final class WindowInsetsHelper {

	private WindowInsetsHelper() {
	}

	public static void padForSystemBars(View view) {
		final int left = view.getPaddingLeft();
		final int right = view.getPaddingRight();
		final int bottom = view.getPaddingBottom();

		ViewCompat.setOnApplyWindowInsetsListener(view, (v, windowInsets) -> {
			Insets insets = windowInsets.getInsets(
					WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
			v.setPadding(left + insets.left, v.getPaddingTop(), right + insets.right, bottom + insets.bottom);
			return windowInsets;
		});
	}
}
