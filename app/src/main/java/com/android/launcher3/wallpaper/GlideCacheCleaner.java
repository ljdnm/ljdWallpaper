package com.android.launcher3.wallpaper;

import android.content.Context;
import android.util.Log;
import android.widget.ImageView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class GlideCacheCleaner {
    private static final String TAG = "GlideCacheCleaner";
    
    /**
     * 清理单张图片的Glide缓存 - 正确的方法
     */
    public static void clearSingleImageCache(Context context, String filePath) {
        try {
            Log.d(TAG, "开始清理图片缓存: " + new File(filePath).getName());
            
            // 方法1: 通过重新加载跳过缓存（主要方法）
            clearCacheByReload(context, filePath);
            
            // 方法2: 使用CustomTarget清理
            clearWithCustomTarget(context, filePath);
            
            Log.d(TAG, "图片缓存清理完成: " + filePath);
            
        } catch (Exception e) {
            Log.e(TAG, "清理缓存失败: " + e.getMessage());
            clearAllCache(context);
        }
    }
    
    /**
     * 方法1: 通过重新加载跳过缓存
     */
    private static void clearCacheByReload(Context context, String filePath) {
        new Thread(() -> {
            try {
                File file = new File(filePath);
                
                // 使用submit()获取文件，跳过所有缓存
                Glide.with(context)
                        .asFile()
                        .load(file)
                        .diskCacheStrategy(DiskCacheStrategy.NONE)
                        .skipMemoryCache(true)
                        .submit()
                        .get(5, TimeUnit.SECONDS);
                
                Log.d(TAG, "重新加载文件完成");
                
            } catch (Exception e) {
                Log.e(TAG, "重新加载文件失败: " + e.getMessage());
            }
        }).start();
    }
    
    /**
     * 方法2: 使用CustomTarget清理
     */
    private static void clearWithCustomTarget(Context context, String filePath) {
        try {
            Glide.with(context)
                .asFile()
                .load(new File(filePath))
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .into(new CustomTarget<File>() {
                    @Override
                    public void onResourceReady(File resource, Transition<? super File> transition) {
                        Log.d(TAG, "CustomTarget加载完成，资源: " + resource.getAbsolutePath());
                    }
                    
                    @Override
                    public void onLoadCleared(android.graphics.drawable.Drawable placeholder) {
                        Log.d(TAG, "CustomTarget清理完成");
                    }
                    
                    @Override
                    public void onLoadFailed(android.graphics.drawable.Drawable errorDrawable) {
                        Log.d(TAG, "CustomTarget加载失败");
                    }
                });
                
        } catch (Exception e) {
            Log.e(TAG, "CustomTarget清理失败: " + e.getMessage());
        }
    }
    
    /**
     * 清理ImageView中的图片
     */
    public static void clearImageView(ImageView imageView) {
        try {
            Glide.with(imageView.getContext()).clear(imageView);
            Log.d(TAG, "ImageView清理完成");
        } catch (Exception e) {
            Log.e(TAG, "清理ImageView失败: " + e.getMessage());
        }
    }
    
    /**
     * 清理所有Glide缓存
     */
    public static void clearAllCache(Context context) {
        try {
            Log.d(TAG, "开始清理所有Glide缓存");
            
            // 在主线程清理内存缓存
            new android.os.Handler(context.getMainLooper()).post(() -> {
                try {
                    Glide.get(context).clearMemory();
                    Log.d(TAG, "内存缓存清理完成");
                } catch (Exception e) {
                    Log.e(TAG, "清理内存缓存失败: " + e.getMessage());
                }
            });
            
            // 在后台线程清理磁盘缓存
            new Thread(() -> {
                try {
                    Glide.get(context).clearDiskCache();
                    Log.d(TAG, "磁盘缓存清理完成");
                } catch (Exception e) {
                    Log.e(TAG, "清理磁盘缓存失败: " + e.getMessage());
                }
            }).start();
            
        } catch (Exception e) {
            Log.e(TAG, "清理所有缓存失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取缓存目录信息
     */
    public static String getCacheInfo(Context context) {
        try {
            File cacheDir = Glide.getPhotoCacheDir(context);
            if (cacheDir != null && cacheDir.exists()) {
                long size = getFolderSize(cacheDir);
                int fileCount = countFiles(cacheDir);
                return String.format("缓存大小: %s, 文件数: %d", formatFileSize(size), fileCount);
            }
        } catch (Exception e) {
            Log.e(TAG, "获取缓存信息失败: " + e.getMessage());
        }
        return "无法获取缓存信息";
    }
    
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
    
    private static int countFiles(File folder) {
        int count = 0;
        if (folder != null && folder.exists()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        count++;
                    } else if (file.isDirectory()) {
                        count += countFiles(file);
                    }
                }
            }
        }
        return count;
    }
    
    private static String formatFileSize(long size) {
        if (size <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));
        return String.format("%.1f %s", size / Math.pow(1024, digitGroups), units[digitGroups]);
    }
}