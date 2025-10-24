package com.android.launcher3;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import org.libpag.PAGFile;
import org.libpag.PAGView;

import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;

public class MainActivity3 extends Activity {

    private PAGView pagView;
    private Map<String, byte[]> pagDataCache = new HashMap<>();
    private int currentState = 0; // 0=loading, 1=success, 2=error, 3=celebration
    private Runnable loopChecker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 全屏设置
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        pagView = new PAGView(this);
        setContentView(pagView);

        // 预加载所有动画数据
        preloadPAGData();

        // 播放初始动画
        playAnimation(currentState);

        // 启动循环检查
        startLoopCheck();

        // 您的业务逻辑在这里触发状态变化
        // switchAnimationState(1); // 切换到成功状态
    }

    private void preloadPAGData() {



        String[] files = {"wgbz_ssbz_1- day_cold_smallwind.pag",
                "wgbz_ssbz_1- night_warm_strongwind.pag",
                "wgbz_ssbz_1-day_cold_smallwind.pag",
                "wgbz_ssbz_1_comming_day.pag",

                "wgbz_ssbz_2_day_warm_smallwind.pag",
                "wgbz_ssbz_2- night_common",
                "wgbz_ssbz_2- night_warm_smallwind.pag",

                "wgbz_ssbz_3- day_cold_strongwind.pag",
                "wgbz_ssbz_3- night_cold_smallwind.pag",

                "wgbz_ssbz_4- day_warm_strongwind.pag",
                "wgbz_ssbz_4- night_cold_strongwind.pag",

                "wgbz_ssbz_5- day_perfume.pag",
                "wgbz_ssbz_5- night_perfume.pag"};
        for (String file : files) {
            try {
                InputStream is = getAssets().open("animations/" + file);
                byte[] data = readAllBytes(is);
                pagDataCache.put(file, data);
                is.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void playAnimation(int state) {
        String[] fileNames = {"wgbz_ssbz_1- day_cold_smallwind.pag",
                "wgbz_ssbz_1- night_warm_strongwind.pag",
                "wgbz_ssbz_1-day_cold_smallwind.pag",
                "wgbz_ssbz_1_comming_day.pag",

                "wgbz_ssbz_2_day_warm_smallwind.pag",
                "wgbz_ssbz_2- night_common",
                "wgbz_ssbz_2- night_warm_smallwind.pag",

                "wgbz_ssbz_3- day_cold_strongwind.pag",
                "wgbz_ssbz_3- night_cold_smallwind.pag",

                "wgbz_ssbz_4- day_warm_strongwind.pag",
                "wgbz_ssbz_4- night_cold_strongwind.pag",

                "wgbz_ssbz_5- day_perfume.pag",
                "wgbz_ssbz_5- night_perfume.pag"};
        if (state < 0 || state >= fileNames.length) return;

        String fileName = fileNames[state];
        byte[] data = pagDataCache.get(fileName);

        if (data != null) {
            PAGFile pagFile = PAGFile.Load(data);
            pagView.setComposition(pagFile);
            pagView.play();
        }
    }

    /**
     * 供外部调用的状态切换方法
     */
    public void switchAnimationState(int newState) {
        if (this.currentState != newState) {
            this.currentState = newState;
            playAnimation(newState);
        }
    }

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