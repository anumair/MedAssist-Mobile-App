package com.example.medicinereminder;

import android.net.Uri;
import android.provider.BaseColumns;

public final class MedicineContract {

    // Prevent accidental object creation
    private MedicineContract() {}

    // Content Provider Authority
    public static final String AUTHORITY =
            "com.example.medicinereminder.provider";

    // Base URI
    public static final Uri BASE_CONTENT_URI =
            Uri.parse("content://" + AUTHORITY);

    /*
     ----------------------------------------------------
     MEDICINES TABLE
     ----------------------------------------------------
     */
    public static final class MedicineEntry implements BaseColumns {

        public static final String TABLE_NAME = "medicines";

        // content://com.example.medicinereminder.provider/medicines
        public static final Uri CONTENT_URI =
                Uri.withAppendedPath(BASE_CONTENT_URI, "medicines");

        // Columns
        public static final String COLUMN_USER_ID = "user_id";
        public static final String COLUMN_NAME = "name";
        public static final String COLUMN_DOSAGE = "dosage";
        public static final String COLUMN_TYPE = "type";
        public static final String COLUMN_NOTES = "notes";
        public static final String COLUMN_START_DATE = "start_date";
        public static final String COLUMN_END_DATE = "end_date";
    }

    /*
     ----------------------------------------------------
     REMINDERS TABLE
     ----------------------------------------------------
     */
    public static final class ReminderEntry implements BaseColumns {

        public static final String TABLE_NAME = "reminders";

        public static final Uri CONTENT_URI =
                Uri.withAppendedPath(BASE_CONTENT_URI, "reminders");

        public static final String COLUMN_USER_ID = "user_id";
        public static final String COLUMN_MEDICINE_ID = "medicine_id";
        public static final String COLUMN_REMINDER_TIME = "reminder_time";
        public static final String COLUMN_REPEAT_TYPE = "repeat_type";
        public static final String COLUMN_IS_ACTIVE = "is_active";
    }

    /*
     ----------------------------------------------------
     INTAKE HISTORY TABLE
     ----------------------------------------------------
     */
    public static final class IntakeHistoryEntry implements BaseColumns {

        public static final String TABLE_NAME = "intake_history";

        public static final Uri CONTENT_URI =
                Uri.withAppendedPath(BASE_CONTENT_URI, "intake_history");

        public static final String COLUMN_USER_ID = "user_id";
        public static final String COLUMN_MEDICINE_ID = "medicine_id";
        public static final String COLUMN_TAKEN_TIME = "taken_time";
        public static final String COLUMN_STATUS = "status";
    }

    /*
     ----------------------------------------------------
     SETTINGS TABLE  ✅ NEW
     ----------------------------------------------------
     */
    public static final class SettingsEntry implements BaseColumns {

        public static final String TABLE_NAME = "settings";

        // content://com.example.medicinereminder.provider/settings
        public static final Uri CONTENT_URI =
                Uri.withAppendedPath(BASE_CONTENT_URI, "settings");

        public static final String COLUMN_RATING = "rating";
        public static final String COLUMN_USER_ID = "user_id";
    }
}
