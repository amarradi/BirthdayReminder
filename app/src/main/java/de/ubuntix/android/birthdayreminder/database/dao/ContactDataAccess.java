package de.ubuntix.android.birthdayreminder.database.dao;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract.CommonDataKinds.Event;
import android.provider.ContactsContract.Contacts;
import android.provider.ContactsContract.Data;
import android.provider.ContactsContract.RawContacts;
import android.util.Log;
import de.ubuntix.android.birthdayreminder.model.Contact;
import de.ubuntix.android.birthdayreminder.model.DateOfBirth;
import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.util.DatabaseUtils;

public class ContactDataAccess {

	private static final String TAG = "ContactDataAccess";

	private final ContentResolver contentResolver;

	public ContactDataAccess(ContentResolver contentResolver) {
		this.contentResolver = contentResolver;
	}

	public List<Contact> getAll() {
		return load(null);
	}

	public Contact get(int contactId) {
		List<Contact> contacts = load(contactId);
		return contacts.isEmpty() ? null : contacts.get(0);
	}

	/**
	 * @param contactId only this contact, or null for all contacts
	 */
	private List<Contact> load(Integer contactId) {
		List<DBContact> dbContacts = getDBContactsById(contactId);
		List<DBRawContact> dbRawContacts = getDBRawContactsById(contactId);
		List<DBData> dbDatas = getDBDatasByRawContactId(contactId);

		Map<Integer, ContactImpl> contacts = new LinkedHashMap<Integer, ContactImpl>();
		for (DBContact dbContact : dbContacts) {
			ContactImpl contact = new ContactImpl(dbContact._id, dbContact.display_name);
			contacts.put(dbContact._id, contact);
		}

		Map<Integer, RawContactImpl> rawContacts = new LinkedHashMap<Integer, RawContactImpl>();
		for (DBRawContact dbRawContact : dbRawContacts) {
			ContactImpl contact = contacts.get(dbRawContact.contact_id);
			if (contact != null) {
				RawContactImpl rawContact = new RawContactImpl(dbRawContact._id, contact, dbRawContact.account_type,
						dbRawContact.account_name);
				contact.rawContacts.add(rawContact);
				rawContacts.put(dbRawContact._id, rawContact);
			}
		}

		for (DBData dbData : dbDatas) {
			RawContactImpl rawContact = rawContacts.get(dbData.raw_contact_id);
			if (rawContact != null) {
				Calendar date;
				date = CalendarUtils.parseCalendar(dbData.data1);
				if (date != null) {
					DateOfBirth dateOfBirth = new DateOfBirthImpl(dbData._id, rawContact, date);
					rawContact.datesOfBirth.add(dateOfBirth);
				}
			}
		}

		return new ArrayList<Contact>(contacts.values());
	}

	private List<DBContact> getDBContactsById(Integer contactId) {
		String[] projection = new String[] { Contacts._ID, Contacts.DISPLAY_NAME };
		String selection = contactId == null ? null : Contacts._ID + " = ?";
		String[] selectionArgs = contactId == null ? null : new String[] { String.valueOf(contactId) };

		Cursor cursor = query(Contacts.CONTENT_URI, projection, selection, selectionArgs, null);

		return DatabaseUtils.createList(DBContact.class, cursor);
	}

	private List<DBRawContact> getDBRawContactsById(Integer contactId) {
		String[] projection = new String[] { RawContacts._ID, RawContacts.CONTACT_ID, RawContacts.ACCOUNT_TYPE,
				RawContacts.ACCOUNT_NAME };
		String selection = contactId == null ? null : RawContacts.CONTACT_ID + " = ?";
		String[] selectionArgs = contactId == null ? null : new String[] { String.valueOf(contactId) };

		Cursor cursor = query(RawContacts.CONTENT_URI, projection, selection, selectionArgs,
				null);

		return DatabaseUtils.createList(DBRawContact.class, cursor);
	}

	private List<DBData> getDBDatasByRawContactId(Integer contactId) {
		String[] projection = new String[] { Data._ID, Data.RAW_CONTACT_ID, Data.DATA1 };
		String selection = Data.MIMETYPE + " = ? AND " + Data.DATA2 + " = ?";
		String[] selectionArgs = new String[] { Event.CONTENT_ITEM_TYPE, String.valueOf(Event.TYPE_BIRTHDAY) };
		if (contactId != null) {
			selection += " AND " + Data.CONTACT_ID + " = ?";
			selectionArgs = new String[] { selectionArgs[0], selectionArgs[1], String.valueOf(contactId) };
		}

		Cursor cursor = query(Data.CONTENT_URI, projection, selection, selectionArgs,
				Data.DATA1);

		return DatabaseUtils.createList(DBData.class, cursor);
	}

	/**
	 * A query that never throws: without contacts provider (rudimentary
	 * Android) or without permission (revoked in the system settings) the
	 * result is just empty.
	 */
	private Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
		try {
			return this.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder);
		} catch (RuntimeException e) {
			Log.w(TAG, "Query of " + uri + " failed", e);
			return null;
		}
	}

	public static class DBContact {
		private int _id;
		private String display_name;
	}

	public static class DBRawContact {
		private int _id;
		private int contact_id;
		private String account_type;
		private String account_name;
	}

	public static class DBData {
		private int _id;
		private int raw_contact_id;
		private String data1;
	}
}
