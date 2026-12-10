package de.ubuntix.android.birthdayreminder.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Calendar;

import org.junit.Test;

public class BirthdayFeaturesTest {

	@Test
	public void roundBirthdays() {
		assertTrue(CalendarUtils.isRoundBirthday(18));
		assertTrue(CalendarUtils.isRoundBirthday(10));
		assertTrue(CalendarUtils.isRoundBirthday(50));
		assertTrue(CalendarUtils.isRoundBirthday(100));
		assertFalse(CalendarUtils.isRoundBirthday(0));
		assertFalse(CalendarUtils.isRoundBirthday(-1));
		assertFalse(CalendarUtils.isRoundBirthday(64));
		assertFalse(CalendarUtils.isRoundBirthday(21));
	}

	@Test
	public void ageOnNextBirthday() {
		Calendar today = CalendarUtils.createNewCalendar(2026, 12, 10);
		assertEquals(64, CalendarUtils.ageOnNextBirthday(today, CalendarUtils.createNewCalendar(1962, 12, 11)));
		// birthday already passed this year: next one is in 2027
		assertEquals(37, CalendarUtils.ageOnNextBirthday(today, CalendarUtils.createNewCalendar(1990, 1, 5)));
		assertEquals(-1, CalendarUtils.ageOnNextBirthday(today, CalendarUtils.parseCalendar("--12-11")));
	}

	@Test
	public void searchIgnoresCaseAndAccents() {
		assertEquals("jose muller", StringUtils.normalizeForSearch("José Müller"));
		assertTrue(StringUtils.normalizeForSearch("Özil").contains(StringUtils.normalizeForSearch("oz")));
		assertEquals("", StringUtils.normalizeForSearch(null));
	}

	@Test
	public void lastBirthday() {
		Calendar today = CalendarUtils.createNewCalendar(2026, 12, 10);
		// yesterday
		assertEquals(1, CalendarUtils.daysSinceLastBirthday(today, CalendarUtils.createNewCalendar(1962, 12, 9)));
		assertEquals(64, CalendarUtils.ageOnLastBirthday(today, CalendarUtils.createNewCalendar(1962, 12, 9)));
		// today counts as the last birthday
		assertEquals(0, CalendarUtils.daysSinceLastBirthday(today, CalendarUtils.createNewCalendar(1990, 12, 10)));
		// tomorrow: the last one was a year ago
		assertEquals(364, CalendarUtils.daysSinceLastBirthday(today, CalendarUtils.createNewCalendar(1990, 12, 11)));
		assertEquals(35, CalendarUtils.ageOnLastBirthday(today, CalendarUtils.createNewCalendar(1990, 12, 11)));
		// over the turn of the year
		Calendar january = CalendarUtils.createNewCalendar(2027, 1, 2);
		assertEquals(3, CalendarUtils.daysSinceLastBirthday(january, CalendarUtils.createNewCalendar(1980, 12, 30)));
		assertEquals(46, CalendarUtils.ageOnLastBirthday(january, CalendarUtils.createNewCalendar(1980, 12, 30)));
		// without year of birth
		assertEquals(-1, CalendarUtils.ageOnLastBirthday(today, CalendarUtils.parseCalendar("--12-09")));
		assertEquals(1, CalendarUtils.daysSinceLastBirthday(today, CalendarUtils.parseCalendar("--12-09")));
	}
}
