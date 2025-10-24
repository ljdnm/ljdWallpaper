package com.android.launcher3.wallpaper;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.io.File;

public class PermissionHelper {
    static final int STORAGE_PERMISSION_REQUEST_CODE = 1001;
    
    // 存储权限数组
    private static final String[] STORAGE_PERMISSIONS;
    
    static {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            STORAGE_PERMISSIONS = new String[]{
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.MANAGE_EXTERNAL_STORAGE
            };
        } else {
            STORAGE_PERMISSIONS = new String[]{
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            };
        }
    }
    
    /**
     * 检查是否有存储权限
     */
    public static boolean hasStoragePermissions(Context context) {
        for (String permission : STORAGE_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(context, permission) 
                != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * 请求存储权限
     */
    public static void requestStoragePermissions(Activity activity) {
        ActivityCompat.requestPermissions(activity, STORAGE_PERMISSIONS, 
            STORAGE_PERMISSION_REQUEST_CODE);
    }
    
    /**
     * 检查是否所有权限都被授予
     */
    public static boolean allPermissionsGranted(int[] grantResults) {
        for (int result : grantResults) {
            if (result != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * 获取外部存储目录（兼容不同Android版本）
     */
    public static File getExternalStorageDirectory() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+ 使用MediaStore或者特定目录
            return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES);
        } else {
            // Android 10及以下使用传统方法
            return Environment.getExternalStorageDirectory();
        }
    }
}