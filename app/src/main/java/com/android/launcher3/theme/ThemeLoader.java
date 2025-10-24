package com.android.launcher3.theme;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.util.Log;
import android.util.LruCache;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ThemeLoader {
//    private ExecutorService mLoadExecutor = Executors.newFixedThreadPool(2);
//    private LruCache<String, Bitmap> mBitmapCache;
//
//    // 异步加载主题
//    public void loadThemeAsync(String themePath, ThemeLoadCallback callback) {
//        mLoadExecutor.execute(() -> {
//            ThemeConfig theme = loadThemeFromFile(themePath);
//            preloadCriticalResources(theme);
//            MainThread.post(() -> callback.onLoadComplete(theme));
//        });
//    }
//
//    // 预加载关键资源
//    private void preloadCriticalResources(ThemeConfig theme) {
//        // 预加载常用图标、颜色等
//        preloadIcons(theme);
//        preloadColors(theme);
//        preloadConfigs(theme);
//    }
//
//    // 按需加载非关键资源
//    public <T> T getResource(String key, Class<T> type) {
//        if (mBitmapCache.get(key) != null) {
//            return (T) mBitmapCache.get(key);
//        }
//        return loadResourceAsync(key, type);
//    }
private ExecutorService mLoadExecutor = Executors.newFixedThreadPool(2);
    private LruCache<String, Bitmap> mBitmapCache;
    private LruCache<String, Object> mResourceCache;
    private Map<String, List<ResourceLoadCallback>> mPendingRequests = new ConcurrentHashMap<>();

    public ThemeLoader() {
        int maxMemory = (int) (Runtime.getRuntime().maxMemory() / 1024);
        int cacheSize = maxMemory / 8; // 使用1/8的内存作为缓存
        mBitmapCache = new LruCache<String, Bitmap>(cacheSize) {
            @Override
            protected int sizeOf(String key, Bitmap bitmap) {
                return bitmap.getByteCount() / 1024;
            }
        };
        mResourceCache = new LruCache<String, Object>(cacheSize);
    }

    // 完整的异步资源加载方法
    public <T> void loadResourceAsync(String resourceKey, Class<T> type, ResourceLoadCallback<T> callback) {
        // 1. 首先检查内存缓存
        Object cached = mResourceCache.get(resourceKey);
        if (cached != null && type.isInstance(cached)) {
            callback.onLoadComplete(type.cast(cached));
            return;
        }

        // 2. 检查是否有相同的请求正在进行中
        synchronized (mPendingRequests) {
            if (mPendingRequests.containsKey(resourceKey)) {
                // 如果已经有相同的请求，只添加回调
                mPendingRequests.get(resourceKey).add(callback);
                return;
            } else {
                // 创建新的请求列表
                List<ResourceLoadCallback> callbacks = new ArrayList<>();
                callbacks.add(callback);
                mPendingRequests.put(resourceKey, callbacks);
            }
        }

        // 3. 异步加载资源
        mLoadExecutor.execute(() -> {
            try {
                T resource = loadResourceFromDisk(resourceKey, type);

                // 缓存结果
                if (resource != null) {
                    mResourceCache.put(resourceKey, resource);
                    if (resource instanceof Bitmap) {
                        mBitmapCache.put(resourceKey, (Bitmap) resource);
                    }
                }

                // 通知所有等待该资源的回调
                synchronized (mPendingRequests) {
                    List<ResourceLoadCallback> callbacks = mPendingRequests.get(resourceKey);
                    if (callbacks != null) {
                        for (ResourceLoadCallback cb : callbacks) {
                            MainThread.post(() -> cb.onLoadComplete(resource));
                        }
                        mPendingRequests.remove(resourceKey);
                    }
                }

            } catch (Exception e) {
                // 处理加载失败
                synchronized (mPendingRequests) {
                    List<ResourceLoadCallback> callbacks = mPendingRequests.get(resourceKey);
                    if (callbacks != null) {
                        for (ResourceLoadCallback cb : callbacks) {
                            MainThread.post(() -> cb.onLoadFailed(e));
                        }
                        mPendingRequests.remove(resourceKey);
                    }
                }
            }
        });
    }

    // 从磁盘加载资源的具体实现
    private <T> T loadResourceFromDisk(String resourceKey, Class<T> type) {
        ThemeConfig currentTheme = ThemeManager.getInstance().getCurrentTheme();
        if (currentTheme == null) {
            return null;
        }

        String filePath = currentTheme.getResourcePath(resourceKey);
        if (filePath == null || !new File(filePath).exists()) {
            return null;
        }

        try {
            if (type == Bitmap.class) {
                // 加载图片资源
                Bitmap bitmap = loadOptimizedBitmap(filePath);
                return type.cast(bitmap);
            } else if (type == String.class) {
                // 加载文本资源（如颜色值、配置等）
                String content = readFileContent(filePath);
                return type.cast(content);
            } else if (type == ColorStateList.class) {
                // 加载颜色资源
                String colorValue = readFileContent(filePath);
                int color = Color.parseColor(colorValue);
                ColorStateList colorStateList = ColorStateList.valueOf(color);
                return type.cast(colorStateList);
            } else if (type == JSONObject.class) {
                // 加载JSON配置
                String jsonContent = readFileContent(filePath);
                JSONObject jsonObject = new JSONObject(jsonContent);
                return type.cast(jsonObject);
            }
        } catch (Exception e) {
            Log.e("ThemeLoader", "加载资源失败: " + resourceKey, e);
        }

        return null;
    }

    // 优化图片加载
    private Bitmap loadOptimizedBitmap(String filePath) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(filePath, options);

        // 根据实际显示需求计算采样率
        int reqWidth = 500; // 根据实际需求调整
        int reqHeight = 500;
        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight);

        options.inJustDecodeBounds = false;
        options.inPreferredConfig = Bitmap.Config.RGB_565; // 减少内存占用
        options.inPurgeable = true; // 允许系统在需要时回收
        options.inInputShareable = true;

        return BitmapFactory.decodeFile(filePath, options);
    }

    // 计算图片采样率
    private int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;

            while ((halfHeight / inSampleSize) >= reqHeight
                    && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }

        return inSampleSize;
    }

    // 读取文件内容
    private String readFileContent(String filePath) {
        try (FileInputStream fis = new FileInputStream(filePath);
             InputStreamReader isr = new InputStreamReader(fis);
             BufferedReader br = new BufferedReader(isr)) {

            StringBuilder content = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                content.append(line);
            }
            return content.toString();
        } catch (IOException e) {
            Log.e("ThemeLoader", "读取文件失败: " + filePath, e);
            return null;
        }
    }

    // 同步获取资源（如果已缓存）
    public <T> T getResourceIfCached(String resourceKey, Class<T> type) {
        Object cached = mResourceCache.get(resourceKey);
        if (cached != null && type.isInstance(cached)) {
            return type.cast(cached);
        }
        return null;
    }

    // 清理缓存
    public void clearCache() {
        mBitmapCache.evictAll();
        mResourceCache.evictAll();
        mPendingRequests.clear();
    }

    // 预加载关键资源
    public void preloadCriticalResources(List<String> criticalResources) {
        for (String resourceKey : criticalResources) {
            loadResourceAsync(resourceKey, Object.class, new ResourceLoadCallback<Object>() {
                @Override
                public void onLoadComplete(Object result) {
                    // 预加载完成，不执行特殊操作
                }

                @Override
                public void onLoadFailed(Exception e) {
                    // 预加载失败，记录日志但不影响主流程
                    Log.w("ThemeLoader", "预加载资源失败: " + resourceKey);
                }
            });
        }
    }

    // 资源加载回调接口
    public interface ResourceLoadCallback<T> {
        void onLoadComplete(T result);
        void onLoadFailed(Exception e);
    }
}