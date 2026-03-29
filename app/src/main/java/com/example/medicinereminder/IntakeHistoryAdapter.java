package com.example.medicinereminder;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class IntakeHistoryAdapter extends ArrayAdapter<IntakeHistory> {

    private Context context;
    private List<IntakeHistory> historyList;

    public IntakeHistoryAdapter(@NonNull Context context, @NonNull List<IntakeHistory> historyList) {
        super(context, 0, historyList);
        this.context = context;
        this.historyList = historyList;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.intake_history_item, parent, false);
        }

        IntakeHistory history = historyList.get(position);

        TextView tvHistoryMedicineName = convertView.findViewById(R.id.tvHistoryMedicineName);
        TextView tvHistoryTakenTime = convertView.findViewById(R.id.tvHistoryTakenTime);
        TextView tvHistoryStatus = convertView.findViewById(R.id.tvHistoryStatus);

        tvHistoryMedicineName.setText(history.getMedicineName());
        tvHistoryTakenTime.setText("📅 " + formatDateTime(history.getTakenTime()));
        
        // Format status
        String statusText = history.getStatus();
        if (statusText.equalsIgnoreCase("taken")) {
            tvHistoryStatus.setText("✓ Taken");
            tvHistoryStatus.setTextColor(context.getResources().getColor(android.R.color.holo_green_dark));
        } else {
            tvHistoryStatus.setText(statusText);
        }

        return convertView;
    }

    private String formatDateTime(String dateTimeStr) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault());
            Date date = inputFormat.parse(dateTimeStr);
            return outputFormat.format(date);
        } catch (ParseException e) {
            return dateTimeStr; // Return original if parsing fails
        }
    }
}
