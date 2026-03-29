package com.example.medicinereminder;

public class IntakeHistory {
    private long id;
    private long medicineId;
    private String medicineName;
    private String takenTime;
    private String status;

    public IntakeHistory(long id, long medicineId, String medicineName, String takenTime, String status) {
        this.id = id;
        this.medicineId = medicineId;
        this.medicineName = medicineName;
        this.takenTime = takenTime;
        this.status = status;
    }

    public long getId() {
        return id;
    }

    public long getMedicineId() {
        return medicineId;
    }

    public String getMedicineName() {
        return medicineName;
    }

    public String getTakenTime() {
        return takenTime;
    }

    public String getStatus() {
        return status;
    }
}
