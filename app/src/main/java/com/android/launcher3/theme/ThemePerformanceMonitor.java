package com.android.launcher3.theme;

import static android.content.ContentValues.TAG;

import static com.android.launcher3.report.ThemePerformanceMonitor.metricsToJson;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.util.DisplayMetrics;
import android.util.Log;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import com.android.launcher3.MyApplication;
import com.android.launcher3.report.BatchReportManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ThemePerformanceMonitor {
    private static long mSwitchStartTime;
    private static Map<String, Long> mLoadTimes = new HashMap<>();

    private static ThemePerformanceMonitor instance;


    private static final String TAG = "ThemePerformance";


    private static Map<String, Integer> mErrorCounts = new HashMap<>();
    private static PerformanceConfig mConfig;
    private static long mLastReportTime;
    private boolean mIsMonitoring = false;

    // 性能配置
    public static class PerformanceConfig {
        public boolean enableMonitoring = true;
        public boolean enableReporting = true;
        public boolean enableDetailedLogging = isDebugMode();
        public long slowThreshold = 100; // 慢加载阈值(ms)
        public long crashThreshold = 1000; // 崩溃阈值(ms)
        public int sampleRate = 10; // 采样率(1/10)
        public long reportInterval = 30 * 60 * 1000; // 上报间隔(30分钟)

        public PerformanceConfig() {}

        public PerformanceConfig(boolean enableMonitoring, boolean enableReporting,
                                 long slowThreshold, long crashThreshold) {
            this.enableMonitoring = enableMonitoring;
            this.enableReporting = enableReporting;
            this.slowThreshold = slowThreshold;
            this.crashThreshold = crashThreshold;
        }
    }



    public ThemePerformanceMonitor() {
        // 默认配置
        mConfig = new PerformanceConfig();
        mLastReportTime = 0;
    }

    public static ThemePerformanceMonitor getInstance() {
        if (instance == null) {
            synchronized (ThemePerformanceMonitor.class) {
                if (instance == null) {
                    instance = new ThemePerformanceMonitor();
                }
            }
        }
        return instance;
    }


    /**
     * 收集性能指标
     */
    private static PerformanceMetrics collectPerformanceMetrics(long totalTime) {
        PerformanceMetrics metrics = new PerformanceMetrics();
        metrics.totalSwitchTime = totalTime;
        metrics.timestamp = System.currentTimeMillis();

        // 获取当前主题信息
        ThemeConfig currentTheme = ThemeManager.getInstance().getCurrentTheme();
        metrics.themeId = currentTheme != null ? currentTheme.getThemeId() : "unknown";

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

        // 设备信息
        metrics.deviceModel = Build.MODEL;
        metrics.androidVersion = Build.VERSION.RELEASE;
        metrics.appVersion = getAppVersion();

        return metrics;
    }
    /**
     * 获取内存使用情况
     */
    private static long getMemoryUsage() {
        try {
            Runtime runtime = Runtime.getRuntime();

            // 获取内存信息
            long totalMemory = runtime.totalMemory();    // 当前分配的总内存
            long freeMemory = runtime.freeMemory();      // 空闲内存
            long usedMemory = totalMemory - freeMemory;  // 已使用内存
            long maxMemory = runtime.maxMemory();        // 最大可用内存

            // 转换为KB
            long usedMemoryKB = usedMemory / 1024;
            long maxMemoryKB = maxMemory / 1024;

            if (mConfig.enableDetailedLogging) {
                Log.v(TAG, String.format(
                        "内存使用: %dKB / %dKB (%.1f%%)",
                        usedMemoryKB, maxMemoryKB,
                        (float) usedMemoryKB / maxMemoryKB * 100
                ));
            }

            return usedMemoryKB;

        } catch (Exception e) {
            Log.e(TAG, "获取内存使用失败", e);
            return 0;
        }
    }

    /**
     * 获取详细的内存信息
     */
    public MemoryInfo getDetailedMemoryInfo() {
        MemoryInfo memoryInfo = new MemoryInfo();

        try {
            Runtime runtime = Runtime.getRuntime();

            memoryInfo.usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024;
            memoryInfo.totalMemory = runtime.totalMemory() / 1024;
            memoryInfo.freeMemory = runtime.freeMemory() / 1024;
            memoryInfo.maxMemory = runtime.maxMemory() / 1024;

            // 获取系统内存信息（需要权限）
            ActivityManager activityManager = (ActivityManager) getAppContext().getSystemService(Context.ACTIVITY_SERVICE);
            if (activityManager != null) {
                ActivityManager.MemoryInfo systemMemoryInfo = new ActivityManager.MemoryInfo();
                activityManager.getMemoryInfo(systemMemoryInfo);
                memoryInfo.availableSystemMemory = systemMemoryInfo.availMem / 1024;
                memoryInfo.totalSystemMemory = systemMemoryInfo.totalMem / 1024;
                memoryInfo.lowMemory = systemMemoryInfo.lowMemory;
            }

        } catch (Exception e) {
            Log.e(TAG, "获取详细内存信息失败", e);
        }

        return memoryInfo;
    }

    /**
     * 内存信息类
     */
    public static class MemoryInfo {
        public long usedMemory;          // 已使用内存 (KB)
        public long totalMemory;         // 总分配内存 (KB)
        public long freeMemory;          // 空闲内存 (KB)
        public long maxMemory;           // 最大可用内存 (KB)
        public long availableSystemMemory; // 系统可用内存 (KB)
        public long totalSystemMemory;   // 系统总内存 (KB)
        public boolean lowMemory;        // 是否低内存

        @Override
        public String toString() {
            return String.format(
                    "内存信息:\n" +
                            "应用内存: %d/%dKB (%.1f%%)\n" +
                            "系统内存: %d/%dKB (%.1f%%)\n" +
                            "低内存状态: %s",
                    usedMemory, maxMemory, (float) usedMemory / maxMemory * 100,
                    availableSystemMemory, totalSystemMemory,
                    (float) availableSystemMemory / totalSystemMemory * 100,
                    lowMemory ? "是" : "否"
            );
        }
    }

    /**
     * 上报性能数据（重载方法，接受总时间参数）
     */
    public static void reportPerformanceMetrics(long totalTime) {
        if (!mConfig.enableMonitoring) {
            return;
        }

        PerformanceMetrics metrics = collectPerformanceMetrics(totalTime);
        reportPerformanceMetrics(metrics);
    }


    /**
     * 保存详细性能数据到文件
     */
    private static void saveDetailedMetricsToFile(PerformanceMetrics metrics) {
        if (!mConfig.enableDetailedLogging) {
            return;
        }

        File metricsDir = new File(getAppContext().getExternalFilesDir(null), "theme_metrics");
        if (!metricsDir.exists()) {
            boolean created = metricsDir.mkdirs();
            if (!created) {
                Log.e(TAG, "创建性能数据目录失败");
                return;
            }
        }

        File metricsFile = new File(metricsDir,
                "detailed_metrics_" + System.currentTimeMillis() + ".json");

        try (FileWriter writer = new FileWriter(metricsFile)) {
            JSONObject detailedMetrics = new JSONObject();

            // 基础指标
            detailedMetrics.put("total_switch_time", metrics.totalSwitchTime);
            detailedMetrics.put("average_load_time", metrics.averageLoadTime);
            detailedMetrics.put("max_load_time", metrics.maxLoadTime);
            detailedMetrics.put("slowest_resource", metrics.slowestResource);
            detailedMetrics.put("slow_load_count", metrics.slowLoadCount);
            detailedMetrics.put("total_resources", metrics.totalResourcesLoaded);
            detailedMetrics.put("memory_usage", metrics.memoryUsage);
            detailedMetrics.put("timestamp", metrics.timestamp);
            detailedMetrics.put("theme_id", metrics.themeId);

            // 详细的资源加载时间
            JSONObject resourceTimes = new JSONObject();
            for (Map.Entry<String, Long> entry : mLoadTimes.entrySet()) {
                resourceTimes.put(entry.getKey(), entry.getValue());
            }
            detailedMetrics.put("resource_load_times", resourceTimes);

            // 设备信息
            detailedMetrics.put("device_model", metrics.deviceModel);
            detailedMetrics.put("android_version", metrics.androidVersion);
            detailedMetrics.put("app_version", metrics.appVersion);

            // 错误统计
            JSONObject errorStats = new JSONObject();
            for (Map.Entry<String, Integer> entry : mErrorCounts.entrySet()) {
                errorStats.put(entry.getKey(), entry.getValue());
            }
            detailedMetrics.put("error_statistics", errorStats);

            writer.write(detailedMetrics.toString(2));
            Log.d(TAG, "详细性能数据已保存: " + metricsFile.getAbsolutePath());

        } catch (Exception e) {
            Log.e(TAG, "保存详细性能数据失败", e);
        }
    }


    /**
     * 构建服务器上报数据
     */
    private static JSONObject buildServerReportData(PerformanceMetrics metrics) throws JSONException {
        JSONObject reportData = new JSONObject();

        // 事件类型
        reportData.put("event_type", "theme_switch_performance");
        reportData.put("event_timestamp", metrics.timestamp);

        // 性能数据
        JSONObject performanceData = new JSONObject();
        performanceData.put("total_switch_time_ms", metrics.totalSwitchTime);
        performanceData.put("average_load_time_ms", metrics.averageLoadTime);
        performanceData.put("max_load_time_ms", metrics.maxLoadTime);
        performanceData.put("slow_load_count", metrics.slowLoadCount);
        performanceData.put("total_resources_loaded", metrics.totalResourcesLoaded);
        performanceData.put("memory_usage_kb", metrics.memoryUsage);

        // 资源加载详情（只上报慢资源）
        JSONArray slowResources = new JSONArray();
        for (Map.Entry<String, Long> entry : mLoadTimes.entrySet()) {
            if (entry.getValue() > mConfig.slowThreshold) {
                JSONObject slowResource = new JSONObject();
                slowResource.put("resource_key", entry.getKey());
                slowResource.put("load_time_ms", entry.getValue());
                slowResources.put(slowResource);
            }
        }
        performanceData.put("slow_resources", slowResources);

        reportData.put("performance_data", performanceData);

        // 主题信息
        JSONObject themeInfo = new JSONObject();
        themeInfo.put("theme_id", metrics.themeId);
        ThemeConfig currentTheme = ThemeManager.getInstance().getCurrentTheme();
        if (currentTheme != null) {
            themeInfo.put("theme_name", currentTheme.getThemeName());
            themeInfo.put("theme_path", currentTheme.getThemePath());
        }
        reportData.put("theme_info", themeInfo);

        // 设备信息
        JSONObject deviceInfo = new JSONObject();
        deviceInfo.put("device_model", metrics.deviceModel);
        deviceInfo.put("android_version", metrics.androidVersion);
        deviceInfo.put("app_version", metrics.appVersion);
        deviceInfo.put("screen_resolution", getScreenResolution());
        reportData.put("device_info", deviceInfo);

        // 网络信息
        reportData.put("network_type", getNetworkType());

        return reportData;
    }


    /**
     * 记录错误
     */
    public void trackError(String errorType, String message) {
        if (!mConfig.enableMonitoring) {
            return;
        }

        mErrorCounts.put(errorType, mErrorCounts.getOrDefault(errorType, 0) + 1);
        logEvent("error_occurred", "type: " + errorType + ", message: " + message);
    }

    /**
     * 检查性能告警
     */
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

    /**
     * 提供优化建议
     */
    private static void provideOptimizationSuggestions(PerformanceMetrics metrics) {
        List<String> suggestions = new ArrayList<>();

        if (metrics.maxLoadTime > 500) {
            suggestions.add("检测到资源加载过慢(" + metrics.slowestResource + ": " + metrics.maxLoadTime + "ms)，建议优化该资源");
        }

        if (metrics.totalResourcesLoaded > 100) {
            suggestions.add("加载资源数量过多(" + metrics.totalResourcesLoaded + "个)，建议实现懒加载");
        }

        if (metrics.averageLoadTime > 100) {
            suggestions.add("平均资源加载时间较长(" + metrics.averageLoadTime + "ms)，建议优化资源缓存策略");
        }

        // 记录优化建议
        if (!suggestions.isEmpty()) {
            Log.i(TAG, "性能优化建议: " + String.join("; ", suggestions));

            // 可以显示给用户或开发者
            if (isDebugMode()) {
                showOptimizationSuggestions(suggestions);
            }
        }
    }

    // 配置相关方法

    /**
     * 设置性能配置
     */
    public void setConfig(PerformanceConfig config) {
        if (config != null) {
            mConfig = config;
            Log.i(TAG, "性能监控配置已更新");
        }
    }

    /**
     * 获取当前配置
     */
    public PerformanceConfig getConfig() {
        return mConfig;
    }

    /**
     * 启用/禁用性能监控
     */
    public void setMonitoringEnabled(boolean enabled) {
        mConfig.enableMonitoring = enabled;
        Log.i(TAG, "性能监控" + (enabled ? "启用" : "禁用"));
    }

    /**
     * 启用/禁用详细日志
     */
    public void setDetailedLoggingEnabled(boolean enabled) {
        mConfig.enableDetailedLogging = enabled;
        Log.i(TAG, "详细日志" + (enabled ? "启用" : "禁用"));
    }

    /**
     * 设置慢加载阈值
     */
    public void setSlowThreshold(long threshold) {
        mConfig.slowThreshold = threshold;
        Log.i(TAG, "慢加载阈值设置为: " + threshold + "ms");
    }

    // 辅助方法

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

    private static boolean shouldReportImmediately(PerformanceMetrics metrics) {
        // 异常情况实时上报
        return metrics.totalSwitchTime > mConfig.crashThreshold ||
                metrics.slowLoadCount > 5;
    }

    private void logPerformanceMetrics(PerformanceMetrics metrics) {
        if (mConfig.enableDetailedLogging) {
            Log.i(TAG, metrics.toString());
        }
    }

    private void logEvent(String eventName, String eventData) {
        if (!mConfig.enableMonitoring) {
            return;
        }

        if (mConfig.enableDetailedLogging) {
            Log.d(TAG, "事件: " + eventName + (eventData != null ? ", 数据: " + eventData : ""));
        }
    }
    public static void startSwitchMonitoring() {
        mSwitchStartTime = System.currentTimeMillis();
    }

    public static void endSwitchMonitoring() {
        long totalTime = System.currentTimeMillis() - mSwitchStartTime;
        Log.d("ThemePerformance", "主题切换耗时: " + totalTime + "ms");

        // 上报性能数据
        reportPerformanceMetrics(totalTime);
    }

    public void trackResourceLoad(String resourceKey, long loadTime) {
        mLoadTimes.put(resourceKey, loadTime);

        // 如果加载时间过长，记录警告
        if (loadTime > 100) { // 超过100ms
            Log.w("ThemePerformance", "资源加载过慢: " + resourceKey + ", 耗时: " + loadTime + "ms");
        }
    }

    /**
     * 上报性能数据 - 完整实现
     */
    public static void reportPerformanceMetrics(PerformanceMetrics metrics) {
        if (!mConfig.enableReporting) {
            return;
        }

        try {
            // 1. 本地存储性能数据
            saveMetricsToLocalStorage(metrics);

            // 2. 实时上报关键性能问题
            if (shouldReportImmediately(metrics)) {
                reportToServerImmediately(metrics);
            }

            // 3. 添加到批量上报队列
            addToBatchReportQueue(metrics);

            // 4. 触发性能分析（如果需要）
            triggerPerformanceAnalysis(metrics);

        } catch (Exception e) {
            Log.e(TAG, "上报性能数据失败", e);
            // 即使上报失败，也不影响主题切换主流程
        }
    }

    /**
     * 保存性能数据到本地存储
     */
    private static void saveMetricsToLocalStorage(PerformanceMetrics metrics) {
        // 使用SharedPreferences存储最近的性能数据
        SharedPreferences prefs = getAppContext().getSharedPreferences("theme_performance", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        editor.putLong("last_switch_time", metrics.totalSwitchTime);
        editor.putLong("last_switch_timestamp", System.currentTimeMillis());
        editor.putString("last_theme_id", metrics.themeId);
        editor.putInt("slow_load_count", metrics.slowLoadCount);

        // 保存历史记录（最多保存50条）
        String historyKey = "switch_history";
        String historyJson = prefs.getString(historyKey, "[]");
        try {
            JSONArray historyArray = new JSONArray(historyJson);
            JSONObject historyItem = new JSONObject();
            historyItem.put("time", metrics.totalSwitchTime);
            historyItem.put("timestamp", metrics.timestamp);
            historyItem.put("themeId", metrics.themeId);
            historyItem.put("slowResources", metrics.slowLoadCount);

            historyArray.put(historyItem);

            // 限制历史记录数量
            if (historyArray.length() > 50) {
                JSONArray newArray = new JSONArray();
                for (int i = historyArray.length() - 50; i < historyArray.length(); i++) {
                    newArray.put(historyArray.get(i));
                }
                historyArray = newArray;
            }

            editor.putString(historyKey, historyArray.toString());
        } catch (JSONException e) {
            Log.e(TAG, "保存性能历史记录失败", e);
        }

        editor.apply();

        // 同时保存到文件（用于详细分析）
        saveDetailedMetricsToFile(metrics);
    }


    /**
     * 实时上报到服务器
     */
    private static void reportToServerImmediately(PerformanceMetrics metrics) {
        // 使用网络框架上报，这里以伪代码表示
        new Thread(() -> {
            try {
                JSONObject reportData = buildServerReportData(metrics);

                // 实际网络请求代码
                // OkHttpClient client = new OkHttpClient();
                // Request request = new Request.Builder()
                //     .url("https://your-analytics-server.com/theme-performance")
                //     .post(RequestBody.create(MediaType.parse("application/json"), reportData.toString()))
                //     .build();
                //
                // Response response = client.newCall(request).execute();

                Log.i(TAG, "性能数据实时上报: " + reportData.toString());

                // 记录上报成功
                mLastReportTime = System.currentTimeMillis();

            } catch (Exception e) {
                Log.e(TAG, "实时上报性能数据失败", e);
                // 失败后加入重试队列
                addToRetryQueue(metrics);
            }
        }).start();
    }


    /**
     * 添加到批量上报队列
     */
    private static void addToBatchReportQueue(PerformanceMetrics metrics) {
        BatchReportManager.getInstance().addPerformanceData(metrics);
    }

    /**
     * 添加到重试队列
     */
    private static void addToRetryQueue(PerformanceMetrics metrics) {
        // 实现重试逻辑
        SharedPreferences prefs = getAppContext().getSharedPreferences("performance_retry", Context.MODE_PRIVATE);
        String retryQueueJson = prefs.getString("retry_queue", "[]");

        try {
            JSONArray retryArray = new JSONArray(retryQueueJson);
            JSONObject retryItem = metricsToJson(metrics);
            retryItem.put("retry_count", 0);
            retryItem.put("first_fail_time", System.currentTimeMillis());

            retryArray.put(retryItem);

            // 限制重试队列大小
            if (retryArray.length() > 20) {
                JSONArray newArray = new JSONArray();
                for (int i = retryArray.length() - 20; i < retryArray.length(); i++) {
                    newArray.put(retryArray.get(i));
                }
                retryArray = newArray;
            }

            prefs.edit().putString("retry_queue", retryArray.toString()).apply();

        } catch (JSONException e) {
            Log.e(TAG, "添加到重试队列失败", e);
        }
    }

    /**
     * 触发性能分析
     */
    private static void triggerPerformanceAnalysis(PerformanceMetrics metrics) {
        // 分析性能问题并提供建议
        if (metrics.totalSwitchTime > 1000) {
            Log.w(TAG, "主题切换时间过长，建议优化: " + metrics.totalSwitchTime + "ms");
            provideOptimizationSuggestions(metrics);
        }

        if (metrics.slowLoadCount > 10) {
            Log.w(TAG, "慢资源加载过多: " + metrics.slowLoadCount + "个");
            suggestResourceOptimization(metrics);
        }

        if (metrics.memoryUsage > 50 * 1024) { // 50MB
            Log.w(TAG, "内存使用过高: " + metrics.memoryUsage + "KB");
            suggestMemoryOptimization(metrics);
        }
    }

    /**
     * 性能数据转JSON
     */
    private static JSONObject metricsToJson(PerformanceMetrics metrics) throws JSONException {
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
        json.put("device_model", metrics.deviceModel);
        json.put("android_version", metrics.androidVersion);
        json.put("app_version", metrics.appVersion);
        return json;
    }

    /**
     * 显示优化建议（调试模式）
     */
    private static void showOptimizationSuggestions(List<String> suggestions) {
        MainThread.post(() -> {
            try {
                Context context = getAppContext();
                StringBuilder message = new StringBuilder("性能优化建议:\n");
                for (String suggestion : suggestions) {
                    message.append("• ").append(suggestion).append("\n");
                }

                Toast.makeText(context, message.toString(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Log.e(TAG, "显示优化建议失败", e);
            }
        });
    }

    // 辅助方法
    private static String getScreenResolution() {
        DisplayMetrics metrics = getAppContext().getResources().getDisplayMetrics();
        return metrics.widthPixels + "x" + metrics.heightPixels;
    }

    private static String getNetworkType() {
        ConnectivityManager cm = (ConnectivityManager) getAppContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            if (activeNetwork != null) {
                return activeNetwork.getTypeName();
            }
        }
        return "unknown";
    }

    private static void suggestResourceOptimization(PerformanceMetrics metrics) {
        // 资源优化建议
    }

    private static void suggestMemoryOptimization(PerformanceMetrics metrics) {
        // 内存优化建议
    }


    /**
     * 获取应用版本信息
     */
    private static String getAppVersion() {
        try {
            Context context = getAppContext();
            PackageInfo packageInfo = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);

            String versionName = packageInfo.versionName;
            int versionCode = packageInfo.versionCode;

            return versionName + "(" + versionCode + ")";

        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "获取应用版本失败", e);
            return "unknown";
        }
    }

    /**
     * 获取应用上下文
     */
    private static Context getAppContext() {
        // 这里需要根据你的应用结构获取Context
        // 通常可以通过Application类或者依赖注入获取
        try {
            // 方法1：通过静态Application实例
            if (sApplicationContext != null) {
                return sApplicationContext;
            }

            // 方法2：通过反射获取（不推荐，仅作备用）
            Class<?> activityThreadClass = Class.forName("android.app.ActivityThread");
            Method currentApplicationMethod = activityThreadClass.getMethod("currentApplication");
            Application application = (Application) currentApplicationMethod.invoke(null);
            if (application != null) {
                sApplicationContext = application.getApplicationContext();
                return sApplicationContext;
            }

        } catch (Exception e) {
            Log.e(TAG, "获取应用上下文失败", e);
        }

        // 如果以上方法都失败，抛出异常或返回null
        throw new IllegalStateException("无法获取应用上下文，请确保ThemePerformanceMonitor已正确初始化");
    }

    // 静态Application上下文引用
    private static Context sApplicationContext;

    /**
     * 初始化方法（需要在Application中调用）
     */
    public static void initialize(Context context) {
        if (context != null) {
            sApplicationContext = context.getApplicationContext();
        }
    }

    /**
     * 获取包名
     */
    private String getPackageName() {
        return getAppContext().getPackageName();
    }

    /**
     * 获取应用名称
     */
    private String getAppName() {
        try {
            Context context = getAppContext();
            PackageManager packageManager = context.getPackageManager();
            ApplicationInfo applicationInfo = packageManager.getApplicationInfo(context.getPackageName(), 0);
            return packageManager.getApplicationLabel(applicationInfo).toString();
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "获取应用名称失败", e);
            return "unknown";
        }
    }

    /**
     * 获取安装时间
     */
    private long getInstallTime() {
        try {
            Context context = getAppContext();
            PackageInfo packageInfo = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return packageInfo.firstInstallTime;
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "获取安装时间失败", e);
            return 0;
        }
    }

    /**
     * 获取最后更新时间
     */
    private long getUpdateTime() {
        try {
            Context context = getAppContext();
            PackageInfo packageInfo = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return packageInfo.lastUpdateTime;
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "获取更新时间失败", e);
            return 0;
        }
    }
    /**
     * 显示性能告警通知
     */
    private void showPerformanceAlert(PerformanceMetrics metrics) {
        if (!mConfig.enableMonitoring) {
            return;
        }

        // 在开发模式下显示Toast警告
        if (isDebugMode()) {
            MainThread.post(() -> {
                try {
                    Context context = getAppContext();
                    String alertMessage = String.format(
                            "主题切换性能警告\n耗时: %dms (阈值: %dms)\n慢资源: %d个",
                            metrics.totalSwitchTime, mConfig.crashThreshold, metrics.slowLoadCount
                    );

                    Toast.makeText(context, alertMessage, Toast.LENGTH_LONG).show();

                    // 同时记录到日志
                    Log.w(TAG, "性能告警: " + alertMessage);

                } catch (Exception e) {
                    Log.e(TAG, "显示性能告警失败", e);
                }
            });
        }

        // 发送系统通知（如果需要）
        sendPerformanceNotification(metrics);
    }

    /**
     * 发送性能通知
     */
    private void sendPerformanceNotification(PerformanceMetrics metrics) {
        if (!mConfig.enableReporting) {
            return;
        }

        // 检查是否有通知权限
        if (!hasNotificationPermission()) {
            return;
        }

        MainThread.post(() -> {
            try {
                Context context = getAppContext();
                NotificationManager notificationManager =
                        (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

                if (notificationManager == null) {
                    return;
                }

                // 创建通知渠道（Android 8.0+）
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    NotificationChannel channel = new NotificationChannel(
                            "theme_performance_alerts",
                            "主题性能告警",
                            NotificationManager.IMPORTANCE_HIGH
                    );
                    channel.setDescription("主题切换性能问题告警");
                    notificationManager.createNotificationChannel(channel);
                }

                // 创建通知
                NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "theme_performance_alerts")
                        .setSmallIcon(getAppIcon())
                        .setContentTitle("主题切换性能警告")
                        .setContentText(String.format("主题切换耗时 %dms，请检查性能", metrics.totalSwitchTime))
                        .setStyle(new NotificationCompat.BigTextStyle()
                                .bigText(String.format(
                                        "主题切换性能详情:\n" +
                                                "• 总耗时: %dms\n" +
                                                "• 慢资源: %d个\n" +
                                                "• 最慢资源: %s\n" +
                                                "• 平均加载: %dms",
                                        metrics.totalSwitchTime, metrics.slowLoadCount,
                                        metrics.slowestResource, metrics.averageLoadTime
                                )))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true);

                // 显示通知
                notificationManager.notify((int) System.currentTimeMillis(), builder.build());

                Log.i(TAG, "性能告警通知已发送");

            } catch (Exception e) {
                Log.e(TAG, "发送性能通知失败", e);
            }
        });
    }


    /**
     * 显示优化建议对话框
     */
    private void showSuggestionDialog(Context context, String message) {
        try {
            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setTitle("主题性能优化建议")
                    .setMessage(message)
                    .setPositiveButton("确定", null)
                    .setNeutralButton("查看详情", (dialog, which) -> {
                        showDetailedPerformanceReport();
                    })
                    .show();
        } catch (Exception e) {
            Log.e(TAG, "显示优化建议对话框失败", e);
            // 回退到Toast
            Toast.makeText(context, message, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * 显示详细性能报告
     */
    private void showDetailedPerformanceReport() {
        // 可以打开一个Activity显示详细的性能报告
        Log.i(TAG, "打开详细性能报告");
        // Intent intent = new Intent(getAppContext(), PerformanceReportActivity.class);
        // intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        // getAppContext().startActivity(intent);
    }
    /**
     * 检查是否为调试模式
     */
    public static boolean isDebugMode() {
        try {
            // 方法1: 通过BuildConfig判断
            Class<?> buildConfigClass = Class.forName(getAppContext().getPackageName() + ".BuildConfig");
            Field debugField = buildConfigClass.getField("DEBUG");
            return debugField.getBoolean(null);
        } catch (Exception e) {
            // 方法2: 通过应用信息判断
            return (getAppContext().getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        }
    }

    /**
     * 检查是否有通知权限
     */
    private boolean hasNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager =
                    (NotificationManager) getAppContext().getSystemService(Context.NOTIFICATION_SERVICE);
            if (notificationManager != null) {
                return notificationManager.areNotificationsEnabled();
            }
        }
        return true; // Android 8.0 以下默认有权限
    }
    /**
     * 获取应用图标
     */
    private int getAppIcon() {
        try {
            ApplicationInfo appInfo = getAppContext().getApplicationInfo();
            return appInfo.icon;
        } catch (Exception e) {
            return android.R.drawable.ic_dialog_alert;
        }
    }


}