package com.example.medicinereminder;

import android.content.ContentValues;
import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MedicineAdapter extends ArrayAdapter<Medicine> {

    private Context context;
    private List<Medicine> medicines;
    private OnMedicineTakenListener listener;
    private long userId;

    public interface OnMedicineTakenListener {
        void onMedicineTaken(Medicine medicine);
    }

    public MedicineAdapter(@NonNull Context context, @NonNull List<Medicine> medicines, OnMedicineTakenListener listener, long userId) {
        super(context, 0, medicines);
        this.context = context;
        this.medicines = medicines;
        this.listener = listener;
        this.userId = userId;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.medicine_list_item, parent, false);
        }

        Medicine medicine = medicines.get(position);

        TextView tvMedicineName = convertView.findViewById(R.id.tvMedicineName);
        TextView tvMedicineDosage = convertView.findViewById(R.id.tvMedicineDosage);
        TextView tvReminderTime = convertView.findViewById(R.id.tvReminderTime);
        Button btnTaken = convertView.findViewById(R.id.btnTaken);

        tvMedicineName.setText(medicine.getName());
        tvMedicineDosage.setText("Dosage: " + medicine.getDosage());
        
        // Display reminder time
        if (medicine.getReminderTime() != null && !medicine.getReminderTime().isEmpty()) {
            tvReminderTime.setText("⏰ Time: " + medicine.getReminderTime());
            tvReminderTime.setVisibility(View.VISIBLE);
        } else {
            tvReminderTime.setVisibility(View.GONE);
        }

        btnTaken.setOnClickListener(v -> {
            Log.d("MedicineAdapter", "Taken button clicked for: " + medicine.getName() + " (ID: " + medicine.getId() + ")");
            
            // Insert into intake_history
            recordIntakeHistory(medicine);
            
            // Notify listener
            if (listener != null) {
                listener.onMedicineTaken(medicine);
            }
        });

        return convertView;
    }

    private void recordIntakeHistory(Medicine medicine) {
        try {
            ContentValues values = new ContentValues();
            values.put(MedicineContract.IntakeHistoryEntry.COLUMN_USER_ID, userId);
            values.put(MedicineContract.IntakeHistoryEntry.COLUMN_MEDICINE_ID, medicine.getId());
            
            // Current timestamp
            String currentTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
            values.put(MedicineContract.IntakeHistoryEntry.COLUMN_TAKEN_TIME, currentTime);
            values.put(MedicineContract.IntakeHistoryEntry.COLUMN_STATUS, "taken");

            context.getContentResolver().insert(
                    MedicineContract.IntakeHistoryEntry.CONTENT_URI,
                    values
            );

            Log.d("MedicineAdapter", "✅ Intake recorded for user " + userId + ", medicine ID: " + medicine.getId() + " at " + currentTime);
            Toast.makeText(context, "✓ " + medicine.getName() + " marked as taken", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Log.e("MedicineAdapter", "Error recording intake: " + e.getMessage());
            e.printStackTrace();
            Toast.makeText(context, "Error recording intake", Toast.LENGTH_SHORT).show();
        }
    }
}
