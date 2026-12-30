package com.git.amarradi.birthdayreminder;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import java.util.Arrays;

import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.DynamicColorsOptions;

import com.git.amarradi.birthdayreminder.database.Preferences;

public class BirthdayApp extends Application {

	/**
	 * The id must never change: Android keeps the user's channel settings
	 * (sound, importance) under it. It is the former value of
	 * BirthdayReminder.class.getName().
	 */
	public static final String CHANNEL_ID = "com.git.amarradi.birthdayreminder.BirthdayReminder";

	/**
	 * Channel for the notification of each birthday today, so that sound and
	 * importance can be set apart from the upcoming birthdays. Must never
	 * change either.
	 */
	public static final String CHANNEL_TODAY_ID = "birthdayToday";

	@Override
	public void onCreate() {
		super.onCreate();

		// light or dark as chosen in the settings, before any activity is created
		AppCompatDelegate.setDefaultNightMode(Preferences.getInstance(this).getNightMode());

		// Material You: use the system colors on Android 12+, if switched on in the settings
		DynamicColors.applyToActivitiesIfAvailable(this, new DynamicColorsOptions.Builder()
				.setPrecondition((activity, theme) -> Preferences.getInstance(activity).getDynamicColors())
				.build());

		createNotificationChannel();
	}

	private void createNotificationChannel() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
			return;
		}

		NotificationChannel today = new NotificationChannel(CHANNEL_TODAY_ID,
				getString(R.string.notificationChannelToday), NotificationManager.IMPORTANCE_HIGH);
		today.setDescription(getString(R.string.notificationDescriptionToday));

		NotificationChannel upcoming = new NotificationChannel(CHANNEL_ID,
				getString(R.string.notificationChannelName), NotificationManager.IMPORTANCE_HIGH);
		upcoming.setDescription(getString(R.string.notificationDescription));

		// also updates name and description of existing channels (e.g. new language)
		getSystemService(NotificationManager.class).createNotificationChannels(Arrays.asList(today, upcoming));
	}
}
