package de.ubuntix.android.birthdayreminder.view.comparator;

import java.util.Calendar;
import java.util.Comparator;

import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.view.helper.BirthContact;

/**
 * Orders by the next birthday, then by name.
 */
public class BirthContactBirthdayComparator implements Comparator<BirthContact> {

	private final Calendar today = CalendarUtils.todaysCalendar();
	private final BirthContactNameComparator nameComparator = new BirthContactNameComparator();

	@Override
	public int compare(BirthContact bc1, BirthContact bc2) {
		int timeSpan1 = CalendarUtils.timeSpanToNextBirthday(this.today, bc1.getDateOfBirth().getDate());
		int timeSpan2 = CalendarUtils.timeSpanToNextBirthday(this.today, bc2.getDateOfBirth().getDate());

		int result = Integer.compare(timeSpan1, timeSpan2);
		return result != 0 ? result : this.nameComparator.compare(bc1, bc2);
	}
}
