package com.android.launcher3.wallpaper;

import android.content.Context;
import android.util.Log;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.cache.DiskCache;
import com.bumptech.glide.load.engine.cache.MemoryCache;
import java.lang.reflect.Field;

public class CacheTestUtil {
    private static final String TAG = "CacheTestUtil";
    
    /**
     * 检查Glide缓存系统是否可用
     */
    public static void checkGlideCacheSystem(Context context) {
        try {
//            Glide glide = Glide.get(context);
//
//            // 检查MemoryCache
//            MemoryCache memoryCache = glide.getMemoryCache();
//            Log.d(TAG, "MemoryCache可用: " + (memoryCache != null));
//            if (memoryCache != null) {
//                Log.d(TAG, "当前内存缓存大小: " + memoryCache.getCurrentSize() + " / " + memoryCache.getMaxSize());
//            }
//
//            // 检查DiskCache
//            DiskCache diskCache = glide.getDiskCache();
//            Log.d(TAG, "DiskCache可用: " + (diskCache != null));
//
//            // 使用反射获取更多缓存信息
//            printCacheInfoViaReflection(glide);
            
        } catch (Exception e) {
            Log.e(TAG, "检查Glide缓存系统失败: " + e.getMessage());
        }
    }
    
    /**
     * 使用反射获取详细的缓存信息
     */
    private static void printCacheInfoViaReflection(Glide glide) {
        try {
            // 获取Glide的内部Engine对象
            Field engineField = Glide.class.getDeclaredField("engine");
            engineField.setAccessible(true);
            Object engine = engineField.get(glide);
            
            if (engine != null) {
                Log.d(TAG, "Glide Engine: " + engine.getClass().getSimpleName());
                
                // 获取内存缓存
                Field memoryCacheField = engine.getClass().getDeclaredField("memoryCache");
                memoryCacheField.setAccessible(true);
                Object memoryCache = memoryCacheField.get(engine);
                Log.d(TAG, "Engine MemoryCache: " + (memoryCache != null));
                
                // 获取磁盘缓存提供者
                Field diskCacheProviderField = engine.getClass().getDeclaredField("diskCacheProvider");
                diskCacheProviderField.setAccessible(true);
                Object diskCacheProvider = diskCacheProviderField.get(engine);
                Log.d(TAG, "Engine DiskCacheProvider: " + (diskCacheProvider != null));
            }
            
        } catch (Exception e) {
            Log.e(TAG, "反射获取缓存信息失败: " + e.getMessage());
        }
    }
}