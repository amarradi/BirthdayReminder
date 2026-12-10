package de.ubuntix.android.birthdayreminder.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AccountActionsTest {

	@Test
	public void callsAreRecognized() {
		assertFalse(AccountActions.isCall("vnd.android.cursor.item/vnd.com.whatsapp.profile"));
		assertFalse(AccountActions.isCall("vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.contact"));
		assertFalse(AccountActions.isCall("vnd.android.cursor.item/vnd.ch.threema.app.profile"));
		assertTrue(AccountActions.isCall("vnd.android.cursor.item/vnd.com.whatsapp.voip.call"));
		assertTrue(AccountActions.isCall("vnd.android.cursor.item/vnd.com.whatsapp.video.call"));
		assertTrue(AccountActions.isCall("vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.videocall"));
		assertTrue(AccountActions.isCall("vnd.android.cursor.item/vnd.ch.threema.app.call"));
	}
}
