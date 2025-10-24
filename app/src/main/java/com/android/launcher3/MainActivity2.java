package com.android.launcher3;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import org.libpag.PAGFile;
import org.libpag.PAGView;

import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;

public class MainActivity2 extends Activity {

    private PAGView pagView;
    private PAGFile pagFile;
    private boolean isLooping = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setBackgroundColor(0xFFF5F5F5);

        // 创建 PAGView
        pagView = new PAGView(this);
        pagView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(300)
        ));

        mainLayout.addView(pagView);

        // 添加按钮
        addControlButtons(mainLayout);

        setContentView(mainLayout);

        loadPAGFile();
    }

    private void addControlButtons(LinearLayout layout) {
        LinearLayout buttonLayout = new LinearLayout(this);
        buttonLayout.setOrientation(LinearLayout.HORIZONTAL);

        Button btnPlay = new Button(this);
        btnPlay.setText("播放");
        btnPlay.setOnClickListener(v -> playAnimation());

        Button btnPause = new Button(this);
        btnPause.setText("暂停");
        btnPause.setOnClickListener(v -> pauseAnimation());

        Button btnStop = new Button(this);
        btnStop.setText("停止");
        btnStop.setOnClickListener(v -> stopAnimation());

        buttonLayout.addView(btnPlay);
        buttonLayout.addView(btnPause);
        buttonLayout.addView(btnStop);

        layout.addView(buttonLayout);
    }

    private void loadPAGFile() {
        try {
            InputStream inputStream = getAssets().open("animations/wgbz_ssbz_1- day_cold_smallwind.pag");
            byte[] data = readAllBytes(inputStream);
            pagFile = PAGFile.Load(data);
            pagView.setComposition(pagFile);

            // 开始播放
            pagView.play();

            inputStream.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private byte[] readAllBytes(InputStream inputStream) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int nRead;
        byte[] data = new byte[1024];
        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }
        return buffer.toByteArray();
    }

    private void playAnimation() {
        if (pagView != null) {
            pagView.play();
        }
    }

    private void pauseAnimation() {
        if (pagView != null) {
            pagView.pause();
        }
    }

    private void stopAnimation() {
        if (pagView != null) {
            pagView.stop();
        }
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (pagView != null) {
            pagView.stop();
        }
    }
}