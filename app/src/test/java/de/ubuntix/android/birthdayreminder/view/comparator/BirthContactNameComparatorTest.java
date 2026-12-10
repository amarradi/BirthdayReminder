package de.ubuntix.android.birthdayreminder.view.comparator;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import de.ubuntix.android.birthdayreminder.model.Contact;
import de.ubuntix.android.birthdayreminder.model.RawContact;
import de.ubuntix.android.birthdayreminder.view.helper.BirthContact;

public class BirthContactNameComparatorTest {

	private Locale originalLocale;

	@Before
	public void setUp() {
		this.originalLocale = Locale.getDefault();
		Locale.setDefault(Locale.GERMANY);
	}

	@After
	public void tearDown() {
		Locale.setDefault(this.originalLocale);
	}

	private static BirthContact contact(final int id, final String name) {
		return new BirthContact(new Contact() {
			@Override
			public int getId() {
				return id;
			}

			@Override
			public String getName() {
				return name;
			}

			@Override
			public List<RawContact> getRawContacts() {
				return Collections.emptyList();
			}
		}, null);
	}

	private static List<String> sortedNames(BirthContact... contacts) {
		TreeSet<BirthContact> set = new TreeSet<BirthContact>(new BirthContactNameComparator());
		set.addAll(Arrays.asList(contacts));
		List<String> names = new ArrayList<String>();
		for (BirthContact bc : set) {
			names.add(bc.getContact().getName());
		}
		return names;
	}

	@Test
	public void ignoresCase() {
		assertEquals(Arrays.asList("Anna", "goran Ristic", "Zoe"),
				sortedNames(contact(1, "Zoe"), contact(2, "goran Ristic"), contact(3, "Anna")));
	}

	@Test
	public void umlautsInTheRightPlace() {
		assertEquals(Arrays.asList("Oskar", "Özil", "Paul"),
				sortedNames(contact(1, "Paul"), contact(2, "Özil"), contact(3, "Oskar")));
	}

	@Test
	public void keepsContactsWithTheSameName() {
		// a TreeSet drops entries the comparator calls equal
		assertEquals(3, sortedNames(contact(1, "Max"), contact(2, "Max"), contact(3, null)).size());
	}
}
