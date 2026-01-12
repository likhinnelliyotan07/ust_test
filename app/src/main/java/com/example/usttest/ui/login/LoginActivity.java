package com.example.usttest.ui.login;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.usttest.R;
import com.example.usttest.data.local.TokenManager;
import com.example.usttest.databinding.ActivityLoginBinding;
import com.example.usttest.ui.home.HomeActivity;
import com.example.usttest.util.NetworkUtils;

import net.openid.appauth.AuthState;
import net.openid.appauth.AuthorizationException;
import net.openid.appauth.AuthorizationRequest;
import net.openid.appauth.AuthorizationResponse;
import net.openid.appauth.AuthorizationService;
import net.openid.appauth.AuthorizationServiceConfiguration;
import net.openid.appauth.ResponseTypeValues;
import net.openid.appauth.TokenResponse;

/**
 * Login Activity with OAuth 2.0 authentication using AppAuth library
 * Implements Google Sign-In with silent authentication support
 */
public class LoginActivity extends AppCompatActivity {
    
    private static final String TAG = "LoginActivity";
    
    // Google OAuth 2.0 Configuration
    // Note: You need to replace these with your own credentials from Google Cloud Console
    private static final String CLIENT_ID = "YOUR_CLIENT_ID.apps.googleusercontent.com";
    private static final String REDIRECT_URI = "com.example.usttest:/oauth2callback";
    
    // Google OAuth endpoints
    private static final String AUTHORIZATION_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token";
    
    private ActivityLoginBinding binding;
    private TokenManager tokenManager;
    private AuthorizationService authService;
    private AuthState authState;
    
    private final ActivityResultLauncher<Intent> authResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                Intent data = result.getData();
                if (data != null) {
                    handleAuthorizationResponse(data);
                } else {
                    hideLoading();
                    showError(getString(R.string.login_error));
                }
            }
    );
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        tokenManager = new TokenManager(this);
        authService = new AuthorizationService(this);
        
        // Try to restore auth state
        restoreAuthState();
        
        // Check if already logged in
        if (tokenManager.canSilentAuth()) {
            attemptSilentAuth();
        }
        
        setupClickListeners();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        authService.dispose();
    }
    
    private void setupClickListeners() {
        binding.btnSignIn.setOnClickListener(v -> startOAuthFlow());
    }
    
    private void restoreAuthState() {
        String stateJson = tokenManager.getAuthState();
        if (stateJson != null) {
            try {
                authState = AuthState.jsonDeserialize(stateJson);
            } catch (Exception e) {
                Log.e(TAG, "Failed to restore auth state: " + e.getMessage());
                authState = null;
            }
        }
    }
    
    private void persistAuthState() {
        if (authState != null) {
            tokenManager.saveAuthState(authState.jsonSerializeString());
        }
    }
    
    /**
     * Attempt silent authentication using stored tokens
     * If network is unavailable, force logout
     */
    private void attemptSilentAuth() {
        showLoading();
        
        // Check network availability first
        if (!NetworkUtils.isNetworkAvailable(this)) {
            // Force logout if network is not reachable
            forceLogout();
            return;
        }
        
        // Check if we have a valid auth state with refresh token
        if (authState != null && authState.getRefreshToken() != null) {
            // Try to refresh the token
            authState.performActionWithFreshTokens(authService, (accessToken, idToken, ex) -> {
                runOnUiThread(() -> {
                    if (ex != null) {
                        Log.e(TAG, "Token refresh failed: " + ex.getMessage());
                        hideLoading();
                        // Token refresh failed, need to re-authenticate
                    } else if (accessToken != null) {
                        // Successfully refreshed, save and navigate
                        tokenManager.saveAccessToken(accessToken);
                        persistAuthState();
                        navigateToHome();
                    } else {
                        hideLoading();
                    }
                });
            });
        } else if (tokenManager.getAccessToken() != null && !tokenManager.isTokenExpired()) {
            // Token still valid
            navigateToHome();
        } else {
            hideLoading();
        }
    }
    
    /**
     * Force logout when network is unavailable during silent auth
     */
    private void forceLogout() {
        tokenManager.clearTokens();
        authState = null;
        hideLoading();
        
        new AlertDialog.Builder(this)
                .setTitle(R.string.logout)
                .setMessage(R.string.force_logout_message)
                .setPositiveButton(R.string.ok, null)
                .show();
    }
    
    /**
     * Start OAuth 2.0 authorization flow
     */
    private void startOAuthFlow() {
        if (!NetworkUtils.isNetworkAvailable(this)) {
            showError(getString(R.string.network_error));
            return;
        }
        
        showLoading();
        
        // Create service configuration
        AuthorizationServiceConfiguration serviceConfig = new AuthorizationServiceConfiguration(
                Uri.parse(AUTHORIZATION_ENDPOINT),
                Uri.parse(TOKEN_ENDPOINT)
        );
        
        // Create authorization request
        AuthorizationRequest authRequest = new AuthorizationRequest.Builder(
                serviceConfig,
                CLIENT_ID,
                ResponseTypeValues.CODE,
                Uri.parse(REDIRECT_URI)
        )
                .setScopes("openid", "profile", "email")
                .build();
        
        // Create new auth state
        authState = new AuthState(serviceConfig);
        
        // Launch authorization intent
        Intent authIntent = authService.getAuthorizationRequestIntent(authRequest);
        authResultLauncher.launch(authIntent);
    }
    
    /**
     * Handle the authorization response
     */
    private void handleAuthorizationResponse(Intent data) {
        AuthorizationResponse response = AuthorizationResponse.fromIntent(data);
        AuthorizationException exception = AuthorizationException.fromIntent(data);
        
        if (authState != null) {
            authState.update(response, exception);
            persistAuthState();
        }
        
        if (exception != null) {
            Log.e(TAG, "Authorization failed: " + exception.getMessage());
            hideLoading();
            showError(getString(R.string.login_error));
        } else if (response != null) {
            // Exchange authorization code for tokens
            exchangeCodeForTokens(response);
        } else {
            hideLoading();
            showError(getString(R.string.login_error));
        }
    }
    
    /**
     * Exchange authorization code for access and refresh tokens
     */
    private void exchangeCodeForTokens(AuthorizationResponse response) {
        authService.performTokenRequest(
                response.createTokenExchangeRequest(),
                (tokenResponse, exception) -> runOnUiThread(() -> {
                    if (authState != null) {
                        authState.update(tokenResponse, exception);
                        persistAuthState();
                    }
                    
                    if (exception != null) {
                        Log.e(TAG, "Token exchange failed: " + exception.getMessage());
                        hideLoading();
                        showError(getString(R.string.login_error));
                    } else if (tokenResponse != null) {
                        // Save tokens
                        if (tokenResponse.accessToken != null) {
                            tokenManager.saveAccessToken(tokenResponse.accessToken);
                        }
                        if (tokenResponse.refreshToken != null) {
                            tokenManager.saveRefreshToken(tokenResponse.refreshToken);
                        }
                        if (tokenResponse.idToken != null) {
                            tokenManager.saveIdToken(tokenResponse.idToken);
                        }
                        if (tokenResponse.accessTokenExpirationTime != null) {
                            tokenManager.saveTokenExpiry(tokenResponse.accessTokenExpirationTime);
                        }
                        
                        Log.d(TAG, "Authentication successful");
                        navigateToHome();
                    } else {
                        hideLoading();
                        showError(getString(R.string.login_error));
                    }
                })
        );
    }
    
    private void navigateToHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
    
    private void showLoading() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.tvLoading.setVisibility(View.VISIBLE);
        binding.cardSignIn.setVisibility(View.INVISIBLE);
    }
    
    private void hideLoading() {
        binding.progressBar.setVisibility(View.GONE);
        binding.tvLoading.setVisibility(View.GONE);
        binding.cardSignIn.setVisibility(View.VISIBLE);
    }
    
    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}

