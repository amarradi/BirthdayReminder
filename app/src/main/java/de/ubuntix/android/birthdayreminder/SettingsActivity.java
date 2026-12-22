package de.ubuntix.android.birthdayreminder;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.annotation.SuppressLint;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.WindowManager;
import android.text.format.DateFormat;
import android.net.Uri;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.TwoStatePreference;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.Calendar;

import de.ubuntix.android.birthdayreminder.database.Preferences;
import de.ubuntix.android.birthdayreminder.service.BirthdayBroadcastReceiver;
import de.ubuntix.android.birthdayreminder.util.Transitions;
import de.ubuntix.android.birthdayreminder.util.WindowInsetsHelper;

public class SettingsActivity extends AppCompatActivity
		implements PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {

	private MaterialToolbar toolbar;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		Transitions.setup(this);
		EdgeToEdge.enable(this);
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_settings);

		this.toolbar = findViewById(R.id.toolbar);
		toolbar.setNavigationOnClickListener(v -> {
			if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
				getSupportFragmentManager().popBackStack();
			} else {
				finishAfterTransition();
			}
		});

		if (savedInstanceState == null) {
			getSupportFragmentManager().beginTransaction()
					.replace(R.id.settings_container, new SettingsFragment())
					.commit();
		}

		// sub screens (about, licenses) show their title in the toolbar
		getSupportFragmentManager().addOnBackStackChangedListener(this::updateTitle);
	}

	@Override
	protected void onPostCreate(@Nullable Bundle savedInstanceState) {
		super.onPostCreate(savedInstanceState);
		updateTitle();
	}

	private void updateTitle() {
		Fragment current = getSupportFragmentManager().findFragmentById(R.id.settings_container);
		toolbar.setTitle(current instanceof LicensesFragment ? R.string.licenses
				: current instanceof AboutFragment ? R.string.category_about
				: R.string.preferences);
	}

	@Override
	public boolean onPreferenceStartFragment(@NonNull PreferenceFragmentCompat caller,
			@NonNull Preference pref) {
		Fragment fragment = getSupportFragmentManager().getFragmentFactory()
				.instantiate(getClassLoader(), pref.getFragment());
		fragment.setArguments(pref.getExtras());
		getSupportFragmentManager().beginTransaction()
				.setReorderingAllowed(true)
				.replace(R.id.settings_container, fragment)
				.addToBackStack(pref.getKey())
				.commit();
		return true;
	}

	public static class SettingsFragment extends PreferenceFragmentCompat
			implements SharedPreferences.OnSharedPreferenceChangeListener {

		private Preference updateTime;
		private Preference upcomingTime;

		@Override
		public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
			setPreferencesFromResource(R.xml.preferences, rootKey);

			setupDaysBeforeReminder();

			this.updateTime = findPreference(Preferences.UPDATE_TIME);
			this.updateTime.setOnPreferenceClickListener(preference -> {
				showTimePicker(false);
				return true;
			});
			this.upcomingTime = findPreference(Preferences.UPCOMING_TIME);
			this.upcomingTime.setOnPreferenceClickListener(preference -> {
				showTimePicker(true);
				return true;
			});
			updateTimeSummary(false);
			updateTimeSummary(true);
			updateVisibility();

			// dynamic colors exist only on Android 12+
			findPreference(Preferences.DYNAMIC_COLORS).setVisible(DynamicColors.isDynamicColorAvailable());

			Preference notificationSettings = findPreference("notificationSettings");
			notificationSettings.setOnPreferenceClickListener(preference -> {
				openNotificationSettings();
				return true;
			});
		}

		@Override
		public void onViewCreated(@NonNull View view,
				@Nullable Bundle savedInstanceState) {
			super.onViewCreated(view, savedInstanceState);
			RecyclerView list = getListView();
			list.setClipToPadding(false);
			WindowInsetsHelper.padForSystemBars(list);
		}

		private void setupDaysBeforeReminder() {
			EditTextPreference daysBefore = findPreference(Preferences.DAYS_BEFORE_REMINDER);
			daysBefore.setSummaryProvider(preference -> {
				int days = Preferences.getInstance(requireContext()).getDaysBeforeReminder();
				if (days == 0) {
					return getString(R.string.daysbefore_sameday);
				}
				return getResources().getQuantityString(R.plurals.daysbefore_summary, days, days);
			});
		}

		@Override
		public void onDisplayPreferenceDialog(@NonNull Preference preference) {
			// the preference library shows an AppCompat dialog: use Material 3
			if (Preferences.DAYS_BEFORE_REMINDER.equals(preference.getKey())) {
				showDaysBeforeDialog((EditTextPreference) preference);
			} else if (preference instanceof ListPreference) {
				showListDialog((ListPreference) preference);
			} else {
				super.onDisplayPreferenceDialog(preference);
			}
		}

		@SuppressLint("InflateParams") // a dialog has no parent view
		private void showDaysBeforeDialog(EditTextPreference preference) {
			View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_days_before, null);
			TextInputLayout layout = view.findViewById(R.id.days_layout);
			TextInputEditText input = view.findViewById(R.id.days);
			input.setText(String.valueOf(Preferences.getInstance(requireContext()).getDaysBeforeReminder()));
			input.setSelection(input.length());
			input.addTextChangedListener(new TextWatcher() {
				@Override
				public void beforeTextChanged(CharSequence text, int start, int count, int after) {
				}

				@Override
				public void onTextChanged(CharSequence text, int start, int before, int count) {
					layout.setError(null);
				}

				@Override
				public void afterTextChanged(Editable text) {
				}
			});

			AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
					.setTitle(preference.getTitle())
					.setView(view)
					.setNegativeButton(R.string.cancel, null)
					// the click listener is set below: the dialog must stay open on errors
					.setPositiveButton(R.string.ok, null)
					.create();
			dialog.setOnShowListener(d -> {
				input.requestFocus();
				dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
			});
			dialog.show();
			dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
				Integer days = Preferences.parseDaysBeforeReminder(String.valueOf(input.getText()));
				if (days == null) {
					layout.setError(getString(R.string.daysbefore_invalid));
					return;
				}
				preference.setText(String.valueOf(days));
				dialog.dismiss();
			});
		}

		private void showListDialog(ListPreference preference) {
			CharSequence[] values = preference.getEntryValues();
			new MaterialAlertDialogBuilder(requireContext())
					.setTitle(preference.getTitle())
					.setSingleChoiceItems(preference.getEntries(),
							preference.findIndexOfValue(preference.getValue()), (dialog, which) -> {
								String value = values[which].toString();
								if (preference.callChangeListener(value)) {
									preference.setValue(value);
								}
								dialog.dismiss();
							})
					.setNegativeButton(R.string.cancel, null)
					.show();
		}

		/**
		 * @param upcoming the time of the upcoming birthdays, else of the
		 *            birthdays today
		 */
		private void showTimePicker(boolean upcoming) {
			Preferences prefs = Preferences.getInstance(requireContext());
			MaterialTimePicker picker = new MaterialTimePicker.Builder()
					.setTimeFormat(DateFormat.is24HourFormat(requireContext()) ? TimeFormat.CLOCK_24H
							: TimeFormat.CLOCK_12H)
					.setHour(prefs.getHour(upcoming))
					.setMinute(prefs.getMinute(upcoming))
					.setTitleText(upcoming ? R.string.notifyUpcoming : R.string.notifyToday)
					.build();
			picker.addOnPositiveButtonClickListener(v -> {
				prefs.setTime(upcoming, picker.getHour(), picker.getMinute());
				updateTimeSummary(upcoming);
			});
			picker.show(getParentFragmentManager(), "timePicker");
		}

		private void updateTimeSummary(boolean upcoming) {
			Preferences prefs = Preferences.getInstance(requireContext());
			Calendar time = Calendar.getInstance();
			time.set(Calendar.HOUR_OF_DAY, prefs.getHour(upcoming));
			time.set(Calendar.MINUTE, prefs.getMinute(upcoming));
			String formatted = DateFormat.getTimeFormat(requireContext()).format(time.getTime());
			(upcoming ? this.upcomingTime : this.updateTime)
					.setSummary(getString(R.string.notificationTime_summary, formatted));
		}

		private void openNotificationSettings() {
			Intent intent;
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				// the app's page: lists both channels (birthday today, upcoming)
				intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
						.putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
			} else {
				intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
						Uri.fromParts("package", requireContext().getPackageName(), null));
			}
			startActivity(intent);
		}

		@Override
		public void onResume() {
			super.onResume();
			getPreferenceManager().getSharedPreferences().registerOnSharedPreferenceChangeListener(this);
		}

		@Override
		public void onPause() {
			getPreferenceManager().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);
			super.onPause();
		}

		/**
		 * Shows only what applies: the entries of a switched off reminder are
		 * hidden, which keeps the screen short.
		 */
		private void updateVisibility() {
			boolean active = isChecked(Preferences.ACTIVATE_SERVICE);
			boolean today = active && isChecked(Preferences.NOTIFY_TODAY);
			boolean upcoming = active && isChecked(Preferences.NOTIFY_UPCOMING);
			setVisible(Preferences.NOTIFY_TODAY, active);
			setVisible(Preferences.UPDATE_TIME, today);
			setVisible(Preferences.NOTIFY_UPCOMING, active);
			setVisible(Preferences.UPCOMING_TIME, upcoming);
			setVisible(Preferences.DAYS_BEFORE_REMINDER, upcoming);
			setVisible(Preferences.HIDE_NOTIFICATION_AFTER_CONFIRMATION, today || upcoming);
		}

		private boolean isChecked(String key) {
			TwoStatePreference preference = findPreference(key);
			return preference != null && preference.isChecked();
		}

		private void setVisible(String key, boolean visible) {
			Preference preference = findPreference(key);
			if (preference != null) {
				preference.setVisible(visible);
			}
		}

		@Override
		public void onSharedPreferenceChanged(SharedPreferences sharedPrefs, @Nullable String key) {
			if (Preferences.ACTIVATE_SERVICE.equals(key) || Preferences.NOTIFY_TODAY.equals(key)
					|| Preferences.NOTIFY_UPCOMING.equals(key)) {
				updateVisibility();
			}
			if (Preferences.ACTIVATE_SERVICE.equals(key)) {
				if (Preferences.getInstance(requireContext()).getActivateService()) {
					BirthdayBroadcastReceiver.start(requireContext().getApplicationContext());
				} else {
					BirthdayBroadcastReceiver.stop(requireContext().getApplicationContext());
				}
			} else if (Preferences.DYNAMIC_COLORS.equals(key)) {
				requireActivity().recreate();
			} else if (Preferences.THEME.equals(key)) {
				// recreates all open activities in the new mode
				AppCompatDelegate.setDefaultNightMode(Preferences.getInstance(requireContext()).getNightMode());
			} else if (Preferences.UPDATE_TIME.equals(key) || Preferences.UPCOMING_TIME.equals(key)
					|| Preferences.NOTIFY_TODAY.equals(key) || Preferences.NOTIFY_UPCOMING.equals(key)) {
				if (Preferences.getInstance(requireContext()).getActivateService()) {
					BirthdayBroadcastReceiver.restart(requireContext().getApplicationContext());
				}
			}
		}
	}
}
