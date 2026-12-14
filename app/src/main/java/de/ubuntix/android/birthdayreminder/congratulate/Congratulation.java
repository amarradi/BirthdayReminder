package de.ubuntix.android.birthdayreminder.congratulate;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.ContactsContract.Data;
import android.telephony.PhoneNumberUtils;
import android.telephony.TelephonyManager;
import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import de.ubuntix.android.birthdayreminder.R;

/**
 * Ways to congratulate a contact: call, SMS, WhatsApp or any app (share),
 * each with the fitting numbers of the contact.
 * Only standard intents are used, the app itself needs no phone or SMS
 * permission: the user always confirms in the other app.
 */
public final class Congratulation {

	private static final String TAG = "Congratulation";
	private static final String WHATSAPP = "com.whatsapp";

	private static final String WHATSAPP_PROFILE = "vnd.android.cursor.item/vnd.com.whatsapp.profile";

	public static final int CHANNEL_CALL = 0;
	public static final int CHANNEL_SMS = 1;
	public static final int CHANNEL_WHATSAPP = 2;
	public static final int CHANNEL_SHARE = 3;

	public static final class Option {
		public final int channel;
		/** short, e.g. "Call" */
		public final int label;
		/** which number, e.g. "Mobile · 0170 1234567", or null */
		public final CharSequence detail;
		public final int icon;
		public final Intent intent;

		Option(int channel, int label, CharSequence detail, int icon, Intent intent) {
			this.channel = channel;
			this.label = label;
			this.detail = detail;
			this.icon = icon;
			this.intent = intent;
		}
	}

	private Congratulation() {
	}

	/**
	 * @return all phone numbers of the contact, each line once, primary and
	 *         mobile numbers first; numbers with WhatsApp are marked
	 */
	public static List<PhoneNumber> findPhoneNumbers(ContentResolver resolver, int contactId) {
		List<PhoneNumber> numbers = new ArrayList<PhoneNumber>();
		String[] projection = { Phone.NUMBER, Phone.TYPE, Phone.LABEL, Phone.IS_SUPER_PRIMARY, Phone.IS_PRIMARY };
		try (Cursor cursor = resolver.query(Phone.CONTENT_URI, projection, Phone.CONTACT_ID + " = ?",
				new String[] { String.valueOf(contactId) }, Phone._ID)) {
			while (cursor != null && cursor.moveToNext()) {
				String number = cursor.getString(0);
				if (number == null || number.trim().isEmpty()) {
					continue;
				}
				PhoneNumber phoneNumber = new PhoneNumber(number.trim(), cursor.getInt(1), cursor.getString(2),
						cursor.getInt(3) != 0 || cursor.getInt(4) != 0, null);
				int same = indexOf(numbers, phoneNumber.number);
				if (same < 0) {
					numbers.add(phoneNumber);
				} else if (phoneNumber.primary && !numbers.get(same).primary) {
					numbers.set(same, phoneNumber);
				}
			}
		} catch (RuntimeException e) {
			Log.w(TAG, "Reading the phone numbers failed", e);
		}

		// WhatsApp adds a profile row per number that has an account, e.g. 491701234567@s.whatsapp.net
		try (Cursor cursor = resolver.query(Data.CONTENT_URI, new String[] { Data.DATA1 },
				Data.CONTACT_ID + " = ? AND " + Data.MIMETYPE + " = ?",
				new String[] { String.valueOf(contactId), WHATSAPP_PROFILE }, null)) {
			while (cursor != null && cursor.moveToNext()) {
				String id = whatsAppId(cursor.getString(0));
				if (id.isEmpty()) {
					continue;
				}
				int same = indexOf(numbers, id);
				if (same >= 0) {
					numbers.set(same, numbers.get(same).withWhatsAppId(id));
				} else {
					numbers.add(new PhoneNumber("+" + id, Phone.TYPE_MOBILE, null, false, id));
				}
			}
		} catch (RuntimeException e) {
			Log.w(TAG, "Reading the WhatsApp accounts failed", e);
		}

		sort(numbers);
		return numbers;
	}

	/**
	 * Primary number first, then mobile numbers, else the order of the
	 * address book.
	 */
	static void sort(List<PhoneNumber> numbers) {
		Collections.sort(numbers, (a, b) -> {
			if (a.primary != b.primary) {
				return a.primary ? -1 : 1;
			}
			if (a.isMobile() != b.isMobile()) {
				return a.isMobile() ? -1 : 1;
			}
			return 0;
		});
	}

	static String whatsAppId(String jid) {
		if (jid == null) {
			return "";
		}
		int at = jid.indexOf('@');
		return PhoneNumber.digits(at < 0 ? jid : jid.substring(0, at));
	}

	private static int indexOf(List<PhoneNumber> numbers, String number) {
		for (int i = 0; i < numbers.size(); i++) {
			if (PhoneNumber.sameNumber(numbers.get(i).number, number)) {
				return i;
			}
		}
		return -1;
	}

	public static String message(Context context, String contactName) {
		return message(context, contactName, false);
	}

	/**
	 * @param belated the birthday is already over
	 */
	public static String message(Context context, String contactName, boolean belated) {
		return context.getString(belated ? R.string.congratulation_message_belated : R.string.congratulation_message,
				firstName(contactName));
	}

	static String firstName(String name) {
		if (name == null || name.trim().isEmpty()) {
			return "";
		}
		return name.trim().split("\\s+")[0];
	}

	/**
	 * All ways available for this contact, best first: every number can be
	 * called, mobile numbers get SMS, numbers with WhatsApp get WhatsApp.
	 */
	public static List<Option> options(Context context, String contactName, List<PhoneNumber> numbers) {
		return options(context, contactName, numbers, false);
	}

	public static List<Option> options(Context context, String contactName, List<PhoneNumber> numbers,
			boolean belated) {
		String text = message(context, contactName, belated);
		List<Option> options = new ArrayList<Option>();
		if (numbers == null) {
			numbers = Collections.emptyList();
		}

		for (PhoneNumber number : numbers) {
			if (number.isCallable()) {
				options.add(new Option(CHANNEL_CALL, R.string.action_call, detail(context, number), R.drawable.ic_call,
						new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number.number, null))));
			}
		}
		for (PhoneNumber number : numbers) {
			if (number.canReceiveSms()) {
				options.add(new Option(CHANNEL_SMS, R.string.action_sms, detail(context, number), R.drawable.ic_sms,
						new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number.number, null))
								.putExtra("sms_body", text)));
			}
		}
		if (isInstalled(context, WHATSAPP)) {
			options.addAll(whatsAppOptions(context, numbers, text));
		}

		Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
		options.add(new Option(CHANNEL_SHARE, R.string.action_share, null, R.drawable.ic_share,
				Intent.createChooser(share, context.getString(R.string.action_share))));
		return options;
	}

	/**
	 * The numbers WhatsApp knows: only these have a chat. Without WhatsApp's
	 * profile rows (contacts not synced) every number that takes SMS might.
	 */
	private static List<Option> whatsAppOptions(Context context, List<PhoneNumber> numbers, String text) {
		List<Option> options = new ArrayList<Option>();
		for (PhoneNumber number : numbers) {
			if (number.whatsAppId != null) {
				options.add(new Option(CHANNEL_WHATSAPP, R.string.action_whatsapp, detail(context, number),
						R.drawable.ic_chat, whatsAppChat(number.whatsAppId, text)));
			}
		}
		if (!options.isEmpty()) {
			return options;
		}
		for (PhoneNumber number : numbers) {
			if (number.canReceiveSms()) {
				options.add(new Option(CHANNEL_WHATSAPP, R.string.action_whatsapp, detail(context, number),
						R.drawable.ic_chat, whatsAppIntent(context, number.number, text)));
			}
		}
		return options;
	}

	/**
	 * @return e.g. "Mobile · 0170 1234567"
	 */
	private static CharSequence detail(Context context, PhoneNumber number) {
		CharSequence type = Phone.getTypeLabel(context.getResources(), number.type, number.customLabel);
		return context.getString(R.string.congratulate_number, type, number.number);
	}

	/**
	 * Opens the chat with the contact if the number can be written in
	 * international format, otherwise WhatsApp asks for the recipient.
	 */
	private static Intent whatsAppIntent(Context context, String phoneNumber, String text) {
		String e164 = PhoneNumberUtils.formatNumberToE164(phoneNumber, countryIso(context));
		if (e164 != null) {
			return whatsAppChat(PhoneNumber.digits(e164), text);
		}
		return new Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(WHATSAPP)
				.putExtra(Intent.EXTRA_TEXT, text);
	}

	private static Intent whatsAppChat(String id, String text) {
		Uri uri = Uri.parse("whatsapp://send?phone=" + id + "&text=" + Uri.encode(text));
		return new Intent(Intent.ACTION_VIEW, uri).setPackage(WHATSAPP);
	}

	private static String countryIso(Context context) {
		TelephonyManager telephony = context.getSystemService(TelephonyManager.class);
		String iso = telephony != null ? telephony.getNetworkCountryIso() : null;
		if (iso == null || iso.isEmpty()) {
			iso = telephony != null ? telephony.getSimCountryIso() : null;
		}
		if (iso == null || iso.isEmpty()) {
			iso = Locale.getDefault().getCountry();
		}
		return iso.toUpperCase(Locale.ROOT);
	}

	private static boolean isInstalled(Context context, String packageName) {
		try {
			context.getPackageManager().getPackageInfo(packageName, 0);
			return true;
		} catch (PackageManager.NameNotFoundException e) {
			return false;
		}
	}
}
