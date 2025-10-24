package com.android.launcher3.report;

import static com.android.launcher3.theme.ThemePerformanceMonitor.isDebugMode;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import com.android.launcher3.MyApplication;
import com.android.launcher3.theme.MainThread;
import com.android.launcher3.theme.PerformanceMetrics;
import com.android.launcher3.theme.ThemeManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.util.HashMap;
import java.util.Map;

public class ThemePerformanceMonitor {
    private static final String TAG = "ThemePerformance";
    
    private long mSwitchStartTime;
    private Map<String, Long> mLoadTimes = new HashMap<>();
    private Map<String, Integer> mErrorCounts = new HashMap<>();
    private PerformanceConfig mConfig;
    
    // 性能配置
    public static class PerformanceConfig {
        public boolean enableMonitoring = true;
        public boolean enableReporting = true;
        public long slowThreshold = 100; // 慢加载阈值(ms)
        public long crashThreshold = 1000; // 崩溃阈值(ms)
        public int sampleRate = 10; // 采样率(1/10)
    }
    
    public ThemePerformanceMonitor() {
        mConfig = new PerformanceConfig();
    }
    
    public void startSwitchMonitoring() {
        if (!mConfig.enableMonitoring) return;
        
        mSwitchStartTime = System.currentTimeMillis();
        mLoadTimes.clear();
        
        // 记录开始事件
        logEvent("theme_switch_start", null);
    }
    
    public void endSwitchMonitoring() {
        if (!mConfig.enableMonitoring) return;
        
        long totalTime = System.currentTimeMillis() - mSwitchStartTime;
        
        // 记录性能数据
        PerformanceMetrics metrics = collectPerformanceMetrics(totalTime);
        
        // 日志输出
        logPerformanceMetrics(metrics);
        
        // 上报性能数据
        if (mConfig.enableReporting && shouldReport(metrics)) {
            reportPerformanceMetrics(metrics);
        }
        
        // 检查是否需要告警
        checkPerformanceAlerts(metrics);
    }
    
    // 收集性能指标
    private PerformanceMetrics collectPerformanceMetrics(long totalTime) {
        PerformanceMetrics metrics = new PerformanceMetrics();
        metrics.totalSwitchTime = totalTime;
        metrics.timestamp = System.currentTimeMillis();
        metrics.themeId = ThemeManager.getInstance().getCurrentTheme() != null ?
            ThemeManager.getInstance().getCurrentTheme().getThemeId() : "unknown";
        
        // 统计资源加载时间
        long totalLoadTime = 0;
        long maxLoadTime = 0;
        String slowestResource = null;
        int slowLoadCount = 0;
        
        for (Map.Entry<String, Long> entry : mLoadTimes.entrySet()) {
            long loadTime = entry.getValue();
            totalLoadTime += loadTime;
            
            if (loadTime > maxLoadTime) {
                maxLoadTime = loadTime;
                slowestResource = entry.getKey();
            }
            
            if (loadTime > mConfig.slowThreshold) {
                slowLoadCount++;
            }
        }
        
        metrics.averageLoadTime = mLoadTimes.isEmpty() ? 0 : totalLoadTime / mLoadTimes.size();
        metrics.maxLoadTime = maxLoadTime;
        metrics.slowestResource = slowestResource;
        metrics.slowLoadCount = slowLoadCount;
        metrics.totalResourcesLoaded = mLoadTimes.size();
        metrics.memoryUsage = getMemoryUsage();
        
        return metrics;
    }
    
    // 性能指标数据类

    // 上报性能数据
    public void reportPerformanceMetrics(PerformanceMetrics metrics) {
        try {
            // 1. 本地存储
            saveMetricsToLocal(metrics);
            
            // 2. 实时上报（抽样上报，避免过多数据）
            if (shouldRealTimeReport(metrics)) {
                reportToServer(metrics);
            }
            
            // 3. 批量上报
            addToBatchReport(metrics);
            
        } catch (Exception e) {
            Log.e(TAG, "上报性能数据失败", e);
        }
    }
    
    // 保存到本地文件
    private void saveMetricsToLocal(PerformanceMetrics metrics) {
        // 使用JSON格式保存到文件
        try {
            File metricsDir = new File(getAppContext().getFilesDir(), "theme_metrics");
            if (!metricsDir.exists()) {
                metricsDir.mkdirs();
            }
            
            File metricsFile = new File(metricsDir, "performance_" + System.currentTimeMillis() + ".json");
            try (FileWriter writer = new FileWriter(metricsFile)) {
                JSONObject json = new JSONObject();
                json.put("total_switch_time", metrics.totalSwitchTime);
                json.put("average_load_time", metrics.averageLoadTime);
                json.put("max_load_time", metrics.maxLoadTime);
                json.put("slowest_resource", metrics.slowestResource);
                json.put("slow_load_count", metrics.slowLoadCount);
                json.put("total_resources", metrics.totalResourcesLoaded);
                json.put("memory_usage", metrics.memoryUsage);
                json.put("timestamp", metrics.timestamp);
                json.put("theme_id", metrics.themeId);
                
                writer.write(json.toString());
            }
        } catch (Exception e) {
            Log.e(TAG, "保存性能数据到本地失败", e);
        }
    }
    
    // 实时上报到服务器
    private void reportToServer(PerformanceMetrics metrics) {
        // 使用网络框架上报，这里以OkHttp为例
        new Thread(() -> {
            try {
                JSONObject reportData = new JSONObject();
                reportData.put("event", "theme_switch_performance");
                reportData.put("data", metricsToJson(metrics));
                reportData.put("app_version", getAppVersion());
                reportData.put("device_id", getDeviceId());
                reportData.put("os_version", Build.VERSION.RELEASE);
                
                // 实际项目中这里使用OkHttp或其他网络框架
                // sendToAnalyticsServer(reportData);
                
                Log.d(TAG, "性能数据上报: " + reportData.toString());
                
            } catch (Exception e) {
                Log.e(TAG, "上报性能数据到服务器失败", e);
            }
        }).start();
    }
    
    // 添加到批量上报
    private void addToBatchReport(PerformanceMetrics metrics) {
        // 将数据添加到批量上报队列
        BatchReportManager.getInstance().addPerformanceData(metrics);
    }
    
    // 跟踪资源加载时间
    public void trackResourceLoad(String resourceKey, long loadTime) {
        if (!mConfig.enableMonitoring) return;
        
        mLoadTimes.put(resourceKey, loadTime);
        
        // 如果加载时间过长，记录警告
        if (loadTime > mConfig.slowThreshold) {
            logEvent("slow_resource_load", 
                "resource: " + resourceKey + ", time: " + loadTime + "ms");
            
            // 记录错误统计
            mErrorCounts.put(resourceKey, 
                mErrorCounts.getOrDefault(resourceKey, 0) + 1);
        }
    }
    
    // 检查性能告警
    private void checkPerformanceAlerts(PerformanceMetrics metrics) {
        // 总切换时间过长告警
        if (metrics.totalSwitchTime > mConfig.crashThreshold) {
            logEvent("theme_switch_too_slow", 
                "total_time: " + metrics.totalSwitchTime + "ms");
            
            // 可以触发告警通知
            showPerformanceAlert(metrics);
        }
        
        // 慢加载数量过多告警
        if (metrics.slowLoadCount > 5) {
            logEvent("too_many_slow_resources", 
                "slow_count: " + metrics.slowLoadCount);
        }
    }
    
    // 显示性能告警
    private void showPerformanceAlert(PerformanceMetrics metrics) {
        // 在开发模式下显示Toast警告
        if (isDebugMode()) {
            MainThread.post(() -> {
                Toast.makeText(getAppContext(), 
                    "主题切换性能警告: " + metrics.totalSwitchTime + "ms", 
                    Toast.LENGTH_LONG).show();
            });
        }
    }
    
    // 记录自定义事件
    public void logEvent(String eventName, String eventData) {
        if (!mConfig.enableMonitoring) return;
        
        Log.d(TAG, "事件: " + eventName + (eventData != null ? ", 数据: " + eventData : ""));
        
        // 可以集成第三方统计SDK
        // Analytics.logEvent(eventName, eventData);
    }
    
    // 获取内存使用情况
    private long getMemoryUsage() {
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = runtime.totalMemory() - runtime.freeMemory();
        return usedMemory / 1024; // 返回KB
    }
    
    // 性能数据转JSON
    public static JSONObject metricsToJson(PerformanceMetrics metrics) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("total_switch_time", metrics.totalSwitchTime);
        json.put("average_load_time", metrics.averageLoadTime);
        json.put("max_load_time", metrics.maxLoadTime);
        json.put("slowest_resource", metrics.slowestResource);
        json.put("slow_load_count", metrics.slowLoadCount);
        json.put("total_resources", metrics.totalResourcesLoaded);
        json.put("memory_usage", metrics.memoryUsage);
        json.put("timestamp", metrics.timestamp);
        json.put("theme_id", metrics.themeId);
        return json;
    }
    
    // 判断是否需要上报
    private boolean shouldReport(PerformanceMetrics metrics) {
        // 抽样上报：只上报1/10的数据
        if (Math.random() > 1.0 / mConfig.sampleRate) {
            return false;
        }
        
        // 异常情况总是上报
        if (metrics.totalSwitchTime > mConfig.crashThreshold || 
            metrics.slowLoadCount > 10) {
            return true;
        }
        
        return true;
    }
    
    // 判断是否需要实时上报
    private boolean shouldRealTimeReport(PerformanceMetrics metrics) {
        // 异常情况实时上报
        return metrics.totalSwitchTime > mConfig.crashThreshold || 
               metrics.slowLoadCount > 5;
    }
    
    // 日志输出性能指标
    private void logPerformanceMetrics(PerformanceMetrics metrics) {
        Log.i(TAG, metrics.toString());
        
        // 详细日志
        if (isDebugMode()) {
            for (Map.Entry<String, Long> entry : mLoadTimes.entrySet()) {
                Log.d(TAG, "资源加载: " + entry.getKey() + " - " + entry.getValue() + "ms");
            }
        }
    }
    
    // 获取应用上下文
    private Context getAppContext() {
        return MyApplication.getInstance();
    }
    
    // 获取应用版本
    private String getAppVersion() {
        try {
            PackageInfo packageInfo = getAppContext().getPackageManager()
                .getPackageInfo(getAppContext().getPackageName(), 0);
            return packageInfo.versionName;
        } catch (Exception e) {
            return "unknown";
        }
    }
    
    // 获取设备ID
    private String getDeviceId() {
        return Settings.Secure.getString(getAppContext().getContentResolver(),
            Settings.Secure.ANDROID_ID);
    }
    
    // 设置配置
    public void setConfig(PerformanceConfig config) {
        this.mConfig = config;
    }
}