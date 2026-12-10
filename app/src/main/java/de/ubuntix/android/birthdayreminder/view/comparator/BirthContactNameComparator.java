package de.ubuntix.android.birthdayreminder.view.comparator;

import java.text.Collator;
import java.util.Comparator;

import de.ubuntix.android.birthdayreminder.view.helper.BirthContact;

/**
 * Orders by name as people expect it (ignoring case, umlauts in the right
 * place). Never returns 0 for different entries: they are kept in a TreeSet.
 */
public class BirthContactNameComparator implements Comparator<BirthContact> {

	private final Collator collator = Collator.getInstance();

	public BirthContactNameComparator() {
		this.collator.setStrength(Collator.SECONDARY);
	}

	@Override
	public int compare(BirthContact bc1, BirthContact bc2) {
		String name1 = bc1.getContact().getName() == null ? "" : bc1.getContact().getName();
		String name2 = bc2.getContact().getName() == null ? "" : bc2.getContact().getName();

		int result = this.collator.compare(name1, name2);
		if (result == 0) {
			result = name1.compareTo(name2);
		}
		if (result == 0) {
			result = Integer.compare(bc1.getContact().getId(), bc2.getContact().getId());
		}
		if (result == 0 && bc1 != bc2) {
			// same contact twice (different birthdays)
			result = Integer.compare(System.identityHashCode(bc1), System.identityHashCode(bc2));
		}
		return result;
	}
}
