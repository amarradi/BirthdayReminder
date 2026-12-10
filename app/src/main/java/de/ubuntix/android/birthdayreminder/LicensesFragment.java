package de.ubuntix.android.birthdayreminder;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import de.ubuntix.android.birthdayreminder.util.WindowInsetsHelper;

/**
 * Lists the license of the app and of every library shipped in the APK. The
 * list (assets/licenses/libraries.json) is the release runtime classpath; the
 * full license texts are in assets/licenses/&lt;license&gt;.txt.
 */
public class LicensesFragment extends PreferenceFragmentCompat {

	private static final String ASSET_DIR = "licenses/";
	private static final String APP_LICENSE = "mit";

	@Override
	public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
		Context context = getPreferenceManager().getContext();
		PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(context);
		setPreferenceScreen(screen);

		PreferenceCategory app = addCategory(screen, R.string.licenses_app);
		addEntry(app, getString(R.string.app_name), versionName(), APP_LICENSE);

		PreferenceCategory libraries = addCategory(screen, R.string.licenses_libraries);
		try {
			JSONArray list = new JSONArray(readAsset(ASSET_DIR + "libraries.json"));
			for (int i = 0; i < list.length(); i++) {
				JSONObject library = list.getJSONObject(i);
				addEntry(libraries, library.getString("artifact"), library.getString("version"),
						library.getString("license"));
			}
		} catch (IOException | JSONException e) {
			throw new IllegalStateException("broken license list", e);
		}
	}

	@Override
	public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
		super.onViewCreated(view, savedInstanceState);
		RecyclerView list = getListView();
		list.setClipToPadding(false);
		WindowInsetsHelper.padForSystemBars(list);
	}

	private PreferenceCategory addCategory(PreferenceScreen screen, @StringRes int title) {
		PreferenceCategory category = new PreferenceCategory(screen.getContext());
		category.setTitle(title);
		category.setIconSpaceReserved(false);
		screen.addPreference(category);
		return category;
	}

	private void addEntry(PreferenceCategory category, String name, String version, String license) {
		String licenseName = getString(licenseName(license));
		Preference entry = new Preference(category.getContext());
		entry.setPersistent(false);
		entry.setIconSpaceReserved(false);
		entry.setSingleLineTitle(false);
		entry.setTitle(name);
		entry.setSummary(version == null ? licenseName
				: getString(R.string.licenses_entry_summary, version, licenseName));
		entry.setOnPreferenceClickListener(preference -> {
			showLicense(name, license);
			return true;
		});
		category.addPreference(entry);
	}

	private void showLicense(String name, String license) {
		String text;
		try {
			text = readAsset(ASSET_DIR + license + ".txt");
		} catch (IOException e) {
			throw new IllegalStateException("missing license text " + license, e);
		}
		new MaterialAlertDialogBuilder(requireContext())
				.setTitle(name)
				.setMessage(text)
				.setPositiveButton(android.R.string.ok, null)
				.show();
	}

	@StringRes
	private static int licenseName(String license) {
		switch (license) {
		case "apache-2.0":
			return R.string.license_apache_2;
		case "mit":
			return R.string.license_mit;
		default:
			throw new IllegalArgumentException("unknown license " + license);
		}
	}

	@Nullable
	private String versionName() {
		try {
			return requireContext().getPackageManager()
					.getPackageInfo(requireContext().getPackageName(), 0).versionName;
		} catch (android.content.pm.PackageManager.NameNotFoundException e) {
			return null;
		}
	}

	private String readAsset(String path) throws IOException {
		try (InputStream in = requireContext().getAssets().open(path)) {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[8192];
			int read;
			while ((read = in.read(buffer)) != -1) {
				out.write(buffer, 0, read);
			}
			return out.toString(StandardCharsets.UTF_8.name());
		}
	}
}
