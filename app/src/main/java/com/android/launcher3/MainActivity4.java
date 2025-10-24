package com.android.launcher3;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;

import org.libpag.PAGFile;
import org.libpag.PAGView;

import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

public class MainActivity4 extends Activity {

    private PAGView pagView;
    private Button switchButton;
    private List<String> pagFileList = new ArrayList<>();
    private int currentIndex = 0;
    private Runnable loopChecker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 设置全屏
        setFullScreen();

        // 初始化 PAG 文件列表
        initPAGFileList();

        // 创建界面
        createUI();

        // 加载并播放第一个 PAG 文件
        loadAndPlayPAG(currentIndex);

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
     * 初始化 PAG 文件列表
     */
    private void initPAGFileList() {
        // 添加您的 PAG 文件名（确保这些文件在 assets/animations/ 目录下）
        pagFileList.add("wgbz_ssbz_1- day_cold_smallwind.pag");
        pagFileList.add("wgbz_ssbz_1- night_warm_strongwind.pag");
        pagFileList.add("wgbz_ssbz_1-day_cold_smallwind.pag");
        pagFileList.add("wgbz_ssbz_1_comming_day.pag");

        pagFileList.add("wgbz_ssbz_2_day_warm_smallwind.pag");
        pagFileList.add("wgbz_ssbz_2- night_common.pag");
        pagFileList.add("wgbz_ssbz_2- night_warm_smallwind.pag");

        pagFileList.add("wgbz_ssbz_3- day_cold_strongwind.pag");
        pagFileList.add("wgbz_ssbz_3- night_cold_smallwind.pag");

        pagFileList.add("wgbz_ssbz_4- day_warm_strongwind.pag");
        pagFileList.add("wgbz_ssbz_4- night_cold_strongwind.pag");

        pagFileList.add("wgbz_ssbz_5- day_perfume.pag");
        pagFileList.add("wgbz_ssbz_5- night_perfume.pag");
        // 继续添加更多文件...

    }

    /**
     * 创建界面布局
     */
    private void createUI() {
        // 创建帧布局，用于叠加 PAGView 和按钮
        FrameLayout rootLayout = new FrameLayout(this);

        // 创建 PAGView（全屏）
        pagView = new PAGView(this);
        FrameLayout.LayoutParams pagParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        );
        pagView.setLayoutParams(pagParams);

        // 创建切换按钮
        switchButton = new Button(this);
        switchButton.setText("下一个动画");
        switchButton.setBackgroundColor(0x80000000); // 半透明黑色背景
        switchButton.setTextColor(0xFFFFFFFF); // 白色文字

        FrameLayout.LayoutParams buttonParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        buttonParams.gravity = Gravity.TOP | Gravity.END; // 右上角
        buttonParams.setMargins(0, dpToPx(20), dpToPx(20), 0); // 上边距20dp，右边距20dp
        switchButton.setLayoutParams(buttonParams);

        // 设置按钮点击事件
        switchButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchToNextPAG();
            }
        });

        // 添加到根布局
        rootLayout.addView(pagView);
        rootLayout.addView(switchButton);

        setContentView(rootLayout);
    }

    /**
     * 切换到下一个 PAG 文件
     */
    private void switchToNextPAG() {
        if (pagFileList.isEmpty()) return;

        // 计算下一个索引（循环）
        currentIndex = (currentIndex + 1) % pagFileList.size();

        // 加载并播放新的 PAG 文件
        loadAndPlayPAG(currentIndex);

        // 更新按钮文本显示当前序号
        updateButtonText();
    }

    /**
     * 加载并播放指定索引的 PAG 文件
     */
    private void loadAndPlayPAG(int index) {
        if (index < 0 || index >= pagFileList.size()) return;

        String fileName = pagFileList.get(index);

        try {
            InputStream inputStream = getAssets().open("animations/" + fileName);
            byte[] data = readAllBytes(inputStream);
            PAGFile pagFile = PAGFile.Load(data);

            pagView.setComposition(pagFile);
            pagView.play();

            inputStream.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * 更新按钮文本
     */
    private void updateButtonText() {
        switchButton.setText("下一个 (" + (currentIndex + 1) + "/" + pagFileList.size() + ")");
    }

    /**
     * 启动循环检查，实现自动循环播放
     */
    private void startLoopCheck() {
        loopChecker = new Runnable() {
            @Override
            public void run() {
                if (pagView != null) {
                    double progress = pagView.getProgress();
                    if (progress >= 0.99f) { // 动画接近结束
                        pagView.setProgress(0);
                        pagView.play();
                    }
                    pagView.postDelayed(this, 50); // 每50ms检查一次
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
    protected void onResume() {
        super.onResume();
        if (pagView != null) {
            pagView.play();
        }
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