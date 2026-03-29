package com.example.medicinereminder;

import androidx.appcompat.app.AppCompatActivity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.Toast;
import android.widget.RatingBar;

public class SettingsActivity extends AppCompatActivity {

    Switch switchNotifications;
    Button btnClearAll, btnLogout;
    RatingBar ratingBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        switchNotifications = findViewById(R.id.switchNotifications);
        btnClearAll         = findViewById(R.id.btnClearAll);
        btnLogout           = findViewById(R.id.btnLogout);
        ratingBar           = findViewById(R.id.ratingBar);

        loadSettings();

        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            getSharedPreferences("Settings", MODE_PRIVATE)
                    .edit()
                    .putBoolean("notifications", isChecked)
                    .apply();

            Toast.makeText(this,
                    isChecked ? "Notifications Enabled"
                            : "Notifications Disabled",
                    Toast.LENGTH_SHORT).show();
        });

        ratingBar.setOnRatingBarChangeListener((bar, rating, fromUser) -> {

            long userId = getSharedPreferences("Settings", MODE_PRIVATE)
                    .getLong("user_id", -1);

            ContentValues values = new ContentValues();
            values.put(MedicineContract.SettingsEntry.COLUMN_RATING, rating);

            getContentResolver().update(
                    MedicineContract.SettingsEntry.CONTENT_URI,
                    values,
                    MedicineContract.SettingsEntry.COLUMN_USER_ID + "=?",
                    new String[]{String.valueOf(userId)}
            );

            Toast.makeText(this,
                    "You have rated " + rating,
                    Toast.LENGTH_SHORT).show();
        });

        btnClearAll.setOnClickListener(v -> {

            long userId = getSharedPreferences("Settings", MODE_PRIVATE)
                    .getLong("user_id", -1);

            getContentResolver().delete(
                    MedicineContract.MedicineEntry.CONTENT_URI,
                    MedicineContract.MedicineEntry.COLUMN_USER_ID + "=?",
                    new String[]{String.valueOf(userId)}
            );

            Toast.makeText(this,
                    "All medicines cleared",
                    Toast.LENGTH_SHORT).show();
        });

        btnLogout.setOnClickListener(v -> logoutUser());
    }

    private void loadSettings() {

        // Load notification toggle from SharedPreferences
        boolean notifications =
                getSharedPreferences("Settings", MODE_PRIVATE)
                        .getBoolean("notifications", true);
        switchNotifications.setChecked(notifications);

        // Load rating from SQLite via ContentProvider (per user)
        long userId = getSharedPreferences("Settings", MODE_PRIVATE)
                .getLong("user_id", -1);

        Cursor cursor = getContentResolver().query(
                MedicineContract.SettingsEntry.CONTENT_URI,
                null,
                MedicineContract.SettingsEntry.COLUMN_USER_ID + "=?",
                new String[]{String.valueOf(userId)},
                null
        );

        if (cursor != null && cursor.moveToFirst()) {

            float rating =
                    cursor.getFloat(cursor.getColumnIndexOrThrow(
                            MedicineContract.SettingsEntry.COLUMN_RATING));

            ratingBar.setRating(rating);

            cursor.close();
        }
    }

    private void logoutUser() {
        // Clear user session from SharedPreferences
        getSharedPreferences("Settings", MODE_PRIVATE)
                .edit()
                .remove("user_id")
                .apply();

        // Update DB
        DatabaseHelper helper = new DatabaseHelper(this);
        helper.getWritableDatabase().execSQL("UPDATE users SET is_logged_in=0");

        // Go back to login, clear back stack
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
