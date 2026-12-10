package de.ubuntix.android.birthdayreminder.congratulate;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.telephony.PhoneNumberUtils;
import android.telephony.TelephonyManager;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import de.ubuntix.android.birthdayreminder.R;

/**
 * Ways to congratulate a contact: call, SMS, WhatsApp or any app (share).
 * Only standard intents are used, the app itself needs no phone or SMS
 * permission: the user always confirms in the other app.
 */
public final class Congratulation {

	private static final String TAG = "Congratulation";
	private static final String WHATSAPP = "com.whatsapp";

	public static final class Option {
		public final int label;
		public final int icon;
		public final Intent intent;

		Option(int label, int icon, Intent intent) {
			this.label = label;
			this.icon = icon;
			this.intent = intent;
		}
	}

	private Congratulation() {
	}

	/**
	 * @return the best phone number of the contact (primary, else mobile,
	 *         else any), or null
	 */
	public static String findPhoneNumber(ContentResolver resolver, int contactId) {
		String[] projection = { Phone.NUMBER, Phone.TYPE, Phone.IS_SUPER_PRIMARY, Phone.IS_PRIMARY };
		String sortOrder = Phone.IS_SUPER_PRIMARY + " DESC, " + Phone.IS_PRIMARY + " DESC";
		String best = null;
		try (Cursor cursor = resolver.query(Phone.CONTENT_URI, projection, Phone.CONTACT_ID + " = ?",
				new String[] { String.valueOf(contactId) }, sortOrder)) {
			if (cursor == null) {
				return null;
			}
			while (cursor.moveToNext()) {
				String number = cursor.getString(0);
				if (number == null || number.trim().isEmpty()) {
					continue;
				}
				boolean primary = cursor.getInt(2) != 0 || cursor.getInt(3) != 0;
				boolean mobile = cursor.getInt(1) == Phone.TYPE_MOBILE;
				if (primary || mobile) {
					return number;
				}
				if (best == null) {
					best = number;
				}
			}
		} catch (RuntimeException e) {
			Log.w(TAG, "Reading the phone number failed", e);
		}
		return best;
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
	 * All ways available for this contact, best first.
	 */
	public static List<Option> options(Context context, String contactName, String phoneNumber) {
		return options(context, contactName, phoneNumber, false);
	}

	public static List<Option> options(Context context, String contactName, String phoneNumber, boolean belated) {
		String text = message(context, contactName, belated);
		List<Option> options = new ArrayList<Option>();

		if (phoneNumber != null) {
			options.add(new Option(R.string.action_call, R.drawable.ic_call,
					new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phoneNumber, null))));
			options.add(new Option(R.string.action_sms, R.drawable.ic_sms,
					new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", phoneNumber, null))
							.putExtra("sms_body", text)));
			if (isInstalled(context, WHATSAPP)) {
				options.add(new Option(R.string.action_whatsapp, R.drawable.ic_chat,
						whatsAppIntent(context, phoneNumber, text)));
			}
		}

		Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
		options.add(new Option(R.string.action_share, R.drawable.ic_share,
				Intent.createChooser(share, context.getString(R.string.action_share))));
		return options;
	}

	/**
	 * Opens the chat with the contact if the number can be written in
	 * international format, otherwise WhatsApp asks for the recipient.
	 */
	private static Intent whatsAppIntent(Context context, String phoneNumber, String text) {
		String e164 = PhoneNumberUtils.formatNumberToE164(phoneNumber, countryIso(context));
		if (e164 != null) {
			Uri uri = Uri.parse("whatsapp://send?phone=" + e164.replace("+", "") + "&text=" + Uri.encode(text));
			return new Intent(Intent.ACTION_VIEW, uri).setPackage(WHATSAPP);
		}
		return new Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(WHATSAPP)
				.putExtra(Intent.EXTRA_TEXT, text);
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
