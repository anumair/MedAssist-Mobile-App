package com.example.medicinereminder;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AddMedicineActivity extends AppCompatActivity {

    private static final String TAG = "AddMedicineActivity";
    
    EditText etMedicineName;
    Spinner spinnerDosage;
    Button btnScanMedicine, btnSelectTime, btnSave;
    TextView tvSelectedTime;

    int selectedHour = -1;
    int selectedMinute = -1;

    Uri photoUri;
    private SyncManager syncManager;

    // Camera launcher — takes full-resolution photo
    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success) {
                    recognizeTextFromPhoto(photoUri);
                } else {
                    Toast.makeText(this, "Camera cancelled", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_medicine);

        // Initialize Firebase sync
        try {
            syncManager = new SyncManager(this);
        } catch (Exception e) {
            Log.w(TAG, "Firebase not available: " + e.getMessage());
        }

        etMedicineName   = findViewById(R.id.etMedicineName);
        spinnerDosage    = findViewById(R.id.spinnerDosage);
        btnScanMedicine  = findViewById(R.id.btnScanMedicine);
        btnSelectTime    = findViewById(R.id.btnSelectTime);
        btnSave          = findViewById(R.id.btnSave);
        tvSelectedTime   = findViewById(R.id.tvSelectedTime);

        setupDosageSpinner();

        btnScanMedicine.setOnClickListener(v -> openCamera());
        btnSelectTime.setOnClickListener(v -> showTimePicker());
        btnSave.setOnClickListener(v -> saveMedicine());
    }

    private void setupDosageSpinner() {
        ArrayList<String> dosages = new ArrayList<>();
        dosages.add("Select dosage");
        for (int i = 1; i <= 10; i++) dosages.add(String.valueOf(i));

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, dosages);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDosage.setAdapter(adapter);
    }

    private void openCamera() {
        // Create a temp file in cache to store the photo
        try {
            File imageDir = new File(getCacheDir(), "images");
            if (!imageDir.exists()) imageDir.mkdirs();

            File imageFile = File.createTempFile("medicine_", ".jpg", imageDir);

            photoUri = FileProvider.getUriForFile(
                    this,
                    "com.example.medicinereminder.fileprovider",
                    imageFile
            );

            cameraLauncher.launch(photoUri);

        } catch (IOException e) {
            Toast.makeText(this, "Could not open camera", Toast.LENGTH_SHORT).show();
        }
    }

    private void recognizeTextFromPhoto(Uri uri) {
        try {
            InputImage image = InputImage.fromFilePath(this, uri);

            TextRecognizer recognizer = TextRecognition.getClient(
                    TextRecognizerOptions.DEFAULT_OPTIONS);

            btnScanMedicine.setEnabled(false);
            btnScanMedicine.setText("Scanning...");

            recognizer.process(image)
                    .addOnSuccessListener(visionText -> {
                        String extracted = visionText.getText().trim();

                        if (extracted.isEmpty()) {
                            Toast.makeText(this,
                                    "No text found. Try a clearer photo.",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            // Take the first line as the medicine name
                            String firstLine = extracted.split("\n")[0].trim();
                            etMedicineName.setText(firstLine);
                            etMedicineName.setSelection(firstLine.length());
                            Toast.makeText(this,
                                    "Text detected — edit if needed",
                                    Toast.LENGTH_SHORT).show();
                        }

                        btnScanMedicine.setEnabled(true);
                        btnScanMedicine.setText("📷 Scan Medicine");
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this,
                                "Scan failed: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                        btnScanMedicine.setEnabled(true);
                        btnScanMedicine.setText("📷 Scan Medicine");
                    });

        } catch (IOException e) {
            Toast.makeText(this, "Could not read image", Toast.LENGTH_SHORT).show();
        }
    }

    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(this, (view, h, m) -> {
            selectedHour = h;
            selectedMinute = m;
            tvSelectedTime.setText("Selected Time: " + h + ":" + (m < 10 ? "0" + m : m));
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show();
    }

    private void saveMedicine() {
        String name   = etMedicineName.getText().toString().trim();
        String dosage = spinnerDosage.getSelectedItem().toString();

        if (name.isEmpty()) {
            Toast.makeText(this, "Enter medicine name", Toast.LENGTH_SHORT).show();
            return;
        }
        if (dosage.equals("Select dosage")) {
            Toast.makeText(this, "Select dosage", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedHour == -1) {
            Toast.makeText(this, "Select time", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            long userId = getSharedPreferences("Settings", MODE_PRIVATE)
                    .getLong("user_id", -1);

            if (userId == -1) {
                Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
                Log.e(TAG, "User ID is -1, user not properly logged in");
                return;
            }

            Log.d(TAG, "Saving medicine for userId: " + userId);

            ContentValues values = new ContentValues();
            values.put(MedicineContract.MedicineEntry.COLUMN_USER_ID, userId);
            values.put(MedicineContract.MedicineEntry.COLUMN_NAME, name);
            values.put(MedicineContract.MedicineEntry.COLUMN_DOSAGE, dosage);

            Uri medicineUri = getContentResolver().insert(
                    MedicineContract.MedicineEntry.CONTENT_URI, values);

            if (medicineUri == null) {
                Toast.makeText(this, "Failed to save medicine to database", Toast.LENGTH_SHORT).show();
                Log.e(TAG, "Failed to insert medicine into database");
                return;
            }

            long medicineId = ContentUris.parseId(medicineUri);
            Log.d(TAG, "Medicine saved with ID: " + medicineId);

            String reminderTime = selectedHour + ":" +
                    (selectedMinute < 10 ? "0" + selectedMinute : selectedMinute);

            ContentValues reminderValues = new ContentValues();
            reminderValues.put(MedicineContract.ReminderEntry.COLUMN_USER_ID, userId);
            reminderValues.put(MedicineContract.ReminderEntry.COLUMN_MEDICINE_ID, medicineId);
            reminderValues.put(MedicineContract.ReminderEntry.COLUMN_REMINDER_TIME, reminderTime);
            reminderValues.put(MedicineContract.ReminderEntry.COLUMN_REPEAT_TYPE, "daily");
            reminderValues.put(MedicineContract.ReminderEntry.COLUMN_IS_ACTIVE, 1);

            getContentResolver().insert(MedicineContract.ReminderEntry.CONTENT_URI, reminderValues);
            Log.d(TAG, "Reminder saved for userId: " + userId + ", medicine ID: " + medicineId);

            // Sync to Firebase if available
            if (syncManager != null) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    String currentDate = sdf.format(new Date());
                    Log.d(TAG, "Attempting Firebase sync for medicine: " + name);
                    syncManager.syncMedicineWithReminders(
                            String.valueOf(medicineId),
                            name,
                            dosage,
                            "", // type
                            "", // notes
                            currentDate,
                            "", // endDate
                            reminderTime,
                            "daily"
                    );
                    Log.d(TAG, "Firebase sync initiated successfully");
                } catch (Exception e) {
                    Log.w(TAG, "Firebase sync failed (non-critical): " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                Log.d(TAG, "SyncManager is null - Firebase sync not available");
            }

            Toast.makeText(this, "Medicine Saved Successfully", Toast.LENGTH_SHORT).show();

            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, selectedHour);
            calendar.set(Calendar.MINUTE, selectedMinute);
            calendar.set(Calendar.SECOND, 0);
            if (calendar.before(Calendar.getInstance())) {
                calendar.add(Calendar.DAY_OF_MONTH, 1);
            }

            Intent intent = new Intent(this, MedicineReceiver.class);
            intent.putExtra("medicine", name);

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    this,
                    (int) System.currentTimeMillis(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    Toast.makeText(this,
                            "Please allow exact alarms for reminders to work",
                            Toast.LENGTH_LONG).show();
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
                    return;
                }
            }

            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    pendingIntent
            );

            finish();
        } catch (Exception e) {
            Log.e(TAG, "Error saving medicine: " + e.getMessage());
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
