package de.ubuntix.android.birthdayreminder.database;

import static org.junit.Assert.assertEquals;

import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;

public class NightModeTest {

	@Test
	public void lightAndDarkOverrideTheSystem() {
		assertEquals(AppCompatDelegate.MODE_NIGHT_NO, Preferences.toNightMode("light"));
		assertEquals(AppCompatDelegate.MODE_NIGHT_YES, Preferences.toNightMode("dark"));
	}

	@Test
	public void systemIsTheDefault() {
		assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, Preferences.toNightMode("system"));
		// not set yet, e.g. after an update from a version without this setting
		assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, Preferences.toNightMode(null));
		assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, Preferences.toNightMode("unknown"));
	}
}
