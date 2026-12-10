package de.ubuntix.android.birthdayreminder;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.DynamicColorsOptions;

import de.ubuntix.android.birthdayreminder.database.Preferences;

public class BirthdayApp extends Application {

	/**
	 * The id must never change: Android keeps the user's channel settings
	 * (sound, importance) under it. It is the former value of
	 * BirthdayReminder.class.getName().
	 */
	public static final String CHANNEL_ID = "de.ubuntix.android.birthdayreminder.BirthdayReminder";

	@Override
	public void onCreate() {
		super.onCreate();

		// Material You: use the system colors on Android 12+, unless switched off
		DynamicColors.applyToActivitiesIfAvailable(this, new DynamicColorsOptions.Builder()
				.setPrecondition((activity, theme) -> Preferences.getInstance(activity).getDynamicColors())
				.build());

		createNotificationChannel();
	}

	private void createNotificationChannel() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
			return;
		}

		NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
				getString(R.string.notificationChannelName), NotificationManager.IMPORTANCE_HIGH);
		channel.setDescription(getString(R.string.notificationDescription));

		// also updates name and description of an existing channel (e.g. new language)
		getSystemService(NotificationManager.class).createNotificationChannel(channel);
	}
}
