package de.ubuntix.android.birthdayreminder.util;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.view.Window;

import com.google.android.material.transition.platform.MaterialSharedAxis;

/**
 * Material "shared axis" motion between the screens: the new screen slides
 * in from the side, going back slides it out again.
 */
public final class Transitions {

	private Transitions() {
	}

	/**
	 * Call before super.onCreate().
	 */
	public static void setup(Activity activity) {
		Window window = activity.getWindow();
		window.requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS);
		window.setEnterTransition(new MaterialSharedAxis(MaterialSharedAxis.X, true));
		window.setExitTransition(new MaterialSharedAxis(MaterialSharedAxis.X, true));
		window.setReenterTransition(new MaterialSharedAxis(MaterialSharedAxis.X, false));
		window.setReturnTransition(new MaterialSharedAxis(MaterialSharedAxis.X, false));
	}

	public static void start(Activity activity, Intent intent) {
		activity.startActivity(intent, ActivityOptions.makeSceneTransitionAnimation(activity).toBundle());
	}
}
