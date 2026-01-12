package com.example.usttest;

import android.app.Application;

public class USTTestApplication extends Application {
    
    private static USTTestApplication instance;
    
    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
    }
    
    public static USTTestApplication getInstance() {
        return instance;
    }
}

