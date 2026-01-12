package com.example.usttest.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.usttest.R;
import com.example.usttest.data.local.DeviceDatabase;
import com.example.usttest.data.local.TokenManager;
import com.example.usttest.data.model.Device;
import com.example.usttest.databinding.ActivityHomeBinding;
import com.example.usttest.discovery.MdnsDiscoveryService;
import com.example.usttest.ui.detail.DetailActivity;
import com.example.usttest.ui.login.LoginActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Home Activity displaying discovered devices using RecyclerView
 * Implements mDNS discovery and SQLite persistence
 */
public class HomeActivity extends AppCompatActivity {
    
    private static final String TAG = "HomeActivity";
    private static final long DISCOVERY_TIMEOUT_MS = 15000L; // 15 seconds
    
    private ActivityHomeBinding binding;
    private TokenManager tokenManager;
    private DeviceDatabase deviceDatabase;
    private MdnsDiscoveryService discoveryService;
    private DeviceAdapter deviceAdapter;
    
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Handler discoveryHandler = new Handler(Looper.getMainLooper());
    
    private final Map<String, Device> allDevices = new ConcurrentHashMap<>();
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        tokenManager = new TokenManager(this);
        deviceDatabase = new DeviceDatabase(this);
        discoveryService = new MdnsDiscoveryService(this);
        
        setupToolbar();
        setupRecyclerView();
        setupSwipeRefresh();
        setupClickListeners();
        
        // Load cached devices first, then start discovery
        loadCachedDevices();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        startDiscovery();
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        stopDiscovery();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
    
    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
    }
    
    private void setupRecyclerView() {
        deviceAdapter = new DeviceAdapter(this::navigateToDetail);
        
        binding.rvDevices.setLayoutManager(new LinearLayoutManager(this));
        binding.rvDevices.setAdapter(deviceAdapter);
    }
    
    private void setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(R.color.primary);
        binding.swipeRefresh.setOnRefreshListener(this::refreshDevices);
    }
    
    private void setupClickListeners() {
        binding.btnRefresh.setOnClickListener(v -> refreshDevices());
        binding.btnLogout.setOnClickListener(v -> showLogoutConfirmation());
        binding.btnRefreshEmpty.setOnClickListener(v -> refreshDevices());
    }
    
    /**
     * Load previously discovered devices from SQLite database
     */
    private void loadCachedDevices() {
        executor.execute(() -> {
            // Set all devices as offline initially
            deviceDatabase.setAllDevicesOffline();
            
            List<Device> cachedDevices = deviceDatabase.getAllDevices();
            
            mainHandler.post(() -> {
                // Add cached devices to our map
                for (Device device : cachedDevices) {
                    allDevices.put(device.getIpAddress(), device.copyWithOnlineStatus(false));
                }
                
                updateDeviceList();
                
                // If we have cached devices, show them
                if (!cachedDevices.isEmpty()) {
                    showDevices();
                }
            });
        });
    }
    
    /**
     * Start mDNS device discovery
     */
    private void startDiscovery() {
        showLoading();
        
        discoveryService.startDiscovery(devices -> 
                mainHandler.post(() -> processDiscoveredDevices(devices)));
        
        // Set a timeout to stop discovery after a period
        discoveryHandler.postDelayed(() -> {
            stopDiscovery();
            binding.swipeRefresh.setRefreshing(false);
            
            if (allDevices.isEmpty()) {
                showEmpty();
            } else {
                showDevices();
            }
        }, DISCOVERY_TIMEOUT_MS);
    }
    
    /**
     * Stop mDNS discovery
     */
    private void stopDiscovery() {
        discoveryHandler.removeCallbacksAndMessages(null);
        discoveryService.stopDiscovery();
    }
    
    /**
     * Process discovered devices and update UI
     */
    private void processDiscoveredDevices(List<Device> devices) {
        for (Device device : devices) {
            // Update device as online
            allDevices.put(device.getIpAddress(), device.copyWithOnlineStatus(true));
            
            // Save to database
            Device onlineDevice = device.copyWithOnlineStatus(true);
            executor.execute(() -> deviceDatabase.insertOrUpdateDevice(onlineDevice));
        }
        
        updateDeviceList();
        
        if (!allDevices.isEmpty()) {
            showDevices();
        }
    }
    
    /**
     * Update the RecyclerView with current devices
     */
    private void updateDeviceList() {
        // Sort: online devices first, then by name
        List<Device> sortedDevices = new ArrayList<>(allDevices.values());
        Collections.sort(sortedDevices, (d1, d2) -> {
            // First compare by online status (online first)
            int onlineCompare = Boolean.compare(d2.isOnline(), d1.isOnline());
            if (onlineCompare != 0) {
                return onlineCompare;
            }
            // Then compare by name
            return d1.getName().compareTo(d2.getName());
        });
        
        deviceAdapter.submitList(new ArrayList<>(sortedDevices));
    }
    
    /**
     * Refresh device list
     */
    private void refreshDevices() {
        stopDiscovery();
        
        // Mark all current devices as offline, discovery will update online ones
        for (String ip : allDevices.keySet()) {
            Device device = allDevices.get(ip);
            if (device != null) {
                allDevices.put(ip, device.copyWithOnlineStatus(false));
            }
        }
        
        executor.execute(() -> deviceDatabase.setAllDevicesOffline());
        
        startDiscovery();
    }
    
    /**
     * Navigate to device detail screen
     */
    private void navigateToDetail(Device device) {
        Intent intent = new Intent(this, DetailActivity.class);
        intent.putExtra(Device.EXTRA_DEVICE, device);
        startActivity(intent);
    }
    
    /**
     * Show logout confirmation dialog
     */
    private void showLogoutConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.logout)
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton(R.string.logout, (dialog, which) -> performLogout())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
    
    /**
     * Perform logout and navigate to login screen
     */
    private void performLogout() {
        tokenManager.clearTokens();
        
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
    
    private void showLoading() {
        binding.layoutLoading.setVisibility(View.VISIBLE);
        binding.layoutEmpty.setVisibility(View.GONE);
        binding.rvDevices.setVisibility(View.GONE);
    }
    
    private void showDevices() {
        binding.layoutLoading.setVisibility(View.GONE);
        binding.layoutEmpty.setVisibility(View.GONE);
        binding.rvDevices.setVisibility(View.VISIBLE);
        binding.swipeRefresh.setRefreshing(false);
    }
    
    private void showEmpty() {
        binding.layoutLoading.setVisibility(View.GONE);
        binding.layoutEmpty.setVisibility(View.VISIBLE);
        binding.rvDevices.setVisibility(View.GONE);
        binding.swipeRefresh.setRefreshing(false);
    }
}

