package de.ubuntix.android.birthdayreminder.util;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import android.database.Cursor;
import android.util.Log;

public final class DatabaseUtils {

	private static final String TAG = "DatabaseUtils";

	private DatabaseUtils() {
	}

	/**
	 * Returns a list of objects of the specified class, filled from the cursor:
	 * each column is written into the field of the same name (by reflection).
	 * The default constructor is needed for instantiation. The cursor is
	 * always closed.
	 *
	 * @param cursor
	 *            may be null (e.g. no contacts provider on the device): an
	 *            empty list is returned
	 */
	public static <T> List<T> createList(Class<T> clazz, Cursor cursor) {
		List<T> list = new ArrayList<T>();
		if (cursor == null) {
			return list;
		}

		try (Cursor c = cursor) {
			while (c.moveToNext()) {
				T instance = clazz.getDeclaredConstructor().newInstance();

				for (int i = 0; i < c.getColumnCount(); i++) {
					if (!c.isNull(i)) {
						Field field = clazz.getDeclaredField(c.getColumnName(i));
						field.setAccessible(true);
						field.set(instance, castType(field.getType(), c, i));
					}
				}
				list.add(instance);
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			// the throwable overload never fails, even for an exception without message
			Log.e(TAG, "Reading " + clazz.getSimpleName() + " failed", e);
		}

		return list;
	}

	private static Object castType(Class<?> paramClazz, Cursor cursor, int colNumber) {
		Object obj = null;
		if (paramClazz == String.class) {
			obj = cursor.getString(colNumber);
		} else if (paramClazz == Integer.class || paramClazz == int.class) {
			obj = cursor.getInt(colNumber);
		} else if (paramClazz == Long.class || paramClazz == long.class) {
			obj = cursor.getLong(colNumber);
		} else if (paramClazz == Float.class || paramClazz == float.class) {
			obj = cursor.getFloat(colNumber);
		} else if (paramClazz == Double.class || paramClazz == double.class) {
			obj = cursor.getDouble(colNumber);
		}
		return obj;
	}
}
