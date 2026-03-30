package com.example.medicinereminder;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.Toast;
import android.widget.RatingBar;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class SettingsActivity extends AppCompatActivity {

    private static final String TAG = "SettingsActivity";
    
    Switch switchNotifications;
    Button btnClearAll, btnLogout, btnUploadPhoto, btnSaveProfile;
    RatingBar ratingBar;
    ImageView ivProfilePhoto;
    EditText etFullName;
    
    private Uri selectedImageUri;

    // Image picker launcher
    private final ActivityResultLauncher<String> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    ivProfilePhoto.setImageURI(uri);
                    Log.d(TAG, "Image selected: " + uri.toString());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        switchNotifications = findViewById(R.id.switchNotifications);
        btnClearAll         = findViewById(R.id.btnClearAll);
        btnLogout           = findViewById(R.id.btnLogout);
        btnUploadPhoto      = findViewById(R.id.btnUploadPhoto);
        btnSaveProfile      = findViewById(R.id.btnSaveProfile);
        ratingBar           = findViewById(R.id.ratingBar);
        ivProfilePhoto      = findViewById(R.id.ivProfilePhoto);
        etFullName          = findViewById(R.id.etFullName);

        loadSettings();
        loadProfile();

        btnUploadPhoto.setOnClickListener(v -> {
            // Launch image picker
            imagePickerLauncher.launch("image/*");
        });

        btnSaveProfile.setOnClickListener(v -> saveProfile());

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

    private void loadProfile() {
        SharedPreferences prefs = getSharedPreferences("Settings", MODE_PRIVATE);
        String fullName = prefs.getString("profile_name", "");
        String photoPath = prefs.getString("profile_photo", "");

        // Load name
        if (!fullName.isEmpty()) {
            etFullName.setText(fullName);
        }

        // Load photo
        if (!photoPath.isEmpty()) {
            File photoFile = new File(photoPath);
            if (photoFile.exists()) {
                Bitmap bitmap = BitmapFactory.decodeFile(photoPath);
                ivProfilePhoto.setImageBitmap(bitmap);
                Log.d(TAG, "Profile photo loaded from: " + photoPath);
            }
        }
    }

    private void saveProfile() {
        String fullName = etFullName.getText().toString().trim();

        if (fullName.isEmpty()) {
            Toast.makeText(this, "Please enter your name", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            SharedPreferences prefs = getSharedPreferences("Settings", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();

            // Save name
            editor.putString("profile_name", fullName);

            // Save photo if selected
            if (selectedImageUri != null) {
                String savedPath = saveImageToInternalStorage(selectedImageUri);
                if (savedPath != null) {
                    editor.putString("profile_photo", savedPath);
                    Log.d(TAG, "Profile photo saved to: " + savedPath);
                }
            }

            editor.apply();
            Toast.makeText(this, "Profile saved successfully!", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Log.e(TAG, "Error saving profile: " + e.getMessage());
            Toast.makeText(this, "Error saving profile", Toast.LENGTH_SHORT).show();
        }
    }

    private String saveImageToInternalStorage(Uri imageUri) {
        try {
            // Open input stream from URI
            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            if (inputStream == null) return null;

            // Decode bitmap
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            inputStream.close();

            // Create file in internal storage
            File directory = new File(getFilesDir(), "profile");
            if (!directory.exists()) {
                directory.mkdirs();
            }

            File file = new File(directory, "profile_photo.jpg");

            // Save bitmap to file
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.close();

            return file.getAbsolutePath();

        } catch (Exception e) {
            Log.e(TAG, "Error saving image: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}
