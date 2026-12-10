package de.ubuntix.android.birthdayreminder.util;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.view.ActionSheet;

/**
 * Opens a contact in the app of one of its accounts: messengers (WhatsApp,
 * Signal, Threema, Telegram, ...) store actions like "Message to ..." as
 * data rows of their own type in the address book, the same rows the
 * contacts app shows. Viewing such a row opens the chat or starts the call.
 */
public final class AccountActions {

	private static final String TAG = "AccountActions";

	// data rows of other apps, e.g. vnd.android.cursor.item/vnd.com.whatsapp.profile
	private static final String APP_MIMETYPES = "vnd.android.cursor.item/vnd.%";

	private AccountActions() {
	}

	/**
	 * Tap: the chat in the messenger, or the contact in the contacts app.
	 *
	 * @param accountPackage package of the app owning the account, or null
	 */
	public static void open(Activity activity, int contactId, int rawContactId, String accountPackage) {
		List<ActionSheet.Action> actions = actions(activity, rawContactId, accountPackage);
		// messages come first
		for (ActionSheet.Action action : actions) {
			try {
				activity.startActivity(action.intent);
				return;
			} catch (ActivityNotFoundException | SecurityException e) {
				Log.d(TAG, "Account action not available: " + action.intent.getType());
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
	 * Long tap: all actions of the messenger (message, voice and video call).
	 *
	 * @return false if the account offers no actions
	 */
	public static boolean showAll(Activity activity, CharSequence accountTitle, int rawContactId,
			String accountPackage) {
		List<ActionSheet.Action> actions = actions(activity, rawContactId, accountPackage);
		if (actions.isEmpty()) {
			return false;
		}
		ActionSheet.show(activity, accountTitle, null, actions);
		return true;
	}

	/**
	 * The account's actions, messages first, calls last.
	 */
	private static List<ActionSheet.Action> actions(Activity activity, int rawContactId, String accountPackage) {
		List<ActionSheet.Action> messages = new ArrayList<ActionSheet.Action>();
		List<ActionSheet.Action> calls = new ArrayList<ActionSheet.Action>();
		if (accountPackage == null) {
			return messages;
		}

		try (Cursor cursor = activity.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
				// DATA3: the text the messenger shows, e.g. "Voice call to +49 ..."
				new String[] { ContactsContract.Data._ID, ContactsContract.Data.MIMETYPE, ContactsContract.Data.DATA3 },
				ContactsContract.Data.RAW_CONTACT_ID + "=? AND " + ContactsContract.Data.MIMETYPE + " LIKE ?",
				new String[] { String.valueOf(rawContactId), APP_MIMETYPES }, ContactsContract.Data._ID)) {
			while (cursor != null && cursor.moveToNext()) {
				String mimetype = cursor.getString(1);
				Uri uri = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, cursor.getLong(0));
				// only the account's own app: file managers and others accept any type, too
				Intent intent = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mimetype).setPackage(accountPackage);

				int kind = kind(mimetype);
				String label = cursor.getString(2);
				if (TextUtils.isEmpty(label)) {
					label = activity.getString(kind == KIND_VIDEO ? R.string.action_video_call
							: kind == KIND_CALL ? R.string.action_voice_call : R.string.action_message);
				}
				int icon = kind == KIND_VIDEO ? R.drawable.ic_videocam
						: kind == KIND_CALL ? R.drawable.ic_call : R.drawable.ic_chat;
				(kind == KIND_MESSAGE ? messages : calls).add(new ActionSheet.Action(label, icon, intent));
			}
		} catch (RuntimeException e) {
			Log.w(TAG, "Reading account actions failed", e);
		}
		messages.addAll(calls);
		return messages;
	}

	static final int KIND_MESSAGE = 0;
	static final int KIND_CALL = 1;
	static final int KIND_VIDEO = 2;

	static int kind(String mimetype) {
		String type = mimetype.toLowerCase(Locale.ROOT);
		if (type.contains("video")) {
			return KIND_VIDEO;
		} else if (type.contains("call") || type.contains("voip")) {
			return KIND_CALL;
		}
		return KIND_MESSAGE;
	}
}
