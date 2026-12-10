package de.ubuntix.android.birthdayreminder;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import de.ubuntix.android.birthdayreminder.database.Database;
import de.ubuntix.android.birthdayreminder.database.Preferences;
import de.ubuntix.android.birthdayreminder.model.Contact;
import de.ubuntix.android.birthdayreminder.service.BirthdayBroadcastReceiver;
import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.util.WindowInsetsHelper;
import de.ubuntix.android.birthdayreminder.view.adapter.BirthdayListAdapter;
import de.ubuntix.android.birthdayreminder.view.comparator.BirthContactBirthdayComparator;
import de.ubuntix.android.birthdayreminder.view.comparator.BirthContactNameComparator;
import de.ubuntix.android.birthdayreminder.view.helper.BirthContact;
import de.ubuntix.android.birthdayreminder.view.helper.BirthContactHelper;

/**
 * Main screen: list of all contacts, ordered by their next birthday.
 * The class name must stay, it is the launcher activity (home screen shortcuts).
 */
public class BirthdayReminder extends AppCompatActivity {

	private static final int PERMISSIONS_REQUEST = 1;

	private final ExecutorService executor = Executors.newSingleThreadExecutor();
	private final Handler mainHandler = new Handler(Looper.getMainLooper());

	private Database db;
	private BirthdayListAdapter adapter;

	private RecyclerView list;
	private View progress;
	private View emptyState;
	private TextView emptyTitle;
	private TextView emptyMessage;
	private MaterialButton emptyAction;

	private boolean dynamicColors;
	private boolean loadedOnce = false;
	private boolean permissionAsked = false;

	@Override
	public void onCreate(Bundle savedInstanceState) {
		EdgeToEdge.enable(this);
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_main);
		this.dynamicColors = Preferences.getInstance(this).getDynamicColors();

		MaterialToolbar toolbar = findViewById(R.id.toolbar);
		toolbar.inflateMenu(R.menu.menu);
		toolbar.setOnMenuItemClickListener(item -> {
			if (item.getItemId() == R.id.preferences) {
				startActivity(new Intent(this, SettingsActivity.class));
				return true;
			}
			return false;
		});

		this.list = findViewById(R.id.list);
		this.progress = findViewById(R.id.progress);
		this.emptyState = findViewById(R.id.empty_state);
		this.emptyTitle = findViewById(R.id.empty_title);
		this.emptyMessage = findViewById(R.id.empty_message);
		this.emptyAction = findViewById(R.id.empty_action);

		this.adapter = new BirthdayListAdapter(this::openEditor);
		this.list.setLayoutManager(new LinearLayoutManager(this));
		this.list.setAdapter(this.adapter);
		WindowInsetsHelper.padForSystemBars(this.list);
		WindowInsetsHelper.padForSystemBars(this.emptyState);

		this.db = new Database(getContentResolver());

		// without address book there is nothing to remind of and nothing to ask for
		if (!Database.isAddressBookAvailable(this)) {
			BirthdayBroadcastReceiver.stop(getApplicationContext());
			return;
		}

		// start BirthdayBroadcastReceiver if it is activated
		if (Preferences.getInstance(this).getActivateService()) {
			BirthdayBroadcastReceiver.restart(getApplicationContext());
		}

		requestMissingPermissions();
	}

	@Override
	protected void onDestroy() {
		this.executor.shutdownNow();
		super.onDestroy();
	}

	private void requestMissingPermissions() {
		List<String> missingPermissions = new ArrayList<String>();
		if (!isContactsPermissionGranted()) {
			missingPermissions.add(Manifest.permission.READ_CONTACTS);
		}
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
				&& checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
			missingPermissions.add(Manifest.permission.POST_NOTIFICATIONS);
		}
		if (!missingPermissions.isEmpty()) {
			this.permissionAsked = true;
			requestPermissions(missingPermissions.toArray(new String[0]), PERMISSIONS_REQUEST);
		}
	}

	private boolean isContactsPermissionGranted() {
		return checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
	}

	@Override
	protected void onResume() {
		super.onResume();

		// the color setting was changed in the settings screen
		if (this.dynamicColors != Preferences.getInstance(this).getDynamicColors()) {
			recreate();
			return;
		}

		if (!Database.isAddressBookAvailable(this)) {
			showMessageState(R.string.no_address_book_title, R.string.no_address_book_message);
		} else if (isContactsPermissionGranted()) {
			loadBirthdays();
		} else {
			showPermissionState();
		}
	}

	@Override
	public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
			@NonNull int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode == PERMISSIONS_REQUEST) {
			if (isContactsPermissionGranted()) {
				loadBirthdays();
			} else {
				showPermissionState();
			}
		}
	}

	/**
	 * Replaces the list by a centered message, without action button.
	 */
	private void showMessageState(int title, int message) {
		this.progress.setVisibility(View.GONE);
		this.list.setVisibility(View.GONE);
		this.emptyState.setVisibility(View.VISIBLE);
		this.emptyTitle.setText(title);
		this.emptyMessage.setText(message);
		this.emptyAction.setVisibility(View.GONE);
	}

	private void showPermissionState() {
		showMessageState(R.string.permission_title, R.string.permission_message);
		this.emptyAction.setVisibility(View.VISIBLE);

		// after "deny" without rationale Android does not show the dialog again
		boolean dialogBlocked = this.permissionAsked
				&& !shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS);
		if (dialogBlocked) {
			this.emptyAction.setText(R.string.permission_settings);
			this.emptyAction.setOnClickListener(v -> startActivity(new Intent(
					Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null))));
		} else {
			this.emptyAction.setText(R.string.permission_grant);
			this.emptyAction.setOnClickListener(v -> requestMissingPermissions());
		}
	}

	private void loadBirthdays() {
		if (!this.loadedOnce) {
			this.progress.setVisibility(View.VISIBLE);
		}

		this.executor.execute(() -> {
			// reading the address book can take a while: not on the UI thread
			final List<BirthdayListAdapter.Item> items = buildItems(this.db.getAllContacts());
			this.mainHandler.post(() -> {
				if (isDestroyed()) {
					return;
				}
				this.loadedOnce = true;
				showItems(items);
			});
		});
	}

	private void showItems(List<BirthdayListAdapter.Item> items) {
		this.progress.setVisibility(View.GONE);
		this.adapter.setItems(items);

		if (items.isEmpty()) {
			showMessageState(R.string.empty_title, R.string.empty_message);
		} else {
			this.list.setVisibility(View.VISIBLE);
			this.emptyState.setVisibility(View.GONE);
		}
	}

	@SuppressLint("SimpleDateFormat") // the patterns are localized by getBestDateTimePattern
	private List<BirthdayListAdapter.Item> buildItems(List<Contact> contacts) {
		List<BirthContact> birthContacts = BirthContactHelper.createBirthContactList(contacts);

		// group all contacts by known and unknown birthday
		SortedSet<BirthContact> knownBirthdays = new TreeSet<BirthContact>(new BirthContactBirthdayComparator());
		SortedSet<BirthContact> unknownBirthdays = new TreeSet<BirthContact>(new BirthContactNameComparator());
		for (BirthContact birthContact : birthContacts) {
			if (birthContact.getDateOfBirth() != null) {
				knownBirthdays.add(birthContact);
			} else {
				unknownBirthdays.add(birthContact);
			}
		}

		List<BirthdayListAdapter.Item> items = new ArrayList<BirthdayListAdapter.Item>();
		Calendar today = CalendarUtils.todaysCalendar();
		Locale locale = Locale.getDefault();
		SimpleDateFormat monthFormat = new SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "LLLL"), locale);
		SimpleDateFormat monthYearFormat = new SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "LLLLyyyy"),
				locale);

		// one header per month, with year if it is not the current one
		String currentHeader = null;
		for (BirthContact birthContact : knownBirthdays) {
			Calendar nextBirthday = CalendarUtils.nextBirthday(today, birthContact.getDateOfBirth().getDate());
			SimpleDateFormat format = nextBirthday.get(Calendar.YEAR) == today.get(Calendar.YEAR) ? monthFormat
					: monthYearFormat;
			String header = format.format(nextBirthday.getTime());

			if (!header.equals(currentHeader)) {
				currentHeader = header;
				items.add(new BirthdayListAdapter.HeaderItem(header));
			}
			items.add(new BirthdayListAdapter.ContactItem(birthContact));
		}

		if (!unknownBirthdays.isEmpty()) {
			items.add(new BirthdayListAdapter.HeaderItem(getString(R.string.unknownBirthdays)));
			for (BirthContact birthContact : unknownBirthdays) {
				items.add(new BirthdayListAdapter.ContactItem(birthContact));
			}
		}

		return items;
	}

	private void openEditor(BirthContact birthContact) {
		Intent editorIntent = new Intent(this, BirthdayEditor.class);
		editorIntent.putExtra(BirthdayEditor.CONTACT_ID, birthContact.getContact().getId());
		startActivity(editorIntent);
	}
}
