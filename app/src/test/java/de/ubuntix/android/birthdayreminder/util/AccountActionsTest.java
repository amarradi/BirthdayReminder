package de.ubuntix.android.birthdayreminder.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AccountActionsTest {

	private static final String PREFIX = "vnd.android.cursor.item/vnd.";

	@Test
	public void kindOfAction() {
		assertEquals(AccountActions.KIND_MESSAGE, AccountActions.kind(PREFIX + "com.whatsapp.profile"));
		assertEquals(AccountActions.KIND_MESSAGE, AccountActions.kind(PREFIX + "org.thoughtcrime.securesms.contact"));
		assertEquals(AccountActions.KIND_MESSAGE, AccountActions.kind(PREFIX + "ch.threema.app.profile"));
		assertEquals(AccountActions.KIND_CALL, AccountActions.kind(PREFIX + "com.whatsapp.voip.call"));
		assertEquals(AccountActions.KIND_CALL, AccountActions.kind(PREFIX + "org.thoughtcrime.securesms.call"));
		assertEquals(AccountActions.KIND_CALL, AccountActions.kind(PREFIX + "ch.threema.app.call"));
		assertEquals(AccountActions.KIND_VIDEO, AccountActions.kind(PREFIX + "com.whatsapp.video.call"));
		assertEquals(AccountActions.KIND_VIDEO, AccountActions.kind(PREFIX + "org.thoughtcrime.securesms.videocall"));
	}
}
