package com.example.usttest.data.local;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Manages OAuth tokens using SharedPreferences
 * Handles token caching for silent authentication
 */
public class TokenManager {
    
    private static final String PREFS_NAME = "auth_prefs";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_ID_TOKEN = "id_token";
    private static final String KEY_TOKEN_EXPIRY = "token_expiry";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_AUTH_STATE = "auth_state";
    
    private final SharedPreferences prefs;
    
    public TokenManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
    
    /**
     * Save access token
     */
    public void saveAccessToken(String token) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, token).apply();
    }
    
    /**
     * Get access token
     */
    public String getAccessToken() {
        return prefs.getString(KEY_ACCESS_TOKEN, null);
    }
    
    /**
     * Save refresh token
     */
    public void saveRefreshToken(String token) {
        prefs.edit().putString(KEY_REFRESH_TOKEN, token).apply();
    }
    
    /**
     * Get refresh token
     */
    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }
    
    /**
     * Save ID token
     */
    public void saveIdToken(String token) {
        prefs.edit().putString(KEY_ID_TOKEN, token).apply();
    }
    
    /**
     * Get ID token
     */
    public String getIdToken() {
        return prefs.getString(KEY_ID_TOKEN, null);
    }
    
    /**
     * Save token expiry time
     */
    public void saveTokenExpiry(long expiryTime) {
        prefs.edit().putLong(KEY_TOKEN_EXPIRY, expiryTime).apply();
    }
    
    /**
     * Get token expiry time
     */
    public long getTokenExpiry() {
        return prefs.getLong(KEY_TOKEN_EXPIRY, 0);
    }
    
    /**
     * Check if token is expired
     */
    public boolean isTokenExpired() {
        long expiry = getTokenExpiry();
        return expiry == 0 || System.currentTimeMillis() >= expiry;
    }
    
    /**
     * Save user email
     */
    public void saveUserEmail(String email) {
        prefs.edit().putString(KEY_USER_EMAIL, email).apply();
    }
    
    /**
     * Get user email
     */
    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, null);
    }
    
    /**
     * Save user name
     */
    public void saveUserName(String name) {
        prefs.edit().putString(KEY_USER_NAME, name).apply();
    }
    
    /**
     * Get user name
     */
    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, null);
    }
    
    /**
     * Save AppAuth state JSON
     */
    public void saveAuthState(String stateJson) {
        prefs.edit().putString(KEY_AUTH_STATE, stateJson).apply();
    }
    
    /**
     * Get AppAuth state JSON
     */
    public String getAuthState() {
        return prefs.getString(KEY_AUTH_STATE, null);
    }
    
    /**
     * Check if user is logged in (has valid token)
     */
    public boolean isLoggedIn() {
        return getAccessToken() != null;
    }
    
    /**
     * Check if silent authentication is possible
     */
    public boolean canSilentAuth() {
        return getRefreshToken() != null || getAuthState() != null;
    }
    
    /**
     * Clear all tokens (logout)
     */
    public void clearTokens() {
        prefs.edit()
                .remove(KEY_ACCESS_TOKEN)
                .remove(KEY_REFRESH_TOKEN)
                .remove(KEY_ID_TOKEN)
                .remove(KEY_TOKEN_EXPIRY)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_NAME)
                .remove(KEY_AUTH_STATE)
                .apply();
    }
}

