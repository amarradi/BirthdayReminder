package de.ubuntix.android.birthdayreminder.view;

import android.annotation.SuppressLint;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.database.Database;
import de.ubuntix.android.birthdayreminder.model.DateOfBirth;
import de.ubuntix.android.birthdayreminder.model.RawContact;
import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.util.Messages;

/**
 * Material 3 dialog to create or change a birthday: day and month from a
 * dropdown, the year typed in or left out ("year unknown").
 */
public final class DateOfBirthEditDialog {

	static final int MIN_YEAR = 1900;

	/** a leap year, so that February 29 is valid when the year is unknown */
	private static final int LEAP_YEAR = 2000;

	enum DateError {
		NONE, YEAR, DAY, FUTURE
	}

	private DateOfBirthEditDialog() {
	}

	/**
	 * @param dateOfBirth the birthday to change, or null to create a new one
	 */
	@SuppressLint("InflateParams") // a dialog has no parent view
	public static void show(Context context, RawContact rawContact, DateOfBirth dateOfBirth, Runnable onChanged) {
		View view = LayoutInflater.from(context).inflate(R.layout.dialog_date, null);
		TextInputEditText dayField = view.findViewById(R.id.day);
		MaterialAutoCompleteTextView monthField = view.findViewById(R.id.month);
		TextInputLayout yearLayout = view.findViewById(R.id.year_layout);
		TextInputEditText yearField = view.findViewById(R.id.year);
		TextView errorView = view.findViewById(R.id.date_error);
		MaterialCheckBox yearUnknown = view.findViewById(R.id.year_unknown);
		orderFields(context, view.findViewById(R.id.date_fields));

		String[] months = monthNames();
		monthField.setSimpleItems(months);

		// initial date: the birthday, or today for a new one
		Calendar date = CalendarUtils.todaysCalendar();
		boolean withoutYear = false;
		String year = "";
		if (dateOfBirth != null) {
			date = dateOfBirth.getDate();
			withoutYear = !CalendarUtils.hasYear(date);
			if (!withoutYear) {
				year = String.valueOf(date.get(Calendar.YEAR));
			}
		}
		// selected month (0-11)
		final int[] month = { date.get(Calendar.MONTH) };
		dayField.setText(String.valueOf(date.get(Calendar.DAY_OF_MONTH)));
		monthField.setText(months[month[0]], false);
		yearField.setText(year);
		yearUnknown.setChecked(withoutYear);
		yearLayout.setVisibility(withoutYear ? View.GONE : View.VISIBLE);

		Runnable clearError = () -> errorView.setVisibility(View.GONE);
		monthField.setOnItemClickListener((parent, item, position, id) -> {
			month[0] = position;
			clearError.run();
		});
		TextWatcher clearOnTyping = new TextWatcher() {
			@Override
			public void beforeTextChanged(CharSequence s, int start, int count, int after) {
			}

			@Override
			public void onTextChanged(CharSequence s, int start, int before, int count) {
				clearError.run();
			}

			@Override
			public void afterTextChanged(Editable s) {
			}
		};
		dayField.addTextChangedListener(clearOnTyping);
		yearField.addTextChangedListener(clearOnTyping);
		yearUnknown.setOnCheckedChangeListener((button, checked) -> {
			yearLayout.setVisibility(checked ? View.GONE : View.VISIBLE);
			clearError.run();
		});

		AlertDialog dialog = new MaterialAlertDialogBuilder(context)
				.setTitle(rawContact.getContact().getName())
				.setView(view)
				.setNegativeButton(R.string.cancel, null)
				// the click listener is set below: the dialog must stay open on errors
				.setPositiveButton(R.string.ok, null)
				.show();

		Button ok = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
		ok.setOnClickListener(v -> {
			Integer typedYear = yearUnknown.isChecked() ? Integer.valueOf(CalendarUtils.NO_YEAR)
					: parseNumber(yearField.getText());
			Integer day = parseNumber(dayField.getText());
			DateError error = validate(typedYear, month[0], day, CalendarUtils.todaysCalendar());
			if (error != DateError.NONE) {
				errorView.setText(errorMessage(context, error));
				errorView.setVisibility(View.VISIBLE);
				return;
			}

			Calendar newDate = CalendarUtils.createNewCalendar(typedYear, month[0] + 1, day);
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
				Messages.show(context, R.string.save_failed);
			}
			dialog.dismiss();
			onChanged.run();
		});
	}

	/**
	 * @param year the year, {@link CalendarUtils#NO_YEAR} if unknown, or null
	 *            if no valid number was typed
	 * @param month 0-11
	 * @param day the day of the month, or null if no valid number was typed
	 */
	static DateError validate(Integer year, int month, Integer day, Calendar today) {
		boolean withoutYear = year != null && year == CalendarUtils.NO_YEAR;
		if (!withoutYear && (year == null || year < MIN_YEAR || year > today.get(Calendar.YEAR))) {
			return DateError.YEAR;
		}
		int checkedYear = withoutYear ? LEAP_YEAR : year;
		Calendar firstOfMonth = CalendarUtils.createNewCalendar(checkedYear, month + 1, 1);
		if (day == null || day < 1 || day > firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)) {
			return DateError.DAY;
		}
		if (!withoutYear && CalendarUtils.createNewCalendar(year, month + 1, day).after(today)) {
			return DateError.FUTURE;
		}
		return DateError.NONE;
	}

	private static Integer parseNumber(CharSequence text) {
		try {
			return Integer.valueOf(String.valueOf(text).trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static String errorMessage(Context context, DateError error) {
		switch (error) {
		case YEAR:
			return context.getString(R.string.year_invalid, MIN_YEAR,
					CalendarUtils.todaysCalendar().get(Calendar.YEAR));
		case DAY:
			return context.getString(R.string.date_invalid);
		default:
			return context.getString(R.string.date_in_future);
		}
	}

	/**
	 * Month names as they stand alone ("März", not the genitive of some
	 * languages).
	 */
	private static String[] monthNames() {
		SimpleDateFormat format = new SimpleDateFormat("LLLL", Locale.getDefault());
		Calendar month = CalendarUtils.createNewCalendar(LEAP_YEAR, 1, 1);
		String[] names = new String[12];
		for (int i = 0; i < names.length; i++) {
			month.set(Calendar.MONTH, i);
			String name = format.format(month.getTime());
			names[i] = name.isEmpty() ? name : name.substring(0, 1).toUpperCase(Locale.getDefault()) + name.substring(1);
		}
		return names;
	}

	/**
	 * Month before day if the language's date format has it so, e.g. in
	 * American English.
	 */
	private static void orderFields(Context context, LinearLayout fields) {
		String order = new String(android.text.format.DateFormat.getDateFormatOrder(context));
		if (order.indexOf('M') > order.indexOf('d')) {
			return;
		}
		View day = fields.findViewById(R.id.day_layout);
		View month = fields.findViewById(R.id.month_layout);
		LinearLayout.LayoutParams monthParams = (LinearLayout.LayoutParams) month.getLayoutParams();
		int gap = monthParams.getMarginStart();
		monthParams.setMarginStart(0);
		((ViewGroup.MarginLayoutParams) day.getLayoutParams()).setMarginStart(gap);
		fields.removeView(day);
		fields.addView(day);
	}
}
