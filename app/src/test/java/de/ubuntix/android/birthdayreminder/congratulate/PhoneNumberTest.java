package de.ubuntix.android.birthdayreminder.congratulate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.provider.ContactsContract.CommonDataKinds.Phone;

import org.junit.Test;

public class PhoneNumberTest {

	private static PhoneNumber number(int type) {
		return new PhoneNumber("0170 1234567", type, null, false, null);
	}

	@Test
	public void sameNumber() {
		assertTrue(PhoneNumber.sameNumber("0170 1234567", "+49 170 1234567"));
		assertTrue(PhoneNumber.sameNumber("+49 (170) 123-4567", "491701234567"));
		assertTrue(PhoneNumber.sameNumber("06221 123456", "06221123456"));
		assertFalse(PhoneNumber.sameNumber("0170 1234567", "0170 1234568"));
		assertFalse(PhoneNumber.sameNumber("06221 123456", "0170 1234567"));
		assertFalse(PhoneNumber.sameNumber("112", "0112"));
		assertFalse(PhoneNumber.sameNumber("", "0170 1234567"));
	}

	@Test
	public void landlineAndMobileCanBeCalled() {
		assertTrue(number(Phone.TYPE_HOME).isCallable());
		assertTrue(number(Phone.TYPE_MOBILE).isCallable());
	}

	@Test
	public void faxIsNotCalled() {
		assertFalse(number(Phone.TYPE_FAX_HOME).isCallable());
		assertFalse(number(Phone.TYPE_PAGER).isCallable());
	}

	@Test
	public void whatsAppId() {
		assertEquals("491701234567", Congratulation.whatsAppId("491701234567@s.whatsapp.net"));
		assertEquals("", Congratulation.whatsAppId(null));
	}
}
