package de.ubuntix.android.birthdayreminder.database;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

public class Preferences {

	// preference keys, also used in res/xml/preferences.xml
	public static final String UPDATE_TIME = "updateTime";
	public static final String HIDE_NOTIFICATION_AFTER_CONFIRMATION = "hideNotificationAfterConfirmation";
	public static final String DAYS_BEFORE_REMINDER = "daysBeforeReminder";
	public static final String ACTIVATE_SERVICE = "activateService";
	public static final String DYNAMIC_COLORS = "dynamicColors";
	public static final String SHOW_UNKNOWN = "showUnknown";
	public static final String PAST_DAYS = "pastDays";

	public static final int MAX_DAYS_BEFORE_REMINDER = 365;
	private static final String DEFAULT_DAYS_BEFORE_REMINDER = "3";
	private static final String DEFAULT_UPDATE_TIME = "09:00";

	// singleton
	private static Preferences instance = null;

	private final SharedPreferences sharedPreferences;

	private Preferences(Context context) {
		this.sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
	}

	public static synchronized Preferences getInstance(Context context) {
		if (instance == null) {
			// application context: the singleton must not keep an activity alive
			instance = new Preferences(context.getApplicationContext());
		}
		return instance;
	}

	public boolean getActivateService() {
		return this.sharedPreferences.getBoolean(ACTIVATE_SERVICE, true);
	}

	public int getDaysBeforeReminder() {
		String value = this.sharedPreferences.getString(DAYS_BEFORE_REMINDER, DEFAULT_DAYS_BEFORE_REMINDER);
		Integer days = parseDaysBeforeReminder(value);
		return days != null ? days : Integer.parseInt(DEFAULT_DAYS_BEFORE_REMINDER);
	}

	/**
	 * @return the number of days, or null if the value is no valid number of days
	 */
	public static Integer parseDaysBeforeReminder(String value) {
		try {
			int days = Integer.parseInt(value.trim());
			return days >= 0 && days <= MAX_DAYS_BEFORE_REMINDER ? days : null;
		} catch (NumberFormatException | NullPointerException e) {
			return null;
		}
	}

	/**
	 * How many days back the "recent birthdays" sheet looks.
	 */
	public int getPastDays() {
		return this.sharedPreferences.getInt(PAST_DAYS, 7);
	}

	public void setPastDays(int days) {
		this.sharedPreferences.edit().putInt(PAST_DAYS, days).apply();
	}

	public boolean getShowUnknown() {
		return this.sharedPreferences.getBoolean(SHOW_UNKNOWN, true);
	}

	public boolean getDynamicColors() {
		return this.sharedPreferences.getBoolean(DYNAMIC_COLORS, true);
	}

	public boolean getHideNotificationAfterConfirmation() {
		return this.sharedPreferences.getBoolean(HIDE_NOTIFICATION_AFTER_CONFIRMATION, false);
	}

	public int getUpdateHour() {
		return getUpdateTimePart(0, 9);
	}

	public int getUpdateMinute() {
		return getUpdateTimePart(1, 0);
	}

	public void setUpdateTime(int hour, int minute) {
		this.sharedPreferences.edit()
				.putString(UPDATE_TIME, String.format(java.util.Locale.ROOT, "%02d:%02d", hour, minute))
				.apply();
	}

	private int getUpdateTimePart(int index, int fallback) {
		// stored as "HH:mm" (format of all previous versions)
		String time = this.sharedPreferences.getString(UPDATE_TIME, DEFAULT_UPDATE_TIME);
		try {
			return Integer.parseInt(time.split(":")[index]);
		} catch (RuntimeException e) {
			return fallback;
		}
	}
}
