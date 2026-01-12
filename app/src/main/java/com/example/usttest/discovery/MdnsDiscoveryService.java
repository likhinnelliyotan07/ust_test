package com.example.usttest.discovery;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.util.Log;

import com.example.usttest.data.model.Device;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * mDNS/NSD Discovery Service for finding network devices
 * Uses Android's Network Service Discovery API
 */
public class MdnsDiscoveryService {
    
    private static final String TAG = "MdnsDiscovery";
    
    // Common mDNS service types to discover
    public static final List<String> SERVICE_TYPES = Arrays.asList(
            "_airplay._tcp.",      // AirPlay devices (Apple TV, etc.)
            "_raop._tcp.",         // Remote Audio Output Protocol
            "_googlecast._tcp.",   // Chromecast devices
            "_http._tcp.",         // HTTP servers
            "_ipp._tcp.",          // Internet Printing Protocol (printers)
            "_printer._tcp.",      // Printers
            "_scanner._tcp.",      // Scanners
            "_pdl-datastream._tcp.", // Printers
            "_smb._tcp.",          // Windows file sharing
            "_afpovertcp._tcp.",   // Apple file sharing
            "_spotify-connect._tcp.", // Spotify Connect
            "_homekit._tcp.",      // HomeKit devices
            "_hap._tcp.",          // HomeKit Accessory Protocol
            "_matter._tcp.",       // Matter smart home devices
            "_adb._tcp.",          // Android Debug Bridge
            "_companion-link._tcp.", // Apple companion link
            "_sleep-proxy._udp."   // Sleep Proxy Service
    );
    
    private final Context context;
    private final NsdManager nsdManager;
    private final ConcurrentHashMap<String, Device> discoveredDevices;
    private final List<NsdManager.DiscoveryListener> activeListeners;
    private DeviceDiscoveryCallback deviceCallback;
    private boolean isDiscovering;
    
    public interface DeviceDiscoveryCallback {
        void onDevicesFound(List<Device> devices);
    }
    
    public MdnsDiscoveryService(Context context) {
        this.context = context;
        this.nsdManager = (NsdManager) context.getSystemService(Context.NSD_SERVICE);
        this.discoveredDevices = new ConcurrentHashMap<>();
        this.activeListeners = new ArrayList<>();
        this.isDiscovering = false;
    }
    
    /**
     * Start discovering devices on the network
     */
    public void startDiscovery(DeviceDiscoveryCallback callback) {
        if (isDiscovering) {
            Log.d(TAG, "Discovery already in progress");
            return;
        }
        
        this.deviceCallback = callback;
        discoveredDevices.clear();
        isDiscovering = true;
        
        // Start discovery for each service type
        for (String serviceType : SERVICE_TYPES) {
            try {
                NsdManager.DiscoveryListener listener = createDiscoveryListener(serviceType);
                activeListeners.add(listener);
                nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener);
                Log.d(TAG, "Started discovery for: " + serviceType);
            } catch (Exception e) {
                Log.e(TAG, "Failed to start discovery for " + serviceType + ": " + e.getMessage());
            }
        }
    }
    
    /**
     * Stop all discovery operations
     */
    public void stopDiscovery() {
        if (!isDiscovering) return;
        
        isDiscovering = false;
        for (NsdManager.DiscoveryListener listener : activeListeners) {
            try {
                nsdManager.stopServiceDiscovery(listener);
            } catch (Exception e) {
                Log.e(TAG, "Error stopping discovery: " + e.getMessage());
            }
        }
        activeListeners.clear();
        Log.d(TAG, "Discovery stopped");
    }
    
    /**
     * Get currently discovered devices
     */
    public List<Device> getDiscoveredDevices() {
        return new ArrayList<>(discoveredDevices.values());
    }
    
    /**
     * Check if a specific IP is currently reachable
     */
    public boolean isDeviceReachable(String ipAddress) {
        try {
            InetAddress address = InetAddress.getByName(ipAddress);
            return address.isReachable(3000); // 3 second timeout
        } catch (Exception e) {
            return false;
        }
    }
    
    private NsdManager.DiscoveryListener createDiscoveryListener(final String serviceType) {
        return new NsdManager.DiscoveryListener() {
            
            @Override
            public void onDiscoveryStarted(String regType) {
                Log.d(TAG, "Discovery started for: " + regType);
            }
            
            @Override
            public void onServiceFound(NsdServiceInfo service) {
                Log.d(TAG, "Service found: " + service.getServiceName() + " (" + service.getServiceType() + ")");
                
                // Resolve the service to get IP address
                try {
                    nsdManager.resolveService(service, createResolveListener());
                } catch (Exception e) {
                    Log.e(TAG, "Error resolving service: " + e.getMessage());
                }
            }
            
            @Override
            public void onServiceLost(NsdServiceInfo service) {
                Log.d(TAG, "Service lost: " + service.getServiceName());
                // Remove from discovered devices
                String key = service.getServiceName() + "_" + service.getServiceType();
                discoveredDevices.remove(key);
                notifyDevicesChanged();
            }
            
            @Override
            public void onDiscoveryStopped(String serviceType) {
                Log.d(TAG, "Discovery stopped for: " + serviceType);
            }
            
            @Override
            public void onStartDiscoveryFailed(String serviceType, int errorCode) {
                Log.e(TAG, "Discovery start failed for " + serviceType + ": error " + errorCode);
            }
            
            @Override
            public void onStopDiscoveryFailed(String serviceType, int errorCode) {
                Log.e(TAG, "Discovery stop failed for " + serviceType + ": error " + errorCode);
            }
        };
    }
    
    private NsdManager.ResolveListener createResolveListener() {
        return new NsdManager.ResolveListener() {
            
            @Override
            public void onResolveFailed(NsdServiceInfo serviceInfo, int errorCode) {
                Log.e(TAG, "Resolve failed for " + serviceInfo.getServiceName() + ": error " + errorCode);
            }
            
            @Override
            public void onServiceResolved(NsdServiceInfo serviceInfo) {
                Log.d(TAG, "Service resolved: " + serviceInfo.getServiceName());
                
                InetAddress host = serviceInfo.getHost();
                if (host != null) {
                    String hostAddress = host.getHostAddress();
                    Log.d(TAG, "  Host: " + hostAddress);
                    Log.d(TAG, "  Port: " + serviceInfo.getPort());
                    
                    String serviceName = serviceInfo.getServiceName();
                    if (serviceName == null) {
                        serviceName = "Unknown Device";
                    }
                    
                    String svcType = serviceInfo.getServiceType();
                    if (svcType == null) {
                        svcType = "";
                    }
                    
                    Device device = new Device(
                            serviceName,
                            hostAddress,
                            svcType,
                            serviceInfo.getPort(),
                            true,
                            System.currentTimeMillis()
                    );
                    
                    String key = device.getName() + "_" + device.getServiceType();
                    discoveredDevices.put(key, device);
                    notifyDevicesChanged();
                }
            }
        };
    }
    
    private void notifyDevicesChanged() {
        if (deviceCallback != null) {
            deviceCallback.onDevicesFound(new ArrayList<>(discoveredDevices.values()));
        }
    }
}

