package com.example.classconnect;

import android.app.Application;
import android.content.Context;

import com.example.classconnect.data.repository.MockDataManager;
import com.example.classconnect.utils.AppConfig;
import com.example.classconnect.utils.TeacherPresenceManager;

public class ClassConnectApp extends Application {

    private static ClassConnectApp instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;

        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().init(this);
        } else {
            TeacherPresenceManager.getInstance().init();
        }
    }

    public static ClassConnectApp getInstance() {
        return instance;
    }

    public static Context getAppContext() {
        return instance != null ? instance.getApplicationContext() : null;
    }
}
