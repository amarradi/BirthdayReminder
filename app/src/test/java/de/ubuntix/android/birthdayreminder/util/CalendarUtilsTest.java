package de.ubuntix.android.birthdayreminder.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.Calendar;
import java.util.TimeZone;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class CalendarUtilsTest {

	private TimeZone originalTimeZone;

	@Before
	public void setUp() {
		this.originalTimeZone = TimeZone.getDefault();
		// a time zone with daylight saving time
		TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"));
	}

	@After
	public void tearDown() {
		TimeZone.setDefault(this.originalTimeZone);
	}

	@Test
	public void timeSpanAcrossSpringDstChange() {
		// 2026-03-29: clocks go forward, that day has only 23 hours
		Calendar today = CalendarUtils.createNewCalendar(2026, 3, 1);
		Calendar birthday = CalendarUtils.createNewCalendar(1980, 4, 1);
		assertEquals(31, CalendarUtils.timeSpanToNextBirthday(today, birthday));
	}

	@Test
	public void timeSpanAcrossAutumnDstChange() {
		// 2026-10-25: clocks go back, that day has 25 hours
		Calendar today = CalendarUtils.createNewCalendar(2026, 10, 20);
		Calendar birthday = CalendarUtils.createNewCalendar(1980, 10, 30);
		assertEquals(10, CalendarUtils.timeSpanToNextBirthday(today, birthday));
	}

	@Test
	public void timeSpanToday() {
		Calendar today = CalendarUtils.createNewCalendar(2026, 12, 10);
		Calendar birthday = CalendarUtils.createNewCalendar(1990, 12, 10);
		assertEquals(0, CalendarUtils.timeSpanToNextBirthday(today, birthday));
	}

	@Test
	public void timeSpanNextYear() {
		Calendar today = CalendarUtils.createNewCalendar(2026, 12, 10);
		Calendar birthday = CalendarUtils.createNewCalendar(1990, 12, 9);
		assertEquals(364, CalendarUtils.timeSpanToNextBirthday(today, birthday));
	}

	@Test
	public void parseFullDate() {
		Calendar date = CalendarUtils.parseCalendar("1985-07-14");
		assertNotNull(date);
		assertTrue(CalendarUtils.hasYear(date));
		assertEquals(1985, date.get(Calendar.YEAR));
		assertEquals(Calendar.JULY, date.get(Calendar.MONTH));
		assertEquals(14, date.get(Calendar.DAY_OF_MONTH));
	}

	@Test
	public void parseDateWithoutYear() {
		Calendar date = CalendarUtils.parseCalendar("--07-14");
		assertNotNull(date);
		assertFalse(CalendarUtils.hasYear(date));
		assertEquals(Calendar.JULY, date.get(Calendar.MONTH));
		assertEquals(14, date.get(Calendar.DAY_OF_MONTH));
	}

	@Test
	public void parseFebruary29WithoutYear() {
		Calendar date = CalendarUtils.parseCalendar("--02-29");
		assertNotNull(date);
		assertEquals(Calendar.FEBRUARY, date.get(Calendar.MONTH));
		assertEquals(29, date.get(Calendar.DAY_OF_MONTH));
	}

	@Test
	public void dateWithoutYearCountsDays() {
		Calendar today = CalendarUtils.createNewCalendar(2026, 7, 10);
		Calendar birthday = CalendarUtils.parseCalendar("--07-14");
		assertEquals(4, CalendarUtils.timeSpanToNextBirthday(today, birthday));
	}

	@Test
	public void formatKeepsFormat() {
		assertEquals("1985-07-14", CalendarUtils.formatCalendar(CalendarUtils.parseCalendar("1985-07-14")));
		assertEquals("--07-14", CalendarUtils.formatCalendar(CalendarUtils.parseCalendar("--07-14")));
	}

	@Test
	public void parseShortYearQuirk() {
		Calendar date = CalendarUtils.parseCalendar("85-07-14");
		assertNotNull(date);
		assertEquals(1985, date.get(Calendar.YEAR));
	}

	@Test
	public void parseInvalid() {
		assertEquals(null, CalendarUtils.parseCalendar("kein Datum"));
	}
}
