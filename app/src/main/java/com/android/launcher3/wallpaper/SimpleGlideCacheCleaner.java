package com.android.launcher3.wallpaper;

import android.content.Context;
import android.util.Log;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.target.Target;
import java.io.File;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class SimpleGlideCacheCleaner {
    private static final String TAG = "SimpleGlideCacheCleaner";
    private static final Executor executor = Executors.newSingleThreadExecutor();
    
    /**
     * 最有效的单张图片缓存清理方法
     * 策略：通过重新加载并跳过缓存来间接清理
     */
    public static void clearSingleImageCache(final Context context, final String filePath) {
        // 异步执行清理
        executor.execute(() -> {
            try {
                // 方法1: 使用Glide的磁盘缓存策略跳过缓存
                clearBySkipCache(context, filePath);
                
                // 方法2: 清理整个缓存（如果方法1不够彻底）
                // clearEntireCacheIfNeeded(context);
                
                Log.d(TAG, "图片缓存清理完成: " + new File(filePath).getName());
                
            } catch (Exception e) {
                Log.e(TAG, "清理缓存失败: " + e.getMessage());
                // 最终备用方案：清理所有缓存
                clearAllCache(context);
            }
        });
    }
    
    /**
     * 通过跳过缓存加载来间接清理特定图片缓存
     */
    private static void clearBySkipCache(Context context, String filePath) {
        try {
            // 这个方法会让Glide重新下载并覆盖原有缓存
            File file = Glide.with(context)
                .asFile()
                .load(new File(filePath))
                .diskCacheStrategy(DiskCacheStrategy.NONE)  // 跳过磁盘缓存
                .skipMemoryCache(true)                      // 跳过内存缓存
                .submit(Target.SIZE_ORIGINAL, Target.SIZE_ORIGINAL)
                .get();
            
            if (file != null && file.exists()) {
                Log.d(TAG, "缓存跳过加载完成: " + file.getAbsolutePath());
            }
            
        } catch (Exception e) {
            Log.e(TAG, "跳过缓存加载失败: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }
    
    /**
     * 清理所有缓存（备用方案）
     */
    private static void clearAllCache(Context context) {
        try {
            // 在主线程清理内存缓存
            new android.os.Handler(context.getMainLooper()).post(() -> {
                Glide.get(context).clearMemory();
            });
            
            // 在后台线程清理磁盘缓存
            Glide.get(context).clearDiskCache();
            
            Log.d(TAG, "所有缓存清理完成");
            
        } catch (Exception e) {
            Log.e(TAG, "清理所有缓存失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取缓存大小信息
     */
    public static String getCacheSizeInfo(Context context) {
        try {
            File cacheDir = Glide.getPhotoCacheDir(context);
            if (cacheDir != null && cacheDir.exists()) {
                long size = getFolderSize(cacheDir);
                return formatFileSize(size);
            }
        } catch (Exception e) {
            Log.e(TAG, "获取缓存大小失败: " + e.getMessage());
        }
        return "未知";
    }
    
    /**
     * 计算文件夹大小
     */
    private static long getFolderSize(File folder) {
        long size = 0;
        if (folder != null && folder.exists()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        size += file.length();
                    } else if (file.isDirectory()) {
                        size += getFolderSize(file);
                    }
                }
            }
        }
        return size;
    }
    
    /**
     * 格式化文件大小
     */
    private static String formatFileSize(long size) {
        if (size <= 0) return "0 B";
        
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));
        
        return String.format("%.1f %s", size / Math.pow(1024, digitGroups), units[digitGroups]);
    }
}