package com.android.launcher3;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.os.Bundle;

import com.android.launcher3.theme.ThemeConfig;
import com.android.launcher3.theme.ThemeManager;
import com.android.launcher3.theme.ThemeObserver;
import com.android.launcher3.theme.ThemePerformanceMonitor;
import com.android.launcher3.theme.ThemeResourceManager;
import com.android.launcher3.theme.ThemeSwitchCallback;
import com.android.launcher3.theme.ThemeSwitcher;
import com.android.launcher3.theme.ThemeableImageView;
import com.android.launcher3.theme.ThemeableTextView;
import com.google.android.material.snackbar.Snackbar;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.util.Log;
import android.view.View;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.android.launcher3.databinding.ActivityMainBinding;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Map;


public class MainActivity extends AppCompatActivity {
    private static final int STORAGE_PERMISSION_REQUEST = 1001;
    private LinearLayout container;
    private Button btnSwitchTheme;
    private Button btnCreateThemes;
    private Button btnPerformanceTest;
    private TextView tvStatus;
    private ThemeableTextView themeTextView1, themeTextView2;
    private ThemeableImageView themeImageView;

    private ThemeManager themeManager;
    private ThemeSwitcher themeSwitcher;

    // 主题配置
    private ThemeConfig lightTheme, darkTheme, blueTheme;

    private void checkStoragePermissions() {
        // 检查是否已有权限
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {

            // 如果没有权限，向用户解释为什么需要这个权限
            if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE)) {

                // 显示解释对话框
                new AlertDialog.Builder(this)
                        .setTitle("存储权限说明")
                        .setMessage("应用需要存储权限来缓存主题资源，否则主题功能可能无法正常使用")
                        .setPositiveButton("确定", (dialog, which) -> {
                            // 用户理解后请求权限
                            requestStoragePermissions();
                        })
                        .setNegativeButton("取消", null)
                        .show();
            } else {
                // 直接请求权限
                requestStoragePermissions();
            }
        } else {
            // 已经有权限，继续初始化
            initializeThemeSystem();
        }
    }

    private void requestStoragePermissions() {
        ActivityCompat.requestPermissions(this,
                new String[]{
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                        Manifest.permission.READ_EXTERNAL_STORAGE
                },
                STORAGE_PERMISSION_REQUEST);
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == STORAGE_PERMISSION_REQUEST) {
            // 检查存储权限请求结果
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 权限被授予，继续初始化主题系统
                initializeThemeSystem();
            } else {
                // 权限被拒绝，显示提示或使用默认主题
                Log.w("MainActivity", "存储权限被拒绝，主题功能可能受限");
                // 可以选择继续初始化，但主题缓存可能无法使用
                initializeThemeSystemWithFallback();
            }
        }
    }

    private void initializeThemeSystemWithFallback() {
        try {
            // 尝试正常初始化
            ThemeResourceManager.initialize(this);
            Log.i("MainActivity", "主题系统初始化成功");
        } catch (Exception e) {
            Log.e("MainActivity", "主题系统初始化失败，使用默认主题", e);
//            applyDefaultThemeFallback();
        }
    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 先检查权限，再初始化主题
        checkStoragePermissions();
        // 初始化主题系统
        initializeThemeSystem();

        // 创建UI
        createUI();

        // 创建测试主题
        createTestThemes();

        // 应用当前主题
        applyCurrentThemeToViews();
    }

    /**
     * 初始化主题系统
     */
    private void initializeThemeSystem() {
        // 初始化各个管理器
        ThemePerformanceMonitor.initialize(this);
        themeManager = ThemeManager.getInstance(this);
        ThemeResourceManager.initialize(this);

        themeSwitcher = new ThemeSwitcher();

        // 配置性能监控
        ThemePerformanceMonitor.PerformanceConfig config =
                new ThemePerformanceMonitor.PerformanceConfig();
        config.enableMonitoring = true;
        config.enableReporting = true;
        config.enableDetailedLogging = true;
        config.slowThreshold = 50;
        config.crashThreshold = 500;
        ThemePerformanceMonitor.getInstance().setConfig(config);

        // 注册主题变更监听器
        themeManager.registerThemeChangeListener(new ThemeManager.ThemeChangeListener() {
            @Override
            public void onThemeChanged(ThemeConfig newTheme, ThemeConfig oldTheme) {
                runOnUiThread(() -> {
                    String message = "主题已切换: " +
                            (oldTheme != null ? oldTheme.getThemeName() : "无") + " → " +
                            newTheme.getThemeName();
                    tvStatus.setText(message);
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
                    LogUtil.d("ThemeChange", message);
                });
            }

            @Override
            public void onThemeChangeFailed(String error) {
                runOnUiThread(() -> {
                    tvStatus.setText("主题切换失败: " + error);
                    Toast.makeText(MainActivity.this, "主题切换失败: " + error, Toast.LENGTH_LONG).show();
                    LogUtil.e("ThemeChange", "失败: " + error);
                });
            }
        });
    }

    /**
     * 创建UI界面
     */
    private void createUI() {
        container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(50, 50, 50, 50);

        // 状态显示
        tvStatus = new TextView(this);
        tvStatus.setText("准备就绪");
        tvStatus.setTextSize(16);
        tvStatus.setPadding(0, 0, 0, 30);
        container.addView(tvStatus);

        // 创建主题化TextView
        themeTextView1 = new ThemeableTextView(this);
        themeTextView1.setText("这是一个主题化TextView示例1");
        themeTextView1.setTextSize(18);
        themeTextView1.setPadding(0, 10, 0, 10);
        container.addView(themeTextView1);

        themeTextView2 = new ThemeableTextView(this);
        themeTextView2.setText("这是另一个主题化TextView示例2");
        themeTextView2.setTextSize(16);
        themeTextView2.setPadding(0, 10, 0, 20);
        container.addView(themeTextView2);

        // 创建主题化ImageView（占位）
        themeImageView = new ThemeableImageView(this);
        themeImageView.setLayoutParams(new LinearLayout.LayoutParams(200, 200));
        themeImageView.setPadding(0, 10, 0, 30);
        container.addView(themeImageView);

        // 切换主题按钮
        btnSwitchTheme = new Button(this);
        btnSwitchTheme.setText("切换主题");
        btnSwitchTheme.setOnClickListener(v -> switchTheme());
        container.addView(btnSwitchTheme);

        // 创建主题按钮
        btnCreateThemes = new Button(this);
        btnCreateThemes.setText("创建测试主题");
        btnCreateThemes.setOnClickListener(v -> createTestThemes());
        container.addView(btnCreateThemes);

        // 性能测试按钮
        btnPerformanceTest = new Button(this);
        btnPerformanceTest.setText("性能测试");
        btnPerformanceTest.setOnClickListener(v -> runPerformanceTest());
        container.addView(btnPerformanceTest);

        // 添加其他测试按钮
        addTestButtons();

        setContentView(container);
    }

    /**
     * 添加测试按钮
     */
    private void addTestButtons() {
        // 测试单个主题
        Button btnTestLight = new Button(this);
        btnTestLight.setText("测试浅色主题");
        btnTestLight.setOnClickListener(v -> testSpecificTheme(lightTheme));
        container.addView(btnTestLight);

        Button btnTestDark = new Button(this);
        btnTestDark.setText("测试深色主题");
        btnTestDark.setOnClickListener(v -> testSpecificTheme(darkTheme));
        container.addView(btnTestDark);

        Button btnTestBlue = new Button(this);
        btnTestBlue.setText("测试蓝色主题");
        btnTestBlue.setOnClickListener(v -> testSpecificTheme(blueTheme));
        container.addView(btnTestBlue);

        // 缓存测试
        Button btnCacheTest = new Button(this);
        btnCacheTest.setText("缓存测试");
        btnCacheTest.setOnClickListener(v -> testCache());
        container.addView(btnCacheTest);

        // 内存测试
        Button btnMemoryTest = new Button(this);
        btnMemoryTest.setText("内存测试");
        btnMemoryTest.setOnClickListener(v -> testMemory());
        container.addView(btnMemoryTest);
    }

    /**
     * 创建测试主题
     */
    private void createTestThemes() {
        try {
            // 创建主题目录
            File themesDir = new File(getFilesDir(), "themes");
            if (!themesDir.exists()) {
                themesDir.mkdirs();
            }

            // 创建浅色主题
            lightTheme = createLightTheme(themesDir);
            // 创建深色主题
            darkTheme = createDarkTheme(themesDir);
            // 创建蓝色主题
            blueTheme = createBlueTheme(themesDir);

            // 保存主题配置到文件
            saveThemeToFile(lightTheme);
            saveThemeToFile(darkTheme);
            saveThemeToFile(blueTheme);

            // 添加到主题管理器
            themeManager.addThemeToCache(lightTheme);
            themeManager.addThemeToCache(darkTheme);
            themeManager.addThemeToCache(blueTheme);

            runOnUiThread(() -> {
                tvStatus.setText("测试主题创建完成");
                Toast.makeText(this, "创建了3个测试主题", Toast.LENGTH_SHORT).show();
            });

            LogUtil.i("ThemeTest", "测试主题创建完成");

        } catch (Exception e) {
            LogUtil.e("ThemeTest", "创建测试主题失败", e);
            runOnUiThread(() ->
                    Toast.makeText(this, "创建主题失败: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }




    /**
     * 保存主题配置到文件
     */
    private void saveThemeToFile(ThemeConfig theme) {
        try {
            File themeDir = new File(theme.getThemePath());
            if (!themeDir.exists()) {
                themeDir.mkdirs();
            }

            File configFile = new File(themeDir, "theme.json");
            JSONObject configJson = new JSONObject();
            configJson.put("themeId", theme.getThemeId());
            configJson.put("themeName", theme.getThemeName());

            JSONObject resourcesJson = new JSONObject();
            for (Map.Entry<String, Object> entry : theme.getResources().entrySet()) {
                resourcesJson.put(entry.getKey(), entry.getValue());
            }
            configJson.put("resources", resourcesJson);

            try (FileOutputStream fos = new FileOutputStream(configFile)) {
                fos.write(configJson.toString(2).getBytes());
            }

            LogUtil.d("ThemeTest", "主题配置保存: " + configFile.getAbsolutePath());

        } catch (Exception e) {
            LogUtil.e("ThemeTest", "保存主题配置失败: " + theme.getThemeName(), e);
        }
    }

    /**
     * 切换主题
     */
    private void switchTheme() {
        ThemeConfig currentTheme = themeManager.getCurrentTheme();
        ThemeConfig nextTheme;

        if (currentTheme == null) {
            nextTheme = lightTheme;
        } else {
            switch (currentTheme.getThemeId()) {
                case "light_theme":
                    nextTheme = darkTheme;
                    break;
                case "dark_theme":
                    nextTheme = blueTheme;
                    break;
                case "blue_theme":
                default:
                    nextTheme = lightTheme;
                    break;
            }
        }

        if (nextTheme != null) {
            switchToTheme(nextTheme);
        }
    }

    /**
     * 切换到指定主题
     */
    private void switchToTheme(ThemeConfig theme) {
        tvStatus.setText("正在切换到: " + theme.getThemeName() + "...");

        themeSwitcher.switchTheme(theme, new ThemeSwitchCallback() {
            @Override
            public void onSwitchStart() {
                runOnUiThread(() -> {
                    btnSwitchTheme.setEnabled(false);
                    btnSwitchTheme.setText("切换中...");
                });
                LogUtil.d("ThemeSwitch", "开始切换主题: " + theme.getThemeName());
            }

            @Override
            public void onSwitchProgress(int progress, String message) {
                LogUtil.d("ThemeSwitch", "进度: " + progress + "% - " + message);
            }

            @Override
            public void onSwitchSuccess() {
                runOnUiThread(() -> {
                    btnSwitchTheme.setEnabled(true);
                    btnSwitchTheme.setText("切换主题");
                    updateButtonAppearance();
                });
                LogUtil.i("ThemeSwitch", "主题切换成功: " + theme.getThemeName());
            }

            @Override
            public void onSwitchFailed(String error) {
                runOnUiThread(() -> {
                    btnSwitchTheme.setEnabled(true);
                    btnSwitchTheme.setText("切换主题");
                    tvStatus.setText("切换失败: " + error);
                });
                LogUtil.e("ThemeSwitch", "主题切换失败: " + error);
            }
        });
    }

    /**
     * 测试特定主题
     */
    private void testSpecificTheme(ThemeConfig theme) {
        if (theme != null) {
            switchToTheme(theme);
        } else {
            Toast.makeText(this, "主题未创建", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 运行性能测试
     */
    private void runPerformanceTest() {
        new Thread(() -> {
            try {
                runOnUiThread(() -> tvStatus.setText("性能测试中..."));

                // 测试多次主题切换
                int testCount = 5;
                long totalTime = 0;

                for (int i = 0; i < testCount; i++) {
                    ThemeConfig[] themes = {lightTheme, darkTheme, blueTheme};
                    for (ThemeConfig theme : themes) {
                        long startTime = System.currentTimeMillis();

                        // 同步切换主题
                        themeManager.setCurrentTheme(theme);
                        ThemeObserver.getInstance().notifyThemeChanged(theme);

                        long endTime = System.currentTimeMillis();
                        long duration = endTime - startTime;
                        totalTime += duration;

                        LogUtil.i("PerformanceTest",
                                "主题切换: " + theme.getThemeName() + " - " + duration + "ms");

                        // 短暂延迟
                        Thread.sleep(100);
                    }
                }

                long averageTime = totalTime / (testCount * 3);
                final String result = String.format(
                        "性能测试完成: %d次切换，平均耗时: %dms", testCount * 3, averageTime);

                runOnUiThread(() -> {
                    tvStatus.setText(result);
                    Toast.makeText(MainActivity.this, result, Toast.LENGTH_LONG).show();
                });

                LogUtil.i("PerformanceTest", result);

            } catch (Exception e) {
                LogUtil.e("PerformanceTest", "性能测试失败", e);
                runOnUiThread(() ->
                        Toast.makeText(MainActivity.this, "性能测试失败", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    /**
     * 测试缓存功能
     */
    private void testCache() {
        ThemeResourceManager resourceManager = ThemeResourceManager.getInstance();

        String cacheInfo = resourceManager.getMemoryCacheInfo();
        long cacheSize = resourceManager.getCacheSize();

        String message = String.format(
                "缓存信息:\n%s\n缓存大小: %.2fMB",
                cacheInfo, cacheSize / (1024.0 * 1024.0)
        );

        tvStatus.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        LogUtil.i("CacheTest", message);
    }

    /**
     * 测试内存使用
     */
    private void testMemory() {
        ThemePerformanceMonitor monitor = ThemePerformanceMonitor.getInstance();
        ThemePerformanceMonitor.MemoryInfo memoryInfo = monitor.getDetailedMemoryInfo();

        String message = "内存信息:\n" + memoryInfo.toString();
        tvStatus.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        LogUtil.i("MemoryTest", message);
    }

    /**
     * 应用当前主题到视图
     */
    private void applyCurrentThemeToViews() {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            ThemeConfig currentTheme = themeManager.getCurrentTheme();
            if (currentTheme != null) {
                ThemeObserver.getInstance().notifyThemeChanged(currentTheme);
            }
        }, 1000);
    }

    /**
     * 更新按钮外观（根据当前主题）
     */
    private void updateButtonAppearance() {
        ThemeConfig currentTheme = themeManager.getCurrentTheme();
        if (currentTheme == null) return;

        Object buttonColor = currentTheme.getResources().get("button_color");
        Object buttonTextColor = currentTheme.getResources().get("button_text_color");

        if (buttonColor instanceof String) {
            try {
                int color = Color.parseColor((String) buttonColor);
                btnSwitchTheme.setBackgroundColor(color);
                btnCreateThemes.setBackgroundColor(color);
                btnPerformanceTest.setBackgroundColor(color);
            } catch (IllegalArgumentException e) {
                LogUtil.w("UI", "无效的按钮颜色: " + buttonColor);
            }
        }

        if (buttonTextColor instanceof String) {
            try {
                int textColor = Color.parseColor((String) buttonTextColor);
                btnSwitchTheme.setTextColor(textColor);
                btnCreateThemes.setTextColor(textColor);
                btnPerformanceTest.setTextColor(textColor);
            } catch (IllegalArgumentException e) {
                LogUtil.w("UI", "无效的按钮文字颜色: " + buttonTextColor);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 清理资源
        if (themeManager != null) {
            themeManager.unregisterThemeChangeListener(null); // 实际应该保存引用并移除
        }
    }
    private ThemeConfig createLightTheme(File themesDir) {
        ThemeConfig theme = new ThemeConfig();
        theme.setThemeId("light_theme");
        theme.setThemeName("浅色主题");
        theme.setThemePath(new File(themesDir, "light").getAbsolutePath());

        Map<String, Object> resources = new HashMap<>();
        resources.put("text_color", "#333333");
        resources.put("background_color", "#FFFFFF");
        resources.put("text_size", "18");
        resources.put("button_color", "#E0E0E0");
        resources.put("button_text_color", "#333333");
        resources.put("image_width", "200");
        resources.put("image_height", "150");
        resources.put("tint_color", "#80FFEB3B"); // 半透明黄色

        theme.setResources(resources);
        return theme;
    }

    private ThemeConfig createDarkTheme(File themesDir) {
        ThemeConfig theme = new ThemeConfig();
        theme.setThemeId("dark_theme");
        theme.setThemeName("深色主题");
        theme.setThemePath(new File(themesDir, "dark").getAbsolutePath());

        Map<String, Object> resources = new HashMap<>();
        resources.put("text_color", "#FFFFFF");
        resources.put("background_color", "#333333");
        resources.put("text_size", "18");
        resources.put("button_color", "#555555");
        resources.put("button_text_color", "#FFFFFF");
        resources.put("image_width", "200");
        resources.put("image_height", "150");
        resources.put("tint_color", "#80003DA5"); // 半透明蓝色

        theme.setResources(resources);
        return theme;
    }

    private ThemeConfig createBlueTheme(File themesDir) {
        ThemeConfig theme = new ThemeConfig();
        theme.setThemeId("blue_theme");
        theme.setThemeName("蓝色主题");
        theme.setThemePath(new File(themesDir, "blue").getAbsolutePath());

        Map<String, Object> resources = new HashMap<>();
        resources.put("text_color", "#FFFFFF");
        resources.put("background_color", "#2196F3");
        resources.put("text_size", "20");
        resources.put("button_color", "#1976D2");
        resources.put("button_text_color", "#FFFFFF");
        resources.put("special_color", "#FF9800");
        resources.put("image_width", "200");
        resources.put("image_height", "150");
        resources.put("tint_color", "#80FF9800"); // 半透明橙色

        theme.setResources(resources);
        return theme;
    }
//    private AppBarConfiguration appBarConfiguration;
//    private ActivityMainBinding binding;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//
//        binding = ActivityMainBinding.inflate(getLayoutInflater());
//        setContentView(binding.getRoot());
//
//        setSupportActionBar(binding.toolbar);
//
//        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_content_main);
//        appBarConfiguration = new AppBarConfiguration.Builder(navController.getGraph()).build();
//        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
//
//        binding.fab.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View view) {
//                Snackbar.make(view, "Replace with your own action", Snackbar.LENGTH_LONG)
//                        .setAnchorView(R.id.fab)
//                        .setAction("Action", null).show();
//            }
//        });
//    }
//
//    @Override
//    public boolean onSupportNavigateUp() {
//        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_content_main);
//        return NavigationUI.navigateUp(navController, appBarConfiguration)
//                || super.onSupportNavigateUp();
//    }
}