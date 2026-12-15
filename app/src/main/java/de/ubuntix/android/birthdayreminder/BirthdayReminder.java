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
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import de.ubuntix.android.birthdayreminder.congratulate.CongratulateSheet;
import de.ubuntix.android.birthdayreminder.congratulate.Congratulation;
import de.ubuntix.android.birthdayreminder.congratulate.PhoneNumber;
import de.ubuntix.android.birthdayreminder.database.Database;
import de.ubuntix.android.birthdayreminder.database.Preferences;
import de.ubuntix.android.birthdayreminder.service.BirthdayBroadcastReceiver;
import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.util.StringUtils;
import de.ubuntix.android.birthdayreminder.util.Transitions;
import de.ubuntix.android.birthdayreminder.util.WindowInsetsHelper;
import de.ubuntix.android.birthdayreminder.view.ContactPhotoLoader;
import de.ubuntix.android.birthdayreminder.view.PastBirthdaysSheet;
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
	private View notificationHint;
	private TextView notificationHintText;
	private Chip filterBirthdays;

	private static final String STATE_FILTER_UNKNOWN = "filterUnknown";

	private boolean dynamicColors;
	private boolean loadedOnce = false;
	private boolean permissionAsked = false;

	// last loaded data, the visible list is built from it (search, filter)
	private List<BirthContact> knownBirthdays = new ArrayList<BirthContact>();
	private List<BirthContact> unknownBirthdays = new ArrayList<BirthContact>();
	private Map<Integer, List<PhoneNumber>> phoneNumbers = new HashMap<Integer, List<PhoneNumber>>();
	// filter: the contacts without birthday instead of the birthdays
	private boolean filterUnknown = false;
	private ContactPhotoLoader photoLoader;
	private String query = "";

	@Override
	public void onCreate(Bundle savedInstanceState) {
		Transitions.setup(this);
		EdgeToEdge.enable(this);
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_main);
		this.dynamicColors = Preferences.getInstance(this).getDynamicColors();
		if (savedInstanceState != null) {
			this.filterUnknown = savedInstanceState.getBoolean(STATE_FILTER_UNKNOWN);
		}

		MaterialToolbar toolbar = findViewById(R.id.toolbar);
		toolbar.inflateMenu(R.menu.menu);
		toolbar.setOnMenuItemClickListener(item -> {
			if (item.getItemId() == R.id.past_birthdays) {
				showPastBirthdays();
				return true;
			}
			if (item.getItemId() == R.id.preferences) {
				Transitions.start(this, new Intent(this, SettingsActivity.class));
				return true;
			}
			return false;
		});
		setupSearch(toolbar.getMenu().findItem(R.id.search));

		this.list = findViewById(R.id.list);
		this.progress = findViewById(R.id.progress);
		this.emptyState = findViewById(R.id.empty_state);
		this.emptyTitle = findViewById(R.id.empty_title);
		this.emptyMessage = findViewById(R.id.empty_message);
		this.emptyAction = findViewById(R.id.empty_action);
		this.notificationHint = findViewById(R.id.notification_hint);
		this.notificationHintText = findViewById(R.id.notification_hint_text);
		findViewById(R.id.notification_allow).setOnClickListener(v -> onNotificationHintAction());
		setupFilter();

		this.photoLoader = new ContactPhotoLoader(getContentResolver());
		this.adapter = new BirthdayListAdapter(new BirthdayListAdapter.Listener() {
			@Override
			public void onContactClick(BirthContact birthContact) {
				openEditor(birthContact);
			}

			@Override
			public void onShowUnknown() {
				setFilterUnknown(true);
			}

			@Override
			public void onCongratulate(BirthContact birthContact) {
				int contactId = birthContact.getContact().getId();
				CongratulateSheet.show(BirthdayReminder.this, contactId, birthContact.getContact().getName(),
						BirthdayReminder.this.phoneNumbers.get(contactId));
			}
		}, this.photoLoader);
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
	protected void onSaveInstanceState(@NonNull Bundle outState) {
		super.onSaveInstanceState(outState);
		outState.putBoolean(STATE_FILTER_UNKNOWN, this.filterUnknown);
	}

	private void setupFilter() {
		this.filterBirthdays = findViewById(R.id.filter_birthdays);
		this.filterBirthdays.setOnClickListener(v -> setFilterUnknown(false));
	}

	private void setFilterUnknown(boolean unknown) {
		if (unknown != this.filterUnknown) {
			this.filterUnknown = unknown;
			showItems();
			this.list.scrollToPosition(0);
		}
	}

	/**
	 * The chip back to the birthdays is only shown with the contacts without
	 * birthday. When the last one got a birthday, the birthdays are shown again.
	 */
	private void updateFilter() {
		if (this.unknownBirthdays.isEmpty()) {
			this.filterUnknown = false;
		}
		this.filterBirthdays.setVisibility(this.filterUnknown ? View.VISIBLE : View.GONE);
	}

	private void showPastBirthdays() {
		if (!this.loadedOnce) {
			return;
		}
		PastBirthdaysSheet.show(this, this.knownBirthdays, this.photoLoader, new PastBirthdaysSheet.Listener() {
			@Override
			public void onCongratulate(BirthContact birthContact) {
				// the phone number is only loaded for today's birthdays: look it up now
				int contactId = birthContact.getContact().getId();
				String name = birthContact.getContact().getName();
				BirthdayReminder.this.executor.execute(() -> {
					List<PhoneNumber> numbers = Congratulation.findPhoneNumbers(getContentResolver(), contactId);
					BirthdayReminder.this.mainHandler.post(() -> {
						if (!isDestroyed()) {
							CongratulateSheet.show(BirthdayReminder.this, contactId, name, numbers, true);
						}
					});
				});
			}

			@Override
			public void onContactClick(BirthContact birthContact) {
				openEditor(birthContact);
			}
		});
	}

	private void setupSearch(MenuItem searchItem) {
		SearchView searchView = (SearchView) searchItem.getActionView();
		searchView.setQueryHint(getString(R.string.search_hint));
		searchView.setMaxWidth(Integer.MAX_VALUE);
		searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
			@Override
			public boolean onQueryTextSubmit(String text) {
				searchView.clearFocus();
				return true;
			}

			@Override
			public boolean onQueryTextChange(String text) {
				BirthdayReminder.this.query = text == null ? "" : text.trim();
				if (BirthdayReminder.this.loadedOnce) {
					showItems();
				}
				return true;
			}
		});
	}

	@Override
	protected void onDestroy() {
		this.executor.shutdownNow();
		if (this.photoLoader != null) {
			this.photoLoader.shutdown();
		}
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

		// also after returning from the permission dialog or the settings
		updateNotificationHint();

		if (!Database.isAddressBookAvailable(this)) {
			this.filterBirthdays.setVisibility(View.GONE);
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
			updateNotificationHint();
			if (isContactsPermissionGranted()) {
				loadBirthdays();
			} else {
				showPermissionState();
			}
		}
	}

	/**
	 * Says above the list when a birthday would go unnoticed: without
	 * notifications nobody is told, and without exact alarms the notification
	 * may come late. Only while a reminder is switched on.
	 */
	private void updateNotificationHint() {
		boolean remind = Database.isAddressBookAvailable(this) && isContactsPermissionGranted()
				&& BirthdayBroadcastReceiver.remindersOn(this);
		if (remind && !BirthdayBroadcastReceiver.notificationsAllowed(this)) {
			this.notificationHintText.setText(R.string.notifications_off_hint);
			this.notificationHint.setVisibility(View.VISIBLE);
		} else if (remind && !BirthdayBroadcastReceiver.exactAlarmsAllowed(this)) {
			this.notificationHintText.setText(R.string.exact_alarms_off_hint);
			this.notificationHint.setVisibility(View.VISIBLE);
		} else {
			this.notificationHint.setVisibility(View.GONE);
		}
	}

	private void onNotificationHintAction() {
		if (BirthdayBroadcastReceiver.notificationsAllowed(this)) {
			startActivity(BirthdayBroadcastReceiver.exactAlarmSettings(this));
		} else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
				&& checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
				&& (!this.permissionAsked || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
			this.permissionAsked = true;
			requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, PERMISSIONS_REQUEST);
		} else {
			// switched off by the user, or the dialog is blocked after "deny"
			startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
					.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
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
		this.filterBirthdays.setVisibility(View.GONE);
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
			List<BirthContact> birthContacts = BirthContactHelper.createBirthContactList(this.db.getAllContacts());

			SortedSet<BirthContact> known = new TreeSet<BirthContact>(new BirthContactBirthdayComparator());
			SortedSet<BirthContact> unknown = new TreeSet<BirthContact>(new BirthContactNameComparator());
			for (BirthContact birthContact : birthContacts) {
				if (birthContact.getDateOfBirth() != null) {
					known.add(birthContact);
				} else {
					unknown.add(birthContact);
				}
			}

			// phone numbers for the "congratulate" button of today's birthdays
			Calendar today = CalendarUtils.todaysCalendar();
			Map<Integer, List<PhoneNumber>> numbers = new HashMap<Integer, List<PhoneNumber>>();
			for (BirthContact birthContact : known) {
				if (CalendarUtils.timeSpanToNextBirthday(today, birthContact.getDateOfBirth().getDate()) > 0) {
					break; // sorted by next birthday
				}
				int id = birthContact.getContact().getId();
				numbers.put(id, Congratulation.findPhoneNumbers(getContentResolver(), id));
			}

			this.mainHandler.post(() -> {
				if (isDestroyed()) {
					return;
				}
				this.knownBirthdays = new ArrayList<BirthContact>(known);
				this.unknownBirthdays = new ArrayList<BirthContact>(unknown);
				this.phoneNumbers = numbers;
				if (!this.loadedOnce) {
					this.list.scheduleLayoutAnimation();
				}
				this.loadedOnce = true;
				showItems();
			});
		});
	}

	private void showItems() {
		updateFilter();
		List<BirthdayListAdapter.Item> items = buildItems();
		this.progress.setVisibility(View.GONE);
		this.adapter.setItems(items);

		if (items.isEmpty() && !this.query.isEmpty()) {
			showMessageState(R.string.empty_title, R.string.empty_message);
			this.emptyTitle.setText(getString(R.string.search_no_results, this.query));
			this.emptyMessage.setText(null);
		} else if (items.isEmpty()) {
			showMessageState(R.string.empty_title, R.string.empty_message);
		} else {
			this.list.setVisibility(View.VISIBLE);
			this.emptyState.setVisibility(View.GONE);
		}
	}

	@SuppressLint("SimpleDateFormat") // the patterns are localized by getBestDateTimePattern
	private List<BirthdayListAdapter.Item> buildItems() {
		List<BirthdayListAdapter.Item> items = new ArrayList<BirthdayListAdapter.Item>();
		boolean searching = !this.query.isEmpty();
		String normalizedQuery = StringUtils.normalizeForSearch(this.query);

		Calendar today = CalendarUtils.todaysCalendar();
		Locale locale = Locale.getDefault();
		SimpleDateFormat monthFormat = new SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "LLLL"), locale);
		SimpleDateFormat monthYearFormat = new SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "LLLLyyyy"),
				locale);

		// the contacts without birthday, by name
		if (this.filterUnknown) {
			for (BirthContact birthContact : this.unknownBirthdays) {
				if (!searching || matches(birthContact, normalizedQuery)) {
					items.add(new BirthdayListAdapter.ContactItem(birthContact));
				}
			}
			return items;
		}

		// today's birthdays get their own card at the top (not while searching)
		List<BirthContact> todays = new ArrayList<BirthContact>();
		String currentHeader = null;
		for (BirthContact birthContact : this.knownBirthdays) {
			if (searching && !matches(birthContact, normalizedQuery)) {
				continue;
			}
			Calendar nextBirthday = CalendarUtils.nextBirthday(today, birthContact.getDateOfBirth().getDate());
			if (!searching && CalendarUtils.timeSpanInDays(today, nextBirthday) == 0) {
				todays.add(birthContact);
				continue;
			}

			// one header per month, with year if it is not the current one
			SimpleDateFormat format = nextBirthday.get(Calendar.YEAR) == today.get(Calendar.YEAR) ? monthFormat
					: monthYearFormat;
			String header = format.format(nextBirthday.getTime());
			if (!header.equals(currentHeader)) {
				currentHeader = header;
				items.add(new BirthdayListAdapter.HeaderItem(header));
			}
			items.add(new BirthdayListAdapter.ContactItem(birthContact));
		}
		if (!todays.isEmpty()) {
			items.add(0, new BirthdayListAdapter.TodayItem(todays));
		}

		// at the end: the way to the contacts without birthday (a search
		// without results keeps its message)
		if (!this.unknownBirthdays.isEmpty() && (!searching || !items.isEmpty())) {
			items.add(new BirthdayListAdapter.UnknownChipItem(this.unknownBirthdays.size()));
		}

		return items;
	}

	private static boolean matches(BirthContact birthContact, String normalizedQuery) {
		return StringUtils.normalizeForSearch(birthContact.getContact().getName()).contains(normalizedQuery);
	}


	private void openEditor(BirthContact birthContact) {
		Intent editorIntent = new Intent(this, BirthdayEditor.class);
		editorIntent.putExtra(BirthdayEditor.CONTACT_ID, birthContact.getContact().getId());
		Transitions.start(this, editorIntent);
	}
}
