package com.android.launcher3.theme;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.util.Log;
import android.util.LruCache;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class ThemeResourceManager {
    private static volatile ThemeResourceManager instance;
    private Context mContext;
    private DiskLruCache mDiskCache;
    private String  TAG = "ThemeResourceManager";

    // 磁盘缓存配置
    private static final long DISK_CACHE_SIZE = 100 * 1024 * 1024; // 100MB
    private static final String DISK_CACHE_DIR = "theme_cache";

    private ThemeResourceManager(Context context) {
        mContext = context.getApplicationContext();
        initializeDiskCache();
        initializeMemoryCache();
    }

    public static ThemeResourceManager getInstance(Context context) {
        if (instance == null) {
            synchronized (ThemeResourceManager.class) {
                if (instance == null) {
                    instance = new ThemeResourceManager(context);
                }
            }
        }
        return instance;
    }

    public static ThemeResourceManager getInstance() {
        if (instance == null) {
            throw new IllegalStateException("ThemeResourceManager未初始化，请先调用getInstance(Context)");
        }
        return instance;
    }

    public static void initialize(Context context) {
        getInstance(context);
    }

    // 成员变量定义
    private LruCache<String, Bitmap> mBitmapCache;



    /**
     * 初始化内存缓存
     */
    private void initializeMemoryCache() {
        // 获取最大可用内存（单位：KB）
        final int maxMemory = (int) (Runtime.getRuntime().maxMemory() / 1024);
        // 使用1/8的内存作为缓存
        final int cacheSize = maxMemory / 8;

        mBitmapCache = new LruCache<String, Bitmap>(cacheSize) {
            @Override
            protected int sizeOf(String key, Bitmap bitmap) {
                // 返回bitmap占用的内存大小（单位：KB）
                return bitmap.getByteCount() / 1024;
            }

            @Override
            protected void entryRemoved(boolean evicted, String key, Bitmap oldValue, Bitmap newValue) {
                // 当bitmap被移除时，可以在这里进行资源回收
                if (evicted && oldValue != null && !oldValue.isRecycled()) {
                    Log.d(TAG, "从内存缓存移除: " + key);
                    // 注意：不要在这里回收bitmap，因为可能还在使用中
                }
            }
        };

        Log.i(TAG, "内存缓存初始化完成，大小: " + cacheSize + "KB");
    }

    /**
     * 获取内存缓存信息
     */
    public String getMemoryCacheInfo() {
        if (mBitmapCache == null) {
            return "内存缓存未初始化";
        }

        int maxSize = mBitmapCache.maxSize();
        int currentSize = mBitmapCache.size();
        int hitCount = mBitmapCache.hitCount();
        int missCount = mBitmapCache.missCount();
        int putCount = mBitmapCache.putCount();

        double hitRate = (hitCount + missCount) > 0 ?
                (double) hitCount / (hitCount + missCount) * 100 : 0;

        return String.format("内存缓存: %d/%dKB, 命中率: %.1f%%, 命中: %d, 未命中: %d, 写入: %d",
                currentSize, maxSize, hitRate, hitCount, missCount, putCount);
    }

    /**
     * 预加载资源到内存缓存
     */
    public void preloadToMemoryCache(String path, int reqWidth, int reqHeight) {
        if (path == null || path.isEmpty()) {
            return;
        }

        String key = generateKey(path, reqWidth, reqHeight);

        // 如果已经在缓存中，跳过
        if (mBitmapCache.get(key) != null) {
            return;
        }

        // 异步预加载
        new Thread(() -> {
            Bitmap bitmap = loadOptimizedBitmap(path, reqWidth, reqHeight);
            if (bitmap != null) {
                mBitmapCache.put(key, bitmap);
                Log.d(TAG, "预加载资源到内存缓存: " + key);
            }
        }).start();
    }

    /**
     * 从内存缓存移除指定资源
     */
    public void removeFromMemoryCache(String path, int reqWidth, int reqHeight) {
        String key = generateKey(path, reqWidth, reqHeight);
        Bitmap bitmap = mBitmapCache.remove(key);
        if (bitmap != null && !bitmap.isRecycled()) {
            Log.d(TAG, "从内存缓存移除: " + key);
        }
    }

    /**
     * 检查资源是否在内存缓存中
     */
    public boolean isInMemoryCache(String path, int reqWidth, int reqHeight) {
        String key = generateKey(path, reqWidth, reqHeight);
        return mBitmapCache.get(key) != null;
    }
    /**
     * 初始化磁盘缓存
     */
    private void initializeDiskCache() {
        try {
            File cacheDir = getDiskCacheDir(mContext, DISK_CACHE_DIR);
            if (!cacheDir.exists()) {
                cacheDir.mkdirs();
            }

            mDiskCache = DiskLruCache.open(cacheDir, getAppVersionCode(mContext), 1, DISK_CACHE_SIZE);
            Log.i(TAG, "磁盘缓存初始化完成: " + cacheDir.getAbsolutePath());

        } catch (IOException e) {
            Log.e(TAG, "初始化磁盘缓存失败", e);
            mDiskCache = null;
        }
    }

    /**
     * 获取磁盘缓存目录
     */
    private File getDiskCacheDir(Context context, String uniqueName) {
        // 优先使用外部缓存目录
        File cacheDir = context.getExternalCacheDir();
        if (cacheDir == null) {
            // 外部存储不可用，使用内部缓存
            cacheDir = context.getCacheDir();
        }

        return new File(cacheDir, uniqueName);
    }

    /**
     * 获取应用版本码（用于磁盘缓存版本控制）
     */
    private int getAppVersionCode(Context context) {
        try {
            PackageInfo packageInfo = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return packageInfo.versionCode;
        } catch (PackageManager.NameNotFoundException e) {
            return 1;
        }
    }

    /**
     * 清理缓存
     */
    public void clearCache() {
        // 清理内存缓存
        mBitmapCache.evictAll();

        // 清理磁盘缓存
        if (mDiskCache != null) {
            try {
                mDiskCache.delete();
                initializeDiskCache(); // 重新初始化
            } catch (IOException e) {
                Log.e(TAG, "清理磁盘缓存失败", e);
            }
        }
    }

    /**
     * 获取缓存大小
     */
    public long getCacheSize() {
        long size = 0;

        // 内存缓存大小
        size += mBitmapCache.size();

        // 磁盘缓存大小
        if (mDiskCache != null && mDiskCache.getDirectory().exists()) {
            File[] files = mDiskCache.getDirectory().listFiles();
            if (files != null) {
                for (File file : files) {
                    size += file.length();
                }
            }
        }

        return size;
    }


    /**
     * 生成资源缓存键
     */
    private String generateKey(String path, int reqWidth, int reqHeight) {
        if (path == null) {
            return "null";
        }

        // 使用MD5生成唯一键，避免路径过长
        String baseKey = path + "_" + reqWidth + "x" + reqHeight;
        return md5(baseKey);
    }

    /**
     * 计算图片采样率
     */
    private int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        if (options == null || reqWidth <= 0 || reqHeight <= 0) {
            return 1;
        }

        // 原始图片的宽高
        final int width = options.outWidth;
        final int height = options.outHeight;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;

            // 计算最大的inSampleSize值，该值应该是2的幂
            while ((halfHeight / inSampleSize) >= reqHeight
                    && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }

        // 确保采样率至少为1
        inSampleSize = Math.max(1, inSampleSize);

        Log.v(TAG, String.format("图片采样率计算: 原始尺寸=%dx%d, 目标尺寸=%dx%d, 采样率=%d",
                width, height, reqWidth, reqHeight, inSampleSize));

        return inSampleSize;
    }

    /**
     * 计算合适的图片尺寸（考虑内存限制）
     */
    private int[] calculateOptimalSize(BitmapFactory.Options options, int maxWidth, int maxHeight) {
        if (options == null) {
            return new int[]{maxWidth, maxHeight};
        }

        int width = options.outWidth;
        int height = options.outHeight;

        // 如果图片尺寸小于最大限制，使用原尺寸
        if (width <= maxWidth && height <= maxHeight) {
            return new int[]{width, height};
        }

        // 计算缩放比例
        float widthRatio = (float) width / maxWidth;
        float heightRatio = (float) height / maxHeight;

        // 使用较大的缩放比例，确保图片完全在限制范围内
        float scaleRatio = Math.max(widthRatio, heightRatio);

        int scaledWidth = (int) (width / scaleRatio);
        int scaledHeight = (int) (height / scaleRatio);

        // 确保尺寸是2的倍数，便于采样率计算
        scaledWidth = (scaledWidth / 2) * 2;
        scaledHeight = (scaledHeight / 2) * 2;

        Log.v(TAG, String.format("优化尺寸计算: 原始=%dx%d, 优化后=%dx%d, 缩放比例=%.2f",
                width, height, scaledWidth, scaledHeight, scaleRatio));

        return new int[]{scaledWidth, scaledHeight};
    }

    /**
     * 生成MD5哈希值
     */
    private String md5(String input) {
        if (input == null || input.isEmpty()) {
            return "null";
        }

        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hashBytes = md.digest(input.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {
            Log.e(TAG, "MD5算法不可用", e);
            // 回退方案：使用哈希码
            return String.valueOf(input.hashCode());
        }
    }

    /**
     * 智能获取主题图片（完整实现）
     */
    public Bitmap getThemeBitmap(String path, int reqWidth, int reqHeight) {
        if (path == null || path.isEmpty()) {
            Log.w(TAG, "图片路径为空");
            return null;
        }

        File imageFile = new File(path);
        if (!imageFile.exists()) {
            Log.w(TAG, "图片文件不存在: " + path);
            return null;
        }

        String key = generateKey(path, reqWidth, reqHeight);

        // 1. 首先检查内存缓存
        Bitmap bitmap = mBitmapCache.get(key);
        if (bitmap != null && !bitmap.isRecycled()) {
            Log.v(TAG, "从内存缓存获取图片: " + key);
            return bitmap;
        }

        // 2. 检查磁盘缓存
        bitmap = loadFromDiskCache(key);
        if (bitmap != null && !bitmap.isRecycled()) {
            Log.v(TAG, "从磁盘缓存获取图片: " + key);
            // 放回内存缓存
            mBitmapCache.put(key, bitmap);
            return bitmap;
        }

        // 3. 从文件加载并优化
        long startTime = System.currentTimeMillis();
        bitmap = loadOptimizedBitmap(path, reqWidth, reqHeight);

        if (bitmap != null) {
            long loadTime = System.currentTimeMillis() - startTime;
            Log.d(TAG, String.format("图片加载完成: %s, 尺寸=%dx%d, 耗时=%dms",
                    path, bitmap.getWidth(), bitmap.getHeight(), loadTime));

            // 缓存到内存
            mBitmapCache.put(key, bitmap);

            // 异步缓存到磁盘
            saveToDiskCacheAsync(key, bitmap);

            // 跟踪性能
            ThemePerformanceMonitor.getInstance().trackResourceLoad("bitmap_" + key, loadTime);
        } else {
            Log.e(TAG, "图片加载失败: " + path);
        }

        return bitmap;
    }

    /**
     * 加载优化后的图片
     */
    private Bitmap loadOptimizedBitmap(String path, int reqWidth, int reqHeight) {
        BitmapFactory.Options options = new BitmapFactory.Options();

        // 第一步：只读取图片尺寸
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);

        // 检查图片是否可读
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            Log.e(TAG, "无效的图片尺寸: " + path);
            return null;
        }

        // 计算合适的尺寸（考虑内存限制）
        int[] optimalSize = calculateOptimalSize(options, reqWidth, reqHeight);
        int targetWidth = optimalSize[0];
        int targetHeight = optimalSize[1];

        // 计算采样率
        options.inSampleSize = calculateInSampleSize(options, targetWidth, targetHeight);

        // 第二步：实际解码图片
        options.inJustDecodeBounds = false;
        options.inPreferredConfig = Bitmap.Config.RGB_565; // 减少内存占用
        options.inPurgeable = true; // 允许系统在需要时回收
        options.inInputShareable = true;
        options.inDither = true; // 启用抖动，提高RGB_565质量

        Bitmap bitmap = null;
        try {
            bitmap = BitmapFactory.decodeFile(path, options);

            // 如果采样后尺寸仍然过大，进行缩放
            if (bitmap != null && (bitmap.getWidth() > targetWidth || bitmap.getHeight() > targetHeight)) {
                Bitmap scaledBitmap = scaleBitmap(bitmap, targetWidth, targetHeight);
                if (scaledBitmap != bitmap) {
                    bitmap.recycle(); // 回收原始bitmap
                    bitmap = scaledBitmap;
                }
            }

        } catch (OutOfMemoryError e) {
            Log.e(TAG, "内存不足，无法加载图片: " + path, e);
            // 尝试更激进的采样率
            return loadWithAggressiveSampling(path, reqWidth, reqHeight);
        } catch (Exception e) {
            Log.e(TAG, "解码图片失败: " + path, e);
        }

        return bitmap;
    }

    /**
     * 使用更激进的采样率加载图片（内存不足时使用）
     */
    private Bitmap loadWithAggressiveSampling(String path, int reqWidth, int reqHeight) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);

        // 使用更大的采样率
        int sampleSize = calculateInSampleSize(options, reqWidth, reqHeight) * 2;
        options.inSampleSize = sampleSize;

        options.inJustDecodeBounds = false;
        options.inPreferredConfig = Bitmap.Config.RGB_565;

        try {
            return BitmapFactory.decodeFile(path, options);
        } catch (OutOfMemoryError e) {
            Log.e(TAG, "即使使用激进采样仍内存不足: " + path);
            return null;
        }
    }

    /**
     * 缩放Bitmap到指定尺寸
     */
    private Bitmap scaleBitmap(Bitmap bitmap, int targetWidth, int targetHeight) {
        if (bitmap == null) {
            return null;
        }

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        // 计算缩放矩阵
        float scaleX = (float) targetWidth / width;
        float scaleY = (float) targetHeight / height;
        float scale = Math.min(scaleX, scaleY);

        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);

        try {
            Bitmap scaledBitmap = Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true);
            Log.v(TAG, String.format("图片缩放: %dx%d -> %dx%d",
                    width, height, scaledBitmap.getWidth(), scaledBitmap.getHeight()));
            return scaledBitmap;
        } catch (OutOfMemoryError e) {
            Log.e(TAG, "缩放图片时内存不足");
            return bitmap; // 返回原始bitmap
        }
    }

    /**
     * 从磁盘缓存加载
     */
    private Bitmap loadFromDiskCache(String key) {
        if (mDiskCache == null) {
            return null;
        }

        try {
            DiskLruCache.Snapshot snapshot = mDiskCache.get(key);
            if (snapshot != null) {
                InputStream inputStream = snapshot.getInputStream(0);
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                snapshot.close();
                return bitmap;
            }
        } catch (IOException e) {
            Log.e(TAG, "从磁盘缓存加载失败: " + key, e);
        }

        return null;
    }

    /**
     * 异步保存到磁盘缓存
     */
    private void saveToDiskCacheAsync(final String key, final Bitmap bitmap) {
        if (mDiskCache == null) {
            return;
        }

        // 在后台线程执行磁盘缓存
        new Thread(() -> {
            try {
                DiskLruCache.Editor editor = mDiskCache.edit(key);
                if (editor != null) {
                    OutputStream outputStream = editor.newOutputStream(0);
                    boolean success = bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream);
                    outputStream.close();

                    if (success) {
                        editor.commit();
                        Log.v(TAG, "图片保存到磁盘缓存: " + key);
                    } else {
                        editor.abort();
                        Log.w(TAG, "图片压缩失败，未保存到磁盘: " + key);
                    }
                }
            } catch (IOException e) {
                Log.e(TAG, "保存到磁盘缓存失败: " + key, e);
            }
        }).start();
    }
//    private static final int MAX_MEMORY_CACHE = (int) (Runtime.getRuntime().maxMemory() / 8);
//    private LruCache<String, Bitmap> mMemoryCache;
//    private DiskLruCache mDiskCache;
//
//    public ThemeResourceManager() {
//        mMemoryCache = new LruCache<String, Bitmap>(MAX_MEMORY_CACHE) {
//            @Override
//            protected int sizeOf(String key, Bitmap value) {
//                return value.getByteCount();
//            }
//        };
//    }
//
//    public static ThemeResourceManager getInstance() {
//
//    }
//
//    // 智能资源获取
//    public Bitmap getThemeBitmap(String path, int reqWidth, int reqHeight) {
//        String key = generateKey(path, reqWidth, reqHeight);
//        Bitmap bitmap = mMemoryCache.get(key);
//
//        if (bitmap == null) {
//            bitmap = loadScaledBitmap(path, reqWidth, reqHeight);
//            if (bitmap != null) {
//                mMemoryCache.put(key, bitmap);
//            }
//        }
//        return bitmap;
//    }
//
//    // 图片尺寸优化
//    private Bitmap loadScaledBitmap(String path, int reqWidth, int reqHeight) {
//        BitmapFactory.Options options = new BitmapFactory.Options();
//        options.inJustDecodeBounds = true;
//        BitmapFactory.decodeFile(path, options);
//
//        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight);
//        options.inJustDecodeBounds = false;
//        options.inPreferredConfig = Bitmap.Config.RGB_565; // 减少内存占用
//
//        return BitmapFactory.decodeFile(path, options);
//    }
}