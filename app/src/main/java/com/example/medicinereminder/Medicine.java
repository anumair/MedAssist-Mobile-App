package com.example.medicinereminder;

public class Medicine {
    private long id;
    private String name;
    private String dosage;
    private String reminderTime;

    public Medicine(long id, String name, String dosage, String reminderTime) {
        this.id = id;
        this.name = name;
        this.dosage = dosage;
        this.reminderTime = reminderTime;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDosage() {
        return dosage;
    }

    public String getReminderTime() {
        return reminderTime;
    }
}
