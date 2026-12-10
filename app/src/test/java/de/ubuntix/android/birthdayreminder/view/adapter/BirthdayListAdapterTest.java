package de.ubuntix.android.birthdayreminder.view.adapter;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BirthdayListAdapterTest {

	@Test
	public void initialsOfTwoWords() {
		assertEquals("HH", BirthdayListAdapter.initials("Heike Hiller"));
	}

	@Test
	public void initialsOfThreeWordsUseFirstTwo() {
		assertEquals("MT", BirthdayListAdapter.initials("Michael Timeon Dangelmaier"));
	}

	@Test
	public void initialsAreUpperCase() {
		assertEquals("GR", BirthdayListAdapter.initials("goran Ristic"));
	}

	@Test
	public void initialsSkipLeadingSymbols() {
		assertEquals("M", BirthdayListAdapter.initials("_martin_liebezeit@web.de"));
	}

	@Test
	public void initialsOfEmptyName() {
		assertEquals("?", BirthdayListAdapter.initials(""));
		assertEquals("?", BirthdayListAdapter.initials(null));
		assertEquals("?", BirthdayListAdapter.initials("   "));
	}
}
