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
		if (intent.getBooleanExtra(TIMED, false) && canReadContacts) {
			notifyBirthdays(context);
		}

		start(context);
	}

	private static PendingIntent createPendingIntent(Context context) {
		Intent intent = new Intent(context, BirthdayBroadcastReceiver.class);
		intent.putExtra(TIMED, true);
		return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);
	}

	public static void start(Context context) {
		AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
		PendingIntent pendingIntent = createPendingIntent(context);

		Preferences prefs = Preferences.getInstance(context);

		Calendar wakeUpCal = Calendar.getInstance();
		wakeUpCal.set(Calendar.HOUR_OF_DAY, prefs.getUpdateHour());
		wakeUpCal.set(Calendar.MINUTE, prefs.getUpdateMinute());
		wakeUpCal.set(Calendar.SECOND, wakeUpCal.getActualMinimum(Calendar.SECOND));
		wakeUpCal.set(Calendar.MILLISECOND, wakeUpCal.getActualMinimum(Calendar.MILLISECOND));

		if (wakeUpCal.before(Calendar.getInstance())) {
			wakeUpCal.add(Calendar.DAY_OF_MONTH, 1);
		}

		alarmManager.setWindow(AlarmManager.RTC_WAKEUP, wakeUpCal.getTimeInMillis(), ALARM_WINDOW_MILLIS,
				pendingIntent);
	}

	public static void stop(Context context) {
		AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
		PendingIntent pendingIntent = createPendingIntent(context);
		alarmManager.cancel(pendingIntent);
		pendingIntent.cancel();
	}

	public static void restart(Context context) {
		stop(context);
		start(context);
	}

	private void notifyBirthdays(Context context) {
		Calendar today = CalendarUtils.todaysCalendar();
		Database db = new Database(context.getContentResolver());

		Preferences prefs = Preferences.getInstance(context);

		NotificationManager notificationManager = (NotificationManager) context
				.getSystemService(Context.NOTIFICATION_SERVICE);

		Resources res = context.getResources();

		List<Contact> contacts = db.getAllContacts();

		// calculate next birthdays
		SortedMap<Integer, List<String>> nextBirthdays = new TreeMap<Integer, List<String>>();
		List<Contact> todaysContacts = new ArrayList<Contact>();
		// who has the next birthday (all contacts of the nearest day)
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

			if (timeSpanToNextBirthday != null && timeSpanToNextBirthday <= prefs.getDaysBeforeReminder()) {
				List<String> infoNames = nextBirthdays.get(timeSpanToNextBirthday);
				if (infoNames == null) {
					infoNames = new ArrayList<String>();
					nextBirthdays.put(timeSpanToNextBirthday, infoNames);
				}

				// mark round birthdays: "Heike (50 🎉)"
				int age = CalendarUtils.ageOnNextBirthday(today, nextDateOfBirth.getDate());
				String name = contact.getName();
				infoNames.add(CalendarUtils.isRoundBirthday(age) ? res.getString(R.string.notification_round, name, age)
						: name);

				if (timeSpanToNextBirthday == 0) {
					todaysContacts.add(contact);
				}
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

		// cancel all notifications (clear old once)
		notificationManager.cancelAll();

		// create new notification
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

			// exactly one birthday today: congratulate right from the notification
			if (todaysContacts.size() == 1) {
				addCongratulateActions(context, builder, todaysContacts.get(0));
			}

			Notification notification = builder.build();
			notificationManager.notify(1, notification);
		}
	}


	private static final int MAX_NOTIFICATION_ACTIONS = 3;

	private void addCongratulateActions(Context context, NotificationCompat.Builder builder, Contact contact) {
		String phoneNumber = Congratulation.findPhoneNumber(context.getContentResolver(), contact.getId());
		List<Congratulation.Option> options = Congratulation.options(context, contact.getName(), phoneNumber);

		for (int i = 0; i < options.size() && i < MAX_NOTIFICATION_ACTIONS; i++) {
			Congratulation.Option option = options.get(i);
			Intent intent = new Intent(option.intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
			PendingIntent pendingIntent = PendingIntent.getActivity(context, i + 1, intent,
					PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
			builder.addAction(option.icon, context.getString(option.label), pendingIntent);
		}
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
