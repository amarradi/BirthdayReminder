package de.ubuntix.android.birthdayreminder.congratulate;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.ContactsContract.Data;
import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.util.AccountActions;

/**
 * Ways to congratulate a contact: call, the messengers the contact uses
 * (WhatsApp, Signal, Threema) or any app (share).
 * Only standard intents are used, the app itself needs no phone
 * permission: the user always confirms in the other app.
 */
public final class Congratulation {

	private static final String TAG = "Congratulation";
	private static final String WHATSAPP = "com.whatsapp";

	private static final String WHATSAPP_PROFILE = "vnd.android.cursor.item/vnd.com.whatsapp.profile";

	// Signal and Threema add data rows for their contacts, e.g. "Message +49 ..."
	static final String SIGNAL_ROWS = "vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.";
	static final String THREEMA_ROWS = "vnd.android.cursor.item/vnd.ch.threema.app.";
	private static final String[] SIGNAL_PACKAGES = { "org.thoughtcrime.securesms" };
	private static final String[] THREEMA_PACKAGES = { "ch.threema.app", "ch.threema.app.libre",
			"ch.threema.app.work" };

	public static final int CHANNEL_CALL = 0;
	public static final int CHANNEL_WHATSAPP = 2;
	public static final int CHANNEL_SHARE = 3;
	public static final int CHANNEL_SIGNAL = 4;
	public static final int CHANNEL_THREEMA = 5;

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
	 * All ways for this contact, best first: every number can be called,
	 * then only the messengers the contact uses (WhatsApp for each number
	 * with an account, Signal, Threema), then any app. No SMS.
	 *
	 * @param belated the birthday is already over
	 */
	public static List<Option> options(Context context, int contactId, String contactName, List<PhoneNumber> numbers,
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
		if (isInstalled(context, WHATSAPP)) {
			// only numbers with a WhatsApp account, no guessing
			for (PhoneNumber number : numbers) {
				if (number.whatsAppId != null) {
					options.add(new Option(CHANNEL_WHATSAPP, R.string.action_whatsapp, detail(context, number),
							R.drawable.ic_chat, whatsAppChat(number.whatsAppId, text)));
				}
			}
		}
		addMessengerChat(context, contactId, SIGNAL_ROWS, SIGNAL_PACKAGES, CHANNEL_SIGNAL, R.string.action_signal,
				options);
		addMessengerChat(context, contactId, THREEMA_ROWS, THREEMA_PACKAGES, CHANNEL_THREEMA,
				R.string.action_threema, options);

		Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
		options.add(new Option(CHANNEL_SHARE, R.string.action_share, null, R.drawable.ic_share,
				Intent.createChooser(share, context.getString(R.string.action_share))));
		return options;
	}

	/**
	 * The buttons of the birthday notification: the best option of each way,
	 * all numbers only fit in the app's sheet.
	 */
	public static List<Option> notificationOptions(Context context, int contactId, String contactName,
			List<PhoneNumber> numbers) {
		List<Option> options = new ArrayList<Option>();
		Set<Integer> channels = new HashSet<Integer>();
		for (Option option : options(context, contactId, contactName, numbers, false)) {
			if (channels.add(option.channel)) {
				options.add(option);
			}
		}
		return options;
	}

	/**
	 * Adds the chat with the contact in a messenger, if the messenger is
	 * installed and the contact has an account there: viewing the
	 * messenger's data row opens the chat, like in the contacts app.
	 */
	private static void addMessengerChat(Context context, int contactId, String rowPrefix, String[] packages,
			int channel, int label, List<Option> options) {
		String packageName = null;
		for (String candidate : packages) {
			if (isInstalled(context, candidate)) {
				packageName = candidate;
				break;
			}
		}
		if (packageName == null) {
			return;
		}
		try (Cursor cursor = context.getContentResolver().query(Data.CONTENT_URI,
				new String[] { Data._ID, Data.MIMETYPE }, Data.CONTACT_ID + " = ? AND " + Data.MIMETYPE + " LIKE ?",
				new String[] { String.valueOf(contactId), rowPrefix + "%" }, Data._ID)) {
			while (cursor != null && cursor.moveToNext()) {
				String mimetype = cursor.getString(1);
				if (isChatRow(mimetype, rowPrefix)) {
					Uri row = ContentUris.withAppendedId(Data.CONTENT_URI, cursor.getLong(0));
					options.add(new Option(channel, label, null, R.drawable.ic_chat,
							new Intent(Intent.ACTION_VIEW).setDataAndType(row, mimetype).setPackage(packageName)));
					return;
				}
			}
		} catch (RuntimeException e) {
			Log.w(TAG, "Reading the messenger accounts failed", e);
		}
	}

	/**
	 * @return whether the data row of a messenger opens a chat (not a call)
	 */
	static boolean isChatRow(String mimetype, String rowPrefix) {
		return mimetype != null && mimetype.startsWith(rowPrefix)
				&& AccountActions.kind(mimetype) == AccountActions.KIND_MESSAGE;
	}

	/**
	 * @return e.g. "Mobile · 0170 1234567"
	 */
	private static CharSequence detail(Context context, PhoneNumber number) {
		CharSequence type = Phone.getTypeLabel(context.getResources(), number.type, number.customLabel);
		return context.getString(R.string.congratulate_number, type, number.number);
	}

	private static Intent whatsAppChat(String id, String text) {
		Uri uri = Uri.parse("whatsapp://send?phone=" + id + "&text=" + Uri.encode(text));
		return new Intent(Intent.ACTION_VIEW, uri).setPackage(WHATSAPP);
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
