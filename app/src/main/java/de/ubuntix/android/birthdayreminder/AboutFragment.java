package de.ubuntix.android.birthdayreminder;

import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import de.ubuntix.android.birthdayreminder.util.WindowInsetsHelper;

/**
 * About the app: name and version, the project idea, thanks to the original
 * author, the testimony of faith and the way to the open source licenses,
 * each in a card of its own.
 */
public class AboutFragment extends Fragment {

	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
			@Nullable Bundle savedInstanceState) {
		return inflater.inflate(R.layout.fragment_about, container, false);
	}

	@Override
	public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
		super.onViewCreated(view, savedInstanceState);
		WindowInsetsHelper.padForSystemBars(view);

		TextView version = view.findViewById(R.id.about_version);
		try {
			version.setText(getString(R.string.about_version, requireContext().getPackageManager()
					.getPackageInfo(requireContext().getPackageName(), 0).versionName));
		} catch (PackageManager.NameNotFoundException e) {
			version.setVisibility(View.GONE);
		}

		view.findViewById(R.id.about_licenses).setOnClickListener(v ->
				getParentFragmentManager().beginTransaction()
						.setReorderingAllowed(true)
						.replace(R.id.settings_container, new LicensesFragment())
						.addToBackStack("licenses")
						.commit());
	}
}
