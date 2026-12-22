package de.ubuntix.android.birthdayreminder.database;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;

public class Preferences {

	// preference keys, also used in res/xml/preferences.xml
	/** time of the notification for each birthday today */
	public static final String UPDATE_TIME = "updateTime";
	/** time of the notification for the upcoming birthdays */
	public static final String UPCOMING_TIME = "upcomingTime";
	public static final String HIDE_NOTIFICATION_AFTER_CONFIRMATION = "hideNotificationAfterConfirmation";
	public static final String DAYS_BEFORE_REMINDER = "daysBeforeReminder";
	public static final String ACTIVATE_SERVICE = "activateService";
	public static final String DYNAMIC_COLORS = "dynamicColors";
	/** light, dark or as the system: one of res/values/arrays.xml theme_values */
	public static final String THEME = "theme";
	public static final String PAST_DAYS = "pastDays";
	public static final String NOTIFY_TODAY = "notifyToday";
	public static final String NOTIFY_UPCOMING = "notifyUpcoming";
	// internal, not shown in the settings
	private static final String LAST_REMINDER_DAY = "lastReminderDay";
	private static final String LAST_UPCOMING_DAY = "lastUpcomingDay";

	public static final int MAX_DAYS_BEFORE_REMINDER = 365;
	private static final String DEFAULT_DAYS_BEFORE_REMINDER = "3";
	private static final String DEFAULT_UPDATE_TIME = "09:00";
	private static final String DEFAULT_UPCOMING_TIME = "20:00";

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

	/**
	 * A notification of its own for each birthday today.
	 */
	public boolean getNotifyToday() {
		return this.sharedPreferences.getBoolean(NOTIFY_TODAY, true);
	}

	/**
	 * One notification for the birthdays of the next days.
	 */
	public boolean getNotifyUpcoming() {
		return this.sharedPreferences.getBoolean(NOTIFY_UPCOMING, true);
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

	public boolean getDynamicColors() {
		return this.sharedPreferences.getBoolean(DYNAMIC_COLORS, true);
	}

	/**
	 * @return the night mode for {@link AppCompatDelegate#setDefaultNightMode(int)}
	 */
	public int getNightMode() {
		return toNightMode(this.sharedPreferences.getString(THEME, null));
	}

	public static int toNightMode(String theme) {
		if ("light".equals(theme)) {
			return AppCompatDelegate.MODE_NIGHT_NO;
		}
		if ("dark".equals(theme)) {
			return AppCompatDelegate.MODE_NIGHT_YES;
		}
		return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
	}

	public boolean getHideNotificationAfterConfirmation() {
		return this.sharedPreferences.getBoolean(HIDE_NOTIFICATION_AFTER_CONFIRMATION, false);
	}

	/**
	 * @param upcoming the time of the notification for the upcoming
	 *            birthdays, else for the birthdays today
	 */
	public int getHour(boolean upcoming) {
		return getTimePart(upcoming, 0);
	}

	public int getMinute(boolean upcoming) {
		return getTimePart(upcoming, 1);
	}

	public void setTime(boolean upcoming, int hour, int minute) {
		this.sharedPreferences.edit()
				.putString(upcoming ? UPCOMING_TIME : UPDATE_TIME,
						String.format(java.util.Locale.ROOT, "%02d:%02d", hour, minute))
				.apply();
	}

	/**
	 * @return the day ("yyyy-MM-dd") of the last daily reminder of this
	 *         kind, or null if there was none yet
	 */
	public String getLastReminderDay(boolean upcoming) {
		return this.sharedPreferences.getString(upcoming ? LAST_UPCOMING_DAY : LAST_REMINDER_DAY, null);
	}

	public void setLastReminderDay(boolean upcoming, String day) {
		this.sharedPreferences.edit().putString(upcoming ? LAST_UPCOMING_DAY : LAST_REMINDER_DAY, day).apply();
	}

	private int getTimePart(boolean upcoming, int index) {
		// stored as "HH:mm" (format of all previous versions)
		String fallback = upcoming ? DEFAULT_UPCOMING_TIME : DEFAULT_UPDATE_TIME;
		String time = this.sharedPreferences.getString(upcoming ? UPCOMING_TIME : UPDATE_TIME, fallback);
		try {
			return Integer.parseInt(time.split(":")[index]);
		} catch (RuntimeException e) {
			return Integer.parseInt(fallback.split(":")[index]);
		}
	}
}
