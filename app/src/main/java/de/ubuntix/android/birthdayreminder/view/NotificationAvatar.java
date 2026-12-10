package de.ubuntix.android.birthdayreminder.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;

import androidx.core.content.ContextCompat;

import de.ubuntix.android.birthdayreminder.R;
import de.ubuntix.android.birthdayreminder.model.Contact;
import de.ubuntix.android.birthdayreminder.view.adapter.BirthdayListAdapter;

/**
 * Round picture of a contact for the notification: the contact's photo, or
 * the initials if there is none.
 */
public final class NotificationAvatar {

	private NotificationAvatar() {
	}

	public static Bitmap create(Context context, Contact contact) {
		int size = context.getResources().getDimensionPixelSize(android.R.dimen.notification_large_icon_width);
		Bitmap photo = ContactPhotoLoader.loadPhoto(context.getContentResolver(), contact.getId(), size);
		return photo != null ? circle(photo, size)
				: initials(BirthdayListAdapter.initials(contact.getName()),
						ContextCompat.getColor(context, R.color.ic_launcher_background), size);
	}

	private static Bitmap circle(Bitmap photo, int size) {
		Bitmap result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		// scale to fill the circle, centered
		float scale = Math.max(size / (float) photo.getWidth(), size / (float) photo.getHeight());
		Matrix matrix = new Matrix();
		matrix.setScale(scale, scale);
		matrix.postTranslate((size - photo.getWidth() * scale) / 2f, (size - photo.getHeight() * scale) / 2f);
		BitmapShader shader = new BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
		shader.setLocalMatrix(matrix);

		Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
		paint.setShader(shader);
		new Canvas(result).drawCircle(size / 2f, size / 2f, size / 2f, paint);
		return result;
	}

	private static Bitmap initials(String initials, int color, int size) {
		Bitmap result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
		Canvas canvas = new Canvas(result);

		Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
		background.setColor(color);
		canvas.drawCircle(size / 2f, size / 2f, size / 2f, background);

		Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
		text.setColor(Color.WHITE);
		text.setTextSize(size * 0.4f);
		text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
		text.setTextAlign(Paint.Align.CENTER);
		Rect bounds = new Rect();
		text.getTextBounds(initials, 0, initials.length(), bounds);
		canvas.drawText(initials, size / 2f, size / 2f - bounds.exactCenterY(), text);
		return result;
	}
}
