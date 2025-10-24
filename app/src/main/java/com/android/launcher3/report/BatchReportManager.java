package com.android.launcher3.report;

import android.os.Handler;
import android.util.Log;

import com.android.launcher3.theme.PerformanceMetrics;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

// 批量上报管理器
public class BatchReportManager {
    private static final int BATCH_SIZE = 50;
    private static final long BATCH_INTERVAL = 30 * 60 * 1000; // 30分钟
    
    private static BatchReportManager instance;
    private List<PerformanceMetrics> pendingData = new ArrayList<>();
    private Handler batchHandler = new Handler();
    
    public static BatchReportManager getInstance() {
        if (instance == null) {
            synchronized (BatchReportManager.class) {
                if (instance == null) {
                    instance = new BatchReportManager();
                }
            }
        }
        return instance;
    }
    
    public void addPerformanceData(PerformanceMetrics metrics) {
        pendingData.add(metrics);
        
        // 达到批量大小立即上报
        if (pendingData.size() >= BATCH_SIZE) {
            flushBatchData();
        } else {
            // 设置定时上报
            scheduleBatchReport();
        }
    }
    
    private void scheduleBatchReport() {
        batchHandler.removeCallbacks(batchReportRunnable);
        batchHandler.postDelayed(batchReportRunnable, BATCH_INTERVAL);
    }
    
    private Runnable batchReportRunnable = new Runnable() {
        @Override
        public void run() {
            flushBatchData();
        }
    };
    
    private void flushBatchData() {
        if (pendingData.isEmpty()) return;
        
        List<PerformanceMetrics> batch = new ArrayList<>(pendingData);
        pendingData.clear();
        
        // 异步上报批量数据
        new Thread(() -> {
            reportBatchData(batch);
        }).start();
    }
    
    private void reportBatchData(List<PerformanceMetrics> batch) {
        try {
            JSONArray batchArray = new JSONArray();
            for (PerformanceMetrics metrics : batch) {
                JSONArray jsonArray = batchArray.put(ThemePerformanceMonitor.metricsToJson(metrics));
            }
            
            JSONObject batchReport = new JSONObject();
            batchReport.put("batch_data", batchArray);
            batchReport.put("batch_size", batch.size());
            batchReport.put("report_time", System.currentTimeMillis());
            
            // 实际上报逻辑
            // sendBatchToServer(batchReport);
            
            Log.d("BatchReport", "批量上报性能数据: " + batch.size() + "条");
            
        } catch (Exception e) {
            Log.e("BatchReport", "批量上报失败", e);
        }
    }
}