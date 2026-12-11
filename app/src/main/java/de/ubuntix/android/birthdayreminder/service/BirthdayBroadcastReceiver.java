package de.ubuntix.android.birthdayreminder.service;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Typeface;
import android.service.notification.StatusBarNotification;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;


import de.ubuntix.android.birthdayreminder.BirthdayApp;
import de.ubuntix.android.birthdayreminder.BirthdayReminder;
import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.congratulate.Congratulation;
import de.ubuntix.android.birthdayreminder.database.Database;
import de.ubuntix.android.birthdayreminder.database.Preferences;
import de.ubuntix.android.birthdayreminder.model.Contact;
import de.ubuntix.android.birthdayreminder.model.DateOfBirth;
import de.ubuntix.android.birthdayreminder.model.RawContact;
import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.view.NotificationAvatar;
import de.ubuntix.android.birthdayreminder.util.StringUtils;

public class BirthdayBroadcastReceiver extends BroadcastReceiver {

	private static final String TIMED = "timed";
	/** which reminder: the upcoming birthdays, else the birthdays today */
	private static final String UPCOMING = "upcoming";

	private static final Set<String> RESCHEDULE_ACTIONS = new HashSet<String>(Arrays.asList(
			Intent.ACTION_BOOT_COMPLETED,
			Intent.ACTION_MY_PACKAGE_REPLACED,
			Intent.ACTION_TIME_CHANGED,
			Intent.ACTION_TIMEZONE_CHANGED));

	/**
	 * Without the exact alarm permission (Play policy restricts it to alarm
	 * and calendar apps) the shortest allowed window is 10 minutes. This is
	 * much better than the default inexact alarm, which can be an hour late.
	 */
	private static final long ALARM_WINDOW_MILLIS = 10 * 60 * 1000L;

	@Override
	public void onReceive(Context context, Intent intent) {
		// only our own alarm (no action) and the system broadcasts from the manifest
		String action = intent.getAction();
		if (action != null && !RESCHEDULE_ACTIONS.contains(action)) {
			return;
		}

		// respect the "activate reminder" setting, e.g. after a reboot
		if (!Preferences.getInstance(context.getApplicationContext()).getActivateService()) {
			return;
		}

		// no address book on this device (rudimentary Android): stop the daily alarm
		if (!Database.isAddressBookAvailable(context)) {
			stop(context);
			return;
		}

		// permission may have been revoked in the system settings: keep the
		// alarm, the user can grant it again
		boolean canReadContacts = ContextCompat.checkSelfPermission(context,
				Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
		if (intent.getBooleanExtra(TIMED, false)) {
			// an alarm of an older version has no extra: the birthdays today
			boolean upcoming = intent.getBooleanExtra(UPCOMING, false);
			// also without permission: otherwise start() would catch up on
			// today's reminder over and over
			Preferences.getInstance(context.getApplicationContext())
					.setLastReminderDay(upcoming, dayKey(Calendar.getInstance()));
			if (canReadContacts) {
				notifyBirthdays(context, upcoming);
			}
		}

		start(context);
	}

	private static Intent createIntent(Context context, boolean upcoming) {
		return new Intent(context, BirthdayBroadcastReceiver.class)
				.putExtra(TIMED, true)
				.putExtra(UPCOMING, upcoming);
	}

	private static PendingIntent createPendingIntent(Context context, boolean upcoming) {
		// a request code for each kind: the extras do not tell PendingIntents
		// apart. 0 is the one of the single alarm of older versions.
		return PendingIntent.getBroadcast(context, upcoming ? 1 : 0, createIntent(context, upcoming),
				PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
	}

	/**
	 * Schedules both daily reminders: the birthdays today and, at a time of
	 * its own, the upcoming birthdays.
	 */
	public static void start(Context context) {
		Preferences prefs = Preferences.getInstance(context);
		start(context, false, prefs.getNotifyToday());
		start(context, true, prefs.getNotifyUpcoming());
	}

	private static void start(Context context, boolean upcoming, boolean enabled) {
		AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
		PendingIntent pendingIntent = createPendingIntent(context, upcoming);
		if (!enabled) {
			alarmManager.cancel(pendingIntent);
			return;
		}

		Preferences prefs = Preferences.getInstance(context);
		int hour = prefs.getHour(upcoming);
		int minute = prefs.getMinute(upcoming);

		Calendar now = Calendar.getInstance();
		String today = dayKey(now);
		String lastReminderDay = prefs.getLastReminderDay(upcoming);
		if (lastReminderDay == null && reminderTimeToday(now, hour, minute).before(now)) {
			// first start (new install or update from a version without this
			// value): today's reminder may already have been shown
			prefs.setLastReminderDay(upcoming, today);
			lastReminderDay = today;
		}

		Calendar wakeUpCal = nextReminderTime(now, hour, minute, today.equals(lastReminderDay));

		if (!wakeUpCal.after(now)) {
			// today's reminder was missed: show it now instead of an alarm,
			// which may still be up to ALARM_WINDOW_MILLIS late. onReceive()
			// then schedules tomorrow's alarm.
			prefs.setLastReminderDay(upcoming, today);
			context.sendBroadcast(createIntent(context, upcoming));
			return;
		}

		alarmManager.setWindow(AlarmManager.RTC_WAKEUP, wakeUpCal.getTimeInMillis(), ALARM_WINDOW_MILLIS,
				pendingIntent);
	}

	/**
	 * When the daily reminder is due. Its time today if still ahead. If it is
	 * past and there was no reminder today yet, right away: in Doze Android
	 * delays the alarm, and opening the app (which reschedules it) must not
	 * skip today's reminder.
	 *
	 * @param remindedToday the reminder was already shown today
	 */
	static Calendar nextReminderTime(Calendar now, int hour, int minute, boolean remindedToday) {
		Calendar wakeUpCal = reminderTimeToday(now, hour, minute);
		if (wakeUpCal.before(now)) {
			if (!remindedToday) {
				return (Calendar) now.clone();
			}
			wakeUpCal.add(Calendar.DAY_OF_MONTH, 1);
		}
		return wakeUpCal;
	}

	private static Calendar reminderTimeToday(Calendar now, int hour, int minute) {
		Calendar cal = (Calendar) now.clone();
		cal.set(Calendar.HOUR_OF_DAY, hour);
		cal.set(Calendar.MINUTE, minute);
		cal.set(Calendar.SECOND, cal.getActualMinimum(Calendar.SECOND));
		cal.set(Calendar.MILLISECOND, cal.getActualMinimum(Calendar.MILLISECOND));
		return cal;
	}

	static String dayKey(Calendar cal) {
		return String.format(Locale.ROOT, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1,
				cal.get(Calendar.DAY_OF_MONTH));
	}

	public static void stop(Context context) {
		AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
		for (boolean upcoming : new boolean[] { false, true }) {
			PendingIntent pendingIntent = createPendingIntent(context, upcoming);
			alarmManager.cancel(pendingIntent);
			pendingIntent.cancel();
		}
	}

	public static void restart(Context context) {
		stop(context);
		start(context);
	}

	/**
	 * @param upcoming the notification for the upcoming birthdays, else one
	 *            for each birthday today
	 */
	private void notifyBirthdays(Context context, boolean upcoming) {
		Calendar today = CalendarUtils.todaysCalendar();
		Database db = new Database(context.getContentResolver());

		Preferences prefs = Preferences.getInstance(context);

		NotificationManager notificationManager = (NotificationManager) context
				.getSystemService(Context.NOTIFICATION_SERVICE);

		Resources res = context.getResources();

		List<Contact> contacts = db.getAllContacts();

		// calculate next birthdays
		SortedMap<Integer, List<String>> nextBirthdays = new TreeMap<Integer, List<String>>();
		// birthdays today get a notification of their own
		List<Contact> todaysContacts = new ArrayList<Contact>();
		List<Integer> todaysAges = new ArrayList<Integer>();
		// who has the next upcoming birthday (all contacts of the nearest day after today)
		List<Contact> nextContacts = new ArrayList<Contact>();
		int nextDays = Integer.MAX_VALUE;
		for (Contact contact : contacts) {
			Integer timeSpanToNextBirthday = null;
			DateOfBirth nextDateOfBirth = null;
			for (RawContact rawContact : contact.getRawContacts()) {
				for (DateOfBirth dateOfBirth : rawContact.getDatesOfBirth()) {
					int timeSpan = CalendarUtils.timeSpanToNextBirthday(today, dateOfBirth.getDate());

					if (timeSpanToNextBirthday == null || timeSpanToNextBirthday > timeSpan) {
						timeSpanToNextBirthday = timeSpan;
						nextDateOfBirth = dateOfBirth;
					}
				}
			}

			if (timeSpanToNextBirthday == null || timeSpanToNextBirthday > prefs.getDaysBeforeReminder()) {
				continue;
			}

			int age = CalendarUtils.ageOnNextBirthday(today, nextDateOfBirth.getDate());
			if (timeSpanToNextBirthday == 0) {
				if (!upcoming) {
					todaysContacts.add(contact);
					todaysAges.add(age);
				}
			} else if (upcoming) {
				List<String> infoNames = nextBirthdays.get(timeSpanToNextBirthday);
				if (infoNames == null) {
					infoNames = new ArrayList<String>();
					nextBirthdays.put(timeSpanToNextBirthday, infoNames);
				}

				// mark round birthdays: "Heike (50 🎉)"
				String name = contact.getName();
				infoNames.add(CalendarUtils.isRoundBirthday(age) ? res.getString(R.string.notification_round, name, age)
						: name);

				if (timeSpanToNextBirthday < nextDays) {
					nextDays = timeSpanToNextBirthday;
					nextContacts.clear();
				}
				if (timeSpanToNextBirthday == nextDays) {
					nextContacts.add(contact);
				}
			}
		}

		// collect all sentences for the notification
		List<String> notificationTexts = new ArrayList<String>();
		// expanded: one name per line below a heading per day
		SpannableStringBuilder expandedText = new SpannableStringBuilder();
		int countBirthdays = 0;
		for (Integer days : nextBirthdays.keySet()) {
			List<String> birthdayList = nextBirthdays.get(days);
			if (expandedText.length() > 0) {
				expandedText.append('\n');
			}
			int start = expandedText.length();
			expandedText.append(getDayHeading(res, days));
			expandedText.setSpan(new StyleSpan(Typeface.BOLD), start, expandedText.length(),
					Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
			for (String name : birthdayList) {
				// some systems drop the bold heading: the bullet keeps names apart
				expandedText.append("\n\u2022 ").append(name);
			}
			assert birthdayList != null;
			String names = StringUtils.join(birthdayList, ", ").toString();
			notificationTexts.add(getBirthdayText(res, days, names));
			countBirthdays += birthdayList.size();
		}

		if (!upcoming) {
			// clear yesterday's birthdays, the other reminder stays
			for (StatusBarNotification active : notificationManager.getActiveNotifications()) {
				if (active.getId() >= TODAY_NOTIFICATION_ID) {
					notificationManager.cancel(active.getId());
				}
			}

			// one notification per birthday today, with buttons to congratulate
			int requestCode = 1;
			for (int i = 0; i < todaysContacts.size(); i++) {
				requestCode = notifyBirthdayToday(context, prefs, notificationManager, todaysContacts.get(i),
						todaysAges.get(i), TODAY_NOTIFICATION_ID + i, requestCode);
			}
			return;
		}

		notificationManager.cancel(UPCOMING_NOTIFICATION_ID);

		// one notification for the upcoming birthdays
		if (notificationTexts.size() > 0) {
			String titleText = String.format(res.getQuantityString(R.plurals.notificationTitle, countBirthdays), countBirthdays);

			Intent intent = new Intent(context, BirthdayReminder.class);
			PendingIntent pi = PendingIntent.getActivity(
					context, 0, intent, PendingIntent.FLAG_IMMUTABLE);

			NotificationCompat.Builder builder = new NotificationCompat.Builder(context, BirthdayApp.CHANNEL_ID)
					.setContentIntent(pi)
					.setSmallIcon(R.drawable.ic_notification)
					.setShowWhen(true)
					.setWhen(System.currentTimeMillis())
					.setContentTitle(titleText)
					.setContentText(notificationTexts.get(0))
					.setColor(ContextCompat.getColor(context, R.color.md_primary))
					.setCategory(NotificationCompat.CATEGORY_REMINDER)
					.setPriority(NotificationCompat.PRIORITY_HIGH)
					.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
					.setStyle(new NotificationCompat.BigTextStyle().bigText(expandedText))
					.setTicker(titleText)
					.setAutoCancel(prefs.getHideNotificationAfterConfirmation());
			if (countBirthdays > 1) {
				builder.setNumber(countBirthdays);
			}

			// one person has the next birthday: show the photo (or initials)
			if (nextContacts.size() == 1) {
				builder.setLargeIcon(NotificationAvatar.create(context, nextContacts.get(0)));
			}

			Notification notification = builder.build();
			notificationManager.notify(UPCOMING_NOTIFICATION_ID, notification);
		}
	}

	private static final int UPCOMING_NOTIFICATION_ID = 1;
	/** birthdays today: this id, plus one for each further contact */
	private static final int TODAY_NOTIFICATION_ID = 100;

	private static final int MAX_NOTIFICATION_ACTIONS = 3;

	/**
	 * Shows the notification for a contact whose birthday is today: photo,
	 * name, age and buttons to congratulate.
	 *
	 * @param age the new age, or -1 if the year is unknown
	 * @param requestCode the first free request code for pending intents
	 * @return the next free request code
	 */
	private int notifyBirthdayToday(Context context, Preferences prefs, NotificationManager notificationManager,
			Contact contact, int age, int notificationId, int requestCode) {
		Resources res = context.getResources();
		String name = contact.getName();

		String text = age > 0 ? res.getQuantityString(R.plurals.summary_today, age, age)
				: res.getString(R.string.summary_today_noyear);
		if (CalendarUtils.isRoundBirthday(age)) {
			text += " \uD83C\uDF89";
		}

		Intent intent = new Intent(context, BirthdayReminder.class);
		PendingIntent pi = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);

		String message = Congratulation.message(context, name);
		NotificationCompat.Builder builder = new NotificationCompat.Builder(context, BirthdayApp.CHANNEL_TODAY_ID)
				.setContentIntent(pi)
				.setSmallIcon(R.drawable.ic_notification)
				.setLargeIcon(NotificationAvatar.create(context, contact))
				.setShowWhen(true)
				.setWhen(System.currentTimeMillis())
				.setContentTitle(name)
				.setContentText(text)
				.setStyle(new NotificationCompat.BigTextStyle().bigText(text + "\n" + message))
				.setColor(ContextCompat.getColor(context, R.color.md_primary))
				.setCategory(NotificationCompat.CATEGORY_REMINDER)
				.setPriority(NotificationCompat.PRIORITY_HIGH)
				.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
				.setTicker(res.getString(R.string.congratulate_title, name))
				.setAutoCancel(prefs.getHideNotificationAfterConfirmation());

		String phoneNumber = Congratulation.findPhoneNumber(context.getContentResolver(), contact.getId());
		List<Congratulation.Option> options = Congratulation.options(context, name, phoneNumber);
		for (int i = 0; i < options.size() && i < MAX_NOTIFICATION_ACTIONS; i++) {
			Congratulation.Option option = options.get(i);
			Intent actionIntent = new Intent(option.intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
			// a request code of its own: the share chooser intents of two
			// contacts are equal apart from their extras
			PendingIntent pendingIntent = PendingIntent.getActivity(context, requestCode++, actionIntent,
					PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
			builder.addAction(option.icon, context.getString(option.label), pendingIntent);
		}

		notificationManager.notify(notificationId, builder.build());
		return requestCode;
	}

	private String getDayHeading(Resources res, int days) {
		switch (days) {
		case 0:
			return res.getString(R.string.notificationDay_today);
		case 1:
			return res.getString(R.string.notificationDay_tomorrow);
		default:
			return res.getQuantityString(R.plurals.notificationDay_other, days, days);
		}
	}

	private String getBirthdayText(Resources res, int days, String names) {
		String text;
		switch (days) {
		case 0:
			text = String.format(res.getString(R.string.notificationText_today), names);
			break;
		case 1:
			text = String.format(res.getString(R.string.notificationText_tomorrow), names);
			break;
		default:
			text = res.getQuantityString(R.plurals.notificationText_other, days, days, names);
		}
		return text;
	}
}
