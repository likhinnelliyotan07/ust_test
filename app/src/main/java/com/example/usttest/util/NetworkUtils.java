package com.example.usttest.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Network utility functions
 * Uses native Java HttpURLConnection for API calls (no third-party libraries)
 */
public class NetworkUtils {
    
    /**
     * Check if network is available
     */
    public static boolean isNetworkAvailable(Context context) {
        ConnectivityManager connectivityManager = 
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        
        if (connectivityManager == null) {
            return false;
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Network network = connectivityManager.getActiveNetwork();
            if (network == null) {
                return false;
            }
            NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(network);
            if (capabilities == null) {
                return false;
            }
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                   capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        } else {
            NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
            return networkInfo != null && networkInfo.isConnected();
        }
    }
    
    /**
     * Make HTTP GET request and return response as string
     * Uses HttpURLConnection (no third-party libraries)
     */
    public static HttpResult httpGet(String urlString) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("Accept", "application/json");
            
            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();
                return new HttpResult(true, response.toString(), null);
            } else {
                return new HttpResult(false, null, "HTTP Error: " + responseCode);
            }
        } catch (Exception e) {
            return new HttpResult(false, null, e.getMessage());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
    
    /**
     * Get public IP address from ipify.org
     */
    public static HttpResult getPublicIp() {
        try {
            HttpResult result = httpGet("https://api.ipify.org?format=json");
            if (result.isSuccess()) {
                // Simple JSON parsing without libraries
                Pattern ipPattern = Pattern.compile("\"ip\"\\s*:\\s*\"([^\"]+)\"");
                Matcher matcher = ipPattern.matcher(result.getData());
                if (matcher.find()) {
                    return new HttpResult(true, matcher.group(1), null);
                } else {
                    return new HttpResult(false, null, "Could not parse IP from response");
                }
            }
            return result;
        } catch (Exception e) {
            return new HttpResult(false, null, e.getMessage());
        }
    }
    
    /**
     * Get IP info from ipinfo.io
     */
    public static IpInfoResult getIpInfo(String ipAddress) {
        try {
            HttpResult result = httpGet("https://ipinfo.io/" + ipAddress + "/geo");
            if (result.isSuccess()) {
                Map<String, String> map = parseJsonToMap(result.getData());
                return new IpInfoResult(true, map, null);
            }
            return new IpInfoResult(false, null, result.getError());
        } catch (Exception e) {
            return new IpInfoResult(false, null, e.getMessage());
        }
    }
    
    /**
     * Simple JSON object parser (no third-party libraries)
     * Parses flat JSON object to Map<String, String>
     */
    private static Map<String, String> parseJsonToMap(String json) {
        Map<String, String> map = new HashMap<>();
        // Remove braces
        String content = json.trim();
        if (content.startsWith("{")) {
            content = content.substring(1);
        }
        if (content.endsWith("}")) {
            content = content.substring(0, content.length() - 1);
        }
        
        // Match "key": "value" or "key": value patterns
        Pattern pattern = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|([^,}]+))");
        Matcher matcher = pattern.matcher(content);
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = matcher.group(2);
            if (value == null || value.isEmpty()) {
                value = matcher.group(3);
                if (value != null) {
                    value = value.trim();
                }
            }
            if (key != null && value != null) {
                map.put(key, value);
            }
        }
        
        return map;
    }
    
    /**
     * Result class for HTTP operations
     */
    public static class HttpResult {
        private final boolean success;
        private final String data;
        private final String error;
        
        public HttpResult(boolean success, String data, String error) {
            this.success = success;
            this.data = data;
            this.error = error;
        }
        
        public boolean isSuccess() { return success; }
        public String getData() { return data; }
        public String getError() { return error; }
    }
    
    /**
     * Result class for IP info operations
     */
    public static class IpInfoResult {
        private final boolean success;
        private final Map<String, String> data;
        private final String error;
        
        public IpInfoResult(boolean success, Map<String, String> data, String error) {
            this.success = success;
            this.data = data;
            this.error = error;
        }
        
        public boolean isSuccess() { return success; }
        public Map<String, String> getData() { return data; }
        public String getError() { return error; }
    }
}

