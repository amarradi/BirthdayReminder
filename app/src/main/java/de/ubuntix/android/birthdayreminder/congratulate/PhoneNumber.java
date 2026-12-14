package de.ubuntix.android.birthdayreminder.congratulate;

import android.provider.ContactsContract.CommonDataKinds.Phone;

/**
 * A phone number of a contact, as the address book stores it.
 */
public final class PhoneNumber {

	public final String number;
	/** {@link Phone#TYPE}, e.g. {@link Phone#TYPE_MOBILE} */
	public final int type;
	/** the user's own label for {@link Phone#TYPE_CUSTOM}, or null */
	public final String customLabel;
	public final boolean primary;
	/** the digits of the WhatsApp account of this number, or null */
	final String whatsAppId;

	PhoneNumber(String number, int type, String customLabel, boolean primary, String whatsAppId) {
		this.number = number;
		this.type = type;
		this.customLabel = customLabel;
		this.primary = primary;
		this.whatsAppId = whatsAppId;
	}

	PhoneNumber withWhatsAppId(String id) {
		return new PhoneNumber(this.number, this.type, this.customLabel, this.primary, id);
	}

	/**
	 * Fax, pager and telex numbers can neither be called nor messaged.
	 */
	boolean isCallable() {
		switch (this.type) {
		case Phone.TYPE_FAX_HOME:
		case Phone.TYPE_FAX_WORK:
		case Phone.TYPE_OTHER_FAX:
		case Phone.TYPE_PAGER:
		case Phone.TYPE_WORK_PAGER:
		case Phone.TYPE_TELEX:
			return false;
		default:
			return true;
		}
	}

	/**
	 * Landlines get no SMS: home, work, main lines and the like. Numbers
	 * with an unknown type (other, custom) might be mobile.
	 */
	boolean canReceiveSms() {
		if (!isCallable()) {
			return false;
		}
		switch (this.type) {
		case Phone.TYPE_HOME:
		case Phone.TYPE_WORK:
		case Phone.TYPE_COMPANY_MAIN:
		case Phone.TYPE_ISDN:
		case Phone.TYPE_TTY_TDD:
			return false;
		default:
			return true;
		}
	}

	boolean isMobile() {
		return this.type == Phone.TYPE_MOBILE || this.type == Phone.TYPE_WORK_MOBILE || this.type == Phone.TYPE_MMS;
	}

	/**
	 * @return only the digits of the number, without + or spaces
	 */
	static String digits(String number) {
		if (number == null) {
			return "";
		}
		StringBuilder digits = new StringBuilder();
		for (int i = 0; i < number.length(); i++) {
			char c = number.charAt(i);
			if (c >= '0' && c <= '9') {
				digits.append(c);
			}
		}
		return digits.toString();
	}

	/**
	 * Whether two numbers are the same line, also when one is written
	 * nationally (0170 ...) and the other internationally (+49 170 ...): the
	 * last digits, without the prefixes, must be equal.
	 */
	static boolean sameNumber(String a, String b) {
		String x = digits(a);
		String y = digits(b);
		if (x.isEmpty() || y.isEmpty()) {
			return false;
		}
		if (x.equals(y)) {
			return true;
		}
		int length = Math.min(Math.min(x.length(), y.length()), 9);
		if (length < 6) {
			return false;
		}
		return x.endsWith(y.substring(y.length() - length)) && y.endsWith(x.substring(x.length() - length));
	}
}
