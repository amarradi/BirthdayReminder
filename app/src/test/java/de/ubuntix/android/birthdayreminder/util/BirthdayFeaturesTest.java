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
}
