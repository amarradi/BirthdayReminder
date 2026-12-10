package de.ubuntix.android.birthdayreminder.database;

import java.util.Calendar;
import java.util.List;

import android.content.ContentProviderClient;
import android.content.ContentResolver;
import android.content.Context;
import android.os.Build;
import android.provider.ContactsContract;

import de.ubuntix.android.birthdayreminder.database.dao.ContactDataAccess;
import de.ubuntix.android.birthdayreminder.database.dao.DateOfBirthDataAccess;
import de.ubuntix.android.birthdayreminder.model.Contact;
import de.ubuntix.android.birthdayreminder.model.DateOfBirth;
import de.ubuntix.android.birthdayreminder.model.RawContact;

public class Database {

	private final ContactDataAccess contactDataAccess;
	private final DateOfBirthDataAccess dateOfBirthDataAccess;

	/**
	 * Rudimentary Android builds (and some TV or car devices) come without
	 * the system contacts provider: then there is no address book at all.
	 */
	public static boolean isAddressBookAvailable(Context context) {
		ContentProviderClient client = context.getContentResolver()
				.acquireContentProviderClient(ContactsContract.AUTHORITY);
		if (client == null) {
			return false;
		}
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
			client.close();
		} else {
			client.release();
		}
		return true;
	}

	public Database(ContentResolver contentResolver) {
		this.contactDataAccess = new ContactDataAccess(contentResolver);
		this.dateOfBirthDataAccess = new DateOfBirthDataAccess(contentResolver);
	}

	public List<Contact> getAllContacts() {
		return this.contactDataAccess.getAll();
	}

	public Contact getContact(int contactId) {
		return this.contactDataAccess.get(contactId);
	}

	public void createDateOfBirth(RawContact rawContact, Calendar date) {
		this.dateOfBirthDataAccess.create(rawContact, date);
	}

	public void updateDateOfBirth(DateOfBirth dateOfBirth, Calendar newDate) {
		this.dateOfBirthDataAccess.update(dateOfBirth, newDate);
	}

	public void deleteDateOfBirth(DateOfBirth dateOfBirth) {
		this.dateOfBirthDataAccess.delete(dateOfBirth);
	}
}
