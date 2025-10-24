package com.android.launcher3;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.libpag.PAGFile;
import org.libpag.PAGView;

import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class MainActivity5 extends Activity {

    private PAGView pagView;
    private Map<String, byte[]> pagCache = new HashMap<>();

    // 空调状态
    private int temperature = 22; // 默认温度
    private int fanLevel = 3;     // 默认风量 (1-10)
    private boolean isAromaOn = false; // 香氛开关
    private boolean isLandscapeOn = false; // 山水开关

    // UI 组件
    private Button tempUpBtn, tempDownBtn, fanUpBtn, fanDownBtn;
    private Button aromaBtn, landscapeBtn;
    private TextView statusText;

    private Runnable loopChecker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 设置全屏
        setFullScreen();

        // 创建界面
        createUI();

        // 预加载 PAG 文件
        preloadPAGFiles();

        // 根据当前状态选择并播放动画
        playAnimationByState();

        // 启动循环检查
        startLoopCheck();
    }

    /**
     * 设置全屏显示
     */
    private void setFullScreen() {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
    }

    /**
     * 创建界面布局
     */
    private void createUI() {
        // 主布局
        FrameLayout rootLayout = new FrameLayout(this);

        // PAGView（全屏背景）
        pagView = new PAGView(this);
        FrameLayout.LayoutParams pagParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        );
        pagView.setLayoutParams(pagParams);

        // 控制面板（顶部）
        LinearLayout controlPanel = createControlPanel();
        FrameLayout.LayoutParams controlParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        controlParams.gravity = Gravity.TOP;
        controlParams.setMargins(dpToPx(20), dpToPx(20), dpToPx(20), 0);
        controlPanel.setLayoutParams(controlParams);

        rootLayout.addView(pagView);
        rootLayout.addView(controlPanel);

        setContentView(rootLayout);
    }

    /**
     * 创建控制面板
     */
    private LinearLayout createControlPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(0x00000000); // 半透明黑色背景
        panel.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));

        // 状态显示
        statusText = new TextView(this);
        statusText.setTextColor(0xFFFFFFFF);
        statusText.setTextSize(14);
        updateStatusText();

        // 温度控制
        LinearLayout tempLayout = createTempControl();

        // 风量控制
        LinearLayout fanLayout = createFanControl();

        // 功能按钮
        LinearLayout functionLayout = createFunctionButtons();

        panel.addView(statusText);
        panel.addView(tempLayout);
        panel.addView(fanLayout);
        panel.addView(functionLayout);

        return panel;
    }

    /**
     * 创建温度控制
     */
    private LinearLayout createTempControl() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);

        TextView tempLabel = new TextView(this);
        tempLabel.setText("温度: ");
        tempLabel.setTextColor(0xFFFFFFFF);

        tempDownBtn = new Button(this);
        tempDownBtn.setText("-");
        tempDownBtn.setOnClickListener(v -> adjustTemperature(-1));

        TextView tempDisplay = new TextView(this);
        tempDisplay.setText(String.valueOf(temperature));
        tempDisplay.setTextColor(0xFFFFFFFF);
        tempDisplay.setPadding(dpToPx(20), 0, dpToPx(20), 0);

        tempUpBtn = new Button(this);
        tempUpBtn.setText("+");
        tempUpBtn.setOnClickListener(v -> adjustTemperature(1));

        layout.addView(tempLabel);
        layout.addView(tempDownBtn);
        layout.addView(tempDisplay);
        layout.addView(tempUpBtn);

        return layout;
    }

    /**
     * 创建风量控制
     */
    private LinearLayout createFanControl() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);

        TextView fanLabel = new TextView(this);
        fanLabel.setText("风量: ");
        fanLabel.setTextColor(0xFFFFFFFF);

        fanDownBtn = new Button(this);
        fanDownBtn.setText("-");
        fanDownBtn.setOnClickListener(v -> adjustFanLevel(-1));

        TextView fanDisplay = new TextView(this);
        fanDisplay.setText(String.valueOf(fanLevel));
        fanDisplay.setTextColor(0xFFFFFFFF);
        fanDisplay.setPadding(dpToPx(20), 0, dpToPx(20), 0);

        fanUpBtn = new Button(this);
        fanUpBtn.setText("+");
        fanUpBtn.setOnClickListener(v -> adjustFanLevel(1));

        layout.addView(fanLabel);
        layout.addView(fanDownBtn);
        layout.addView(fanDisplay);
        layout.addView(fanUpBtn);

        return layout;
    }

    /**
     * 创建功能按钮
     */
    private LinearLayout createFunctionButtons() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);

        aromaBtn = new Button(this);
        aromaBtn.setText("香氛: 关");
        aromaBtn.setOnClickListener(v -> toggleAroma());

        landscapeBtn = new Button(this);
        landscapeBtn.setText("山水: 关");
        landscapeBtn.setOnClickListener(v -> toggleLandscape());

        layout.addView(aromaBtn);
        layout.addView(landscapeBtn);

        return layout;
    }

    /**
     * 调整温度
     */
    private void adjustTemperature(int change) {
        temperature = Math.max(16, Math.min(30, temperature + change));
        updateStatusText();
        playAnimationByState();
    }

    /**
     * 调整风量
     */
    private void adjustFanLevel(int change) {
        fanLevel = Math.max(1, Math.min(10, fanLevel + change));
        updateStatusText();
        playAnimationByState();
    }

    /**
     * 切换香氛
     */
    private void toggleAroma() {
        isAromaOn = !isAromaOn;
        aromaBtn.setText("香氛: " + (isAromaOn ? "开" : "关"));
        updateStatusText();
        playAnimationByState();
    }

    /**
     * 切换山水
     */
    private void toggleLandscape() {
        isLandscapeOn = !isLandscapeOn;
        landscapeBtn.setText("山水: " + (isLandscapeOn ? "开" : "关"));
        updateStatusText();
        playAnimationByState();
    }

    /**
     * 更新状态文本
     */
    private void updateStatusText() {
        String timeType = getTimeType();
        String tempType = getTemperatureType();
        String fanType = getFanType();

        String status = String.format("状态: %s | %s | %s | 香氛:%s | 山水:%s",
                timeType, tempType, fanType,
                isAromaOn ? "开" : "关",
                isLandscapeOn ? "开" : "关");
        statusText.setText(status);
    }

    /**
     * 根据当前状态选择并播放动画
     */
    private void playAnimationByState() {
        String pagFileName = selectPAGFileByState();

        if (pagCache.containsKey(pagFileName)) {
            byte[] data = pagCache.get(pagFileName);
            PAGFile pagFile = PAGFile.Load(data);
            pagView.setComposition(pagFile);
            pagView.play();
        } else {
            // 如果找不到精确匹配，使用默认动画
            playDefaultAnimation();
        }
    }

    /**
     * 根据状态选择 PAG 文件
     */
    private String selectPAGFileByState() {
        String timeType = getTimeType(); // "白天" 或 "夜晚"
        String tempType = getTemperatureType(); // "冷" "常态" "暖"
        String fanType = getFanType(); // "小风量" "大风量"

        // 1. 如果开启了山水模式
        if (isLandscapeOn) {
            if (timeType.equals("白天")) {
                return "山水白天-香氛_bmp.pag";
            } else {
                return "山水黑天-香氛_bmp.pag";
            }
        }

        // 2. 如果开启了香氛模式（非山水）
        if (isAromaOn) {
            // 香氛模式使用特定的文件命名
            if (timeType.equals("白天")) {
                return String.format("%s 白天 %s-%s_bmp.pag",
                        getFilePrefix(tempType, fanLevel), tempType, fanType);
            } else {
                return String.format("%s 极光_%s_%s-night_bmp.pag",
                        getFilePrefix(tempType, fanLevel), tempType, fanType);
            }
        }

        // 3. 普通模式
        if (timeType.equals("白天")) {
            if (tempType.equals("常态")) {
                return "01 常态_白天_1_bmp.pag";
            } else {
                return String.format("%s 白天 %s-%s_bmp.pag",
                        getFilePrefix(tempType, fanLevel), tempType, fanType);
            }
        } else {
            if (tempType.equals("常态")) {
                return "02 常态_夜晚_bmp.pag";
            } else {
                return String.format("%s 极光_%s_%s-night_bmp.pag",
                        getFilePrefix(tempType, fanLevel), tempType, fanType);
            }
        }
    }

    /**
     * 获取时间类型（白天/夜晚）
     */
    private String getTimeType() {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        return (hour >= 6 && hour < 18) ? "白天" : "夜晚";
    }

    /**
     * 获取温度类型
     */
    private String getTemperatureType() {
        if (temperature <= 19) return "冷";
        if (temperature >= 26) return "暖";
        return "常态";
    }

    /**
     * 获取风量类型
     */
    private String getFanType() {
        return fanLevel <= 5 ? "小风量" : "大风量";
    }

    /**
     * 获取文件前缀编号
     */
    private String getFilePrefix(String tempType, int fanLevel) {
        if (tempType.equals("冷")) {
            return fanLevel <= 5 ? "01" : "03";
        } else { // 暖
            return fanLevel <= 5 ? "02" : "04";
        }
    }

    /**
     * 播放默认动画
     */
    private void playDefaultAnimation() {
        String timeType = getTimeType();
        String defaultFile = timeType.equals("白天") ?
                "01 常态_白天_1_bmp.pag" : "02 常态_夜晚_bmp.pag";

        if (pagCache.containsKey(defaultFile)) {
            byte[] data = pagCache.get(defaultFile);
            PAGFile pagFile = PAGFile.Load(data);
            pagView.setComposition(pagFile);
            pagView.play();
        }
    }

    /**
     * 预加载 PAG 文件
     */
    private void preloadPAGFiles() {
        String[] pagFiles = {
                "01 白天 冷-小风量_bmp.pag",
                "01 常态_白天_1_bmp.pag",
                "01 极光_暖_大风量-night_bmp.pag",
                "02 白天 暖-小风量_bmp.pag",
                "02 常态_夜晚_bmp.pag",
                "02 极光_暖_小风量-night_bmp.pag",
                "03 白天 冷-大风量_bmp.pag",
                "03 极光_冷_小风量-night_bmp.pag",
                "04 白天 暖-大风量_bmp.pag",
                "04 极光_冷_大风量-night_bmp.pag",
                "山水白天-香氛_bmp.pag",
                "山水黑天-香氛_bmp.pag"
        };

        for (String fileName : pagFiles) {
            loadPAGFileToCache(fileName);
        }
    }

    private void loadPAGFileToCache(String fileName) {
        try {
            InputStream inputStream = getAssets().open("animations/" + fileName);
            byte[] data = readAllBytes(inputStream);
            pagCache.put(fileName, data);
            inputStream.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void startLoopCheck() {
        loopChecker = new Runnable() {
            @Override
            public void run() {
                if (pagView != null && pagView.getProgress() >= 0.99f) {
                    pagView.setProgress(0);
                    pagView.play();
                }
                if (pagView != null) {
                    pagView.postDelayed(this, 50);
                }
            }
        };
        pagView.postDelayed(loopChecker, 50);
    }

    private byte[] readAllBytes(InputStream inputStream) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[1024];
        int nRead;
        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }
        return buffer.toByteArray();
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (pagView != null) {
            pagView.removeCallbacks(loopChecker);
            pagView.stop();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (pagView != null) {
            pagView.removeCallbacks(loopChecker);
            pagView.stop();
        }
    }
}