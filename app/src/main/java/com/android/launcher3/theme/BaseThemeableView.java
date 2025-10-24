package com.android.launcher3.theme;

import android.content.Context;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public abstract class BaseThemeableView extends View  implements ThemeableView {
    private static final String TAG = "BaseThemeableView";

    // 成员变量定义
    protected String mThemeKey;
    protected boolean mThemeApplied = false;
    protected ThemeConfig mCurrentTheme;
    protected Map<String, Object> mThemeAttributes;

    // 主题属性变化监听器
    private List<OnThemeAttributeChangeListener> mAttributeChangeListeners;

    /**
     * 主题属性变化监听器接口
     */
    public interface OnThemeAttributeChangeListener {
        void onThemeAttributeChanged(String attributeName, Object oldValue, Object newValue);
    }

    public BaseThemeableView(Context context) {
        super(context);
        init();
    }

    public BaseThemeableView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
        parseAttributes(attrs);
    }

    public BaseThemeableView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
        parseAttributes(attrs);
    }

    /**
     * 初始化
     */
    private void init() {
        mThemeKey = generateThemeKey();
        mThemeAttributes = new HashMap<>();
        mAttributeChangeListeners = new ArrayList<>();

        // 注册主题观察者
        ThemeObserver.getInstance().register(this);

        Log.v(TAG, "BaseThemeableView初始化: " + getClass().getSimpleName() + " - " + mThemeKey);
    }

    /**
     * 解析XML属性
     */
    protected void parseAttributes(AttributeSet attrs) {
        // 子类可以重写此方法来解析自定义属性
    }

    /**
     * 生成主题键
     */
    protected String generateThemeKey() {
        return getClass().getSimpleName() + "_" + System.identityHashCode(this);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();

        // 重新注册，确保在View重新附加时能够接收主题更新
        ThemeObserver.getInstance().register(this);

        // 如果主题尚未应用，应用当前主题
        if (!mThemeApplied || mCurrentTheme == null) {
            ThemeConfig currentTheme = ThemeManager.getInstance().getCurrentTheme();
            if (currentTheme != null) {
                applyCurrentTheme();
            }
        }

        Log.v(TAG, "View附加到窗口: " + mThemeKey);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();

        // 注意：这里不取消注册，因为View可能只是暂时分离
        // 真正的清理在ThemeObserver中进行

        Log.v(TAG, "View从窗口分离: " + mThemeKey);
    }

    @Override
    public void onThemeChanged(ThemeConfig newTheme) {
        if (newTheme == null) {
            Log.w(TAG, "收到空主题更新: " + mThemeKey);
            return;
        }

        // 检查View是否还附加在窗口上
        if (!isAttachedToWindow()) {
            Log.v(TAG, "View未附加到窗口，跳过主题更新: " + mThemeKey);
            return;
        }

        // 检查是否需要更新
        if (shouldUpdateAppearance(newTheme)) {
            Log.d(TAG, "开始更新主题外观: " + mThemeKey);
            updateAppearanceSafely(newTheme);
        } else {
            Log.v(TAG, "无需更新主题外观: " + mThemeKey);
        }
    }

    /**
     * 检查是否需要更新外观
     */
    protected boolean shouldUpdateAppearance(ThemeConfig newTheme) {
        if (mCurrentTheme == null) {
            Log.d(TAG, "当前没有主题，需要更新: " + mThemeKey);
            return true;
        }

        // 检查主题ID是否变化
        if (!mCurrentTheme.getThemeId().equals(newTheme.getThemeId())) {
            Log.d(TAG, "主题ID变化，需要更新: " + mThemeKey);
            return true;
        }

        // 检查主题加载时间（如果主题文件被更新）
        if (mCurrentTheme.getLoadTime() < newTheme.getLoadTime()) {
            Log.d(TAG, "主题文件已更新，需要重新加载: " + mThemeKey);
            return true;
        }

        // 检查特定属性是否变化
        boolean hasChanges = hasCriticalThemeChanges(newTheme);
        if (hasChanges) {
            Log.d(TAG, "检测到关键主题属性变化: " + mThemeKey);
        }

        return hasChanges;
    }

    /**
     * 检查关键主题属性是否变化
     */
    protected boolean hasCriticalThemeChanges(ThemeConfig newTheme) {
        Set<String> watchedKeys = getWatchedThemeKeys();
        if (watchedKeys.isEmpty()) {
            // 如果没有指定关注的键，默认检查所有资源
            return hasAnyResourceChanged(newTheme);
        }

        // 只检查关注的属性键
        for (String key : watchedKeys) {
            if (hasResourceChanged(key, newTheme)) {
                Log.v(TAG, "检测到资源变化: " + key + " - " + mThemeKey);
                return true;
            }
        }

        return false;
    }

    /**
     * 获取当前视图关注的主题属性键
     */
    protected Set<String> getWatchedThemeKeys() {
        // 默认返回空集合，子类应该重写此方法
        return Collections.emptySet();
    }

    /**
     * 检查特定资源是否变化
     */
    protected boolean hasResourceChanged(String resourceKey, ThemeConfig newTheme) {
        if (mCurrentTheme == null || newTheme == null) {
            return true;
        }

        Object oldValue = mCurrentTheme.getResources().get(resourceKey);
        Object newValue = newTheme.getResources().get(resourceKey);

        // 如果资源不存在于新旧主题中，认为没有变化
        if (oldValue == null && newValue == null) {
            return false;
        }

        // 如果只有一个为null，认为有变化
        if (oldValue == null || newValue == null) {
            return true;
        }

        // 比较值是否相等
        boolean changed = !oldValue.equals(newValue);
        if (changed) {
            Log.v(TAG, "资源变化: " + resourceKey + " - " + oldValue + " -> " + newValue);
        }

        return changed;
    }

    /**
     * 检查是否有任何资源变化
     */
    protected boolean hasAnyResourceChanged(ThemeConfig newTheme) {
        if (mCurrentTheme == null || newTheme == null) {
            return true;
        }

        Map<String, Object> oldResources = mCurrentTheme.getResources();
        Map<String, Object> newResources = newTheme.getResources();

        // 检查资源数量变化
        if (oldResources.size() != newResources.size()) {
            return true;
        }

        // 检查每个资源的值
        for (Map.Entry<String, Object> entry : oldResources.entrySet()) {
            String key = entry.getKey();
            Object oldValue = entry.getValue();
            Object newValue = newResources.get(key);

            if (!Objects.equals(oldValue, newValue)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 安全更新外观，带异常处理
     */
    protected final void updateAppearanceSafely(ThemeConfig newTheme) {
        if (newTheme == null) {
            Log.w(TAG, "尝试使用null主题更新外观: " + mThemeKey);
            applyDefaultAppearance();
            return;
        }

        long startTime = System.currentTimeMillis();

        try {
            // 保存旧属性用于比较
            Map<String, Object> oldAttributes = new HashMap<>(mThemeAttributes);

            // 执行实际的外观更新
            updateAppearance(newTheme);

            // 更新状态
            mThemeApplied = true;
            mCurrentTheme = newTheme;

            // 通知属性变化
            notifyAttributeChanges(oldAttributes, mThemeAttributes);

            long duration = System.currentTimeMillis() - startTime;
            if (duration > 16) { // 超过一帧时间
                Log.w(TAG, "更新外观耗时较长: " + duration + "ms - " + mThemeKey);
            }

            Log.v(TAG, "外观更新完成: " + mThemeKey + " (" + duration + "ms)");

        } catch (Exception e) {
            Log.e(TAG, "更新外观时发生异常: " + mThemeKey, e);

            // 应用默认样式作为回退
            applyDefaultAppearance();

            // 记录错误指标
            ThemePerformanceMonitor.getInstance().trackResourceLoad(
                    "view_update_error_" + getClass().getSimpleName(),
                    System.currentTimeMillis() - startTime
            );
        }
    }

    /**
     * 应用当前主题
     */
    public void applyCurrentTheme() {
        ThemeConfig currentTheme = ThemeManager.getInstance().getCurrentTheme();
        if (currentTheme != null) {
            Log.d(TAG, "应用当前主题: " + mThemeKey);
            updateAppearanceSafely(currentTheme);
        } else {
            Log.w(TAG, "没有当前主题，应用默认外观: " + mThemeKey);
            applyDefaultAppearance();
        }
    }

    /**
     * 更新外观的具体实现 - 子类必须实现此方法
     */
    protected abstract void updateAppearance(ThemeConfig newTheme);

    /**
     * 应用默认外观（回退方案）
     */
    protected void applyDefaultAppearance() {
        Log.d(TAG, "应用默认外观: " + mThemeKey);

        // 清除主题属性
        mThemeAttributes.clear();
        mThemeApplied = false;
        mCurrentTheme = null;

        // 强制重绘
        invalidate();
    }

    /**
     * 设置主题属性
     */
    protected void setThemeAttribute(String key, Object value) {
        Object oldValue = mThemeAttributes.get(key);
        mThemeAttributes.put(key, value);

        // 通知属性变化
        if (!Objects.equals(oldValue, value)) {
            notifyAttributeChange(key, oldValue, value);
        }
    }

    /**
     * 获取主题属性
     */
    protected Object getThemeAttribute(String key) {
        return mThemeAttributes.get(key);
    }

    /**
     * 获取主题属性（带默认值）
     */
    protected Object getThemeAttribute(String key, Object defaultValue) {
        Object value = mThemeAttributes.get(key);
        return value != null ? value : defaultValue;
    }

    /**
     * 通知属性变化
     */
    private void notifyAttributeChange(String attributeName, Object oldValue, Object newValue) {
        for (OnThemeAttributeChangeListener listener : mAttributeChangeListeners) {
            try {
                listener.onThemeAttributeChanged(attributeName, oldValue, newValue);
            } catch (Exception e) {
                Log.e(TAG, "通知属性变化监听器失败", e);
            }
        }
    }

    /**
     * 通知所有属性变化
     */
    private void notifyAttributeChanges(Map<String, Object> oldAttributes, Map<String, Object> newAttributes) {
        // 检查新增或变化的属性
        for (Map.Entry<String, Object> entry : newAttributes.entrySet()) {
            String key = entry.getKey();
            Object newValue = entry.getValue();
            Object oldValue = oldAttributes.get(key);

            if (!Objects.equals(oldValue, newValue)) {
                notifyAttributeChange(key, oldValue, newValue);
            }
        }

        // 检查被移除的属性
        for (String key : oldAttributes.keySet()) {
            if (!newAttributes.containsKey(key)) {
                notifyAttributeChange(key, oldAttributes.get(key), null);
            }
        }
    }

    /**
     * 注册属性变化监听器
     */
    public void registerAttributeChangeListener(OnThemeAttributeChangeListener listener) {
        if (listener != null && !mAttributeChangeListeners.contains(listener)) {
            mAttributeChangeListeners.add(listener);
        }
    }

    /**
     * 取消注册属性变化监听器
     */
    public void unregisterAttributeChangeListener(OnThemeAttributeChangeListener listener) {
        mAttributeChangeListeners.remove(listener);
    }

    /**
     * 获取当前应用的主题
     */
    public ThemeConfig getCurrentTheme() {
        return mCurrentTheme;
    }

    /**
     * 检查主题是否已应用
     */
    public boolean isThemeApplied() {
        return mThemeApplied;
    }

    /**
     * 获取主题键
     */
    public String getThemeKey() {
        return mThemeKey;
    }

    /**
     * 重置主题应用状态（用于强制重新应用主题）
     */
    public void resetThemeApplied() {
        mThemeApplied = false;
        mCurrentTheme = null;
        mThemeAttributes.clear();
        Log.d(TAG, "重置主题应用状态: " + mThemeKey);
    }

    /**
     * 强制重新应用主题
     */
    public void reapplyTheme() {
        resetThemeApplied();
        applyCurrentTheme();
    }
//
//    public BaseThemeableView(Context context) {
//        super(context);
//    }
//
//    public BaseThemeableView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
//        super(context, attrs, defStyleAttr);
//    }
//
//    public BaseThemeableView(Context context, @Nullable AttributeSet attrs) {
//        super(context, attrs);
//    }
//
//    public BaseThemeableView(Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
//        super(context, attrs, defStyleAttr, defStyleRes);
//    }
//
//    /**
//     * 应用当前主题 - 完整实现
//     */
//    protected void applyCurrentTheme() {
//        ThemeConfig currentTheme = ThemeManager.getInstance().getCurrentTheme();
//        if (currentTheme != null) {
//            // 使用安全的方式应用主题
//            updateAppearanceSafely(currentTheme);
//            mThemeApplied = true;
//            mCurrentTheme = currentTheme;
//
//            Log.d("BaseThemeableView", "应用当前主题: " + getClass().getSimpleName());
//        } else {
//            // 没有当前主题，应用默认外观
//            applyDefaultAppearance();
//            Log.w("BaseThemeableView", "没有当前主题，应用默认外观: " + getClass().getSimpleName());
//        }
//    }
//
//    /**
//     * 检查是否需要更新外观 - 完整实现
//     */
//    protected boolean shouldUpdateAppearance(ThemeConfig newTheme) {
//        if (newTheme == null) {
//            Log.w("BaseThemeableView", "新主题为null，不需要更新");
//            return false;
//        }
//
//        // 如果当前没有应用主题，需要更新
//        if (mCurrentTheme == null) {
//            Log.d("BaseThemeableView", "当前没有主题，需要更新");
//            return true;
//        }
//
//        // 检查主题ID是否变化
//        if (!mCurrentTheme.getThemeId().equals(newTheme.getThemeId())) {
//            Log.d("BaseThemeableView", "主题ID变化: " + mCurrentTheme.getThemeId() + " -> " + newTheme.getThemeId());
//            return true;
//        }
//
//        // 检查主题版本或加载时间（如果主题文件被更新）
//        if (mCurrentTheme.getLoadTime() < newTheme.getLoadTime()) {
//            Log.d("BaseThemeableView", "主题文件已更新，需要重新加载");
//            return true;
//        }
//
//        // 检查特定属性是否变化
//        boolean hasChanges = hasCriticalThemeChanges(newTheme);
//        if (hasChanges) {
//            Log.d("BaseThemeableView", "检测到关键主题属性变化");
//        }
//
//        return hasChanges;
//    }
//
//    /**
//     * 检查关键主题属性是否变化 - 具体实现
//     */
//    protected boolean hasCriticalThemeChanges(ThemeConfig newTheme) {
//        // 获取当前视图关注的主题属性键
//        Set<String> watchedKeys = getWatchedThemeKeys();
//        if (watchedKeys.isEmpty()) {
//            // 如果没有指定关注的键，默认检查所有资源
//            return hasAnyResourceChanged(newTheme);
//        }
//
//        // 只检查关注的属性键
//        for (String key : watchedKeys) {
//            if (hasResourceChanged(key, newTheme)) {
//                Log.v("BaseThemeableView", "检测到资源变化: " + key);
//                return true;
//            }
//        }
//
//        return false;
//    }
//
//    /**
//     * 获取当前视图关注的主题属性键
//     * 子类可以重写此方法来指定需要监视的特定主题属性
//     */
//    protected Set<String> getWatchedThemeKeys() {
//        // 默认返回空集合，子类应该重写此方法
//        return Collections.emptySet();
//    }
//
//    /**
//     * 检查特定资源是否变化
//     */
//    protected boolean hasResourceChanged(String resourceKey, ThemeConfig newTheme) {
//        if (mCurrentTheme == null || newTheme == null) {
//            return true;
//        }
//
//        Object oldValue = mCurrentTheme.getResources().get(resourceKey);
//        Object newValue = newTheme.getResources().get(resourceKey);
//
//        // 如果资源不存在于新旧主题中，认为没有变化
//        if (oldValue == null && newValue == null) {
//            return false;
//        }
//
//        // 如果只有一个为null，认为有变化
//        if (oldValue == null || newValue == null) {
//            return true;
//        }
//
//        // 比较值是否相等
//        return !oldValue.equals(newValue);
//    }
//
//    /**
//     * 检查是否有任何资源变化
//     */
//    protected boolean hasAnyResourceChanged(ThemeConfig newTheme) {
//        if (mCurrentTheme == null || newTheme == null) {
//            return true;
//        }
//
//        Map<String, Object> oldResources = mCurrentTheme.getResources();
//        Map<String, Object> newResources = newTheme.getResources();
//
//        // 检查资源数量变化
//        if (oldResources.size() != newResources.size()) {
//            return true;
//        }
//
//        // 检查每个资源的值
//        for (Map.Entry<String, Object> entry : oldResources.entrySet()) {
//            String key = entry.getKey();
//            Object oldValue = entry.getValue();
//            Object newValue = newResources.get(key);
//
//            if (!Objects.equals(oldValue, newValue)) {
//                return true;
//            }
//        }
//
//        return false;
//    }
//
//    /**
//     * 安全更新外观，带异常处理
//     */
//    protected final void updateAppearanceSafely(ThemeConfig newTheme) {
//        if (newTheme == null) {
//            Log.w("BaseThemeableView", "尝试使用null主题更新外观");
//            applyDefaultAppearance();
//            return;
//        }
//
//        long startTime = System.currentTimeMillis();
//
//        try {
//            // 执行实际的外观更新
//            updateAppearance(newTheme);
//            mThemeApplied = true;
//            mCurrentTheme = newTheme;
//
//            long duration = System.currentTimeMillis() - startTime;
//            if (duration > 16) { // 超过一帧时间
//                Log.w("BaseThemeableView", "更新外观耗时较长: " + duration + "ms - " + getClass().getSimpleName());
//            }
//
//            Log.v("BaseThemeableView", "外观更新完成: " + getClass().getSimpleName() + " (" + duration + "ms)");
//
//        } catch (Exception e) {
//            Log.e("BaseThemeableView", "更新外观时发生异常: " + getClass().getSimpleName(), e);
//
//            // 应用默认样式作为回退
//            applyDefaultAppearance();
//
//            // 记录错误指标
//            ThemePerformanceMonitor.getInstance().trackResourceLoad(
//                "view_update_error_" + getClass().getSimpleName(),
//                System.currentTimeMillis() - startTime
//            );
//        }
//    }
//
//    protected abstract void updateAppearance(ThemeConfig newTheme);
//
//    /**
//     * 应用默认外观（回退方案）
//     */
//    protected void applyDefaultAppearance() {
//        // 基础实现为空，子类应该重写此方法
//        Log.d("BaseThemeableView", "应用默认外观: " + getClass().getSimpleName());
//
//        // 强制重绘
//        invalidate();
//    }
//
//    /**
//     * 获取当前应用的主题
//     */
//    protected ThemeConfig getCurrentTheme() {
//        return mCurrentTheme;
//    }
//
//    /**
//     * 检查主题是否已应用
//     */
//    protected boolean isThemeApplied() {
//        return mThemeApplied;
//    }
//
//    /**
//     * 重置主题应用状态（用于强制重新应用主题）
//     */
//    protected void resetThemeApplied() {
//        mThemeApplied = false;
//        mCurrentTheme = null;
//    }
}