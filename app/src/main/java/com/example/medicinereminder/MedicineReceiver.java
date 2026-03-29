package com.example.medicinereminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class MedicineReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        String medicineName = intent.getStringExtra("medicine");

        Intent serviceIntent = new Intent(context, ReminderService.class);
        serviceIntent.putExtra("medicine", medicineName);

        // API 26+ — always use startForegroundService
        context.startForegroundService(serviceIntent);
    }
}
