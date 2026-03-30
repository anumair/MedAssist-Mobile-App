package com.example.medicinereminder;

import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class IntakeHistoryActivity extends AppCompatActivity {

    private ListView listIntakeHistory;
    private TextView tvEmptyHistory;
    private TextView tvTodayDate;
    private IntakeHistoryAdapter adapter;
    private ArrayList<IntakeHistory> historyList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intake_history);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        
        // Enable back button
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Intake History");
        }

        // Initialize views
        listIntakeHistory = findViewById(R.id.listIntakeHistory);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);
        tvTodayDate = findViewById(R.id.tvTodayDate);

        // Set today's date and day
        setTodayDate();

        // Initialize list and adapter
        historyList = new ArrayList<>();
        adapter = new IntakeHistoryAdapter(this, historyList);
        listIntakeHistory.setAdapter(adapter);

        // Load intake history
        loadIntakeHistory();
    }

    private void setTodayDate() {
        try {
            Calendar calendar = Calendar.getInstance();
            SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault());
            String todayDateStr = dateFormat.format(calendar.getTime());
            tvTodayDate.setText(todayDateStr);
        } catch (Exception e) {
            Log.e("IntakeHistoryActivity", "Error setting date: " + e.getMessage());
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadIntakeHistory() {
        try {
            long userId = getSharedPreferences("Settings", MODE_PRIVATE)
                    .getLong("user_id", -1);

            Log.d("IntakeHistoryActivity", "Loading intake history for userId: " + userId);

            // Get today's date range (start and end of day)
            Calendar startOfDay = Calendar.getInstance();
            startOfDay.set(Calendar.HOUR_OF_DAY, 0);
            startOfDay.set(Calendar.MINUTE, 0);
            startOfDay.set(Calendar.SECOND, 0);
            startOfDay.set(Calendar.MILLISECOND, 0);

            Calendar endOfDay = Calendar.getInstance();
            endOfDay.set(Calendar.HOUR_OF_DAY, 23);
            endOfDay.set(Calendar.MINUTE, 59);
            endOfDay.set(Calendar.SECOND, 59);
            endOfDay.set(Calendar.MILLISECOND, 999);

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            String startOfDayStr = sdf.format(startOfDay.getTime());
            String endOfDayStr = sdf.format(endOfDay.getTime());

            Log.d("IntakeHistoryActivity", "Filtering from: " + startOfDayStr + " to: " + endOfDayStr);

            // Query intake_history filtered by user_id and today's date
            String[] projection = {
                    MedicineContract.IntakeHistoryEntry._ID,
                    MedicineContract.IntakeHistoryEntry.COLUMN_MEDICINE_ID,
                    MedicineContract.IntakeHistoryEntry.COLUMN_TAKEN_TIME,
                    MedicineContract.IntakeHistoryEntry.COLUMN_STATUS
            };

            // Filter by user_id and today's date range
            String selection = MedicineContract.IntakeHistoryEntry.COLUMN_USER_ID + "=? AND " +
                    MedicineContract.IntakeHistoryEntry.COLUMN_TAKEN_TIME + " >= ? AND " +
                    MedicineContract.IntakeHistoryEntry.COLUMN_TAKEN_TIME + " <= ?";
            String[] selectionArgs = {String.valueOf(userId), startOfDayStr, endOfDayStr};

            Cursor cursor = getContentResolver().query(
                    MedicineContract.IntakeHistoryEntry.CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    MedicineContract.IntakeHistoryEntry.COLUMN_TAKEN_TIME + " DESC"
            );

            historyList.clear();

            if (cursor != null) {
                Log.d("IntakeHistoryActivity", "Cursor count: " + cursor.getCount());

                if (cursor.getCount() > 0) {
                    while (cursor.moveToNext()) {
                        try {
                            int idColIndex = cursor.getColumnIndex(MedicineContract.IntakeHistoryEntry._ID);
                            int medicineIdColIndex = cursor.getColumnIndex(MedicineContract.IntakeHistoryEntry.COLUMN_MEDICINE_ID);
                            int takenTimeColIndex = cursor.getColumnIndex(MedicineContract.IntakeHistoryEntry.COLUMN_TAKEN_TIME);
                            int statusColIndex = cursor.getColumnIndex(MedicineContract.IntakeHistoryEntry.COLUMN_STATUS);

                            long id = (idColIndex >= 0) ? cursor.getLong(idColIndex) : -1;
                            long medicineId = (medicineIdColIndex >= 0) ? cursor.getLong(medicineIdColIndex) : -1;
                            String takenTime = (takenTimeColIndex >= 0 && !cursor.isNull(takenTimeColIndex)) 
                                    ? cursor.getString(takenTimeColIndex) 
                                    : "Unknown";
                            String status = (statusColIndex >= 0 && !cursor.isNull(statusColIndex)) 
                                    ? cursor.getString(statusColIndex) 
                                    : "taken";

                            // Get medicine name
                            String medicineName = getMedicineName(medicineId);

                            Log.d("IntakeHistoryActivity", "History: " + medicineName + " taken at " + takenTime);
                            historyList.add(new IntakeHistory(id, medicineId, medicineName, takenTime, status));

                        } catch (Exception e) {
                            Log.e("IntakeHistoryActivity", "Error loading history row: " + e.getMessage());
                            e.printStackTrace();
                        }
                    }
                }
                cursor.close();
            } else {
                Log.w("IntakeHistoryActivity", "Cursor is null from query");
            }

            adapter.notifyDataSetChanged();

            // Show empty message if no history
            if (historyList.isEmpty()) {
                listIntakeHistory.setVisibility(View.GONE);
                tvEmptyHistory.setVisibility(View.VISIBLE);
            } else {
                listIntakeHistory.setVisibility(View.VISIBLE);
                tvEmptyHistory.setVisibility(View.GONE);
            }

        } catch (Exception e) {
            Log.e("IntakeHistoryActivity", "Error in loadIntakeHistory: " + e.getMessage());
            e.printStackTrace();
            Toast.makeText(this, "Error loading intake history: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private String getMedicineName(long medicineId) {
        String medicineName = "Unknown Medicine";
        
        try {
            String[] projection = {MedicineContract.MedicineEntry.COLUMN_NAME};
            Cursor cursor = getContentResolver().query(
                    MedicineContract.MedicineEntry.CONTENT_URI,
                    projection,
                    MedicineContract.MedicineEntry._ID + "=?",
                    new String[]{String.valueOf(medicineId)},
                    null
            );

            if (cursor != null && cursor.moveToFirst()) {
                int nameColIndex = cursor.getColumnIndex(MedicineContract.MedicineEntry.COLUMN_NAME);
                if (nameColIndex >= 0 && !cursor.isNull(nameColIndex)) {
                    medicineName = cursor.getString(nameColIndex);
                }
                cursor.close();
            }
        } catch (Exception e) {
            Log.e("IntakeHistoryActivity", "Error fetching medicine name: " + e.getMessage());
        }

        return medicineName;
    }
}
