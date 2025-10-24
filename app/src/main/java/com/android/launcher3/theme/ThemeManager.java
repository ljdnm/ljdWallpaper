package com.android.launcher3.theme;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.android.launcher3.MyApplication;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// 主题管理器 - 核心单例
public class ThemeManager {
//    private static volatile ThemeManager instance;
//    private ThemeConfig mCurrentTheme;
//    private Map<String, ThemeConfig> mThemeCache;
//
//    public static ThemeManager getInstance() {
//        if (instance == null) {
//            synchronized (ThemeManager.class) {
//                if (instance == null) {
//                    instance = new ThemeManager();
//                }
//            }
//        }
//        return instance;
//    }
//
//    public ThemeConfig getCurrentTheme() {
//        return mCurrentTheme;
//    }
private static volatile ThemeManager instance;
    private ThemeConfig mCurrentTheme;
    private Map<String, ThemeConfig> mThemeCache;
    private Context mContext;
    private SharedPreferences mPreferences;

    private static final String PREF_NAME = "theme_manager";
    private static final String PREF_CURRENT_THEME = "current_theme";
    private static final String PREF_THEME_HISTORY = "theme_history";

    // 主题切换监听器
    private List<ThemeChangeListener> mThemeChangeListeners = new ArrayList<>();

    public ThemeConfig getCurrentTheme() {
        return mCurrentTheme;
    }

    /**
     * 主题切换监听器接口
     */
    public interface ThemeChangeListener {
        void onThemeChanged(ThemeConfig newTheme, ThemeConfig oldTheme);
        void onThemeChangeFailed(String error);
    }

    private ThemeManager(Context context) {
        mContext = context.getApplicationContext();
        mThemeCache = new ConcurrentHashMap<>();
        mPreferences = mContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        // 加载当前主题
        loadCurrentTheme();
    }

    public static ThemeManager getInstance(Context context) {
        if (instance == null) {
            synchronized (ThemeManager.class) {
                if (instance == null) {
                    instance = new ThemeManager(context);
                }
            }
        }
        return instance;
    }

    public static ThemeManager getInstance() {
        if (instance == null) {
            throw new IllegalStateException("ThemeManager未初始化，请先调用getInstance(Context)");
        }
        return instance;
    }

    /**
     * 设置当前主题 - 完整实现
     */
    public void setCurrentTheme(ThemeConfig theme) {
        if (theme == null) {
            Log.e(TAG, "尝试设置空主题");
            return;
        }

        ThemeConfig oldTheme = mCurrentTheme;
        mCurrentTheme = theme;

        // 缓存主题配置
        mThemeCache.put(theme.getThemeId(), theme);

        // 保存到SharedPreferences
        saveCurrentTheme(theme);

        // 添加到历史记录
        addToThemeHistory(theme);

        // 预加载关键资源
        ThemePreloader.preloadCriticalResources(theme);

        // 通知监听器
        notifyThemeChanged(theme, oldTheme);

        Log.i(TAG, "当前主题已设置为: " + theme.getThemeName() + " (" + theme.getThemeId() + ")");
    }

    /**
     * 保存当前主题到SharedPreferences
     */
    private void saveCurrentTheme(ThemeConfig theme) {
        if (theme == null) {
            return;
        }

        SharedPreferences.Editor editor = mPreferences.edit();

        // 保存主题路径
        editor.putString(PREF_CURRENT_THEME, theme.getThemePath());

        // 保存主题信息（用于快速恢复）
        editor.putString("current_theme_id", theme.getThemeId());
        editor.putString("current_theme_name", theme.getThemeName());
        editor.putLong("current_theme_time", System.currentTimeMillis());

        editor.apply();
    }

    /**
     * 加载当前主题
     */
    private void loadCurrentTheme() {
        String currentThemePath = mPreferences.getString(PREF_CURRENT_THEME, null);

        if (currentThemePath != null && new File(currentThemePath).exists()) {
            mCurrentTheme = ThemeConfig.loadFromPath(currentThemePath);
            if (mCurrentTheme != null) {
                mThemeCache.put(mCurrentTheme.getThemeId(), mCurrentTheme);
                Log.i(TAG, "加载当前主题: " + mCurrentTheme.getThemeName());
            } else {
                Log.w(TAG, "加载当前主题失败，路径: " + currentThemePath);
                // 尝试使用默认主题
                loadDefaultTheme();
            }
        } else {
            // 加载默认主题
            loadDefaultTheme();
        }
    }

    /**
     * 加载默认主题
     */
    private void loadDefaultTheme() {
        // 查找默认主题路径
        File defaultThemeDir = new File(mContext.getFilesDir(), "themes/default");
        if (defaultThemeDir.exists()) {
            mCurrentTheme = ThemeConfig.loadFromPath(defaultThemeDir.getAbsolutePath());
        }

        // 如果默认主题不存在，创建基本主题配置
        if (mCurrentTheme == null) {
            mCurrentTheme = createDefaultTheme();
        }

        if (mCurrentTheme != null) {
            mThemeCache.put(mCurrentTheme.getThemeId(), mCurrentTheme);
            saveCurrentTheme(mCurrentTheme);
            Log.i(TAG, "使用默认主题: " + mCurrentTheme.getThemeName());
        }
    }

    /**
     * 创建默认主题
     */
    private ThemeConfig createDefaultTheme() {
        ThemeConfig defaultTheme = new ThemeConfig();
        defaultTheme.setThemeId("default");
        defaultTheme.setThemeName("默认主题");
        defaultTheme.setThemePath(mContext.getFilesDir().getAbsolutePath() + "/themes/default");

        // 创建默认资源映射
        Map<String, Object> resources = new HashMap<>();
        resources.put("text_color", "#000000");
        resources.put("background_color", "#FFFFFF");
        resources.put("text_size", "16");
        defaultTheme.setResources(resources);

        return defaultTheme;
    }

    /**
     * 添加到主题历史记录
     */
    private void addToThemeHistory(ThemeConfig theme) {
        if (theme == null) {
            return;
        }

        String historyJson = mPreferences.getString(PREF_THEME_HISTORY, "[]");
        try {
            JSONArray historyArray = new JSONArray(historyJson);

            // 创建历史记录项
            JSONObject historyItem = new JSONObject();
            historyItem.put("theme_id", theme.getThemeId());
            historyItem.put("theme_name", theme.getThemeName());
            historyItem.put("theme_path", theme.getThemePath());
            historyItem.put("switch_time", System.currentTimeMillis());

            // 添加到历史记录开头
            historyArray.put(0, historyItem);

            // 限制历史记录数量（最多10条）
            if (historyArray.length() > 10) {
                JSONArray newArray = new JSONArray();
                for (int i = 0; i < 10; i++) {
                    newArray.put(historyArray.get(i));
                }
                historyArray = newArray;
            }

            mPreferences.edit().putString(PREF_THEME_HISTORY, historyArray.toString()).apply();

        } catch (JSONException e) {
            Log.e(TAG, "保存主题历史记录失败", e);
        }
    }

    /**
     * 获取主题历史记录
     */
    public List<ThemeConfig> getThemeHistory() {
        List<ThemeConfig> history = new ArrayList<>();
        String historyJson = mPreferences.getString(PREF_THEME_HISTORY, "[]");

        try {
            JSONArray historyArray = new JSONArray(historyJson);
            for (int i = 0; i < historyArray.length(); i++) {
                JSONObject historyItem = historyArray.getJSONObject(i);
                String themePath = historyItem.getString("theme_path");

                // 检查主题路径是否存在
                if (new File(themePath).exists()) {
                    ThemeConfig theme = ThemeConfig.loadFromPath(themePath);
                    if (theme != null) {
                        history.add(theme);
                    }
                }
            }
        } catch (JSONException e) {
            Log.e(TAG, "加载主题历史记录失败", e);
        }

        return history;
    }

    /**
     * 注册主题切换监听器
     */
    public void registerThemeChangeListener(ThemeChangeListener listener) {
        if (listener != null && !mThemeChangeListeners.contains(listener)) {
            mThemeChangeListeners.add(listener);
        }
    }

    /**
     * 取消注册主题切换监听器
     */
    public void unregisterThemeChangeListener(ThemeChangeListener listener) {
        mThemeChangeListeners.remove(listener);
    }

    /**
     * 通知主题变更
     */
    private void notifyThemeChanged(ThemeConfig newTheme, ThemeConfig oldTheme) {
        for (ThemeChangeListener listener : mThemeChangeListeners) {
            try {
                listener.onThemeChanged(newTheme, oldTheme);
            } catch (Exception e) {
                Log.e(TAG, "通知主题变更监听器失败", e);
            }
        }
    }

    /**
     * 通知主题变更失败
     */
    public void notifyThemeChangeFailed(String error) {
        for (ThemeChangeListener listener : mThemeChangeListeners) {
            try {
                listener.onThemeChangeFailed(error);
            } catch (Exception e) {
                Log.e(TAG, "通知主题变更失败监听器失败", e);
            }
        }
    }

    /**
     * 获取所有已缓存的主题
     */
    public List<ThemeConfig> getAllCachedThemes() {
        return new ArrayList<>(mThemeCache.values());
    }

    /**
     * 根据主题ID获取主题
     */
    public ThemeConfig getThemeById(String themeId) {
        return mThemeCache.get(themeId);
    }

    /**
     * 添加主题到缓存
     */
    public void addThemeToCache(ThemeConfig theme) {
        if (theme != null && theme.getThemeId() != null) {
            mThemeCache.put(theme.getThemeId(), theme);
        }
    }

    /**
     * 从缓存移除主题
     */
    public void removeThemeFromCache(String themeId) {
        mThemeCache.remove(themeId);
    }

    /**
     * 清除主题缓存
     */
    public void clearThemeCache() {
        mThemeCache.clear();
        // 重新加载当前主题
        loadCurrentTheme();
    }

    /**
     * 检查主题是否存在
     */
    public boolean isThemeExists(String themeId) {
        return mThemeCache.containsKey(themeId);
    }

    /**
     * 获取当前主题ID
     */
    public String getCurrentThemeId() {
        return mCurrentTheme != null ? mCurrentTheme.getThemeId() : null;
    }

    /**
     * 获取当前主题名称
     */
    public String getCurrentThemeName() {
        return mCurrentTheme != null ? mCurrentTheme.getThemeName() : "未知主题";
    }

    private static final String TAG = "ThemeManager";
}