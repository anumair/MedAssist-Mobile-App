package com.example.medicinereminder;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.database.Cursor;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class BackgroundSyncService extends Service {

    private static final String TAG = "BackgroundSyncService";
    private static final int NOTIFICATION_ID = 1;
    private static final String CHANNEL_ID = "sync_channel";

    private DatabaseHelper databaseHelper;
    private SyncManager syncManager;

    @Override
    public void onCreate() {
        super.onCreate();

        databaseHelper = new DatabaseHelper(this);
        syncManager = new SyncManager(this);

        Log.d(TAG, "Service created");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        Log.d(TAG, "Sync started");

        // Create notification for foreground service
        createNotificationChannel();
        Notification notification = createNotification();
        startForeground(NOTIFICATION_ID, notification);

        // Start sync in background thread
        new Thread(() -> syncUnsyncedMedicines()).start();

        return START_NOT_STICKY;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Sync Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Background sync for medicines");
            
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification createNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Medicine Reminder")
                .setContentText("Syncing medicines...")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();
    }

    private void syncUnsyncedMedicines() {

        try {
            Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                    "SELECT * FROM medicines WHERE is_synced = 0",
                    null
            );

            if (cursor == null || cursor.getCount() == 0) {
                Log.d(TAG, "No data to sync");
                if (cursor != null) {
                    cursor.close();
                }
                return;
            }

            while (cursor.moveToNext()) {

                String id = cursor.getString(cursor.getColumnIndexOrThrow("_id"));
                String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                String dosage = cursor.getString(cursor.getColumnIndexOrThrow("dosage"));

                // 🔥 Sync to Firebase
                syncManager.syncMedicineToFirebase(id, name, dosage);

                // ✅ Mark as synced
                databaseHelper.getWritableDatabase().execSQL(
                        "UPDATE medicines SET is_synced = 1 WHERE _id = ?",
                        new Object[]{id}
                );

                Log.d(TAG, "Synced medicine ID: " + id);
            }

            cursor.close();

        } catch (Exception e) {
            Log.e(TAG, "Sync error: " + e.getMessage());
        }

        stopSelf();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}