package de.ubuntix.android.birthdayreminder.view.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.util.CalendarUtils;
import de.ubuntix.android.birthdayreminder.view.ContactPhotoLoader;
import de.ubuntix.android.birthdayreminder.view.helper.BirthContact;

/**
 * Birthday list: today card, month headers, one card per contact and at the
 * end the chip to the contacts without birthday; also the list of these.
 */
public class BirthdayListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

	public interface Listener {
		void onContactClick(BirthContact birthContact);

		void onCongratulate(BirthContact birthContact);

		void onShowUnknown();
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

	public static class TodayItem extends Item {
		final List<BirthContact> birthContacts;

		public TodayItem(List<BirthContact> birthContacts) {
			this.birthContacts = birthContacts;
		}
	}

	public static class UnknownChipItem extends Item {
		final int count;

		public UnknownChipItem(int count) {
			this.count = count;
		}
	}

	private static final int TYPE_HEADER = 0;
	private static final int TYPE_CONTACT = 1;
	private static final int TYPE_TODAY = 2;
	private static final int TYPE_UNKNOWN_CHIP = 3;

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

	private final Listener listener;
	private final ContactPhotoLoader photoLoader;
	private List<Item> items = new ArrayList<Item>();
	private Calendar today = CalendarUtils.todaysCalendar();

	public BirthdayListAdapter(Listener listener, ContactPhotoLoader photoLoader) {
		this.listener = listener;
		this.photoLoader = photoLoader;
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
		Item item = this.items.get(position);
		if (item instanceof HeaderItem) {
			return TYPE_HEADER;
		} else if (item instanceof TodayItem) {
			return TYPE_TODAY;
		} else if (item instanceof UnknownChipItem) {
			return TYPE_UNKNOWN_CHIP;
		}
		return TYPE_CONTACT;
	}

	@NonNull
	@Override
	public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
		LayoutInflater inflater = LayoutInflater.from(parent.getContext());
		switch (viewType) {
		case TYPE_HEADER:
			return new HeaderHolder(inflater.inflate(R.layout.item_header, parent, false));
		case TYPE_TODAY:
			return new TodayHolder(inflater.inflate(R.layout.item_today, parent, false));
		case TYPE_UNKNOWN_CHIP:
			return new UnknownChipHolder(inflater.inflate(R.layout.item_unknown_chip, parent, false));
		default:
			return new ContactHolder(inflater.inflate(R.layout.item_birthday, parent, false));
		}
	}

	@Override
	public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
		Item item = this.items.get(position);
		if (holder instanceof HeaderHolder) {
			((HeaderHolder) holder).title.setText(((HeaderItem) item).title);
		} else if (holder instanceof TodayHolder) {
			((TodayHolder) holder).bind((TodayItem) item);
		} else if (holder instanceof UnknownChipHolder) {
			((UnknownChipHolder) holder).chip.setText(holder.itemView.getResources()
					.getString(R.string.filter_unknown, ((UnknownChipItem) item).count));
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

	class UnknownChipHolder extends RecyclerView.ViewHolder {
		final Chip chip;

		UnknownChipHolder(View view) {
			super(view);
			this.chip = view.findViewById(R.id.unknown_chip);
			this.chip.setOnClickListener(v -> listener.onShowUnknown());
		}
	}

	class TodayHolder extends RecyclerView.ViewHolder {
		final ViewGroup entries;

		TodayHolder(View view) {
			super(view);
			this.entries = view.findViewById(R.id.today_entries);
			ViewCompat.setAccessibilityHeading(view.findViewById(R.id.today_title), true);
		}

		void bind(TodayItem item) {
			this.entries.removeAllViews();
			LayoutInflater inflater = LayoutInflater.from(this.entries.getContext());
			Resources res = this.entries.getResources();

			for (BirthContact birthContact : item.birthContacts) {
				View entry = inflater.inflate(R.layout.item_today_entry, this.entries, false);
				String name = birthContact.getContact().getName();
				((TextView) entry.findViewById(R.id.name)).setText(name);

				int age = CalendarUtils.ageOnNextBirthday(today, birthContact.getDateOfBirth().getDate());
				TextView info = entry.findViewById(R.id.info);
				info.setText(age >= 0 ? res.getQuantityString(R.plurals.today_age, age, age)
						: res.getString(R.string.today_no_age));

				TextView avatar = entry.findViewById(R.id.avatar);
				bindAvatar(avatar, name, HIGHLIGHT_AVATAR_COLORS);
				photoLoader.bind(entry.findViewById(R.id.avatar_photo), birthContact.getContact().getId());

				entry.findViewById(R.id.today_text).setOnClickListener(v -> listener.onContactClick(birthContact));
				entry.findViewById(R.id.congratulate).setOnClickListener(v -> listener.onCongratulate(birthContact));
				this.entries.addView(entry);
			}
		}
	}

	class ContactHolder extends RecyclerView.ViewHolder {
		final MaterialCardView card;
		final TextView avatar;
		final ImageView avatarPhoto;
		final TextView name;
		final TextView info;
		final TextView date;
		final TextView roundBadge;

		ContactHolder(View view) {
			super(view);
			this.card = view.findViewById(R.id.card);
			this.avatar = view.findViewById(R.id.avatar);
			this.avatarPhoto = view.findViewById(R.id.avatar_photo);
			this.name = view.findViewById(R.id.name);
			this.info = view.findViewById(R.id.info);
			this.date = view.findViewById(R.id.date);
			this.roundBadge = view.findViewById(R.id.round_badge);
		}

		void bind(final BirthContact birthContact) {
			Context context = this.card.getContext();
			Resources res = context.getResources();
			String contactName = birthContact.getContact().getName();
			this.name.setText(contactName);

			int[] avatarColors = AVATAR_COLORS[Math.abs(String.valueOf(contactName).hashCode() % AVATAR_COLORS.length)];
			int cardColor = com.google.android.material.R.attr.colorSurfaceContainerHighest;
			int textColor = com.google.android.material.R.attr.colorOnSurface;
			int secondaryTextColor = com.google.android.material.R.attr.colorOnSurfaceVariant;
			boolean round = false;

			if (birthContact.getDateOfBirth() == null) {
				this.info.setText(R.string.summary_unknown);
				this.date.setText(null);
			} else {
				Calendar dateOfBirth = birthContact.getDateOfBirth().getDate();
				Calendar nextBirthday = CalendarUtils.nextBirthday(today, dateOfBirth);
				int days = CalendarUtils.timeSpanInDays(today, nextBirthday);
				int newAge = CalendarUtils.ageOnNextBirthday(today, dateOfBirth);

				if (newAge >= 0) {
					this.info.setText(birthdayText(res, days, newAge));
					round = CalendarUtils.isRoundBirthday(newAge);
				} else {
					this.info.setText(birthdayTextWithoutAge(res, days));
				}

				if (days == 0) {
					// highlight today's birthdays
					cardColor = com.google.android.material.R.attr.colorPrimaryContainer;
					textColor = com.google.android.material.R.attr.colorOnPrimaryContainer;
					secondaryTextColor = textColor;
					avatarColors = HIGHLIGHT_AVATAR_COLORS;
					this.date.setText(R.string.badge_today);
				} else if (days == 1) {
					cardColor = com.google.android.material.R.attr.colorSecondaryContainer;
					textColor = com.google.android.material.R.attr.colorOnSecondaryContainer;
					secondaryTextColor = textColor;
					avatarColors = HIGHLIGHT_AVATAR_COLORS;
					this.date.setText(R.string.badge_tomorrow);
				} else {
					this.date.setText(DateUtils.formatDateTime(context, nextBirthday.getTimeInMillis(),
							DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_NO_YEAR | DateUtils.FORMAT_ABBREV_MONTH));
				}
			}

			bindAvatar(this.avatar, contactName, avatarColors);
			photoLoader.bind(this.avatarPhoto, birthContact.getContact().getId());
			this.card.setCardBackgroundColor(MaterialColors.getColor(this.card, cardColor));
			this.name.setTextColor(MaterialColors.getColor(this.card, textColor));
			this.info.setTextColor(MaterialColors.getColor(this.card, secondaryTextColor));
			this.date.setTextColor(MaterialColors.getColor(this.card, secondaryTextColor));

			this.roundBadge.setVisibility(round ? View.VISIBLE : View.GONE);
			if (round) {
				this.roundBadge.getBackground().mutate().setTint(MaterialColors.getColor(this.roundBadge,
						com.google.android.material.R.attr.colorTertiaryContainer));
				this.roundBadge.setTextColor(MaterialColors.getColor(this.roundBadge,
						com.google.android.material.R.attr.colorOnTertiaryContainer));
			}

			this.card.setOnClickListener(v -> listener.onContactClick(birthContact));
		}
	}

	/**
	 * Initials on a circle in a color chosen by the name.
	 */
	public static void bindAvatar(TextView avatar, String name) {
		bindAvatar(avatar, name, AVATAR_COLORS[Math.abs(String.valueOf(name).hashCode() % AVATAR_COLORS.length)]);
	}

	private static void bindAvatar(TextView avatar, String name, int[] colors) {
		avatar.setText(initials(name));
		avatar.getBackground().mutate().setTint(MaterialColors.getColor(avatar, colors[0]));
		avatar.setTextColor(MaterialColors.getColor(avatar, colors[1]));
	}

	public static String initials(String name) {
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
