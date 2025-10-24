package com.android.launcher3.theme;

import android.util.Log;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 主题预加载器 - 负责在后台预加载主题资源
 */
public class ThemePreloader {
    private static final String TAG = "ThemePreloader";
    
    private static final ExecutorService PRELOAD_EXECUTOR =
        Executors.newFixedThreadPool(2, new ThreadFactory() {
            private final AtomicInteger mCount = new AtomicInteger(1);
            
            @Override
            public Thread newThread(Runnable r) {
                return new Thread(r, "ThemePreloader #" + mCount.getAndIncrement());
            }
        });
    
    /**
     * 预加载回调接口
     */
    public interface PreloadCallback {
        void onPreloadComplete();
        void onPreloadFailed(String error);
        void onPreloadProgress(int progress, String message);
    }
    
    /**
     * 在后台预加载主题资源
     */
    public static void preloadInBackground(final ThemeConfig theme, final PreloadCallback callback) {
        if (theme == null) {
            if (callback != null) {
                callback.onPreloadFailed("主题配置为空");
            }
            return;
        }
        
        PRELOAD_EXECUTOR.execute(() -> {
            try {
                preloadThemeResources(theme, callback);
            } catch (Exception e) {
                Log.e(TAG, "主题预加载失败", e);
                if (callback != null) {
                    callback.onPreloadFailed("预加载异常: " + e.getMessage());
                }
            }
        });
    }
    
    /**
     * 预加载主题资源
     */
    private static void preloadThemeResources(ThemeConfig theme, PreloadCallback callback) {
        if (callback != null) {
            callback.onPreloadProgress(0, "开始预加载主题资源");
        }
        
        ThemeResourceManager resourceManager = ThemeResourceManager.getInstance();
        Map<String, Object> resources = theme.getResources();
        
        if (resources == null || resources.isEmpty()) {
            if (callback != null) {
                callback.onPreloadProgress(100, "无资源需要预加载");
                callback.onPreloadComplete();
            }
            return;
        }
        
        // 筛选需要预加载的图片资源
        List<String> imageResources = new ArrayList<>();
        for (Map.Entry<String, Object> entry : resources.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            
            // 只预加载图片资源
            if (isImageResource(key, value)) {
                imageResources.add(key);
            }
        }
        
        if (imageResources.isEmpty()) {
            if (callback != null) {
                callback.onPreloadProgress(100, "无图片资源需要预加载");
                callback.onPreloadComplete();
            }
            return;
        }
        
        // 预加载图片资源
        int totalCount = imageResources.size();
        int completedCount = 0;
        
        for (String resourceKey : imageResources) {
            String resourcePath = theme.getResourcePath(resourceKey);
            if (resourcePath != null && new File(resourcePath).exists()) {
                try {
                    // 预加载到内存缓存（使用常用尺寸）
                    resourceManager.preloadToMemoryCache(resourcePath, 200, 200);
                    completedCount++;
                    
                    // 更新进度
                    int progress = (completedCount * 100) / totalCount;
                    if (callback != null) {
                        callback.onPreloadProgress(progress, 
                            "预加载资源 (" + completedCount + "/" + totalCount + ")");
                    }
                    
                    // 稍微延迟，避免过度占用资源
                    Thread.sleep(10);
                    
                } catch (Exception e) {
                    Log.w(TAG, "预加载资源失败: " + resourceKey, e);
                }
            }
        }
        
        if (callback != null) {
            callback.onPreloadProgress(100, "预加载完成");
            callback.onPreloadComplete();
        }
        
        Log.i(TAG, "主题预加载完成: " + theme.getThemeName() + ", 资源数量: " + completedCount + "/" + totalCount);
    }
    
    /**
     * 判断是否为图片资源
     */
    private static boolean isImageResource(String key, Object value) {
        if (!(value instanceof String)) {
            return false;
        }
        
        String path = (String) value;
        String lowerPath = path.toLowerCase();
        
        // 检查文件扩展名
        return lowerPath.endsWith(".png") || 
               lowerPath.endsWith(".jpg") || 
               lowerPath.endsWith(".jpeg") ||
               lowerPath.endsWith(".webp") ||
               lowerPath.endsWith(".bmp");
    }
    
    /**
     * 预加载关键资源（快速模式）
     */
    public static void preloadCriticalResources(ThemeConfig theme) {
        if (theme == null) {
            return;
        }
        
        PRELOAD_EXECUTOR.execute(() -> {
            try {
                ThemeResourceManager resourceManager = ThemeResourceManager.getInstance();
                
                // 关键资源列表
                String[] criticalResources = {
                    "wallpaper", "background", "icon_main", "icon_home",
                    "icon_back", "icon_menu", "icon_settings"
                };
                
                for (String resourceKey : criticalResources) {
                    String resourcePath = theme.getResourcePath(resourceKey);
                    if (resourcePath != null && new File(resourcePath).exists()) {
                        resourceManager.preloadToMemoryCache(resourcePath, 300, 300);
                    }
                }
                
                Log.i(TAG, "关键资源预加载完成: " + theme.getThemeName());
                
            } catch (Exception e) {
                Log.e(TAG, "关键资源预加载失败", e);
            }
        });
    }
    
    /**
     * 取消所有预加载任务
     */
    public static void cancelAllPreloads() {
        PRELOAD_EXECUTOR.shutdownNow();
        try {
            if (!PRELOAD_EXECUTOR.awaitTermination(1, TimeUnit.SECONDS)) {
                PRELOAD_EXECUTOR.shutdownNow();
            }
        } catch (InterruptedException e) {
            PRELOAD_EXECUTOR.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
    
    /**
     * 检查预加载状态
     */
    public static boolean isPreloading() {
        return !PRELOAD_EXECUTOR.isShutdown() && !PRELOAD_EXECUTOR.isTerminated();
    }
}