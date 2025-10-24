package com.android.launcher3.theme;

import static com.android.launcher3.theme.MessageUtils.showErrorMessage;
import static com.android.launcher3.theme.MessageUtils.showSuccessMessage;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.launcher3.MyApplication;
import com.android.launcher3.R;

public class ThemeTestActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_theme_test);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
    // 主题切换调用
    public void onThemeItemClick(ThemeItem item) {
        ThemePerformanceMonitor.startSwitchMonitoring();

        ThemeSwitcher.switchTheme(item.getThemeConfig(), new ThemeSwitchCallback() {
            @Override
            public void onSwitchSuccess() {
                ThemePerformanceMonitor.endSwitchMonitoring();
                showSuccessMessage("主题切换成功");
            }

            @Override
            public void onSwitchFailed(String error) {
                ThemePerformanceMonitor.endSwitchMonitoring();
                showErrorMessage("主题切换失败: " + error);
            }
        });
    }

    // 获取主题资源
    public void applyThemeToView(ImageView imageView, String iconKey) {
        Bitmap bitmap = ThemeResourceManager.getInstance()
                .getThemeBitmap(iconKey, imageView.getWidth(), imageView.getHeight());

        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        } else {
            // 使用默认资源或显示加载中
            imageView.setImageResource(R.drawable.ic_launcher_background);
        }
    }

    // 在主题切换中使用性能监控
    public void switchThemeWithMonitoring(ThemeConfig newTheme) {
        ThemePerformanceMonitor monitor = new ThemePerformanceMonitor();
        monitor.startSwitchMonitoring();

        ThemeSwitcher.switchTheme(newTheme, new ThemeSwitchCallback() {
            @Override
            public void onSwitchSuccess() {
                monitor.endSwitchMonitoring();
            }

            @Override
            public void onSwitchFailed(String error) {
                // 记录错误信息
               PerformanceMetrics metrics = new PerformanceMetrics();
                metrics.errorMessage = error;
                monitor.reportPerformanceMetrics(metrics);
            }
        });
    }

    // 在资源加载时跟踪性能
    public void loadResourceWithTracking(String resourceKey) {
        long startTime = System.currentTimeMillis();

        // 执行资源加载...

        long loadTime = System.currentTimeMillis() - startTime;
        ThemePerformanceMonitor.getInstance().trackResourceLoad(resourceKey, loadTime);
    }
}