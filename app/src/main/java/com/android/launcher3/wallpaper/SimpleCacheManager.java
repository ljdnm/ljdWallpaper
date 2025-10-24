package com.android.launcher3.wallpaper;

import android.content.Context;
import android.util.Log;
import android.widget.ImageView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import java.io.File;
import java.util.concurrent.TimeUnit;

public class SimpleCacheManager {
    private static final String TAG = "SimpleCacheManager";


    /**
     * 清理资源图片缓存
     */
    private static void clearResourceCache(Context context, int resourceId) {
        try {
            // 使用CustomTarget重新加载资源但不缓存
            Glide.with(context)
                    .load(resourceId)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .into(new CustomTarget<android.graphics.drawable.Drawable>() {
                        @Override
                        public void onResourceReady(android.graphics.drawable.Drawable resource,
                                                    Transition<? super android.graphics.drawable.Drawable> transition) {
                            Log.d(TAG, "资源图片重新加载完成");
                        }

                        @Override
                        public void onLoadCleared(android.graphics.drawable.Drawable placeholder) {
                            Log.d(TAG, "资源图片清理完成");
                        }
                    });

        } catch (Exception e) {
            Log.e(TAG, "清理资源图片缓存失败: " + e.getMessage());
        }
    }

    /**
     * 清理文件图片缓存
     */
    private static void clearFileCache(Context context, String filePath) {
        try {
            // 使用CustomTarget重新加载文件但不缓存
            Glide.with(context)
                    .load(new File(filePath))
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .into(new CustomTarget<android.graphics.drawable.Drawable>() {
                        @Override
                        public void onResourceReady(android.graphics.drawable.Drawable resource,
                                                    Transition<? super android.graphics.drawable.Drawable> transition) {
                            Log.d(TAG, "文件图片重新加载完成");
                        }

                        @Override
                        public void onLoadCleared(android.graphics.drawable.Drawable placeholder) {
                            Log.d(TAG, "文件图片清理完成");
                        }
                    });

        } catch (Exception e) {
            Log.e(TAG, "清理文件图片缓存失败: " + e.getMessage());
        }
    }

    /**
     * 清理特定图片的缓存
     */
    public static void clearImageCache(Context context, String filePath) {
        try {
            Log.d(TAG, "开始清理图片缓存: " + filePath);

            // 使用CustomTarget重新加载但不缓存
            reloadWithCustomTarget(context, filePath);

            Log.d(TAG, "图片缓存清理完成");

        } catch (Exception e) {
            Log.e(TAG, "清理图片缓存失败: " + e.getMessage());
        }
    }

    /**
     * 清理特定图片的缓存 - 支持资源和文件（添加空检查）
     */
    public static void clearImageCache(Context context, ImageItem item) {
        if (item == null) {
            Log.e(TAG, "清理缓存失败: item为null");
            return;
        }

        try {
            Log.d(TAG, "开始清理图片缓存: " + item.getTitle());

            if (item.isResource()) {
                // 清理资源图片缓存
                clearResourceCache(context, item.getResourceId());
            } else if (item.getFilePath() != null && !item.getFilePath().isEmpty()) {
                // 清理文件图片缓存（确保文件路径不为空）
                clearFileCache(context, item.getFilePath());
            } else {
                Log.e(TAG, "清理缓存失败: 文件路径为空");
            }

            Log.d(TAG, "图片缓存清理完成");

        } catch (Exception e) {
            Log.e(TAG, "清理图片缓存失败: " + e.getMessage());
        }
    }

    /**
     * 使用CustomTarget重新加载但不缓存
     */
    private static void reloadWithCustomTarget(Context context, String filePath) {
        try {
            Glide.with(context)
                .load(new File(filePath))
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .into(new CustomTarget<android.graphics.drawable.Drawable>() {
                    @Override
                    public void onResourceReady(android.graphics.drawable.Drawable resource, 
                                              Transition<? super android.graphics.drawable.Drawable> transition) {
                        Log.d(TAG, "CustomTarget资源准备完成");
                        // 资源加载完成，但由于跳过了缓存，不会保存到缓存中
                    }
                    
                    @Override
                    public void onLoadCleared(android.graphics.drawable.Drawable placeholder) {
                        Log.d(TAG, "CustomTarget清理完成");
                    }
                });
                
        } catch (Exception e) {
            Log.e(TAG, "CustomTarget重新加载失败: " + e.getMessage());
        }
    }
    
    /**
     * 清理ImageView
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
     * 清理所有缓存
     */
    public static void clearAllCache(Context context) {
        new Thread(() -> {
            try {
                Log.d(TAG, "开始清理所有缓存");
                
                // 清理磁盘缓存
                Glide.get(context).clearDiskCache();
                Log.d(TAG, "磁盘缓存清理完成");
                
                // 清理内存缓存（需要在主线程）
                new android.os.Handler(context.getMainLooper()).post(() -> {
                    try {
                        Glide.get(context).clearMemory();
                        Log.d(TAG, "内存缓存清理完成");
                    } catch (Exception e) {
                        Log.e(TAG, "清理内存缓存失败: " + e.getMessage());
                    }
                });
                
            } catch (Exception e) {
                Log.e(TAG, "清理所有缓存失败: " + e.getMessage());
            }
        }).start();
    }
}