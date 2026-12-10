package de.ubuntix.android.birthdayreminder.congratulate;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.color.MaterialColors;

import android.graphics.drawable.Drawable;

import de.ubuntix.android.birthdayreminder.R;

/**
 * Bottom sheet with the ways to congratulate a contact.
 */
public final class CongratulateSheet {

	private CongratulateSheet() {
	}

	@SuppressLint("InflateParams") // a bottom sheet has no parent view
	public static void show(Activity activity, String contactName, String phoneNumber) {
		BottomSheetDialog dialog = new BottomSheetDialog(activity);
		LayoutInflater inflater = LayoutInflater.from(dialog.getContext());
		View view = inflater.inflate(R.layout.sheet_congratulate, null);

		((TextView) view.findViewById(R.id.sheet_title))
				.setText(activity.getString(R.string.congratulate_title, contactName));
		((TextView) view.findViewById(R.id.sheet_message)).setText(Congratulation.message(activity, contactName));

		ViewGroup actions = view.findViewById(R.id.sheet_actions);
		int iconColor = MaterialColors.getColor(actions, com.google.android.material.R.attr.colorOnSurfaceVariant);
		for (Congratulation.Option option : Congratulation.options(activity, contactName, phoneNumber)) {
			TextView row = (TextView) inflater.inflate(R.layout.item_action, actions, false);
			row.setText(option.label);
			Drawable icon = DrawableCompat.wrap(ContextCompat.getDrawable(activity, option.icon)).mutate();
			DrawableCompat.setTint(icon, iconColor);
			row.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, null, null, null);
			row.setOnClickListener(v -> {
				dialog.dismiss();
				try {
					activity.startActivity(option.intent);
				} catch (ActivityNotFoundException e) {
					Toast.makeText(activity, R.string.no_app_found, Toast.LENGTH_LONG).show();
				}
			});
			actions.addView(row);
		}

		dialog.setContentView(view);
		dialog.show();
	}
}
