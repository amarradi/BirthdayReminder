package de.ubuntix.android.birthdayreminder.view;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.database.Preferences;
import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.view.adapter.BirthdayListAdapter;
import de.ubuntix.android.birthdayreminder.view.helper.BirthContact;

/**
 * Birthdays of the last days, in case one was missed: shown on demand only.
 */
public final class PastBirthdaysSheet {

	public interface Listener {
		void onCongratulate(BirthContact birthContact);

		void onContactClick(BirthContact birthContact);
	}

	private static final int[] DAY_CHOICES = { 3, 7, 14, 30 };

	private PastBirthdaysSheet() {
	}

	@SuppressLint("InflateParams") // a bottom sheet has no parent view
	public static void show(Activity activity, List<BirthContact> knownBirthdays, ContactPhotoLoader photoLoader,
			Listener listener) {
		BottomSheetDialog dialog = new BottomSheetDialog(activity);
		LayoutInflater inflater = LayoutInflater.from(dialog.getContext());
		View view = inflater.inflate(R.layout.sheet_past_birthdays, null);
		Preferences prefs = Preferences.getInstance(activity);

		ChipGroup chips = view.findViewById(R.id.past_days);
		Resources res = activity.getResources();
		for (int days : DAY_CHOICES) {
			Chip chip = (Chip) inflater.inflate(R.layout.item_past_chip, chips, false);
			chip.setId(View.generateViewId());
			chip.setTag(days);
			chip.setText(res.getQuantityString(R.plurals.past_days_chip, days, days));
			chips.addView(chip);
			if (days == prefs.getPastDays()) {
				chip.setChecked(true);
			}
		}
		if (chips.getCheckedChipId() == View.NO_ID) {
			((Chip) chips.getChildAt(1)).setChecked(true);
		}

		Runnable[] refresh = new Runnable[1];
		refresh[0] = () -> {
			int days = (Integer) chips.findViewById(chips.getCheckedChipId()).getTag();
			fill(view, inflater, knownBirthdays, days, photoLoader, listener, dialog);
		};
		chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
			if (!checkedIds.isEmpty()) {
				prefs.setPastDays((Integer) group.findViewById(checkedIds.get(0)).getTag());
				refresh[0].run();
			}
		});
		refresh[0].run();

		dialog.setContentView(view);
		dialog.show();
	}

	private static void fill(View view, LayoutInflater inflater, List<BirthContact> knownBirthdays, int days,
			ContactPhotoLoader photoLoader, Listener listener, BottomSheetDialog dialog) {
		Resources res = view.getResources();
		ViewGroup entries = view.findViewById(R.id.past_entries);
		entries.removeAllViews();

		Calendar today = CalendarUtils.todaysCalendar();
		for (BirthContact birthContact : pastBirthdays(today, knownBirthdays, days)) {
			View entry = inflater.inflate(R.layout.item_past_birthday, entries, false);
			String name = birthContact.getContact().getName();
			((TextView) entry.findViewById(R.id.name)).setText(name);
			BirthdayListAdapter.bindAvatar(entry.findViewById(R.id.avatar), name);
			photoLoader.bind(entry.findViewById(R.id.avatar_photo), birthContact.getContact().getId());

			Calendar dateOfBirth = birthContact.getDateOfBirth().getDate();
			int ago = CalendarUtils.daysSinceLastBirthday(today, dateOfBirth);
			String agoText = ago == 1 ? res.getString(R.string.past_yesterday)
					: res.getQuantityString(R.plurals.past_ago, ago, ago);
			int age = CalendarUtils.ageOnLastBirthday(today, dateOfBirth);
			((TextView) entry.findViewById(R.id.info)).setText(age > 0
					? res.getString(R.string.past_info, agoText, res.getQuantityString(R.plurals.past_turned, age, age))
					: agoText);

			entry.setOnClickListener(v -> {
				dialog.dismiss();
				listener.onContactClick(birthContact);
			});
			entry.findViewById(R.id.congratulate).setOnClickListener(v -> {
				dialog.dismiss();
				listener.onCongratulate(birthContact);
			});
			entries.addView(entry);
		}

		TextView empty = view.findViewById(R.id.past_empty);
		empty.setText(res.getQuantityString(R.plurals.past_empty, days, days));
		empty.setVisibility(entries.getChildCount() == 0 ? View.VISIBLE : View.GONE);
	}

	/**
	 * Birthdays of the last {@code days} days (today not included), the most
	 * recent first.
	 */
	static List<BirthContact> pastBirthdays(Calendar today, List<BirthContact> knownBirthdays, int days) {
		List<BirthContact> result = new ArrayList<BirthContact>();
		for (int ago = 1; ago <= days; ago++) {
			for (BirthContact birthContact : knownBirthdays) {
				if (CalendarUtils.daysSinceLastBirthday(today, birthContact.getDateOfBirth().getDate()) == ago) {
					result.add(birthContact);
				}
			}
		}
		return result;
	}
}
