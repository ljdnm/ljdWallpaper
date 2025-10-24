package com.android.launcher3;

import android.app.Application;

import com.android.launcher3.theme.ThemeManager;
import com.android.launcher3.theme.ThemePerformanceMonitor;
import com.android.launcher3.theme.ThemeResourceManager;

public  class MyApplication extends Application {

    private static final String TAG = "MyApplication";

    private static MyApplication sInstance;
    public static MyApplication getInstance() {

        return  sInstance;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        // 初始化主题性能监控
        ThemePerformanceMonitor.initialize(this);

        // 初始化主题管理器
        ThemeManager.getInstance(this);

        // 初始化资源管理器
        ThemeResourceManager.initialize(this);

        // 其他初始化...
    }
}
