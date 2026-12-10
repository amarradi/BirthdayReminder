package de.ubuntix.android.birthdayreminder.view;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.DatePicker;
import android.widget.Toast;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Calendar;

import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.database.Database;
import de.ubuntix.android.birthdayreminder.model.DateOfBirth;
import de.ubuntix.android.birthdayreminder.model.RawContact;
import de.ubuntix.android.birthdayreminder.util.CalendarUtils;

/**
 * Dialog to create or change a birthday, optionally without year.
 */
public final class DateOfBirthEditDialog {

	/** a leap year, so that February 29 can be picked when the year is unknown */
	private static final int LEAP_YEAR = 2000;

	private DateOfBirthEditDialog() {
	}

	/**
	 * @param dateOfBirth the birthday to change, or null to create a new one
	 */
	public static void show(Context context, RawContact rawContact, DateOfBirth dateOfBirth, Runnable onChanged) {
		View view = LayoutInflater.from(context).inflate(R.layout.dialog_date, null);
		DatePicker picker = view.findViewById(R.id.date_picker);
		MaterialCheckBox yearUnknown = view.findViewById(R.id.year_unknown);
		picker.setMaxDate(System.currentTimeMillis());

		// initial date: the birthday, or a guess for a new one
		Calendar date = CalendarUtils.todaysCalendar();
		date.add(Calendar.YEAR, -25);
		final int guessedYear = date.get(Calendar.YEAR);
		boolean withoutYear = false;
		if (dateOfBirth != null) {
			Calendar original = dateOfBirth.getDate();
			withoutYear = !CalendarUtils.hasYear(original);
			date.set(withoutYear ? LEAP_YEAR : original.get(Calendar.YEAR), original.get(Calendar.MONTH),
					original.get(Calendar.DAY_OF_MONTH));
		}
		picker.init(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH), null);

		// year to show again when "year unknown" is unchecked
		final int[] lastKnownYear = { withoutYear ? guessedYear : date.get(Calendar.YEAR) };
		yearUnknown.setChecked(withoutYear);
		setYearVisible(picker, !withoutYear);
		yearUnknown.setOnCheckedChangeListener((button, checked) -> {
			int month = picker.getMonth();
			int day = picker.getDayOfMonth();
			if (checked) {
				lastKnownYear[0] = picker.getYear();
				picker.updateDate(LEAP_YEAR, month, day);
			} else {
				picker.updateDate(lastKnownYear[0], month, Math.min(day, daysInMonth(lastKnownYear[0], month)));
			}
			setYearVisible(picker, !checked);
		});

		new MaterialAlertDialogBuilder(context)
				.setTitle(rawContact.getContact().getName())
				.setView(view)
				.setNegativeButton(R.string.cancel, null)
				.setPositiveButton(R.string.ok, (dialog, which) -> {
					picker.clearFocus(); // commit a value typed into the spinner
					int year = yearUnknown.isChecked() ? CalendarUtils.NO_YEAR : picker.getYear();
					Calendar newDate = CalendarUtils.createNewCalendar(year, picker.getMonth() + 1,
							picker.getDayOfMonth());

					Database db = new Database(context.getContentResolver());
					try {
						if (dateOfBirth == null) {
							db.createDateOfBirth(rawContact, newDate);
						} else if (!dateOfBirth.getDate().equals(newDate)) {
							db.updateDateOfBirth(dateOfBirth, newDate);
						}
					} catch (RuntimeException e) {
						// address book refused the change (provider gone, read-only account, ...)
						Log.w("DateOfBirthEditDialog", "Saving the birthday failed", e);
						Toast.makeText(context, R.string.save_failed, Toast.LENGTH_LONG).show();
					}
					onChanged.run();
				})
				.show();
	}

	private static int daysInMonth(int year, int month) {
		Calendar calendar = CalendarUtils.createNewCalendar(year, month + 1, 1);
		return calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
	}

	/**
	 * The spinner date picker has no public API to hide the year, but its
	 * year spinner has a stable framework id. If it is missing, the year just
	 * stays visible (and is ignored when saving).
	 */
	@SuppressLint("DiscouragedApi")
	private static void setYearVisible(DatePicker picker, boolean visible) {
		int yearId = Resources.getSystem().getIdentifier("year", "id", "android");
		View yearSpinner = yearId != 0 ? picker.findViewById(yearId) : null;
		if (yearSpinner != null) {
			yearSpinner.setVisibility(visible ? View.VISIBLE : View.GONE);
		}
	}
}
