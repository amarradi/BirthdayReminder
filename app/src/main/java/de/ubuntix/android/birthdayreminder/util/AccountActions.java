package de.ubuntix.android.birthdayreminder.util;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.util.Log;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import de.ubuntix.android.birthdayreminder.R;

/**
 * Opens a contact in the app of one of its accounts: messengers (WhatsApp,
 * Signal, Threema, Telegram, ...) store actions like "Message to ..." as
 * data rows of their own type in the address book, the same rows the
 * contacts app shows. Viewing such a row opens the chat.
 */
public final class AccountActions {

	private static final String TAG = "AccountActions";

	// data rows of other apps, e.g. vnd.android.cursor.item/vnd.com.whatsapp.profile
	private static final String APP_MIMETYPES = "vnd.android.cursor.item/vnd.%";

	private AccountActions() {
	}

	/**
	 * @param accountPackage package of the app owning the account, or null
	 */
	public static void open(Activity activity, int contactId, int rawContactId, String accountPackage) {
		// only the account's own app: file managers and others accept any type, too
		List<Intent> intents = accountPackage == null ? new ArrayList<Intent>()
				: messengerIntents(activity, rawContactId);
		for (Intent intent : intents) {
			intent.setPackage(accountPackage);
			try {
				activity.startActivity(intent);
				return;
			} catch (ActivityNotFoundException | SecurityException e) {
				Log.d(TAG, "Account action not available: " + intent.getType());
			}
		}

		// no messenger: show the contact in the contacts app
		Intent view = new Intent(Intent.ACTION_VIEW,
				ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId));
		ResolveInfo contactsApp = activity.getPackageManager().resolveActivity(
				Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS), 0);
		if (contactsApp != null && contactsApp.activityInfo != null) {
			view.setPackage(contactsApp.activityInfo.packageName);
		}
		try {
			activity.startActivity(view);
		} catch (ActivityNotFoundException e) {
			Toast.makeText(activity, R.string.no_app_found, Toast.LENGTH_SHORT).show();
		}
	}

	/**
	 * Message actions first, calls last.
	 */
	private static List<Intent> messengerIntents(Activity activity, int rawContactId) {
		List<Intent> messages = new ArrayList<Intent>();
		List<Intent> calls = new ArrayList<Intent>();
		try (Cursor cursor = activity.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
				new String[] { ContactsContract.Data._ID, ContactsContract.Data.MIMETYPE },
				ContactsContract.Data.RAW_CONTACT_ID + "=? AND " + ContactsContract.Data.MIMETYPE + " LIKE ?",
				new String[] { String.valueOf(rawContactId), APP_MIMETYPES }, ContactsContract.Data._ID)) {
			while (cursor != null && cursor.moveToNext()) {
				String mimetype = cursor.getString(1);
				Uri uri = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, cursor.getLong(0));
				Intent intent = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mimetype);
				(isCall(mimetype) ? calls : messages).add(intent);
			}
		} catch (RuntimeException e) {
			Log.w(TAG, "Reading account actions failed", e);
		}
		messages.addAll(calls);
		return messages;
	}

	static boolean isCall(String mimetype) {
		String type = mimetype.toLowerCase(Locale.ROOT);
		return type.contains("call") || type.contains("voip") || type.contains("video");
	}
}
