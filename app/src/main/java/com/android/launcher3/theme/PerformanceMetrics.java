package com.android.launcher3.theme;
// 性能指标数据类
public  class PerformanceMetrics {
        public long totalSwitchTime;        // 总切换时间
        public long averageLoadTime;        // 平均加载时间
        public long maxLoadTime;            // 最大加载时间
        public String slowestResource;      // 最慢资源
        public int slowLoadCount;           // 慢加载数量
        public int totalResourcesLoaded;    // 总资源加载数量
        public long memoryUsage;            // 内存使用量
        public long timestamp;              // 时间戳
        public String themeId;              // 主题ID
        public String errorMessage;         // 错误信息

        public String deviceModel;          // 设备型号
        public String androidVersion;       // Android版本
        public String appVersion;           // 应用版本
        

        @Override
        public String toString() {
                return String.format(
                        "主题切换性能指标: \n" +
                                "总时间: %dms\n" +
                                "平均加载: %dms\n" +
                                "最慢资源: %s (%dms)\n" +
                                "慢加载数: %d\n" +
                                "资源总数: %d\n" +
                                "内存使用: %dKB\n" +
                                "设备: %s\n" +
                                "系统: %s\n" +
                                "应用: %s",
                        totalSwitchTime, averageLoadTime, slowestResource, maxLoadTime,
                        slowLoadCount, totalResourcesLoaded, memoryUsage,
                        deviceModel, androidVersion, appVersion
                );
        }
    }
    