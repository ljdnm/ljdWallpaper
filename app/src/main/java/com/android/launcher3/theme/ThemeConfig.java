package com.android.launcher3.theme;

import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class ThemeConfig {

    private String themeId;
    private String themePath;
    private String themeName;
    private Map<String, Object> resources;
    private boolean isPreloaded;
    private long loadTime;
    private JSONObject configJson;

    // 构造方法
    public ThemeConfig() {
        resources = new HashMap<>();
    }

    // 从文件路径加载主题配置
    public static ThemeConfig loadFromPath(String themePath) {
        if (themePath == null || !new File(themePath).exists()) {
            return null;
        }

        try {
            File configFile = new File(themePath, "theme.json");
            if (!configFile.exists()) {
                Log.w("ThemeConfig", "主题配置文件不存在: " + configFile.getAbsolutePath());
                return null;
            }

            String jsonContent = readFileContent(configFile);
            JSONObject json = new JSONObject(jsonContent);

            ThemeConfig themeConfig = new ThemeConfig();
            themeConfig.themeId = json.optString("themeId");
            themeConfig.themeName = json.optString("themeName");
            themeConfig.themePath = themePath;
            themeConfig.configJson = json;

            // 解析资源映射
            if (json.has("resources")) {
                JSONObject resourcesJson = json.getJSONObject("resources");
                themeConfig.parseResources(resourcesJson);
            }

            themeConfig.loadTime = System.currentTimeMillis();
            return themeConfig;

        } catch (Exception e) {
            Log.e("ThemeConfig", "加载主题配置失败: " + themePath, e);
            return null;
        }
    }

    private void parseResources(JSONObject resourcesJson) throws JSONException {
        Iterator<String> keys = resourcesJson.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            Object value = resourcesJson.get(key);
            resources.put(key, value);
        }
    }

    // 获取资源路径
    public String getResourcePath(String resourceKey) {
        Object resource = resources.get(resourceKey);
        if (resource instanceof String) {
            String path = (String) resource;
            if (path.startsWith("/")) {
                return path;
            } else {
                return new File(themePath, path).getAbsolutePath();
            }
        }
        return null;
    }

    // 读取文件内容
    private static String readFileContent(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file);
             InputStreamReader isr = new InputStreamReader(fis, "UTF-8");
             BufferedReader br = new BufferedReader(isr)) {

            StringBuilder content = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                content.append(line);
            }
            return content.toString();
        }
    }

    // Getters and Setters
    public String getThemeId() { return themeId; }
    public void setThemeId(String themeId) { this.themeId = themeId; }

    public String getThemePath() { return themePath; }
    public void setThemePath(String themePath) { this.themePath = themePath; }

    public String getThemeName() { return themeName; }
    public void setThemeName(String themeName) { this.themeName = themeName; }

    public Map<String, Object> getResources() { return resources; }
    public void setResources(Map<String, Object> resources) { this.resources = resources; }

    public boolean isPreloaded() { return isPreloaded; }
    public void setPreloaded(boolean preloaded) { isPreloaded = preloaded; }

    public long getLoadTime() { return loadTime; }
    public void setLoadTime(long loadTime) { this.loadTime = loadTime; }

    public JSONObject getConfigJson() { return configJson; }
    public void setConfigJson(JSONObject configJson) { this.configJson = configJson; }
}