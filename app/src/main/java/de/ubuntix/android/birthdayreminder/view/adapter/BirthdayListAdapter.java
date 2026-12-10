package de.ubuntix.android.birthdayreminder.view.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.view.helper.BirthContact;

/**
 * Birthday list: month headers and one card per contact.
 */
public class BirthdayListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

	public interface OnContactClickListener {
		void onContactClick(BirthContact birthContact);
	}

	public abstract static class Item {
	}

	public static class HeaderItem extends Item {
		final String title;

		public HeaderItem(String title) {
			this.title = title;
		}
	}

	public static class ContactItem extends Item {
		final BirthContact birthContact;

		public ContactItem(BirthContact birthContact) {
			this.birthContact = birthContact;
		}
	}

	private static final int TYPE_HEADER = 0;
	private static final int TYPE_CONTACT = 1;

	// avatar colors: container color and matching text color
	private static final int[][] AVATAR_COLORS = {
			{ com.google.android.material.R.attr.colorPrimaryContainer,
					com.google.android.material.R.attr.colorOnPrimaryContainer },
			{ com.google.android.material.R.attr.colorSecondaryContainer,
					com.google.android.material.R.attr.colorOnSecondaryContainer },
			{ com.google.android.material.R.attr.colorTertiaryContainer,
					com.google.android.material.R.attr.colorOnTertiaryContainer } };

	// avatar on a highlighted (container colored) card
	private static final int[] HIGHLIGHT_AVATAR_COLORS = { androidx.appcompat.R.attr.colorPrimary,
			com.google.android.material.R.attr.colorOnPrimary };

	private final OnContactClickListener listener;
	private List<Item> items = new ArrayList<Item>();
	private Calendar today = CalendarUtils.todaysCalendar();

	public BirthdayListAdapter(OnContactClickListener listener) {
		this.listener = listener;
	}

	@SuppressLint("NotifyDataSetChanged") // the whole list is replaced
	public void setItems(List<Item> items) {
		this.items = items;
		this.today = CalendarUtils.todaysCalendar();
		notifyDataSetChanged();
	}

	@Override
	public int getItemCount() {
		return this.items.size();
	}

	@Override
	public int getItemViewType(int position) {
		return this.items.get(position) instanceof HeaderItem ? TYPE_HEADER : TYPE_CONTACT;
	}

	@NonNull
	@Override
	public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
		LayoutInflater inflater = LayoutInflater.from(parent.getContext());
		if (viewType == TYPE_HEADER) {
			return new HeaderHolder(inflater.inflate(R.layout.item_header, parent, false));
		}
		return new ContactHolder(inflater.inflate(R.layout.item_birthday, parent, false));
	}

	@Override
	public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
		Item item = this.items.get(position);
		if (holder instanceof HeaderHolder) {
			((HeaderHolder) holder).title.setText(((HeaderItem) item).title);
		} else {
			((ContactHolder) holder).bind(((ContactItem) item).birthContact);
		}
	}

	static class HeaderHolder extends RecyclerView.ViewHolder {
		final TextView title;

		HeaderHolder(View view) {
			super(view);
			this.title = view.findViewById(R.id.header);
			ViewCompat.setAccessibilityHeading(this.title, true);
		}
	}

	class ContactHolder extends RecyclerView.ViewHolder {
		final MaterialCardView card;
		final TextView avatar;
		final TextView name;
		final TextView info;
		final TextView date;

		ContactHolder(View view) {
			super(view);
			this.card = view.findViewById(R.id.card);
			this.avatar = view.findViewById(R.id.avatar);
			this.name = view.findViewById(R.id.name);
			this.info = view.findViewById(R.id.info);
			this.date = view.findViewById(R.id.date);
		}

		void bind(final BirthContact birthContact) {
			Context context = this.card.getContext();
			Resources res = context.getResources();
			String contactName = birthContact.getContact().getName();

			this.name.setText(contactName);
			this.avatar.setText(initials(contactName));
			int[] avatarColors = AVATAR_COLORS[Math.abs(String.valueOf(contactName).hashCode() % AVATAR_COLORS.length)];

			int cardColor = com.google.android.material.R.attr.colorSurfaceContainerHighest;
			int textColor = com.google.android.material.R.attr.colorOnSurface;
			int secondaryTextColor = com.google.android.material.R.attr.colorOnSurfaceVariant;

			if (birthContact.getDateOfBirth() == null) {
				this.info.setText(R.string.summary_unknown);
				this.date.setText(null);
			} else {
				Calendar dateOfBirth = birthContact.getDateOfBirth().getDate();
				Calendar nextBirthday = CalendarUtils.nextBirthday(today, dateOfBirth);
				int days = CalendarUtils.timeSpanInDays(today, nextBirthday);

				if (CalendarUtils.hasYear(dateOfBirth)) {
					int newAge = nextBirthday.get(Calendar.YEAR) - dateOfBirth.get(Calendar.YEAR);
					this.info.setText(birthdayText(res, days, newAge));
				} else {
					this.info.setText(birthdayTextWithoutAge(res, days));
				}

				if (days == 0) {
					// highlight today's birthdays
					cardColor = com.google.android.material.R.attr.colorPrimaryContainer;
					textColor = com.google.android.material.R.attr.colorOnPrimaryContainer;
					secondaryTextColor = textColor;
					this.date.setText(R.string.badge_today);
					avatarColors = HIGHLIGHT_AVATAR_COLORS;
				} else if (days == 1) {
					cardColor = com.google.android.material.R.attr.colorSecondaryContainer;
					textColor = com.google.android.material.R.attr.colorOnSecondaryContainer;
					secondaryTextColor = textColor;
					this.date.setText(R.string.badge_tomorrow);
					avatarColors = HIGHLIGHT_AVATAR_COLORS;
				} else {
					this.date.setText(DateUtils.formatDateTime(context, nextBirthday.getTimeInMillis(),
							DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_NO_YEAR | DateUtils.FORMAT_ABBREV_MONTH));
				}
			}

			this.avatar.getBackground().mutate().setTint(MaterialColors.getColor(this.avatar, avatarColors[0]));
			this.avatar.setTextColor(MaterialColors.getColor(this.avatar, avatarColors[1]));
			this.card.setCardBackgroundColor(MaterialColors.getColor(this.card, cardColor));
			this.name.setTextColor(MaterialColors.getColor(this.card, textColor));
			this.info.setTextColor(MaterialColors.getColor(this.card, secondaryTextColor));
			this.date.setTextColor(MaterialColors.getColor(this.card, secondaryTextColor));

			this.card.setOnClickListener(v -> listener.onContactClick(birthContact));
		}
	}

	static String initials(String name) {
		StringBuilder initials = new StringBuilder();
		if (name != null) {
			for (String word : name.trim().split("\\s+")) {
				for (int i = 0; i < word.length(); i++) {
					int codePoint = word.codePointAt(i);
					if (Character.isLetterOrDigit(codePoint)) {
						initials.appendCodePoint(codePoint);
						break;
					}
				}
				if (initials.length() >= 2) {
					break;
				}
			}
		}
		return initials.length() > 0 ? initials.toString().toUpperCase(Locale.getDefault()) : "?";
	}

	private static String birthdayTextWithoutAge(Resources res, int days) {
		switch (days) {
		case 0:
			return res.getString(R.string.summary_today_noyear);
		case 1:
			return res.getString(R.string.summary_tomorrow_noyear);
		default:
			return res.getQuantityString(R.plurals.summary_other_noyear, days, days);
		}
	}

	private static String birthdayText(Resources res, int days, int newAge) {
		switch (days) {
		case 0:
			return res.getQuantityString(R.plurals.summary_today, newAge, newAge);
		case 1:
			return res.getQuantityString(R.plurals.summary_tomorrow, newAge, newAge);
		default:
			return res.getQuantityString(R.plurals.summary_other, newAge, days, newAge);
		}
	}
}
