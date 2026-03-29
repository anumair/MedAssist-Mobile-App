package com.example.medicinereminder;

import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;

public class RemoveMedicineFragment extends Fragment {

    private EditText etRemoveMedicine;
    private Button btnRemoveMedicine;
    private ListView listMedicines;
    private ArrayAdapter<String> adapter;
    private ArrayList<String> medicineList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_remove_medicine, container, false);

        // Initialize views
        etRemoveMedicine = view.findViewById(R.id.etRemoveMedicine);
        btnRemoveMedicine = view.findViewById(R.id.btnRemoveMedicine);
        listMedicines = view.findViewById(R.id.listMedicinesFragment);

        // Initialize medicine list and adapter
        medicineList = new ArrayList<>();
        adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, medicineList);
        listMedicines.setAdapter(adapter);

        // Load medicines
        loadMedicines();

        // Set up remove button click listener
        btnRemoveMedicine.setOnClickListener(v -> removeMedicine());

        return view;
    }

    private void loadMedicines() {
        try {
            long userId = requireActivity().getSharedPreferences("Settings", requireContext().MODE_PRIVATE)
                    .getLong("user_id", -1);

            Log.d("RemoveMedicineFragment", "Loading medicines for userId: " + userId);

            String[] projection = {
                    MedicineContract.MedicineEntry._ID,
                    MedicineContract.MedicineEntry.COLUMN_NAME,
                    MedicineContract.MedicineEntry.COLUMN_DOSAGE
            };

            Cursor cursor = requireActivity().getContentResolver().query(
                    MedicineContract.MedicineEntry.CONTENT_URI,
                    projection,
                    MedicineContract.MedicineEntry.COLUMN_USER_ID + "=?",
                    new String[]{String.valueOf(userId)},
                    null
            );

            medicineList.clear();

            if (cursor != null) {
                Log.d("RemoveMedicineFragment", "Cursor count: " + cursor.getCount());

                if (cursor.getCount() > 0) {
                    while (cursor.moveToNext()) {
                        try {
                            int nameColIndex = cursor.getColumnIndex(MedicineContract.MedicineEntry.COLUMN_NAME);
                            int dosageColIndex = cursor.getColumnIndex(MedicineContract.MedicineEntry.COLUMN_DOSAGE);

                            String name = (nameColIndex >= 0 && !cursor.isNull(nameColIndex))
                                    ? cursor.getString(nameColIndex)
                                    : "Unknown";

                            String dosage = (dosageColIndex >= 0 && !cursor.isNull(dosageColIndex))
                                    ? cursor.getString(dosageColIndex)
                                    : "Not specified";

                            medicineList.add(name + "  |  Dosage: " + dosage);

                        } catch (Exception e) {
                            Log.e("RemoveMedicineFragment", "Error loading medicine row: " + e.getMessage());
                            e.printStackTrace();
                        }
                    }
                }
                cursor.close();
            } else {
                Log.w("RemoveMedicineFragment", "Cursor is null from query");
            }

            adapter.notifyDataSetChanged();

        } catch (Exception e) {
            Log.e("RemoveMedicineFragment", "Error in loadMedicines: " + e.getMessage());
            e.printStackTrace();
            Toast.makeText(requireContext(), "Error loading medicines: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void removeMedicine() {
        String medicineName = etRemoveMedicine.getText().toString().trim();

        if (medicineName.isEmpty()) {
            Toast.makeText(requireContext(), "Enter medicine name", Toast.LENGTH_SHORT).show();
            return;
        }

        long userId = requireActivity().getSharedPreferences("Settings", requireContext().MODE_PRIVATE)
                .getLong("user_id", -1);

        Log.d("RemoveMedicineFragment", "=== STARTING MEDICINE DELETION ===");
        Log.d("RemoveMedicineFragment", "Medicine Name: " + medicineName);
        Log.d("RemoveMedicineFragment", "User ID: " + userId);

        // First, get the medicine ID before deleting
        String medicineId = null;
        String[] projection = {MedicineContract.MedicineEntry._ID};
        
        Log.d("RemoveMedicineFragment", "Querying for medicine ID...");
        Cursor cursor = requireActivity().getContentResolver().query(
                MedicineContract.MedicineEntry.CONTENT_URI,
                projection,
                MedicineContract.MedicineEntry.COLUMN_NAME + "=? AND " +
                        MedicineContract.MedicineEntry.COLUMN_USER_ID + "=?",
                new String[]{medicineName, String.valueOf(userId)},
                null
        );

        if (cursor != null) {
            Log.d("RemoveMedicineFragment", "Cursor count: " + cursor.getCount());
            if (cursor.moveToFirst()) {
                int idColIndex = cursor.getColumnIndex(MedicineContract.MedicineEntry._ID);
                if (idColIndex >= 0) {
                    medicineId = String.valueOf(cursor.getLong(idColIndex));
                    Log.d("RemoveMedicineFragment", "Found medicine ID: " + medicineId);
                }
            } else {
                Log.w("RemoveMedicineFragment", "No medicine found with name: " + medicineName);
            }
            cursor.close();
        } else {
            Log.e("RemoveMedicineFragment", "Query cursor is NULL!");
        }

        // Delete from SQLite
        Log.d("RemoveMedicineFragment", "Attempting SQLite deletion...");
        int deletedRows = 0;
        try {
            deletedRows = requireActivity().getContentResolver().delete(
                    MedicineContract.MedicineEntry.CONTENT_URI,
                    MedicineContract.MedicineEntry.COLUMN_NAME + "=? AND " +
                            MedicineContract.MedicineEntry.COLUMN_USER_ID + "=?",
                    new String[]{medicineName, String.valueOf(userId)}
            );
            Log.d("RemoveMedicineFragment", "SQLite deleted rows: " + deletedRows);
        } catch (Exception e) {
            Log.e("RemoveMedicineFragment", "SQLite delete error: " + e.getMessage());
            e.printStackTrace();
        }

        // Delete from Firestore if medicine was found
        if (deletedRows > 0 && medicineId != null) {
            Log.d("RemoveMedicineFragment", "Attempting Firestore deletion...");
            try {
                SyncManager syncManager = new SyncManager(requireContext());
                syncManager.deleteMedicineFromFirebase(medicineId);
                Log.d("RemoveMedicineFragment", "✅ Deleted medicine from Firestore: " + medicineId);
            } catch (Exception e) {
                Log.e("RemoveMedicineFragment", "❌ Error deleting from Firestore: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            Log.w("RemoveMedicineFragment", "Skipped Firestore deletion - deletedRows: " + deletedRows + ", medicineId: " + medicineId);
        }

        Toast.makeText(requireContext(),
                deletedRows > 0 ? "Medicine removed" : "Medicine not found",
                Toast.LENGTH_SHORT).show();

        etRemoveMedicine.setText("");
        loadMedicines();
        
        // Refresh MainActivity's list as well
        if (getActivity() instanceof MainActivity) {
            requireActivity().runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Log.d("RemoveMedicineFragment", "Refreshing MainActivity list...");
                    ((MainActivity) getActivity()).loadMedicines();
                }
            });
        }
        
        Log.d("RemoveMedicineFragment", "=== DELETION COMPLETE ===");
    }

    @Override
    public void onResume() {
        super.onResume();
        loadMedicines();
    }
}
