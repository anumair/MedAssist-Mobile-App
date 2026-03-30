package com.example.medicinereminder;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.io.File;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity implements MedicineAdapter.OnMedicineTakenListener {

    Button btnAddMedicine;
    ListView listMedicines;
    TextView tvEmpty, tvMainProfileName;
    ImageView ivMainProfilePhoto;
    Toolbar toolbar;
    View layoutRemoveHeader;
    android.widget.ImageView ivDropdownArrow;
    android.widget.FrameLayout fragmentContainer;

    MedicineAdapter adapter;
    ArrayList<Medicine> medicineList = new ArrayList<>();

    FusedLocationProviderClient fusedLocationClient;
    boolean isFragmentVisible = false;

    private final ActivityResultLauncher<String> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    fetchLocationAndNotify();
                } else {
                    Toast.makeText(this,
                            "Location permission needed to find nearby stores",
                            Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        try {
            // Setup Toolbar
            toolbar = findViewById(R.id.toolbar);
            setSupportActionBar(toolbar);
            
            // Setup navigation icon click for hamburger menu
            toolbar.setNavigationOnClickListener(v -> {
                openOptionsMenu();
            });

            fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

            btnAddMedicine        = findViewById(R.id.btnAddMedicine);
            listMedicines         = findViewById(R.id.listMedicines);
            tvEmpty               = findViewById(R.id.tvEmpty);
            tvMainProfileName     = findViewById(R.id.tvMainProfileName);
            ivMainProfilePhoto    = findViewById(R.id.ivMainProfilePhoto);
            layoutRemoveHeader    = findViewById(R.id.layoutRemoveHeader);
            ivDropdownArrow       = findViewById(R.id.ivDropdownArrow);
            fragmentContainer     = findViewById(R.id.fragmentContainer);

            long userId = getSharedPreferences("Settings", MODE_PRIVATE)
                    .getLong("user_id", -1);

            adapter = new MedicineAdapter(this, medicineList, this, userId);
            listMedicines.setAdapter(adapter);

            // Load profile
            loadProfile();

            btnAddMedicine.setOnClickListener(v ->
                    startActivity(new Intent(this, AddMedicineActivity.class)));

            // Dropdown arrow click to toggle fragment
            layoutRemoveHeader.setOnClickListener(v -> toggleRemoveMedicineFragment());
        } catch (Exception e) {
            Log.e("MainActivity", "Error in onCreate: " + e.getMessage());
            Toast.makeText(this, "Error loading main screen: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMedicines();
        loadProfile(); // Refresh profile when returning from settings
    }

    private void loadProfile() {
        SharedPreferences prefs = getSharedPreferences("Settings", MODE_PRIVATE);
        String fullName = prefs.getString("profile_name", "Patient Name");
        String photoPath = prefs.getString("profile_photo", "");

        // Load name
        tvMainProfileName.setText(fullName);

        // Load photo
        if (!photoPath.isEmpty()) {
            File photoFile = new File(photoPath);
            if (photoFile.exists()) {
                Bitmap bitmap = BitmapFactory.decodeFile(photoPath);
                ivMainProfilePhoto.setImageBitmap(bitmap);
                Log.d("MainActivity", "Profile photo loaded");
            } else {
                ivMainProfilePhoto.setImageResource(R.drawable.ic_person);
            }
        } else {
            ivMainProfilePhoto.setImageResource(R.drawable.ic_person);
        }
    }

    // Create Options Menu
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    // Handle Menu Item Clicks
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        
        if (itemId == R.id.menu_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (itemId == R.id.menu_intake_history) {
            startActivity(new Intent(this, IntakeHistoryActivity.class));
            return true;
        } else if (itemId == R.id.menu_out_of_stock) {
            findNearbyMedicalStores();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }

    // ---------------- Load Medicines ----------------

    public void loadMedicines() {

        Log.d("MainActivity", "=== loadMedicines() CALLED ===");
        
        try {
            long userId = getSharedPreferences("Settings", MODE_PRIVATE)
                    .getLong("user_id", -1);

            Log.d("MainActivity", "Loading medicines for userId: " + userId);

            // Explicitly specify columns to retrieve
            String[] projection = {
                    MedicineContract.MedicineEntry._ID,
                    MedicineContract.MedicineEntry.COLUMN_NAME,
                    MedicineContract.MedicineEntry.COLUMN_DOSAGE
            };

            Cursor cursor = getContentResolver().query(
                    MedicineContract.MedicineEntry.CONTENT_URI,
                    projection,  // Use explicit projection instead of null
                    MedicineContract.MedicineEntry.COLUMN_USER_ID + "=?",
                    new String[]{String.valueOf(userId)},
                    null
            );

            medicineList.clear();

            if (cursor != null) {
                Log.d("MainActivity", "Cursor count: " + cursor.getCount());
                
                if (cursor.getCount() > 0) {
                    while (cursor.moveToNext()) {
                        try {
                            // Get column indices
                            int idColIndex = cursor.getColumnIndex(MedicineContract.MedicineEntry._ID);
                            int nameColIndex = cursor.getColumnIndex(MedicineContract.MedicineEntry.COLUMN_NAME);
                            int dosageColIndex = cursor.getColumnIndex(MedicineContract.MedicineEntry.COLUMN_DOSAGE);

                            // Get values
                            long id = (idColIndex >= 0) ? cursor.getLong(idColIndex) : -1;
                            String name = (nameColIndex >= 0 && !cursor.isNull(nameColIndex)) 
                                    ? cursor.getString(nameColIndex) 
                                    : "Unknown";
                            
                            String dosage = (dosageColIndex >= 0 && !cursor.isNull(dosageColIndex)) 
                                    ? cursor.getString(dosageColIndex) 
                                    : "Not specified";

                            // Fetch reminder time for this medicine
                            String reminderTime = getReminderTimeForMedicine(id);

                            Log.d("MainActivity", "Added medicine: " + name + " - " + dosage + " - Time: " + reminderTime + " (ID: " + id + ")");
                            medicineList.add(new Medicine(id, name, dosage, reminderTime));
                            
                        } catch (Exception e) {
                            Log.e("MainActivity", "Error loading medicine row: " + e.getMessage());
                            e.printStackTrace();
                        }
                    }
                }
                cursor.close();
            } else {
                Log.w("MainActivity", "Cursor is null from query");
            }

            adapter.notifyDataSetChanged();
            Log.d("MainActivity", "Adapter notified. medicineList size: " + medicineList.size());

            if (medicineList.isEmpty()) {
                listMedicines.setVisibility(View.GONE);
                tvEmpty.setVisibility(View.VISIBLE);
                Log.d("MainActivity", "List is empty - showing empty message");
            } else {
                listMedicines.setVisibility(View.VISIBLE);
                tvEmpty.setVisibility(View.GONE);
                Log.d("MainActivity", "List has " + medicineList.size() + " items - showing list");
            }
        } catch (Exception e) {
            Log.e("MainActivity", "Error in loadMedicines: " + e.getMessage());
            e.printStackTrace();
            Toast.makeText(this, "Error loading medicines: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
        
        Log.d("MainActivity", "=== loadMedicines() COMPLETE ===");
    }

    // ---------------- Get Reminder Time for Medicine ----------------
    private String getReminderTimeForMedicine(long medicineId) {
        String reminderTime = "No reminder set";
        
        try {
            long userId = getSharedPreferences("Settings", MODE_PRIVATE)
                    .getLong("user_id", -1);
                    
            String[] projection = {MedicineContract.ReminderEntry.COLUMN_REMINDER_TIME};
            Cursor cursor = getContentResolver().query(
                    MedicineContract.ReminderEntry.CONTENT_URI,
                    projection,
                    MedicineContract.ReminderEntry.COLUMN_MEDICINE_ID + "=? AND " +
                    MedicineContract.ReminderEntry.COLUMN_USER_ID + "=?",
                    new String[]{String.valueOf(medicineId), String.valueOf(userId)},
                    null
            );

            // Fetch all reminder times
            if (cursor != null) {
                StringBuilder times = new StringBuilder();
                int timeColIndex = cursor.getColumnIndex(MedicineContract.ReminderEntry.COLUMN_REMINDER_TIME);
                
                while (cursor.moveToNext()) {
                    if (timeColIndex >= 0 && !cursor.isNull(timeColIndex)) {
                        if (times.length() > 0) {
                            times.append(", ");
                        }
                        times.append(cursor.getString(timeColIndex));
                    }
                }
                cursor.close();
                
                if (times.length() > 0) {
                    reminderTime = times.toString();
                }
            }
        } catch (Exception e) {
            Log.e("MainActivity", "Error fetching reminder time: " + e.getMessage());
        }

        return reminderTime;
    }

    // ---------------- OnMedicineTakenListener ----------------
    @Override
    public void onMedicineTaken(Medicine medicine) {
        Log.d("MainActivity", "Medicine taken callback: " + medicine.getName());
        // You can add additional logic here if needed
    }

    // ---------------- Toggle Remove Medicine Fragment ----------------

    private void toggleRemoveMedicineFragment() {
        if (isFragmentVisible) {
            // Hide fragment
            getSupportFragmentManager().beginTransaction()
                    .remove(getSupportFragmentManager().findFragmentById(R.id.fragmentContainer))
                    .commit();
            fragmentContainer.setVisibility(View.GONE);
            ivDropdownArrow.setRotation(0);
            isFragmentVisible = false;
        } else {
            // Show fragment
            RemoveMedicineFragment fragment = new RemoveMedicineFragment();
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, fragment)
                    .commit();
            fragmentContainer.setVisibility(View.VISIBLE);
            ivDropdownArrow.setRotation(180);
            isFragmentVisible = true;
        }
    }

    // ---------------- Nearby Medical Stores ----------------

    private void findNearbyMedicalStores() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
            return;
        }
        fetchLocationAndNotify();
    }

    @SuppressWarnings("MissingPermission")
    private void fetchLocationAndNotify() {
        Toast.makeText(this, "Getting your location...", Toast.LENGTH_SHORT).show();

        fusedLocationClient
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        showNearbyStoreNotification(location.getLatitude(), location.getLongitude());
                    } else {
                        // Fallback: search without coordinates
                        showNearbyStoreNotification(0, 0);
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to get location", Toast.LENGTH_SHORT).show()
                );
    }

    private void showNearbyStoreNotification(double lat, double lng) {

        // Build Google Maps URI — search "medical store" near current location
        Uri mapsUri;
        if (lat != 0 && lng != 0) {
            mapsUri = Uri.parse(
                    "https://www.google.com/maps/search/medical+store/@" + lat + "," + lng + ",15z");
        } else {
            mapsUri = Uri.parse("https://www.google.com/maps/search/medical+store/");
        }

        Intent mapsIntent = new Intent(Intent.ACTION_VIEW, mapsUri);

        PendingIntent showPathIntent = PendingIntent.getActivity(
                this,
                0,
                mapsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Ensure notification channel exists
        NotificationManager manager =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        NotificationChannel channel = new NotificationChannel(
                "MEDICINE_CHANNEL",
                "Medicine Reminders",
                NotificationManager.IMPORTANCE_HIGH
        );
        manager.createNotificationChannel(channel);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, "MEDICINE_CHANNEL")
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("Medical store nearby 🏥")
                        .setContentText("Tap 'Show Path' to get directions")
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(showPathIntent)
                        .addAction(
                                android.R.drawable.ic_dialog_map,
                                "Show Path",
                                showPathIntent
                        );

        manager.notify(3, builder.build());

        Toast.makeText(this, "Check notification for nearby stores", Toast.LENGTH_SHORT).show();
    }
}
