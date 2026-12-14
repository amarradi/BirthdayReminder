package de.ubuntix.android.birthdayreminder.util;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.StringRes;

import com.google.android.material.snackbar.Snackbar;

/**
 * Short messages to the user: a Material 3 snackbar at the bottom of the
 * screen, or a toast if there is no activity to show it in.
 */
public final class Messages {

	private Messages() {
	}

	public static void show(Context context, @StringRes int message) {
		Activity activity = findActivity(context);
		View root = activity != null ? activity.findViewById(android.R.id.content) : null;
		if (root != null) {
			Snackbar.make(root, message, Snackbar.LENGTH_LONG).show();
		} else {
			Toast.makeText(context, message, Toast.LENGTH_LONG).show();
		}
	}

	private static Activity findActivity(Context context) {
		while (context instanceof ContextWrapper) {
			if (context instanceof Activity) {
				return (Activity) context;
			}
			context = ((ContextWrapper) context).getBaseContext();
		}
		return null;
	}
}
