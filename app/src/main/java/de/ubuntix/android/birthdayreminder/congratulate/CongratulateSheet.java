package de.ubuntix.android.birthdayreminder.congratulate;

import android.app.Activity;

import java.util.ArrayList;
import java.util.List;

import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.view.ActionSheet;

/**
 * Bottom sheet with the ways to congratulate a contact.
 */
public final class CongratulateSheet {

	private CongratulateSheet() {
	}

	public static void show(Activity activity, int contactId, String contactName, List<PhoneNumber> numbers) {
		show(activity, contactId, contactName, numbers, false);
	}

	/**
	 * @param belated the birthday is already over
	 */
	public static void show(Activity activity, int contactId, String contactName, List<PhoneNumber> numbers,
			boolean belated) {
		List<ActionSheet.Action> actions = new ArrayList<ActionSheet.Action>();
		for (Congratulation.Option option : Congratulation.options(activity, contactId, contactName, numbers,
				belated)) {
			actions.add(new ActionSheet.Action(activity.getString(option.label), option.detail, option.icon,
					option.intent));
		}
		ActionSheet.show(activity, activity.getString(R.string.congratulate_title, contactName),
				Congratulation.message(activity, contactName, belated), actions);
	}
}
