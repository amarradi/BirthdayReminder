package de.ubuntix.android.birthdayreminder;

import android.Manifest;
import android.accounts.AccountManager;
import android.accounts.AuthenticatorDescription;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

import de.ubuntix.android.birthdayreminder.database.Database;
import de.ubuntix.android.birthdayreminder.model.Contact;
import de.ubuntix.android.birthdayreminder.model.DateOfBirth;
import de.ubuntix.android.birthdayreminder.model.RawContact;
import de.ubuntix.android.birthdayreminder.util.AccountActions;
import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.util.Transitions;
import de.ubuntix.android.birthdayreminder.util.WindowInsetsHelper;
import de.ubuntix.android.birthdayreminder.view.ContactPhotoLoader;
import de.ubuntix.android.birthdayreminder.view.DateOfBirthEditDialog;
import de.ubuntix.android.birthdayreminder.view.adapter.BirthdayListAdapter;

/**
 * Shows the birthdays of one contact, one card per account (raw contact).
 */
public class BirthdayEditor extends AppCompatActivity {

	public static final String CONTACT_ID = "contact_id";
	private static final int NO_CONTACT_ID = Integer.MIN_VALUE;
	private static final int PERMISSIONS_REQUEST_WRITE_CONTACTS = 2;

	private final DateFormat dateFormatter = DateFormat.getDateInstance(DateFormat.LONG);
	private final Map<String, AuthenticatorDescription> authenticators = new HashMap<String, AuthenticatorDescription>();

	private Database db;
	private Contact contact;
	private ViewGroup accounts;
	private ContactPhotoLoader photoLoader;

	// action waiting for the WRITE_CONTACTS permission
	private Runnable pendingWriteAction;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		Transitions.setup(this);
		EdgeToEdge.enable(this);
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_editor);

		MaterialToolbar toolbar = findViewById(R.id.toolbar);
		toolbar.setNavigationOnClickListener(v -> finishAfterTransition());
		this.accounts = findViewById(R.id.accounts);
		WindowInsetsHelper.padForSystemBars(findViewById(R.id.content));

		// check if contact id is valid
		this.db = new Database(getContentResolver());
		int contactId = getIntent().getIntExtra(CONTACT_ID, NO_CONTACT_ID);
		this.contact = this.db.getContact(contactId);
		if (this.contact == null) {
			finish();
			return;
		}
		// name and picture at the top instead of in the toolbar
		setTitle(this.contact.getName());
		((TextView) findViewById(R.id.name)).setText(this.contact.getName());
		TextView avatar = findViewById(R.id.avatar);
		avatar.setText(BirthdayListAdapter.initials(this.contact.getName()));
		avatar.getBackground().mutate().setTint(
				MaterialColors.getColor(avatar, com.google.android.material.R.attr.colorPrimaryContainer));
		avatar.setTextColor(
				MaterialColors.getColor(avatar, com.google.android.material.R.attr.colorOnPrimaryContainer));
		this.photoLoader = new ContactPhotoLoader(getContentResolver(),
				getResources().getDimensionPixelSize(R.dimen.editor_avatar_size));
		this.photoLoader.bind(findViewById(R.id.avatar_photo), this.contact.getId());

		// pre-load information about all account types
		for (AuthenticatorDescription authDesc : AccountManager.get(this).getAuthenticatorTypes()) {
			this.authenticators.put(authDesc.type, authDesc);
		}

		updateView();
	}

	@Override
	protected void onDestroy() {
		if (this.photoLoader != null) {
			this.photoLoader.shutdown();
		}
		super.onDestroy();
	}

	private void updateView() {
		// re-read the contact: a birthday may just have been added, changed or deleted
		Contact reloaded = this.db.getContact(this.contact.getId());
		if (reloaded != null) {
			this.contact = reloaded;
		}

		this.accounts.removeAllViews();
		LayoutInflater inflater = getLayoutInflater();

		// a contact has one birthday: once it is saved in any account, the other
		// accounts are only listed (compact), without "add birthday"
		boolean hasBirthday = false;
		for (RawContact rawContact : this.contact.getRawContacts()) {
			hasBirthday |= !rawContact.getDatesOfBirth().isEmpty();
		}

		for (RawContact rawContact : this.contact.getRawContacts()) {
			View card = inflater.inflate(R.layout.item_account, this.accounts, false);
			bindAccount(card, rawContact);

			if (hasBirthday && rawContact.getDatesOfBirth().isEmpty()) {
				card.findViewById(R.id.divider).setVisibility(View.GONE);
				card.findViewById(R.id.dates).setVisibility(View.GONE);
				card.findViewById(R.id.add).setVisibility(View.GONE);
				View content = card.findViewById(R.id.account_content);
				content.setPadding(content.getPaddingLeft(), content.getPaddingTop(), content.getPaddingRight(), 0);
				this.accounts.addView(card);
				continue;
			}

			ViewGroup dates = card.findViewById(R.id.dates);
			if (rawContact.getDatesOfBirth().isEmpty()) {
				inflater.inflate(R.layout.item_no_date, dates, true);
			}
			for (DateOfBirth dateOfBirth : rawContact.getDatesOfBirth()) {
				dates.addView(createDateRow(inflater, dates, dateOfBirth));
			}

			View add = card.findViewById(R.id.add);
			add.setVisibility(hasBirthday ? View.GONE : View.VISIBLE);
			add.setOnClickListener(v -> withWritePermission(
					() -> DateOfBirthEditDialog.show(this, rawContact, null, this::updateView)));

			this.accounts.addView(card);
		}
	}

	private String accountPackage(RawContact rawContact) {
		AuthenticatorDescription authDesc = this.authenticators.get(rawContact.getAccountType());
		return authDesc != null ? authDesc.packageName : null;
	}

	private void bindAccount(View card, RawContact rawContact) {
		// tap: open the chat in the messenger, or the contact in the contacts app;
		// long tap: all actions of the messenger (calls too)
		View header = card.findViewById(R.id.account_header);
		header.setOnClickListener(
				v -> AccountActions.open(this, this.contact.getId(), rawContact.getId(), accountPackage(rawContact)));
		header.setOnLongClickListener(v -> AccountActions.showAll(this,
				((TextView) card.findViewById(R.id.account_type)).getText(), rawContact.getId(),
				accountPackage(rawContact)));
		ViewCompat.replaceAccessibilityAction(header, AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK,
				getString(R.string.account_all_actions), null);

		// local phone contacts have no account; for an unknown account show its name
		boolean localContact = rawContact.getAccountType() == null;
		String accountType = localContact || rawContact.getAccountName() == null ? getString(R.string.editor_phone)
				: rawContact.getAccountName();
		Drawable accountIcon = null;

		// local phone contacts have no authenticator
		AuthenticatorDescription authDesc = this.authenticators.get(rawContact.getAccountType());
		if (authDesc != null) {
			PackageManager pm = getPackageManager();
			try {
				Resources accountRes = pm.getResourcesForApplication(authDesc.packageName);
				if (authDesc.labelId != 0) {
					accountType = accountRes.getString(authDesc.labelId);
				}
				if (authDesc.iconId != 0) {
					accountIcon = ResourcesCompat.getDrawable(accountRes, authDesc.iconId, null);
				}
			} catch (PackageManager.NameNotFoundException | Resources.NotFoundException ignored) {
				// fall through to the app's own icon
			}
			if (accountIcon == null) {
				try {
					// some apps (e.g. WhatsApp) define no account icon
					accountIcon = pm.getApplicationIcon(authDesc.packageName);
				} catch (PackageManager.NameNotFoundException ignored) {
					// keep the phone icon
				}
			}
		}

		ImageView icon = card.findViewById(R.id.account_icon);
		if (accountIcon != null) {
			icon.setImageDrawable(accountIcon);
		} else {
			icon.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_call));
		}

		((TextView) card.findViewById(R.id.account_type)).setText(accountType);
		TextView accountName = card.findViewById(R.id.account_name);
		accountName.setText(rawContact.getAccountName());
		// no need to repeat the account name as subtitle
		boolean showName = rawContact.getAccountName() != null && !rawContact.getAccountName().equals(accountType);
		accountName.setVisibility(showName ? View.VISIBLE : View.GONE);
	}

	private View createDateRow(LayoutInflater inflater, ViewGroup parent, DateOfBirth dateOfBirth) {
		View row = inflater.inflate(R.layout.item_date, parent, false);
		Calendar date = dateOfBirth.getDate();
		String dateText = formatDate(date);

		((TextView) row.findViewById(R.id.date)).setText(dateText);
		TextView age = row.findViewById(R.id.age);
		if (CalendarUtils.hasYear(date)) {
			int years = currentAge(date);
			age.setText(getResources().getQuantityString(R.plurals.age_years, years, years));
		} else {
			age.setText(R.string.year_unknown);
		}

		row.setOnClickListener(v -> withWritePermission(() -> DateOfBirthEditDialog.show(this,
				dateOfBirth.getRawContact(), dateOfBirth, this::updateView)));
		row.findViewById(R.id.delete).setOnClickListener(v -> withWritePermission(() -> confirmDelete(dateOfBirth, dateText)));
		return row;
	}

	private void confirmDelete(DateOfBirth dateOfBirth, String dateText) {
		new MaterialAlertDialogBuilder(this)
				.setTitle(R.string.delete_birthday)
				.setMessage(getString(R.string.delete_birthday_message, dateText))
				.setNegativeButton(R.string.cancel, null)
				.setPositiveButton(R.string.delete, (dialog, which) -> {
					try {
						this.db.deleteDateOfBirth(dateOfBirth);
					} catch (RuntimeException e) {
						Log.w("BirthdayEditor", "Deleting the birthday failed", e);
						Toast.makeText(this, R.string.save_failed, Toast.LENGTH_LONG).show();
					}
					updateView();
				})
				.show();
	}

	private String formatDate(Calendar date) {
		if (CalendarUtils.hasYear(date)) {
			return this.dateFormatter.format(date.getTime());
		}
		return DateUtils.formatDateTime(this, date.getTimeInMillis(),
				DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_NO_YEAR);
	}

	private static int currentAge(Calendar dateOfBirth) {
		Calendar today = CalendarUtils.todaysCalendar();
		int age = today.get(Calendar.YEAR) - dateOfBirth.get(Calendar.YEAR);
		Calendar birthdayThisYear = (Calendar) dateOfBirth.clone();
		birthdayThisYear.set(Calendar.YEAR, today.get(Calendar.YEAR));
		if (today.before(birthdayThisYear)) {
			age--;
		}
		return age;
	}

	/**
	 * Reading needs only READ_CONTACTS: ask for WRITE_CONTACTS when the user
	 * really wants to change something.
	 */
	private void withWritePermission(Runnable action) {
		if (checkSelfPermission(Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
			action.run();
		} else {
			this.pendingWriteAction = action;
			requestPermissions(new String[] { Manifest.permission.WRITE_CONTACTS }, PERMISSIONS_REQUEST_WRITE_CONTACTS);
		}
	}

	@Override
	public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
			@NonNull int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode == PERMISSIONS_REQUEST_WRITE_CONTACTS) {
			Runnable action = this.pendingWriteAction;
			this.pendingWriteAction = null;
			if (checkSelfPermission(Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
				if (action != null) {
					action.run();
				}
			} else {
				Toast.makeText(this, R.string.no_contacts_permission, Toast.LENGTH_LONG).show();
			}
		}
	}
}
