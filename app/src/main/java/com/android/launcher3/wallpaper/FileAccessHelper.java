package com.android.launcher3.wallpaper;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class FileAccessHelper {
    private static final String TAG = "FileAccessHelper";
    
    /**
     * 安全地创建File对象
     */
    public static File safeCreateFile(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return null;
        }
        
        try {
            File file = new File(filePath);
            return file.exists() ? file : null;
        } catch (Exception e) {
            Log.e(TAG, "创建File对象失败: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 获取图片文件列表（使用MediaStore，兼容Android 10+）
     */
    public static List<String> getImageFiles(Context context) {
        List<String> imagePaths = new ArrayList<>();
        
        if (!PermissionHelper.hasStoragePermissions(context)) {
            Log.e(TAG, "没有存储权限，无法获取图片文件");
            return imagePaths;
        }
        
        // 使用MediaStore查询（推荐方式）
        imagePaths.addAll(getImagesFromMediaStore(context));
        
        // 如果MediaStore没有找到，尝试传统方式
        if (imagePaths.isEmpty()) {
            imagePaths.addAll(getImagesFromTraditionalWay());
        }
        
        Log.d(TAG, "找到 " + imagePaths.size() + " 个图片文件");
        return imagePaths;
    }
    
    /**
     * 通过MediaStore获取图片
     */
    private static List<String> getImagesFromMediaStore(Context context) {
        List<String> imagePaths = new ArrayList<>();
        
        String[] projection = {MediaStore.Images.Media.DATA};
        String selection = MediaStore.Images.Media.DATA + " like ?";
        String[] selectionArgs = new String[]{"%/LionWallpaper/%"};
        String sortOrder = MediaStore.Images.Media.DATE_MODIFIED + " DESC";
        
        try (Cursor cursor = context.getContentResolver().query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder)) {
            
            if (cursor != null) {
                int columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
                while (cursor.moveToNext()) {
                    String filePath = cursor.getString(columnIndex);
                    if (filePath != null && new File(filePath).exists()) {
                        imagePaths.add(filePath);
                        Log.d(TAG, "通过MediaStore找到: " + filePath);
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "MediaStore查询失败: " + e.getMessage());
        }
        
        return imagePaths;
    }
    
    /**
     * 传统方式获取图片（Android 10以下）
     */
    private static List<String> getImagesFromTraditionalWay() {
        List<String> imagePaths = new ArrayList<>();
        
        try {
            // 尝试多个可能的目录
            String[] possiblePaths = {
                Environment.getExternalStorageDirectory() + "/LionWallpaper",
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES) + "/LionWallpaper",
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM) + "/LionWallpaper",
                "/sdcard/LionWallpaper",
                "/storage/emulated/0/LionWallpaper"
            };
            
            for (String path : possiblePaths) {
                File directory = new File(path);
                if (directory.exists() && directory.isDirectory()) {
                    File[] files = directory.listFiles((dir, name) -> {
                        String lowerName = name.toLowerCase();
                        return lowerName.endsWith(".jpg") || 
                               lowerName.endsWith(".jpeg") || 
                               lowerName.endsWith(".png") || 
                               lowerName.endsWith(".pag");
                    });
                    
                    if (files != null) {
                        for (File file : files) {
                            imagePaths.add(file.getAbsolutePath());
                            Log.d(TAG, "传统方式找到: " + file.getAbsolutePath());
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "传统方式获取文件失败: " + e.getMessage());
        }
        
        return imagePaths;
    }
    
    /**
     * 检查文件是否存在且可读
     */
    public static boolean isFileAccessible(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return false;
        }
        
        try {
            File file = new File(filePath);
            return file.exists() && file.canRead();
        } catch (Exception e) {
            Log.e(TAG, "检查文件可访问性失败: " + e.getMessage());
            return false;
        }
    }
}