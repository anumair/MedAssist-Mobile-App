package com.example.medicinereminder;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

public class MedicineProvider extends ContentProvider {

    private DatabaseHelper dbHelper;

    // URI codes
    private static final int MEDICINES = 100;
    private static final int MEDICINE_ID = 101;

    private static final int SETTINGS = 200;

    private static final int REMINDERS = 300;
    private static final int REMINDER_ID = 301;

    private static final int INTAKE_HISTORY = 400;
    private static final int INTAKE_HISTORY_ID = 401;

    private static final UriMatcher uriMatcher =
            new UriMatcher(UriMatcher.NO_MATCH);

    static {
        uriMatcher.addURI(
                MedicineContract.AUTHORITY,
                "medicines",
                MEDICINES
        );

        uriMatcher.addURI(
                MedicineContract.AUTHORITY,
                "medicines/#",
                MEDICINE_ID
        );

        // SETTINGS URI
        uriMatcher.addURI(
                MedicineContract.AUTHORITY,
                "settings",
                SETTINGS
        );

        // REMINDERS URI
        uriMatcher.addURI(
                MedicineContract.AUTHORITY,
                "reminders",
                REMINDERS
        );

        uriMatcher.addURI(
                MedicineContract.AUTHORITY,
                "reminders/#",
                REMINDER_ID
        );

        // INTAKE_HISTORY URI
        uriMatcher.addURI(
                MedicineContract.AUTHORITY,
                "intake_history",
                INTAKE_HISTORY
        );

        uriMatcher.addURI(
                MedicineContract.AUTHORITY,
                "intake_history/#",
                INTAKE_HISTORY_ID
        );
    }

    @Override
    public boolean onCreate() {
        dbHelper = new DatabaseHelper(getContext());
        return true;
    }

    // ---------------- INSERT ----------------
    @Override
    public Uri insert(Uri uri, ContentValues values) {

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id;

        switch (uriMatcher.match(uri)) {

            case MEDICINES:
                id = db.insert(
                        MedicineContract.MedicineEntry.TABLE_NAME,
                        null,
                        values
                );
                break;

            // SETTINGS INSERT
            case SETTINGS:
                id = db.insert(
                        MedicineContract.SettingsEntry.TABLE_NAME,
                        null,
                        values
                );
                break;

            // REMINDERS INSERT
            case REMINDERS:
                id = db.insert(
                        MedicineContract.ReminderEntry.TABLE_NAME,
                        null,
                        values
                );
                break;

            // INTAKE_HISTORY INSERT
            case INTAKE_HISTORY:
                id = db.insert(
                        MedicineContract.IntakeHistoryEntry.TABLE_NAME,
                        null,
                        values
                );
                break;

            default:
                throw new IllegalArgumentException("Invalid URI for insert");
        }

        if (id == -1) return null;

        return ContentUris.withAppendedId(uri, id);
    }

    // ---------------- QUERY ----------------
    @Override
    public Cursor query(Uri uri,
                        String[] projection,
                        String selection,
                        String[] selectionArgs,
                        String sortOrder) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor;

        switch (uriMatcher.match(uri)) {

            case MEDICINES:
                cursor = db.query(
                        MedicineContract.MedicineEntry.TABLE_NAME,
                        projection,
                        selection,
                        selectionArgs,
                        null,
                        null,
                        sortOrder
                );
                break;

            case MEDICINE_ID:
                selection = "_id=?";
                selectionArgs = new String[]{
                        String.valueOf(ContentUris.parseId(uri))
                };

                cursor = db.query(
                        MedicineContract.MedicineEntry.TABLE_NAME,
                        projection,
                        selection,
                        selectionArgs,
                        null,
                        null,
                        sortOrder
                );
                break;

            // SETTINGS QUERY
            case SETTINGS:
                cursor = db.query(
                        MedicineContract.SettingsEntry.TABLE_NAME,
                        projection,
                        selection,
                        selectionArgs,
                        null,
                        null,
                        sortOrder
                );
                break;

            // REMINDERS QUERY
            case REMINDERS:
                cursor = db.query(
                        MedicineContract.ReminderEntry.TABLE_NAME,
                        projection,
                        selection,
                        selectionArgs,
                        null,
                        null,
                        sortOrder
                );
                break;

            // INTAKE_HISTORY QUERY
            case INTAKE_HISTORY:
                cursor = db.query(
                        MedicineContract.IntakeHistoryEntry.TABLE_NAME,
                        projection,
                        selection,
                        selectionArgs,
                        null,
                        null,
                        sortOrder
                );
                break;

            default:
                throw new IllegalArgumentException("Unknown URI");
        }

        cursor.setNotificationUri(
                getContext().getContentResolver(),
                uri
        );

        return cursor;
    }

    // ---------------- DELETE ----------------
    @Override
    public int delete(Uri uri, String selection,
                      String[] selectionArgs) {

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        switch (uriMatcher.match(uri)) {

            case MEDICINES:
                return db.delete(
                        MedicineContract.MedicineEntry.TABLE_NAME,
                        selection,
                        selectionArgs
                );

            case SETTINGS:
                return db.delete(
                        MedicineContract.SettingsEntry.TABLE_NAME,
                        selection,
                        selectionArgs
                );

            case REMINDERS:
                return db.delete(
                        MedicineContract.ReminderEntry.TABLE_NAME,
                        selection,
                        selectionArgs
                );

            case INTAKE_HISTORY:
                return db.delete(
                        MedicineContract.IntakeHistoryEntry.TABLE_NAME,
                        selection,
                        selectionArgs
                );

            default:
                throw new IllegalArgumentException("Invalid URI for delete");
        }
    }

    // ---------------- UPDATE ----------------
    @Override
    public int update(Uri uri,
                      ContentValues values,
                      String selection,
                      String[] selectionArgs) {

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        switch (uriMatcher.match(uri)) {

            case MEDICINES:
                return db.update(
                        MedicineContract.MedicineEntry.TABLE_NAME,
                        values,
                        selection,
                        selectionArgs
                );

            // SETTINGS UPDATE
            case SETTINGS:
                return db.update(
                        MedicineContract.SettingsEntry.TABLE_NAME,
                        values,
                        selection,
                        selectionArgs
                );

            // REMINDERS UPDATE
            case REMINDERS:
                return db.update(
                        MedicineContract.ReminderEntry.TABLE_NAME,
                        values,
                        selection,
                        selectionArgs
                );

            // INTAKE_HISTORY UPDATE
            case INTAKE_HISTORY:
                return db.update(
                        MedicineContract.IntakeHistoryEntry.TABLE_NAME,
                        values,
                        selection,
                        selectionArgs
                );

            default:
                throw new IllegalArgumentException("Invalid URI for update");
        }
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }
}
