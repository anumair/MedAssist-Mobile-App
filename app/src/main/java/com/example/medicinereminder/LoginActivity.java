package com.example.medicinereminder;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    EditText etUsername, etPassword;
    Button btnLogin, btnRegister, btnLoginFirebase;

    DatabaseHelper helper;
    FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        helper = new DatabaseHelper(this);
        firebaseAuth = FirebaseAuth.getInstance();

        // ✅ Notification permission (Android 13+ → Pixel 6)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        1
                );
            }
        }

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);
        btnLoginFirebase = findViewById(R.id.btnLoginFirebase);

        btnRegister.setOnClickListener(v -> registerUserBoth());
        btnLogin.setOnClickListener(v -> loginUserSQLite());
        btnLoginFirebase.setOnClickListener(v -> loginUserFirebase());
    }

    // ============================================
    // REGISTER - BOTH SQLITE AND FIREBASE
    // ============================================

    private void registerUserBoth() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter details", Toast.LENGTH_SHORT).show();
            return;
        }

        // First, register in SQLite
        ContentValues values = new ContentValues();
        values.put("username", username);
        values.put("password", password);
        values.put("is_logged_in", 0);

        long userId = helper.getWritableDatabase()
                .insert("users", null, values);

        if (userId == -1) {
            Toast.makeText(this,
                    "Username already exists",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Create settings row
        ContentValues settingsValues = new ContentValues();
        settingsValues.put(MedicineContract.SettingsEntry.COLUMN_USER_ID, userId);
        settingsValues.put(MedicineContract.SettingsEntry.COLUMN_RATING, 0.0f);

        helper.getWritableDatabase().insert(
                MedicineContract.SettingsEntry.TABLE_NAME,
                null,
                settingsValues
        );

        Toast.makeText(this, "Registering with Firebase...", Toast.LENGTH_SHORT).show();

        // Now register with Firebase
        String firebaseEmail = username + "@app.local";
        firebaseAuth.createUserWithEmailAndPassword(firebaseEmail, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser firebaseUser = authResult.getUser();
                    if (firebaseUser != null) {
                        String firebaseUid = firebaseUser.getUid();
                        
                        // Store Firebase UID in local database
                        ContentValues updateValues = new ContentValues();
                        updateValues.put("firebase_uid", firebaseUid);
                        helper.getWritableDatabase().update(
                                "users",
                                updateValues,
                                "_id=?",
                                new String[]{String.valueOf(userId)}
                        );
                        
                        Log.d("LoginActivity", "✅ Registration successful! SQLite UID: " + userId + ", Firebase UID: " + firebaseUid);
                        Toast.makeText(LoginActivity.this,
                                "✅ User Registered Successfully!\nNow use 'Login with Firebase' button",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("LoginActivity", "Firebase registration failed: " + e.getMessage());
                    Toast.makeText(LoginActivity.this,
                            "Firebase registration failed: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    // ============================================
    // SQLITE ONLY - LOCAL LOGIN
    // ============================================

    private void registerUserSQLite() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter details", Toast.LENGTH_SHORT).show();
            return;
        }

        ContentValues values = new ContentValues();
        values.put("username", username);
        values.put("password", password);
        values.put("is_logged_in", 0);

        long userId = helper.getWritableDatabase()
                .insert("users", null, values);

        if (userId == -1) {
            Toast.makeText(this,
                    "Username already exists",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Create settings row
        ContentValues settingsValues = new ContentValues();
        settingsValues.put(MedicineContract.SettingsEntry.COLUMN_USER_ID, userId);
        settingsValues.put(MedicineContract.SettingsEntry.COLUMN_RATING, 0.0f);

        helper.getWritableDatabase().insert(
                MedicineContract.SettingsEntry.TABLE_NAME,
                null,
                settingsValues
        );

        Toast.makeText(this, "User Registered (SQLite)", Toast.LENGTH_SHORT).show();
    }

    private void loginUserSQLite() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter username and password", Toast.LENGTH_SHORT).show();
            return;
        }

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM users WHERE username=? AND password=?",
                new String[]{username, password}
        );

        if (cursor.moveToFirst()) {
            long userId = cursor.getLong(cursor.getColumnIndexOrThrow("_id"));

            // Logout all users
            helper.getWritableDatabase().execSQL("UPDATE users SET is_logged_in=0");

            // Login current user
            helper.getWritableDatabase().execSQL(
                    "UPDATE users SET is_logged_in=1 WHERE _id=?",
                    new Object[]{userId}
            );

            // Save to SharedPreferences
            getSharedPreferences("Settings", MODE_PRIVATE)
                    .edit()
                    .putLong("user_id", userId)
                    .apply();

            // Ensure settings record exists
            Cursor settingsCursor = helper.getReadableDatabase().rawQuery(
                    "SELECT * FROM settings WHERE user_id=?",
                    new String[]{String.valueOf(userId)}
            );
            
            if (settingsCursor.getCount() == 0) {
                ContentValues settingsValues = new ContentValues();
                settingsValues.put("user_id", userId);
                settingsValues.put("rating", 0.0f);
                helper.getWritableDatabase().insert("settings", null, settingsValues);
            }
            settingsCursor.close();

            Toast.makeText(this, "Login Successful (SQLite only)", Toast.LENGTH_SHORT).show();
            Log.d("LoginActivity", "SQLite login successful for userId: " + userId);
            
            proceedToMainActivity();

        } else {
            Toast.makeText(this, "Invalid Credentials - User not found", Toast.LENGTH_SHORT).show();
        }

        cursor.close();
    }

    // ============================================
    // FIREBASE LOGIN - SEPARATE LOGIC
    // ============================================

    private void loginUserFirebase() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter username and password", Toast.LENGTH_SHORT).show();
            return;
        }

        // First check if user exists in SQLite
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM users WHERE username=? AND password=?",
                new String[]{username, password}
        );

        if (!cursor.moveToFirst()) {
            Toast.makeText(this, "User not found in local database. Register first!", Toast.LENGTH_SHORT).show();
            cursor.close();
            return;
        }

        long userId = cursor.getLong(cursor.getColumnIndexOrThrow("_id"));
        cursor.close();

        // Convert to Firebase email format
        String firebaseEmail = username + "@app.local";

        // Show loading
        btnLoginFirebase.setText("Logging in with Firebase...");
        btnLoginFirebase.setEnabled(false);

        // Authenticate with Firebase
        firebaseAuth.signInWithEmailAndPassword(firebaseEmail, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser firebaseUser = authResult.getUser();
                    if (firebaseUser != null) {
                        String firebaseUid = firebaseUser.getUid();
                        
                        // Store Firebase UID in local database
                        ContentValues updateValues = new ContentValues();
                        updateValues.put("firebase_uid", firebaseUid);
                        helper.getWritableDatabase().update(
                                "users",
                                updateValues,
                                "_id=?",
                                new String[]{String.valueOf(userId)}
                        );

                        // Update SharedPreferences for local user_id
                        getSharedPreferences("Settings", MODE_PRIVATE)
                                .edit()
                                .putLong("user_id", userId)
                                .apply();

                        Log.d("LoginActivity", "Firebase login successful. UID: " + firebaseUid);
                        Toast.makeText(LoginActivity.this, 
                                "Firebase Login Successful! Data will sync to cloud.", 
                                Toast.LENGTH_SHORT).show();

                        proceedToMainActivity();
                    }

                    btnLoginFirebase.setText("🔥 Login with Firebase");
                    btnLoginFirebase.setEnabled(true);
                })
                .addOnFailureListener(e -> {
                    Log.e("LoginActivity", "Firebase login failed: " + e.getMessage());
                    Toast.makeText(LoginActivity.this,
                            "Firebase Login Failed: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();

                    btnLoginFirebase.setText("🔥 Login with Firebase");
                    btnLoginFirebase.setEnabled(true);
                });
    }

    // ============================================
    // SHARED - PROCEED TO MAIN
    // ============================================

    private void proceedToMainActivity() {
        try {
            Intent syncIntent = new Intent(this, BackgroundSyncService.class);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(syncIntent);
            } else {
                startService(syncIntent);
            }
        } catch (Exception e) {
            Log.e("LoginActivity", "Failed to start sync service: " + e.getMessage());
        }

        new Thread(() -> {
            try {
                Thread.sleep(500);
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
            } catch (InterruptedException e) {
                Log.e("LoginActivity", "Error: " + e.getMessage());
            }
        }).start();
    }
}