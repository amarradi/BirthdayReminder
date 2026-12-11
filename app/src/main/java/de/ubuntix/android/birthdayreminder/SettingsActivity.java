package de.ubuntix.android.birthdayreminder;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.text.format.DateFormat;
import android.net.Uri;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.color.DynamicColors;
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

		// sub screens (licenses) show their title in the toolbar
		getSupportFragmentManager().addOnBackStackChangedListener(this::updateTitle);
	}

	@Override
	protected void onPostCreate(@Nullable Bundle savedInstanceState) {
		super.onPostCreate(savedInstanceState);
		updateTitle();
	}

	private void updateTitle() {
		Fragment current = getSupportFragmentManager().findFragmentById(R.id.settings_container);
		toolbar.setTitle(current instanceof LicensesFragment ? R.string.licenses : R.string.preferences);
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

			// dynamic colors exist only on Android 12+
			findPreference(Preferences.DYNAMIC_COLORS).setVisible(DynamicColors.isDynamicColorAvailable());

			Preference notificationSettings = findPreference("notificationSettings");
			notificationSettings.setOnPreferenceClickListener(preference -> {
				openNotificationSettings();
				return true;
			});

			Preference version = findPreference("version");
			try {
				version.setSummary(requireContext().getPackageManager()
						.getPackageInfo(requireContext().getPackageName(), 0).versionName);
			} catch (PackageManager.NameNotFoundException e) {
				version.setVisible(false);
			}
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
			daysBefore.setOnBindEditTextListener(editText -> {
				editText.setInputType(InputType.TYPE_CLASS_NUMBER);
				editText.setSelection(editText.getText().length());
			});
			daysBefore.setSummaryProvider(preference -> {
				int days = Preferences.getInstance(requireContext()).getDaysBeforeReminder();
				if (days == 0) {
					return getString(R.string.daysbefore_sameday);
				}
				return getResources().getQuantityString(R.plurals.daysbefore_summary, days, days);
			});
			daysBefore.setOnPreferenceChangeListener((preference, newValue) -> {
				boolean valid = Preferences.parseDaysBeforeReminder(String.valueOf(newValue)) != null;
				if (!valid) {
					Toast.makeText(requireContext(), R.string.daysbefore_invalid, Toast.LENGTH_LONG).show();
				}
				return valid;
			});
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

		@Override
		public void onSharedPreferenceChanged(SharedPreferences sharedPrefs, @Nullable String key) {
			if (Preferences.ACTIVATE_SERVICE.equals(key)) {
				if (Preferences.getInstance(requireContext()).getActivateService()) {
					BirthdayBroadcastReceiver.start(requireContext().getApplicationContext());
				} else {
					BirthdayBroadcastReceiver.stop(requireContext().getApplicationContext());
				}
			} else if (Preferences.DYNAMIC_COLORS.equals(key)) {
				requireActivity().recreate();
			} else if (Preferences.UPDATE_TIME.equals(key) || Preferences.UPCOMING_TIME.equals(key)
					|| Preferences.NOTIFY_TODAY.equals(key) || Preferences.NOTIFY_UPCOMING.equals(key)) {
				if (Preferences.getInstance(requireContext()).getActivateService()) {
					BirthdayBroadcastReceiver.restart(requireContext().getApplicationContext());
				}
			}
		}
	}
}
