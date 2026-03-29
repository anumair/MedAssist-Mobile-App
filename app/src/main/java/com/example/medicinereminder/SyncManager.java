package com.example.medicinereminder;

import android.content.Context;
import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class SyncManager {

    private static final String TAG = "SyncManager";

    private FirebaseFirestore firestore;
    private String userId;
    private String localUserId;
    private FirebaseManager firebaseManager;

    private static final String USERS_COLLECTION = "users";
    private static final String MEDICINES_COLLECTION = "medicines";
    private static final String REMINDERS_COLLECTION = "reminders";
    private static final String HISTORY_COLLECTION = "intake_history";

    public SyncManager(Context context) {
        try {
            firebaseManager = FirebaseManager.getInstance(context);
            firestore = firebaseManager.getFirestore();
            userId = firebaseManager.getCurrentUserId();
            
            Log.d(TAG, "=== SyncManager Initialization ===");
            Log.d(TAG, "Firebase Auth UID: " + (userId != null ? userId : "NULL"));
            Log.d(TAG, "Firestore Instance: " + (firestore != null ? "OK" : "NULL"));
            
            if (userId != null) {
                Log.d(TAG, "✅ Firebase authentication detected, sync ENABLED");
            } else {
                Log.d(TAG, "❌ Firebase authentication NOT detected, sync DISABLED");
            }
        } catch (Exception e) {
            Log.e(TAG, "❌ Firebase initialization error: " + e.getMessage());
            e.printStackTrace();
            userId = null;
            firestore = null;
        }
        
        // Also store local user ID as fallback
        localUserId = String.valueOf(
                context.getSharedPreferences("Settings", Context.MODE_PRIVATE)
                        .getLong("user_id", -1)
        );
        Log.d(TAG, "Local SQLite userId: " + localUserId);
    }

    // Check if Firebase sync is enabled and user is authenticated
    private boolean isFirebaseSyncAvailable() {
        boolean available = userId != null && !userId.isEmpty() && firestore != null;
        Log.d(TAG, "isFirebaseSyncAvailable check: userId=" + (userId != null ? "✅" : "❌") + 
                ", firestore=" + (firestore != null ? "✅" : "❌") + 
                ", result=" + (available ? "ENABLED" : "DISABLED"));
        return available;
    }

    // ---------------- SYNC MEDICINE ----------------
    public void syncMedicineToFirebase(String medicineId, String name, String dosage) {

        if (!isFirebaseSyncAvailable()) {
            Log.w(TAG, "Firebase sync not available");
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("dosage", dosage);
        data.put("userId", userId);
        data.put("createdAt", new Date());
        data.put("updatedAt", new Date());

        firestore.collection(USERS_COLLECTION)
                .document(userId)
                .collection(MEDICINES_COLLECTION)
                .document(medicineId)
                .set(data)
                .addOnSuccessListener(aVoid ->
                        Log.d(TAG, "Medicine synced: " + medicineId))
                .addOnFailureListener(e ->
                        Log.e(TAG, "Sync failed: " + e.getMessage()));
    }

    // ---------------- SYNC MEDICINE + REMINDER ----------------
    public void syncMedicineWithReminders(
            String medicineId,
            String name,
            String dosage,
            String type,
            String notes,
            String startDate,
            String endDate,
            String reminderTime,
            String repeatType
    ) {

        Log.d(TAG, "=== syncMedicineWithReminders called ===");
        Log.d(TAG, "Medicine: " + name + ", ID: " + medicineId);

        if (!isFirebaseSyncAvailable()) {
            Log.w(TAG, "⚠️  Firebase sync NOT available - skipping sync");
            return;
        }

        try {
            Log.d(TAG, "✅ Firebase sync AVAILABLE - proceeding with upload");
            Log.d(TAG, "Firebase UID: " + userId);
            
            WriteBatch batch = firestore.batch();
            Log.d(TAG, "WriteBatch created");

            // -------- Medicine --------
            Map<String, Object> medicineData = new HashMap<>();
            medicineData.put("name", name);
            medicineData.put("dosage", dosage);
            medicineData.put("type", type);
            medicineData.put("notes", notes);
            medicineData.put("startDate", startDate);
            medicineData.put("endDate", endDate);
            medicineData.put("userId", userId);
            medicineData.put("createdAt", new Date());
            medicineData.put("updatedAt", new Date());

            batch.set(
                    firestore.collection(USERS_COLLECTION)
                            .document(userId)
                            .collection(MEDICINES_COLLECTION)
                            .document(medicineId),
                    medicineData
            );
            Log.d(TAG, "Medicine document added to batch");

            // -------- Reminder --------
            Map<String, Object> reminderData = new HashMap<>();
            reminderData.put("medicineId", medicineId);
            reminderData.put("time", reminderTime);
            reminderData.put("repeatType", repeatType);
            reminderData.put("isActive", true);
            reminderData.put("createdAt", new Date());

            batch.set(
                    firestore.collection(USERS_COLLECTION)
                            .document(userId)
                            .collection(MEDICINES_COLLECTION)
                            .document(medicineId)
                            .collection(REMINDERS_COLLECTION)
                            .document("default"),
                    reminderData
            );
            Log.d(TAG, "Reminder document added to batch");

            // Commit batch
            batch.commit()
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "✅ BATCH COMMITTED SUCCESSFULLY! Medicine + Reminder synced to Firestore");
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "❌ BATCH COMMIT FAILED: " + e.getMessage());
                        e.printStackTrace();
                    });
                    
            Log.d(TAG, "Batch commit initiated (async)");
            
        } catch (Exception e) {
            Log.e(TAG, "❌ Error in syncMedicineWithReminders: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ---------------- DELETE ----------------
    public void deleteMedicineFromFirebase(String medicineId) {

        if (!isFirebaseSyncAvailable()) return;

        firestore.collection(USERS_COLLECTION)
                .document(userId)
                .collection(MEDICINES_COLLECTION)
                .document(medicineId)
                .delete()
                .addOnSuccessListener(aVoid ->
                        Log.d(TAG, "Deleted from Firebase"))
                .addOnFailureListener(e ->
                        Log.e(TAG, "Delete failed: " + e.getMessage()));
    }

    // ---------------- UPDATE ----------------
    public void updateMedicine(String medicineId, Map<String, Object> updates) {

        if (!isFirebaseSyncAvailable()) return;

        updates.put("updatedAt", new Date());

        firestore.collection(USERS_COLLECTION)
                .document(userId)
                .collection(MEDICINES_COLLECTION)
                .document(medicineId)
                .update(updates);
    }

    // ---------------- FETCH ----------------
    public void getAllMedicines(FirebaseSyncListCallback callback) {

        if (!isFirebaseSyncAvailable()) {
            Log.w(TAG, "Firebase not available for fetching medicines");
            return;
        }

        firestore.collection(USERS_COLLECTION)
                .document(userId)
                .collection(MEDICINES_COLLECTION)
                .get()
                .addOnSuccessListener(snapshot ->
                        callback.onSuccess(snapshot.getDocuments()))
                .addOnFailureListener(callback::onError);
    }

    // ---------------- CALLBACKS ----------------
    public interface FirebaseSyncListCallback {
        void onSuccess(java.util.List<DocumentSnapshot> documents);
        void onError(Exception e);
    }
}