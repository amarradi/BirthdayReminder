package de.ubuntix.android.birthdayreminder.service;

import static org.junit.Assert.assertEquals;

import java.util.Calendar;
import java.util.TimeZone;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ReminderTimeTest {

	private TimeZone originalTimeZone;

	@Before
	public void setUp() {
		this.originalTimeZone = TimeZone.getDefault();
		TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"));
	}

	@After
	public void tearDown() {
		TimeZone.setDefault(this.originalTimeZone);
	}

	private static Calendar time(int year, int month, int day, int hour, int minute) {
		Calendar cal = Calendar.getInstance();
		cal.clear();
		cal.set(year, month - 1, day, hour, minute, 0);
		return cal;
	}

	@Test
	public void reminderLaterTodayIsScheduledToday() {
		Calendar now = time(2026, 12, 11, 8, 0);
		assertEquals(time(2026, 12, 11, 9, 0).getTimeInMillis(),
				BirthdayBroadcastReceiver.nextReminderTime(now, 9, 0, false).getTimeInMillis());
	}

	@Test
	public void reminderAlreadyShownMovesToTomorrow() {
		Calendar now = time(2026, 12, 11, 9, 5);
		assertEquals(time(2026, 12, 12, 9, 0).getTimeInMillis(),
				BirthdayBroadcastReceiver.nextReminderTime(now, 9, 0, true).getTimeInMillis());
	}

	@Test
	public void missedReminderIsShownRightAway() {
		// Doze delayed the alarm and the app was opened at 09:05
		Calendar now = time(2026, 12, 11, 9, 5);
		assertEquals(now.getTimeInMillis(),
				BirthdayBroadcastReceiver.nextReminderTime(now, 9, 0, false).getTimeInMillis());
	}

	@Test
	public void reminderAtEndOfMonthMovesToNextMonth() {
		Calendar now = time(2026, 12, 31, 10, 0);
		assertEquals(time(2027, 1, 1, 9, 0).getTimeInMillis(),
				BirthdayBroadcastReceiver.nextReminderTime(now, 9, 0, true).getTimeInMillis());
	}

	@Test
	public void dayKeyIsIsoDate() {
		assertEquals("2026-03-05", BirthdayBroadcastReceiver.dayKey(time(2026, 3, 5, 23, 59)));
	}
}
