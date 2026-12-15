package de.ubuntix.android.birthdayreminder.congratulate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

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

	@Test
	public void chatRowsOfMessengers() {
		String prefix = "vnd.android.cursor.item/vnd.";
		assertTrue(Congratulation.isChatRow(prefix + "org.thoughtcrime.securesms.contact", Congratulation.SIGNAL_ROWS));
		assertFalse(Congratulation.isChatRow(prefix + "org.thoughtcrime.securesms.call", Congratulation.SIGNAL_ROWS));
		assertFalse(Congratulation.isChatRow(prefix + "org.thoughtcrime.securesms.videocall",
				Congratulation.SIGNAL_ROWS));
		assertTrue(Congratulation.isChatRow(prefix + "ch.threema.app.profile", Congratulation.THREEMA_ROWS));
		assertFalse(Congratulation.isChatRow(prefix + "ch.threema.app.call", Congratulation.THREEMA_ROWS));
		assertFalse(Congratulation.isChatRow(prefix + "com.whatsapp.profile", Congratulation.SIGNAL_ROWS));
		assertFalse(Congratulation.isChatRow(null, Congratulation.THREEMA_ROWS));
	}
}
