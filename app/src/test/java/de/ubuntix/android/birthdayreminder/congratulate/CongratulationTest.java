package de.ubuntix.android.birthdayreminder.congratulate;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class CongratulationTest {

	@Test
	public void firstName() {
		assertEquals("Heike", Congratulation.firstName("Heike Hiller"));
		assertEquals("Michael", Congratulation.firstName("  Michael Timeon Dangelmaier "));
		assertEquals("Tanya", Congratulation.firstName("Tanya"));
		assertEquals("", Congratulation.firstName(null));
		assertEquals("", Congratulation.firstName(" "));
	}
}
