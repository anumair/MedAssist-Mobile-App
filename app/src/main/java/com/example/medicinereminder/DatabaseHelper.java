package com.example.medicinereminder;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    // Database name
    private static final String DATABASE_NAME = "medicine_reminder.db";

    private static final int DATABASE_VERSION = 7;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Enable foreign key constraints
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        // ---------------- USERS TABLE ----------------
        db.execSQL(
            "CREATE TABLE users (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "username TEXT UNIQUE NOT NULL, " +
                "password TEXT NOT NULL, " +
                "firebase_uid TEXT, " +
                "is_logged_in INTEGER DEFAULT 0" +
            ");"
        );

        // ---------------- MEDICINES TABLE ----------------
        db.execSQL(
            "CREATE TABLE medicines (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "firebase_doc_id TEXT, " +
                "name TEXT NOT NULL, " +
                "dosage TEXT, " +
                "type TEXT, " +
                "notes TEXT, " +
                "start_date TEXT, " +
                "end_date TEXT, " +
                "is_synced INTEGER DEFAULT 0, " +
                "created_at TEXT, " +
                "updated_at TEXT, " +
                "FOREIGN KEY(user_id) REFERENCES users(_id) ON DELETE CASCADE" +
            ");"
        );

        // ---------------- REMINDERS TABLE ----------------
        db.execSQL(
            "CREATE TABLE reminders (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "medicine_id INTEGER NOT NULL, " +
                "firebase_doc_id TEXT, " +
                "reminder_time TEXT NOT NULL, " +
                "repeat_type TEXT DEFAULT 'daily', " +
                "is_active INTEGER DEFAULT 1, " +
                "is_synced INTEGER DEFAULT 0, " +
                "created_at TEXT, " +
                "FOREIGN KEY(user_id) REFERENCES users(_id) ON DELETE CASCADE, " +
                "FOREIGN KEY(medicine_id) REFERENCES medicines(_id) ON DELETE CASCADE" +
            ");"
        );

        // ---------------- INTAKE HISTORY TABLE ----------------
        db.execSQL(
            "CREATE TABLE intake_history (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "medicine_id INTEGER NOT NULL, " +
                "firebase_doc_id TEXT, " +
                "taken_time TEXT NOT NULL, " +
                "status TEXT DEFAULT 'taken', " +
                "is_synced INTEGER DEFAULT 0, " +
                "created_at TEXT, " +
                "FOREIGN KEY(user_id) REFERENCES users(_id) ON DELETE CASCADE, " +
                "FOREIGN KEY(medicine_id) REFERENCES medicines(_id) ON DELETE CASCADE" +
            ");"
        );

        // ---------------- SETTINGS TABLE (per user) ----------------
        db.execSQL(
            "CREATE TABLE settings (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL UNIQUE, " +
                "rating REAL DEFAULT 0.0, " +
                "firebase_sync_enabled INTEGER DEFAULT 1, " +
                "last_sync_time TEXT, " +
                "FOREIGN KEY(user_id) REFERENCES users(_id) ON DELETE CASCADE" +
            ");"
        );

        // Create indexes for faster queries
        db.execSQL("CREATE INDEX idx_user_medicines ON medicines(user_id)");
        db.execSQL("CREATE INDEX idx_medicine_reminders ON reminders(medicine_id)");
        db.execSQL("CREATE INDEX idx_user_reminders ON reminders(user_id)");
        db.execSQL("CREATE INDEX idx_medicine_history ON intake_history(medicine_id)");
        db.execSQL("CREATE INDEX idx_user_history ON intake_history(user_id)");
        db.execSQL("CREATE INDEX idx_not_synced_medicines ON medicines(is_synced)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 5) {
            // Add new columns for Firebase sync
            try {
                db.execSQL("ALTER TABLE users ADD COLUMN firebase_uid TEXT");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE medicines ADD COLUMN firebase_doc_id TEXT");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE medicines ADD COLUMN is_synced INTEGER DEFAULT 0");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE medicines ADD COLUMN created_at TEXT");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE medicines ADD COLUMN updated_at TEXT");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE reminders ADD COLUMN firebase_doc_id TEXT");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE reminders ADD COLUMN is_synced INTEGER DEFAULT 0");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE reminders ADD COLUMN created_at TEXT");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE intake_history ADD COLUMN firebase_doc_id TEXT");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE intake_history ADD COLUMN is_synced INTEGER DEFAULT 0");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE intake_history ADD COLUMN created_at TEXT");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE settings ADD COLUMN firebase_sync_enabled INTEGER DEFAULT 1");
            } catch (Exception e) {
                // Column may already exist
            }

            try {
                db.execSQL("ALTER TABLE settings ADD COLUMN last_sync_time TEXT");
            } catch (Exception e) {
                // Column may already exist
            }

            // Create indexes
            try {
                db.execSQL("CREATE INDEX idx_not_synced_medicines ON medicines(is_synced)");
            } catch (Exception e) {
                // Index may already exist
            }
        }
        
        if (oldVersion < 6) {
            // Add user_id to intake_history for better security
            try {
                db.execSQL("ALTER TABLE intake_history ADD COLUMN user_id INTEGER");
            } catch (Exception e) {
                // Column may already exist
            }
            
            // Create index for faster user-based queries
            try {
                db.execSQL("CREATE INDEX idx_user_history ON intake_history(user_id)");
            } catch (Exception e) {
                // Index may already exist
            }
        }
        
        if (oldVersion < 7) {
            // Add user_id to reminders for better security
            try {
                db.execSQL("ALTER TABLE reminders ADD COLUMN user_id INTEGER");
            } catch (Exception e) {
                // Column may already exist
            }
            
            // Create index for faster user-based queries
            try {
                db.execSQL("CREATE INDEX idx_user_reminders ON reminders(user_id)");
            } catch (Exception e) {
                // Index may already exist
            }
        }
    }
}
