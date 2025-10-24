package com.android.launcher3;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.launcher3.wallpaper.GlideCacheCleaner;
import com.android.launcher3.wallpaper.SimpleCacheManager;

public class MainActivity7 extends AppCompatActivity {

    private static final String TAG = "CacheTestActivity";
    private TextView tvCacheInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cache_test);

//        tvCacheInfo = findViewById(R.id.tvCacheInfo);
//        Button btnTest = findViewById(R.id.btnTest);
//        Button btnClearAll = findViewById(R.id.btnClearAll);

        updateCacheInfo();

//        btnTest.setOnClickListener(v -> testSingleCacheClear());
//        btnClearAll.setOnClickListener(v -> clearAllCache());
    }

    private void updateCacheInfo() {
        String info = GlideCacheCleaner.getCacheInfo(this);
        tvCacheInfo.setText("当前缓存: " + info);
        Log.d(TAG, "缓存信息: " + info);
    }

    private void testSingleCacheClear() {
        // 使用一个测试图片路径
        String testImagePath = "/sdcard/Pictures/test.jpg";
        SimpleCacheManager.clearImageCache(this, testImagePath);

        new android.os.Handler().postDelayed(() -> {
            updateCacheInfo();
            Toast.makeText(this, "单张图片缓存清理完成", Toast.LENGTH_SHORT).show();
        }, 1500);
    }

    private void clearAllCache() {
        SimpleCacheManager.clearAllCache(this);

        new android.os.Handler().postDelayed(() -> {
            updateCacheInfo();
            Toast.makeText(this, "所有缓存清理完成", Toast.LENGTH_SHORT).show();
        }, 2000);
    }
}