package de.ubuntix.android.birthdayreminder.view;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.TransitionDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.util.LruCache;
import android.view.View;
import android.widget.ImageView;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Loads contact photos in the background and keeps them in memory. Contacts
 * without photo are remembered, too, so they are not asked again.
 */
public class ContactPhotoLoader {

	// enough for the avatars (48dp on xxxhdpi = 192px)
	private static final int TARGET_SIZE_PX = 192;
	private static final int FADE_MILLIS = 150;

	private final ContentResolver contentResolver;
	private final int targetSizePx;
	private final ExecutorService executor = Executors.newSingleThreadExecutor();
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private final LruCache<Integer, Bitmap> photos = new LruCache<Integer, Bitmap>(8 * 1024 * 1024) {
		@Override
		protected int sizeOf(Integer key, Bitmap value) {
			return value.getByteCount();
		}
	};
	private final Set<Integer> withoutPhoto = new HashSet<Integer>();

	public ContactPhotoLoader(ContentResolver contentResolver) {
		this(contentResolver, TARGET_SIZE_PX);
	}

	public ContactPhotoLoader(ContentResolver contentResolver, int targetSizePx) {
		this.contentResolver = contentResolver;
		this.targetSizePx = targetSizePx;
	}

	/**
	 * Shows the contact's photo in the view, or hides the view (and so
	 * uncovers the initials below) if the contact has none.
	 */
	public void bind(ImageView view, int contactId) {
		view.setTag(contactId);
		Bitmap photo = this.photos.get(contactId);
		if (photo != null) {
			view.setImageBitmap(photo);
			view.setVisibility(View.VISIBLE);
			return;
		}

		view.setImageDrawable(null);
		view.setVisibility(View.GONE);
		if (this.withoutPhoto.contains(contactId)) {
			return;
		}

		this.executor.execute(() -> {
			Bitmap loaded = loadPhoto(this.contentResolver, contactId, this.targetSizePx);
			this.mainHandler.post(() -> {
				if (loaded == null) {
					this.withoutPhoto.add(contactId);
				} else {
					this.photos.put(contactId, loaded);
				}
				// the view may show another contact by now
				if (loaded != null && Integer.valueOf(contactId).equals(view.getTag())) {
					view.setImageDrawable(fadeIn(view, loaded));
					view.setVisibility(View.VISIBLE);
				}
			});
		});
	}

	/**
	 * Fades the photo in within the drawable, not with the view's alpha: the
	 * screen's enter transition fades the views, too, and at its end it puts
	 * back the alpha it found at its start, which left the photo pale when it
	 * arrived during the transition.
	 */
	private static Drawable fadeIn(ImageView view, Bitmap photo) {
		TransitionDrawable fade = new TransitionDrawable(new Drawable[] {
				new ColorDrawable(Color.TRANSPARENT), new BitmapDrawable(view.getResources(), photo) });
		fade.setCrossFadeEnabled(true);
		fade.startTransition(FADE_MILLIS);
		return fade;
	}

	public void shutdown() {
		this.executor.shutdownNow();
	}

	/**
	 * The contact's photo, scaled down to about the given size, or null.
	 * Blocks: not on the UI thread.
	 */
	public static Bitmap loadPhoto(ContentResolver contentResolver, int contactId, int targetSizePx) {
		Uri contactUri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId);
		try {
			// read the size first, then decode only as large as needed
			BitmapFactory.Options options = new BitmapFactory.Options();
			options.inJustDecodeBounds = true;
			try (InputStream in = open(contentResolver, contactUri)) {
				if (in == null) {
					return null;
				}
				BitmapFactory.decodeStream(in, null, options);
			}
			options.inSampleSize = sampleSize(options.outWidth, options.outHeight, targetSizePx);
			options.inJustDecodeBounds = false;
			try (InputStream in = open(contentResolver, contactUri)) {
				return in == null ? null : BitmapFactory.decodeStream(in, null, options);
			}
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	private static InputStream open(ContentResolver contentResolver, Uri contactUri) {
		return ContactsContract.Contacts.openContactPhotoInputStream(contentResolver, contactUri, true);
	}

	static int sampleSize(int width, int height, int targetSizePx) {
		int sampleSize = 1;
		while (width / (sampleSize * 2) >= targetSizePx && height / (sampleSize * 2) >= targetSizePx) {
			sampleSize *= 2;
		}
		return sampleSize;
	}
}
