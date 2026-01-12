package com.example.usttest.ui.detail;

import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.usttest.R;
import com.example.usttest.data.model.Device;
import com.example.usttest.databinding.ActivityDetailBinding;
import com.example.usttest.util.NetworkUtils;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Detail Activity showing device information and public IP details
 * Uses native HttpURLConnection for API calls (no third-party libraries)
 */
public class DetailActivity extends AppCompatActivity {
    
    private static final String TAG = "DetailActivity";
    
    private ActivityDetailBinding binding;
    private Device device;
    
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        // Get device from intent
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            device = getIntent().getSerializableExtra(Device.EXTRA_DEVICE, Device.class);
        } else {
            device = (Device) getIntent().getSerializableExtra(Device.EXTRA_DEVICE);
        }
        
        setupToolbar();
        displayDeviceInfo();
        setupRetryButton();
        fetchPublicIpInfo();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
    
    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            
            // Set title to device name
            if (device != null) {
                getSupportActionBar().setTitle(device.getName());
            }
        }
        
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }
    
    private void displayDeviceInfo() {
        if (device != null) {
            binding.tvDeviceName.setText(device.getName());
            binding.tvDeviceIp.setText(device.getIpAddress());
            
            String serviceType = device.getServiceType();
            binding.tvServiceType.setText(
                    (serviceType != null && !serviceType.isEmpty()) ? serviceType : getString(R.string.unknown)
            );
            
            binding.tvPort.setText(
                    device.getPort() > 0 ? String.valueOf(device.getPort()) : getString(R.string.unknown)
            );
            
            if (device.isOnline()) {
                binding.tvStatus.setText(getString(R.string.device_online));
                binding.tvStatus.setTextColor(getColor(R.color.online));
            } else {
                binding.tvStatus.setText(getString(R.string.device_offline));
                binding.tvStatus.setTextColor(getColor(R.color.offline));
            }
        }
    }
    
    private void setupRetryButton() {
        binding.btnRetry.setOnClickListener(v -> fetchPublicIpInfo());
    }
    
    /**
     * Fetch public IP address and then get IP info
     * Uses HttpURLConnection (no third-party libraries)
     */
    private void fetchPublicIpInfo() {
        showIpLoading();
        
        executor.execute(() -> {
            // First, get public IP from ipify.org
            NetworkUtils.HttpResult publicIpResult = NetworkUtils.getPublicIp();
            
            runOnUiThread(() -> {
                if (publicIpResult.isSuccess()) {
                    // Now fetch IP info from ipinfo.io
                    fetchIpDetails(publicIpResult.getData());
                } else {
                    showIpError("Failed to get public IP: " + publicIpResult.getError());
                }
            });
        });
    }
    
    /**
     * Fetch detailed IP information from ipinfo.io
     */
    private void fetchIpDetails(String publicIp) {
        executor.execute(() -> {
            NetworkUtils.IpInfoResult ipInfoResult = NetworkUtils.getIpInfo(publicIp);
            
            runOnUiThread(() -> {
                if (ipInfoResult.isSuccess()) {
                    displayIpInfo(publicIp, ipInfoResult.getData());
                } else {
                    showIpError("Failed to get IP info: " + ipInfoResult.getError());
                }
            });
        });
    }
    
    /**
     * Display the public IP information
     */
    private void displayIpInfo(String publicIp, Map<String, String> ipInfo) {
        binding.tvPublicIp.setText(publicIp);
        binding.tvCity.setText(getValueOrUnknown(ipInfo, "city"));
        binding.tvRegion.setText(getValueOrUnknown(ipInfo, "region"));
        binding.tvCountry.setText(getValueOrUnknown(ipInfo, "country"));
        binding.tvLocation.setText(getValueOrUnknown(ipInfo, "loc"));
        binding.tvPostal.setText(getValueOrUnknown(ipInfo, "postal"));
        binding.tvTimezone.setText(getValueOrUnknown(ipInfo, "timezone"));
        
        // Parse org field for company/carrier info
        String org = ipInfo.get("org");
        if (org != null && !org.isEmpty()) {
            // Format: "AS12345 Company Name"
            String[] parts = org.split(" ", 2);
            String companyName = parts.length > 1 ? parts[1] : org;
            binding.tvCompany.setText(companyName);
            binding.tvCarrier.setText(org);
        } else {
            binding.tvCompany.setText(getString(R.string.unknown));
            binding.tvCarrier.setText(getString(R.string.unknown));
        }
        
        showIpContent();
    }
    
    private String getValueOrUnknown(Map<String, String> map, String key) {
        String value = map.get(key);
        return (value != null && !value.isEmpty()) ? value : getString(R.string.unknown);
    }
    
    private void showIpLoading() {
        binding.layoutIpLoading.setVisibility(View.VISIBLE);
        binding.layoutIpError.setVisibility(View.GONE);
        binding.layoutIpContent.setVisibility(View.GONE);
    }
    
    private void showIpContent() {
        binding.layoutIpLoading.setVisibility(View.GONE);
        binding.layoutIpError.setVisibility(View.GONE);
        binding.layoutIpContent.setVisibility(View.VISIBLE);
    }
    
    private void showIpError(String message) {
        binding.layoutIpLoading.setVisibility(View.GONE);
        binding.layoutIpError.setVisibility(View.VISIBLE);
        binding.layoutIpContent.setVisibility(View.GONE);
        binding.tvIpError.setText(message);
    }
}

