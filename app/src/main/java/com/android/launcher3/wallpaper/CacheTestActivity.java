package com.android.launcher3.wallpaper;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.android.launcher3.R;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CacheTestActivity extends AppCompatActivity {
    private static final String TAG = "CacheTestActivity";
    
    private TextView tvCacheInfo;
    private TextView tvLog;
    private Button btnTestSingle;
    private Button btnClearAll;
    private Button btnRefresh;
    
    private Handler mainHandler;
    private SimpleDateFormat timeFormat;
    
    private final String[] testImagePaths = {
        "/sdcard/Pictures/test1.jpg",
        "/sdcard/Pictures/test2.png",
        "/sdcard/Pictures/photo1.jpg",
        "/sdcard/Pictures/photo2.png"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cache_test);
        
        initViews();
        setupClickListeners();
        
        mainHandler = new Handler(Looper.getMainLooper());
        timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        
        updateCacheInfo();
        addLog("缓存测试界面已启动");
    }
    
    private void initViews() {
        tvCacheInfo = findViewById(R.id.tvCacheInfo);
        tvLog = findViewById(R.id.tvLog);
        btnTestSingle = findViewById(R.id.btnTestSingle);
        btnClearAll = findViewById(R.id.btnClearAll);
        btnRefresh = findViewById(R.id.btnRefresh);
    }
    
    private void setupClickListeners() {
        btnTestSingle.setOnClickListener(v -> testSingleCacheClear());
        btnClearAll.setOnClickListener(v -> clearAllCache());
        btnRefresh.setOnClickListener(v -> updateCacheInfo());
    }
    
    private void updateCacheInfo() {
        addLog("正在获取缓存信息...");
        
        new Thread(() -> {
            try {
                final String info = GlideCacheCleaner.getCacheInfo(CacheTestActivity.this);
                
                mainHandler.post(() -> {
                    tvCacheInfo.setText("当前缓存: " + info);
                    addLog("缓存信息更新: " + info);
                });
                
            } catch (Exception e) {
                mainHandler.post(() -> {
                    tvCacheInfo.setText("获取缓存信息失败");
                    addLog("错误: " + e.getMessage());
                });
            }
        }).start();
    }
    
    private void testSingleCacheClear() {
        String testImagePath = findExistingTestFile();
        
        if (testImagePath == null) {
            addLog("警告: 未找到测试图片文件，使用虚拟路径测试");
            testImagePath = testImagePaths[0];
        }
        
        addLog("开始测试单张图片缓存清理: " + new File(testImagePath).getName());
        
        String beforeInfo = GlideCacheCleaner.getCacheInfo(this);
        addLog("清理前: " + beforeInfo);
        
        // 使用正确的方法清理缓存
        SimpleCacheManager.clearImageCache(this, testImagePath);
        
        mainHandler.postDelayed(() -> {
            String afterInfo = GlideCacheCleaner.getCacheInfo(this);
            addLog("清理后: " + afterInfo);
            addLog("单张图片缓存清理测试完成");
            
            Toast.makeText(this, "单张图片缓存清理完成", Toast.LENGTH_SHORT).show();
        }, 2000);
    }
    
    private void clearAllCache() {
        addLog("开始清理所有Glide缓存");
        
        String beforeInfo = GlideCacheCleaner.getCacheInfo(this);
        addLog("清理前: " + beforeInfo);
        
        SimpleCacheManager.clearAllCache(this);
        
        mainHandler.postDelayed(() -> {
            updateCacheInfo();
            addLog("所有缓存清理完成");
            
            Toast.makeText(this, "所有缓存清理完成", Toast.LENGTH_SHORT).show();
        }, 3000);
    }
    
    private String findExistingTestFile() {
        for (String path : testImagePaths) {
            File file = new File(path);
            if (file.exists()) {
                return path;
            }
        }
        return null;
    }
    
    private void addLog(String message) {
        String time = timeFormat.format(new Date());
        String logEntry = "[" + time + "] " + message + "\n";
        
        mainHandler.post(() -> {
            tvLog.append(logEntry);
            Log.d(TAG, message);
        });
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mainHandler != null) {
            mainHandler.removeCallbacksAndMessages(null);
        }
    }
}