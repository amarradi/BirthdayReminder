package de.ubuntix.android.birthdayreminder.view;

import static org.junit.Assert.assertEquals;

import java.util.Calendar;

import org.junit.Test;

import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.view.DateOfBirthEditDialog.DateError;

public class DateOfBirthEditDialogTest {

	private static final Calendar TODAY = CalendarUtils.createNewCalendar(2026, 12, 11);

	@Test
	public void validDate() {
		assertEquals(DateError.NONE, DateOfBirthEditDialog.validate(1962, Calendar.DECEMBER, 11, TODAY));
	}

	@Test
	public void missingOrUnparsableYear() {
		assertEquals(DateError.YEAR, DateOfBirthEditDialog.validate(null, Calendar.MAY, 1, TODAY));
	}

	@Test
	public void yearOutOfRange() {
		assertEquals(DateError.YEAR, DateOfBirthEditDialog.validate(1899, Calendar.MAY, 1, TODAY));
		assertEquals(DateError.YEAR, DateOfBirthEditDialog.validate(2027, Calendar.MAY, 1, TODAY));
	}

	@Test
	public void dayDoesNotExist() {
		assertEquals(DateError.DAY, DateOfBirthEditDialog.validate(1980, Calendar.APRIL, 31, TODAY));
		assertEquals(DateError.DAY, DateOfBirthEditDialog.validate(1981, Calendar.FEBRUARY, 29, TODAY));
	}

	@Test
	public void missingOrZeroDay() {
		assertEquals(DateError.DAY, DateOfBirthEditDialog.validate(1980, Calendar.MAY, null, TODAY));
		assertEquals(DateError.DAY, DateOfBirthEditDialog.validate(1980, Calendar.MAY, 0, TODAY));
	}

	@Test
	public void february29InLeapYear() {
		assertEquals(DateError.NONE, DateOfBirthEditDialog.validate(1980, Calendar.FEBRUARY, 29, TODAY));
	}

	@Test
	public void withoutYearFebruary29IsValid() {
		assertEquals(DateError.NONE,
				DateOfBirthEditDialog.validate(CalendarUtils.NO_YEAR, Calendar.FEBRUARY, 29, TODAY));
	}

	@Test
	public void withoutYearIsNeverInTheFuture() {
		assertEquals(DateError.NONE,
				DateOfBirthEditDialog.validate(CalendarUtils.NO_YEAR, Calendar.DECEMBER, 31, TODAY));
	}

	@Test
	public void dateInTheFuture() {
		assertEquals(DateError.FUTURE, DateOfBirthEditDialog.validate(2026, Calendar.DECEMBER, 12, TODAY));
		assertEquals(DateError.NONE, DateOfBirthEditDialog.validate(2026, Calendar.DECEMBER, 11, TODAY));
	}
}
