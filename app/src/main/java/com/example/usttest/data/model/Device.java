package com.example.usttest.data.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a network device discovered via mDNS
 */
public class Device implements Serializable {
    
    public static final String EXTRA_DEVICE = "extra_device";
    
    private long id;
    private String name;
    private String ipAddress;
    private String serviceType;
    private int port;
    private boolean isOnline;
    private long lastSeen;
    
    public Device() {
        this.id = 0;
        this.name = "";
        this.ipAddress = "";
        this.serviceType = "";
        this.port = 0;
        this.isOnline = true;
        this.lastSeen = System.currentTimeMillis();
    }
    
    public Device(long id, String name, String ipAddress, String serviceType, 
                  int port, boolean isOnline, long lastSeen) {
        this.id = id;
        this.name = name;
        this.ipAddress = ipAddress;
        this.serviceType = serviceType;
        this.port = port;
        this.isOnline = isOnline;
        this.lastSeen = lastSeen;
    }
    
    public Device(String name, String ipAddress, String serviceType, 
                  int port, boolean isOnline, long lastSeen) {
        this(0, name, ipAddress, serviceType, port, isOnline, lastSeen);
    }
    
    // Getters
    public long getId() { return id; }
    public String getName() { return name; }
    public String getIpAddress() { return ipAddress; }
    public String getServiceType() { return serviceType; }
    public int getPort() { return port; }
    public boolean isOnline() { return isOnline; }
    public long getLastSeen() { return lastSeen; }
    
    // Setters
    public void setId(long id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }
    public void setPort(int port) { this.port = port; }
    public void setOnline(boolean online) { isOnline = online; }
    public void setLastSeen(long lastSeen) { this.lastSeen = lastSeen; }
    
    /**
     * Create a copy of this device with updated online status
     */
    public Device copyWithOnlineStatus(boolean online) {
        return new Device(id, name, ipAddress, serviceType, port, online, lastSeen);
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Device device = (Device) o;
        return id == device.id &&
               port == device.port &&
               isOnline == device.isOnline &&
               lastSeen == device.lastSeen &&
               Objects.equals(name, device.name) &&
               Objects.equals(ipAddress, device.ipAddress) &&
               Objects.equals(serviceType, device.serviceType);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id, name, ipAddress, serviceType, port, isOnline, lastSeen);
    }
}

