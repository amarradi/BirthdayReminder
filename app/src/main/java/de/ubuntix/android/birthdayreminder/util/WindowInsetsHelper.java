package de.ubuntix.android.birthdayreminder.util;

import android.app.Activity;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Since targetSdk 35 every activity is drawn edge-to-edge. The framework
 * action bar already keeps clear of the status bar, but the content would
 * slide below the navigation bar (and a display cutout in landscape).
 */
public final class WindowInsetsHelper {

	private WindowInsetsHelper() {
	}

	public static void applySystemBarPadding(Activity activity) {
		View content = activity.findViewById(android.R.id.content);
		ViewCompat.setOnApplyWindowInsetsListener(content, (view, windowInsets) -> {
			Insets insets = windowInsets.getInsets(
					WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
			// top is handled by the action bar
			view.setPadding(insets.left, 0, insets.right, insets.bottom);
			return windowInsets;
		});
	}
}
