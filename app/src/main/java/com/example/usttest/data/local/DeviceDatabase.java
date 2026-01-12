package com.example.usttest.data.local;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.usttest.data.model.Device;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite database helper for storing discovered devices
 */
public class DeviceDatabase extends SQLiteOpenHelper {
    
    private static final String DATABASE_NAME = "devices.db";
    private static final int DATABASE_VERSION = 1;
    
    private static final String TABLE_DEVICES = "devices";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_NAME = "name";
    private static final String COLUMN_IP_ADDRESS = "ip_address";
    private static final String COLUMN_SERVICE_TYPE = "service_type";
    private static final String COLUMN_PORT = "port";
    private static final String COLUMN_IS_ONLINE = "is_online";
    private static final String COLUMN_LAST_SEEN = "last_seen";
    
    public DeviceDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }
    
    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_DEVICES + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_NAME + " TEXT NOT NULL, " +
                COLUMN_IP_ADDRESS + " TEXT NOT NULL UNIQUE, " +
                COLUMN_SERVICE_TYPE + " TEXT, " +
                COLUMN_PORT + " INTEGER DEFAULT 0, " +
                COLUMN_IS_ONLINE + " INTEGER DEFAULT 1, " +
                COLUMN_LAST_SEEN + " INTEGER" +
                ")";
        db.execSQL(createTableQuery);
    }
    
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DEVICES);
        onCreate(db);
    }
    
    /**
     * Insert or update a device in the database
     */
    public long insertOrUpdateDevice(Device device) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_NAME, device.getName());
        values.put(COLUMN_IP_ADDRESS, device.getIpAddress());
        values.put(COLUMN_SERVICE_TYPE, device.getServiceType());
        values.put(COLUMN_PORT, device.getPort());
        values.put(COLUMN_IS_ONLINE, device.isOnline() ? 1 : 0);
        values.put(COLUMN_LAST_SEEN, device.getLastSeen());
        
        // Try to update first
        int rowsAffected = db.update(
                TABLE_DEVICES,
                values,
                COLUMN_IP_ADDRESS + " = ?",
                new String[]{device.getIpAddress()}
        );
        
        if (rowsAffected == 0) {
            // Insert new device
            return db.insert(TABLE_DEVICES, null, values);
        } else {
            // Return existing device ID
            Device existingDevice = getDeviceByIp(device.getIpAddress());
            return existingDevice != null ? existingDevice.getId() : -1;
        }
    }
    
    /**
     * Get all devices from database
     */
    public List<Device> getAllDevices() {
        List<Device> devices = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_DEVICES,
                null,
                null,
                null,
                null,
                null,
                COLUMN_LAST_SEEN + " DESC"
        );
        
        try {
            while (cursor.moveToNext()) {
                Device device = cursorToDevice(cursor);
                devices.add(device);
            }
        } finally {
            cursor.close();
        }
        
        return devices;
    }
    
    /**
     * Get device by IP address
     */
    public Device getDeviceByIp(String ipAddress) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_DEVICES,
                null,
                COLUMN_IP_ADDRESS + " = ?",
                new String[]{ipAddress},
                null,
                null,
                null
        );
        
        try {
            if (cursor.moveToFirst()) {
                return cursorToDevice(cursor);
            }
        } finally {
            cursor.close();
        }
        return null;
    }
    
    /**
     * Update device online status
     */
    public void updateDeviceStatus(String ipAddress, boolean isOnline) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_IS_ONLINE, isOnline ? 1 : 0);
        if (isOnline) {
            values.put(COLUMN_LAST_SEEN, System.currentTimeMillis());
        }
        db.update(TABLE_DEVICES, values, COLUMN_IP_ADDRESS + " = ?", new String[]{ipAddress});
    }
    
    /**
     * Set all devices as offline
     */
    public void setAllDevicesOffline() {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_IS_ONLINE, 0);
        db.update(TABLE_DEVICES, values, null, null);
    }
    
    /**
     * Delete a device
     */
    public void deleteDevice(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_DEVICES, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
    }
    
    /**
     * Clear all devices
     */
    public void clearAllDevices() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_DEVICES, null, null);
    }
    
    /**
     * Convert cursor to Device object
     */
    private Device cursorToDevice(Cursor cursor) {
        return new Device(
                cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_IP_ADDRESS)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SERVICE_TYPE)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_PORT)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_ONLINE)) == 1,
                cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_LAST_SEEN))
        );
    }
}

