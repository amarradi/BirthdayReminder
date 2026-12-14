package de.ubuntix.android.birthdayreminder.view;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.color.MaterialColors;

import java.util.List;

import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.util.Messages;

/**
 * Bottom sheet with a title, an optional message and a list of actions.
 */
public final class ActionSheet {

	public static class Action {
		public final CharSequence label;
		/** a second, smaller line, or null */
		public final CharSequence detail;
		public final int icon;
		public final Intent intent;

		public Action(CharSequence label, int icon, Intent intent) {
			this(label, null, icon, intent);
		}

		public Action(CharSequence label, CharSequence detail, int icon, Intent intent) {
			this.label = label;
			this.detail = detail;
			this.icon = icon;
			this.intent = intent;
		}
	}

	private ActionSheet() {
	}

	@SuppressLint("InflateParams") // a bottom sheet has no parent view
	public static void show(Activity activity, CharSequence title, CharSequence message, List<Action> actions) {
		BottomSheetDialog dialog = new BottomSheetDialog(activity);
		LayoutInflater inflater = LayoutInflater.from(dialog.getContext());
		View view = inflater.inflate(R.layout.sheet_congratulate, null);

		((TextView) view.findViewById(R.id.sheet_title)).setText(title);
		TextView messageView = view.findViewById(R.id.sheet_message);
		messageView.setText(message);
		messageView.setVisibility(message == null ? View.GONE : View.VISIBLE);

		ViewGroup rows = view.findViewById(R.id.sheet_actions);
		int iconColor = MaterialColors.getColor(rows, com.google.android.material.R.attr.colorOnSurfaceVariant);
		for (Action action : actions) {
			TextView row = (TextView) inflater.inflate(R.layout.item_action, rows, false);
			row.setText(text(row, action));
			Drawable icon = DrawableCompat.wrap(ContextCompat.getDrawable(activity, action.icon)).mutate();
			DrawableCompat.setTint(icon, iconColor);
			row.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, null, null, null);
			row.setOnClickListener(v -> {
				dialog.dismiss();
				try {
					activity.startActivity(action.intent);
				} catch (ActivityNotFoundException | SecurityException e) {
					Messages.show(activity, R.string.no_app_found);
				}
			});
			rows.addView(row);
		}

		dialog.setContentView(view);
		dialog.show();
	}

	private static CharSequence text(TextView row, Action action) {
		if (action.detail == null) {
			return action.label;
		}
		SpannableStringBuilder text = new SpannableStringBuilder(action.label).append('\n');
		int start = text.length();
		text.append(action.detail);
		int color = MaterialColors.getColor(row, com.google.android.material.R.attr.colorOnSurfaceVariant);
		text.setSpan(new RelativeSizeSpan(0.85f), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		text.setSpan(new ForegroundColorSpan(color), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		return text;
	}
}
